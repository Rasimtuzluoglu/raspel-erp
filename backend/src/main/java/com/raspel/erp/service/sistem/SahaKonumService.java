package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SahaCanliKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumIstek;
import com.raspel.erp.entity.filo.Arac;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SahaKonum;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.filo.AracRepository;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SahaKonumRepository;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Saha personeli konum kaydi ve canli filo haritasi.
 *
 * <p>Konum yalnizca oturum kullanicisina bagli aktif personel icin kaydedilir.
 * Periyodik kayitlarda sunucu tarafi throttle uygulanir (kisa aralik + kucuk
 * mesafe); teslim/ziyaret gibi olay kayitlari her zaman yazilir. Ofis rolleri
 * sirketteki saha personelini gorur, saha/surucu kullanicilari yalnizca kendi
 * kayitlarini gorur.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SahaKonumService {

    private static final Set<String> GECERLI_KAYNAKLAR = Set.of("PERIYODIK", "TESLIMAT", "ZIYARET");
    private static final List<String> AKTIF_TESLIMAT_DURUMLARI = List.of("BEKLEMEDE", "YOLDA");
    private static final Set<String> OFIS_ROLLERI = Set.of("ADMIN", "USER", "MUHASEBE");
    private static final long SON_KONUM_PENCERE_SAAT = 24;

    private final SahaKonumRepository sahaKonumRepository;
    private final PersonelRepository personelRepository;
    private final KullaniciRepository kullaniciRepository;
    private final TeslimatRepository teslimatRepository;
    private final AracRepository aracRepository;

    @Value("${app.saha.konum-saklama-gun:30}")
    private int saklamaGun = 30;

    @Value("${app.saha.konum-min-aralik-sn:10}")
    private int minAralikSn = 10;

    @Value("${app.saha.konum-min-mesafe-m:15}")
    private double minMesafeM = 15;

    /**
     * Oturum kullanicisinin bagli oldugu aktif personel adina konum kaydeder.
     * Periyodik kayitta cok yakin/erken tekrar ise yeni satir acilmaz; mevcut
     * son konum dondurulur.
     */
    @Transactional
    public SahaKonumDTO konumKaydet(SahaKonumIstek istek, Long sirketId, Long kullaniciId) {
        if (sirketId == null || kullaniciId == null) {
            throw new BusinessException("Oturum bilgisi bulunamadi");
        }
        if (istek == null) {
            throw new BusinessException("Konum bilgisi zorunludur");
        }
        if (istek.getEnlem() == null || istek.getBoylam() == null
                || !Double.isFinite(istek.getEnlem()) || !Double.isFinite(istek.getBoylam())
                || istek.getEnlem() < -90 || istek.getEnlem() > 90
                || istek.getBoylam() < -180 || istek.getBoylam() > 180) {
            throw new BusinessException("Gecersiz konum koordinatlari");
        }

        Personel personel = personelRepository.findByKullaniciId(kullaniciId)
                .orElseThrow(() -> new BusinessException("Personel kaydiniz kullanici hesabiniza bagli degil"));
        if (personel.getSirketId() == null || !personel.getSirketId().equals(sirketId)) {
            throw new BusinessException("Bu personel bu sirkete ait degil");
        }
        if (!Boolean.TRUE.equals(personel.getAktif())) {
            throw new BusinessException("Pasif personel icin konum kaydedilemez");
        }

        String kaynak = istek.getKaynak() == null || istek.getKaynak().isBlank()
                ? "PERIYODIK" : istek.getKaynak().trim().toUpperCase(Locale.ROOT);
        if (!GECERLI_KAYNAKLAR.contains(kaynak)) {
            throw new BusinessException("Gecersiz konum kaynagi");
        }

        Long teslimatId = istek.getTeslimatId();
        if (teslimatId != null) {
            Teslimat teslimat = teslimatRepository.findById(teslimatId)
                    .orElseThrow(() -> new BusinessException("Teslimat bulunamadi"));
            if (!sirketId.equals(teslimat.getSirketId()) || !personel.getId().equals(teslimat.getDriverId())) {
                throw new BusinessException("Teslimat bu personele ait degil");
            }
        }

        LocalDateTime simdi = LocalDateTime.now();
        if ("PERIYODIK".equals(kaynak)) {
            Optional<SahaKonum> son = sahaKonumRepository
                    .findTop1BySirketIdAndPersonelIdOrderByOlusturmaTarihiDescIdDesc(sirketId, personel.getId());
            if (son.isPresent()) {
                SahaKonum onceki = son.get();
                boolean yakinZaman = onceki.getOlusturmaTarihi() != null
                        && onceki.getOlusturmaTarihi().plusSeconds(Math.max(0, minAralikSn)).isAfter(simdi);
                double mesafe = mesafeMetre(onceki.getEnlem(), onceki.getBoylam(),
                        istek.getEnlem(), istek.getBoylam());
                if (yakinZaman && mesafe < Math.max(0, minMesafeM)) {
                    return dto(onceki);
                }
            }
        }

        SahaKonum kayit = SahaKonum.builder()
                .sirketId(sirketId)
                .personelId(personel.getId())
                .kullaniciId(kullaniciId)
                .teslimatId(teslimatId)
                .enlem(istek.getEnlem())
                .boylam(istek.getBoylam())
                .dogrulukM(negatifOlmayan(istek.getDogruluk()))
                .hizMps(negatifOlmayan(istek.getHiz()))
                .yonDerece(negatifOlmayan(istek.getYon()))
                .kaynak(kaynak)
                .olusturmaTarihi(simdi)
                .build();
        SahaKonum kaydedilen = sahaKonumRepository.save(kayit);
        return dto(kaydedilen);
    }

    /**
     * Canli saha haritasi: ofis rolleri sirketteki ilgili saha personelinin
     * tamamini, saha/surucu kullanicilari yalnizca kendi kaydini gorur.
     */
    @Transactional(readOnly = true)
    public List<SahaCanliKonumDTO> konumlar(Long sirketId, Long kullaniciId) {
        if (sirketId == null || kullaniciId == null) return List.of();

        boolean ofis = ofisMi(kullaniciId);
        List<Personel> personeller;
        if (ofis) {
            LocalDateTime baslangic = LocalDateTime.now().minusHours(SON_KONUM_PENCERE_SAAT);
            Map<Long, SahaKonum> sonKonumlar = new HashMap<>();
            for (SahaKonum k : sahaKonumRepository.findSonKonumlarBySirketIdSince(sirketId, baslangic)) {
                sonKonumlar.put(k.getPersonelId(), k);
            }
            List<Personel> aktifler = personelRepository.findBySirketIdAndAktifTrue(sirketId);
            Set<Long> kullaniciIdleri = aktifler.stream()
                    .map(Personel::getKullaniciId).filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, String> kullaniciRolleri = kullaniciIdleri.isEmpty() ? Map.of()
                    : kullaniciRepository.findAllById(kullaniciIdleri).stream()
                    .collect(Collectors.toMap(Kullanici::getId, k -> k.getRole() == null ? "" : k.getRole()));
            personeller = aktifler.stream()
                    .filter(p -> "SOFOR".equalsIgnoreCase(p.getRol() == null ? "" : p.getRol())
                            || sonKonumlar.containsKey(p.getId())
                            || (p.getKullaniciId() != null
                                && ("SAHA".equalsIgnoreCase(kullaniciRolleri.get(p.getKullaniciId()))
                                    || "DRIVER".equalsIgnoreCase(kullaniciRolleri.get(p.getKullaniciId())))))
                    .collect(Collectors.toList());
        } else {
            Long kendiPersonelId = personelRepository.findByKullaniciId(kullaniciId)
                    .filter(p -> Boolean.TRUE.equals(p.getAktif()) && sirketId.equals(p.getSirketId()))
                    .map(Personel::getId)
                    .orElse(null);
            if (kendiPersonelId == null) return List.of();
            personeller = personelRepository.findById(kendiPersonelId).map(List::of).orElse(List.of());
        }

        if (personeller.isEmpty()) return List.of();

        Set<Long> personelIdleri = personeller.stream().map(Personel::getId).collect(Collectors.toSet());
        Map<Long, SahaKonum> sonKonumlar = new HashMap<>();
        for (SahaKonum k : sahaKonumRepository.findSonKonumlarBySirketIdSince(
                sirketId, LocalDateTime.now().minusHours(SON_KONUM_PENCERE_SAAT))) {
            if (personelIdleri.contains(k.getPersonelId())) sonKonumlar.put(k.getPersonelId(), k);
        }

        Map<Long, SahaCanliKonumDTO.AktifTeslimat> aktifTeslimatlar = new HashMap<>();
        Map<Long, String> plakalar = new HashMap<>();
        if (ofis) {
            for (Teslimat t : teslimatRepository.findBySirketIdAndDurumIn(sirketId, AKTIF_TESLIMAT_DURUMLARI)) {
                if (t.getDriverId() == null || !personelIdleri.contains(t.getDriverId())) continue;
                SahaCanliKonumDTO.AktifTeslimat aday = SahaCanliKonumDTO.AktifTeslimat.builder()
                        .id(t.getId()).faturaNumarasi(t.getFaturaNumarasi())
                        .durum(t.getDurum()).musteriAdi(t.getMusteriAdi()).build();
                SahaCanliKonumDTO.AktifTeslimat mevcut = aktifTeslimatlar.get(t.getDriverId());
                if (mevcut == null || ("YOLDA".equals(t.getDurum()) && !"YOLDA".equals(mevcut.getDurum()))) {
                    aktifTeslimatlar.put(t.getDriverId(), aday);
                }
            }
            for (Arac a : aracRepository.findBySirketIdOrderByPlakaAscIdAsc(sirketId)) {
                if (a.getSurucuPersonelId() != null && a.getPlaka() != null && !a.getPlaka().isBlank()) {
                    plakalar.putIfAbsent(a.getSurucuPersonelId(), a.getPlaka());
                }
            }
        } else {
            for (Teslimat t : teslimatRepository.findBySirketIdAndDurumIn(sirketId, AKTIF_TESLIMAT_DURUMLARI)) {
                if (t.getDriverId() == null || !personelIdleri.contains(t.getDriverId())) continue;
                SahaCanliKonumDTO.AktifTeslimat aday = SahaCanliKonumDTO.AktifTeslimat.builder()
                        .id(t.getId()).faturaNumarasi(t.getFaturaNumarasi())
                        .durum(t.getDurum()).musteriAdi(t.getMusteriAdi()).build();
                aktifTeslimatlar.putIfAbsent(t.getDriverId(), aday);
            }
        }

        List<SahaCanliKonumDTO> sonuc = new ArrayList<>();
        for (Personel p : personeller) {
            sonuc.add(SahaCanliKonumDTO.builder()
                    .personelId(p.getId())
                    .adSoyad(adSoyad(p))
                    .telefon(p.getTelefon())
                    .rol(p.getRol())
                    .kullaniciId(p.getKullaniciId())
                    .aracPlaka(plakalar.get(p.getId()))
                    .sonKonum(sonKonumDto(sonKonumlar.get(p.getId())))
                    .aktifTeslimat(aktifTeslimatlar.get(p.getId()))
                    .build());
        }
        sonuc.sort(Comparator.comparing(SahaCanliKonumDTO::getAdSoyad,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<SahaKonumDTO> konumGecmis(Long sirketId, Long kullaniciId, Long personelId,
                                          LocalDate baslangic, LocalDate bitis) {
        if (sirketId == null || kullaniciId == null || personelId == null) {
            throw new BusinessException("Personel secilmedi");
        }
        Personel personel = personelRepository.findById(personelId)
                .orElseThrow(() -> new BusinessException("Personel bulunamadi"));
        if (!sirketId.equals(personel.getSirketId())) {
            throw new BusinessException("Bu personel bu sirkete ait degil");
        }
        if (!ofisMi(kullaniciId)) {
            Long kendi = personelRepository.findByKullaniciId(kullaniciId).map(Personel::getId).orElse(null);
            if (!personelId.equals(kendi)) {
                throw new BusinessException("Yalnizca kendi konum gecmisinizi gorebilirsiniz");
            }
        }
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bit.minusDays(6);
        if (bas.isAfter(bit)) throw new BusinessException("Baslangic tarihi bitis tarihinden sonra olamaz");
        if (bas.plusDays(31).isBefore(bit)) throw new BusinessException("En fazla 31 gunluk konum gecmisi sorgulanabilir");
        return sahaKonumRepository
                .findBySirketIdAndPersonelIdAndOlusturmaTarihiBetweenOrderByOlusturmaTarihiAscIdAsc(
                        sirketId, personelId, bas.atStartOfDay(), bit.plusDays(1).atStartOfDay())
                .stream().limit(2000).map(this::dto).collect(Collectors.toList());
    }

    /** Saklama suresinden eski konum kayitlarini siler; zamanlanmis gorevden cagrilir. */
    @Transactional
    public int eskiKayitlariTemizle() {
        LocalDateTime sinir = LocalDateTime.now().minusDays(Math.max(1, saklamaGun));
        return sahaKonumRepository.deleteByOlusturmaTarihiBefore(sinir);
    }

    private boolean ofisMi(Long kullaniciId) {
        if (kullaniciId == null) return false;
        return kullaniciRepository.findById(kullaniciId)
                .map(Kullanici::getRole)
                .map(r -> r != null && OFIS_ROLLERI.contains(r.toUpperCase(Locale.ROOT)))
                .orElse(false);
    }

    private SahaKonumDTO dto(SahaKonum k) {
        if (k == null) return null;
        return SahaKonumDTO.builder()
                .id(k.getId())
                .personelId(k.getPersonelId())
                .enlem(k.getEnlem())
                .boylam(k.getBoylam())
                .dogruluk(k.getDogrulukM())
                .hiz(k.getHizMps())
                .yon(k.getYonDerece())
                .kaynak(k.getKaynak())
                .teslimatId(k.getTeslimatId())
                .olusturmaTarihi(k.getOlusturmaTarihi())
                .build();
    }

    private SahaCanliKonumDTO.SonKonum sonKonumDto(SahaKonum k) {
        if (k == null) return null;
        return SahaCanliKonumDTO.SonKonum.builder()
                .enlem(k.getEnlem())
                .boylam(k.getBoylam())
                .dogruluk(k.getDogrulukM())
                .hiz(k.getHizMps())
                .yon(k.getYonDerece())
                .kaynak(k.getKaynak())
                .teslimatId(k.getTeslimatId())
                .olusturmaTarihi(k.getOlusturmaTarihi())
                .build();
    }

    private Double negatifOlmayan(Double deger) {
        if (deger == null || !Double.isFinite(deger) || deger < 0) return null;
        return deger;
    }

    private String adSoyad(Personel p) {
        String ad = p.getAd() == null ? "" : p.getAd().trim();
        String soyad = p.getSoyad() == null ? "" : p.getSoyad().trim();
        String tam = (ad + " " + soyad).trim();
        return tam.isEmpty() ? null : tam;
    }

    /** Iki koordinat arasindaki yaklasik mesafe (metre). */
    private double mesafeMetre(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) return Double.MAX_VALUE;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371000 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
