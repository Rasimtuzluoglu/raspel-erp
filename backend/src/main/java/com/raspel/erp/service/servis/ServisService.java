package com.raspel.erp.service.servis;

import com.raspel.erp.entity.servis.IsEmri;
import com.raspel.erp.entity.servis.IsEmriKalem;
import com.raspel.erp.entity.servis.ServisOlay;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.servis.IsEmriKalemRepository;
import com.raspel.erp.repository.servis.IsEmriRepository;
import com.raspel.erp.repository.servis.ServisOlayRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.SeriNoServisi;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Teknik servis is emri yasam dongusu, SLA, kalemler ve olay gecmisi. */
@Service
@RequiredArgsConstructor
public class ServisService {

    public static final List<String> DURUMLAR = List.of("YENI", "PLANLANDI", "YOLDA", "SAHADA", "TAMAMLANDI", "IPTAL");
    public static final List<String> KAPALI_DURUMLAR = List.of("TAMAMLANDI", "IPTAL");
    public static final List<String> ONCELIKLER = List.of("DUSUK", "NORMAL", "YUKSEK", "ACIL");

    private static final Map<String, Integer> SLA_ONCELIK = Map.of(
            "DUSUK", 4320,
            "NORMAL", 1440,
            "YUKSEK", 240,
            "ACIL", 60);

    private static final Map<String, Set<String>> GECISLER = Map.of(
            "YENI", Set.of("PLANLANDI", "IPTAL"),
            "PLANLANDI", Set.of("YOLDA", "IPTAL"),
            "YOLDA", Set.of("SAHADA", "IPTAL"),
            "SAHADA", Set.of("TAMAMLANDI"),
            "TAMAMLANDI", Set.of(),
            "IPTAL", Set.of());

    private final IsEmriRepository isEmriRepo;
    private final IsEmriKalemRepository kalemRepo;
    private final ServisOlayRepository olayRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- sorgular

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime bugunBas = LocalDate.now().atStartOfDay();
        LocalDateTime bugunBit = bugunBas.plusDays(1);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("acik", isEmriRepo.countBySirketIdAndDurumNotIn(sirketId, KAPALI_DURUMLAR));
        m.put("planlanan", isEmriRepo.countBySirketIdAndDurum(sirketId, "PLANLANDI"));
        m.put("yolda", isEmriRepo.countBySirketIdAndDurum(sirketId, "YOLDA"));
        m.put("sahada", isEmriRepo.countBySirketIdAndDurum(sirketId, "SAHADA"));
        m.put("tamamlanan", isEmriRepo.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"));
        m.put("gecikmis", isEmriRepo.countGecikmis(sirketId, KAPALI_DURUMLAR, now));
        m.put("bugun", isEmriRepo.countRandevuAralik(sirketId, bugunBas, bugunBit));
        m.put("toplam", isEmriRepo.countBySirketId(sirketId));
        return m;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> isEmirleri(Long sirketId, String durum, String oncelik, String q,
                                                Long atananId, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        LocalDateTime now = LocalDateTime.now();
        String durumNorm = normalize(durum);
        String oncelikNorm = normalize(oncelik);
        String desen = desen(q);

        Specification<IsEmri> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (!oncelikNorm.isBlank()) kosullar.add(cb.equal(root.get("oncelik"), oncelikNorm));
            if (atananId != null) kosullar.add(cb.equal(root.get("atananKullaniciId"), atananId));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("isEmriNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("musteriAd")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("cihazAdi")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<IsEmri> sonuc = isEmriRepo.findAll(spec, pageable);
        Map<Long, String> adlar = adHaritasi(sonuc.getContent());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (IsEmri e : sonuc.getContent()) icerik.add(ozetMap(e, adlar, now));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        IsEmri emri = emriBul(sirketId, id);
        LocalDateTime now = LocalDateTime.now();
        Map<Long, String> adlar = adHaritasi(List.of(emri));
        Map<Long, String> olayAdlari = new HashMap<>();
        List<ServisOlay> olaylar = olayRepo.findByIsEmriIdOrderByOlusturmaTarihiAscIdAsc(emri.getId());
        Set<Long> kidler = new HashSet<>();
        for (ServisOlay o : olaylar) if (o.getKullaniciId() != null) kidler.add(o.getKullaniciId());
        if (!kidler.isEmpty()) {
            for (Kullanici k : kullaniciRepo.findAllById(kidler)) olayAdlari.put(k.getId(), kullaniciAd(k));
        }

        Map<String, Object> emriMap = ozetMap(emri, adlar, now);
        emriMap.put("aciklama", emri.getAciklama());
        emriMap.put("iletisimTelefon", emri.getIletisimTelefon());
        emriMap.put("adres", emri.getAdres());
        emriMap.put("cihazAdi", emri.getCihazAdi());
        emriMap.put("cihazSeriNo", emri.getCihazSeriNo());
        emriMap.put("garantiBitis", emri.getGarantiBitis());
        emriMap.put("slaDakika", emri.getSlaDakika());
        emriMap.put("notlar", emri.getNotlar());
        emriMap.put("cariId", emri.getCariId());
        emriMap.put("olusturanAd", emri.getOlusturanKullaniciId() != null
                ? kullaniciAdBul(emri.getOlusturanKullaniciId()) : null);
        emriMap.put("guncellemeTarihi", emri.getGuncellemeTarihi());
        emriMap.put("tamamlanmaTarihi", emri.getTamamlanmaTarihi());

        List<Map<String, Object>> kalemler = new ArrayList<>();
        for (IsEmriKalem k : kalemRepo.findByIsEmriIdOrderByIdAsc(emri.getId())) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("tur", k.getTur());
            km.put("stokId", k.getStokId());
            km.put("aciklama", k.getAciklama());
            km.put("adet", k.getAdet());
            km.put("birimFiyat", k.getBirimFiyat());
            km.put("kdvOrani", k.getKdvOrani());
            km.put("toplam", k.getToplam());
            km.put("stokDusuldu", k.getStokDusuldu());
            kalemler.add(km);
        }
        List<Map<String, Object>> olayList = new ArrayList<>();
        for (ServisOlay o : olaylar) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.getId());
            om.put("tur", o.getTur());
            om.put("aciklama", o.getAciklama());
            om.put("kullaniciAd", o.getKullaniciId() != null ? olayAdlari.get(o.getKullaniciId()) : null);
            om.put("olusturmaTarihi", o.getOlusturmaTarihi());
            olayList.add(om);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("isEmri", emriMap);
        sonuc.put("kalemler", kalemler);
        sonuc.put("olaylar", olayList);
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kullanicilar(Long sirketId) {
        sirketZorunlu(sirketId);
        List<Kullanici> aktifler = new ArrayList<>();
        for (Kullanici k : kullaniciRepo.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(k.getActive())) aktifler.add(k);
        }
        aktifler.sort((a, b) -> kullaniciAd(a).compareToIgnoreCase(kullaniciAd(b)));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Kullanici k : aktifler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", k.getId());
            m.put("ad", kullaniciAd(k));
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- olusturma / guncelleme

    @Transactional
    public Map<String, Object> olustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Is emri bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Is emri basligi zorunludur");

        String oncelik = normalize(metin(body.get("oncelik")));
        if (oncelik.isBlank()) oncelik = "NORMAL";
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + oncelik);

        Long atananId = sayi(body.get("atananKullaniciId"));
        if (atananId != null) kullaniciBul(sirketId, atananId);

        Integer slaDakika = tamSayi(body.get("slaDakika"));
        if (slaDakika == null) slaDakika = SLA_ONCELIK.get(oncelik);
        if (slaDakika == null || slaDakika <= 0) throw new BusinessException("SLA dakikasi 0'dan buyuk olmalidir");

        LocalDateTime randevuBas = zaman(body.get("randevuBaslangic"));
        LocalDateTime randevuBit = zaman(body.get("randevuBitis"));
        LocalDateTime now = LocalDateTime.now();
        String durum = (atananId != null || randevuBas != null || randevuBit != null) ? "PLANLANDI" : "YENI";

        IsEmri emri = IsEmri.builder()
                .sirketId(sirketId)
                .isEmriNo(seriNoServisi.servisNoUret(sirketId))
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .durum(durum)
                .oncelik(oncelik)
                .musteriAd(limit(nullIfBlank(metin(body.get("musteriAd"))), 200))
                .iletisimTelefon(limit(nullIfBlank(metin(body.get("iletisimTelefon"))), 40))
                .adres(limit(nullIfBlank(metin(body.get("adres"))), 500))
                .cihazAdi(limit(nullIfBlank(metin(body.get("cihazAdi"))), 200))
                .cihazSeriNo(limit(nullIfBlank(metin(body.get("cihazSeriNo"))), 100))
                .garantiBitis(tarih(body.get("garantiBitis")))
                .atananKullaniciId(atananId)
                .randevuBaslangic(randevuBas)
                .randevuBitis(randevuBit)
                .slaDakika(slaDakika)
                .slaHedef(now.plusMinutes(slaDakika))
                .notlar(metin(body.get("notlar")))
                .cariId(sayi(body.get("cariId")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .guncellemeTarihi(now)
                .build();
        emri = isEmriRepo.save(emri);
        olayEkle(emri, "OLUSTURULDU", "Is emri olusturuldu", kullaniciId, now);
        return detay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Is emri bilgileri zorunludur");
        IsEmri emri = emriBul(sirketId, id);
        if (KAPALI_DURUMLAR.contains(emri.getDurum())) {
            throw new BusinessException("Tamamlanmis veya iptal edilmis is emri guncellenemez");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Is emri basligi zorunludur");

        String oncelik = normalize(metin(body.get("oncelik")));
        if (oncelik.isBlank()) oncelik = emri.getOncelik();
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + oncelik);

        Long atananId = sayi(body.get("atananKullaniciId"));
        if (atananId != null) kullaniciBul(sirketId, atananId);

        LocalDateTime now = LocalDateTime.now();
        emri.setBaslik(limit(baslik, 250));
        emri.setAciklama(metin(body.get("aciklama")));
        emri.setOncelik(oncelik);
        emri.setMusteriAd(limit(nullIfBlank(metin(body.get("musteriAd"))), 200));
        emri.setIletisimTelefon(limit(nullIfBlank(metin(body.get("iletisimTelefon"))), 40));
        emri.setAdres(limit(nullIfBlank(metin(body.get("adres"))), 500));
        emri.setCihazAdi(limit(nullIfBlank(metin(body.get("cihazAdi"))), 200));
        emri.setCihazSeriNo(limit(nullIfBlank(metin(body.get("cihazSeriNo"))), 100));
        emri.setGarantiBitis(tarih(body.get("garantiBitis")));
        emri.setAtananKullaniciId(atananId);
        emri.setRandevuBaslangic(zaman(body.get("randevuBaslangic")));
        emri.setRandevuBitis(zaman(body.get("randevuBitis")));
        emri.setNotlar(metin(body.get("notlar")));
        emri.setCariId(sayi(body.get("cariId")));

        if (body.containsKey("slaDakika") && body.get("slaDakika") != null && !metin(body.get("slaDakika")).isBlank()) {
            Integer yeniSla = tamSayi(body.get("slaDakika"));
            if (yeniSla == null || yeniSla <= 0) throw new BusinessException("SLA dakikasi 0'dan buyuk olmalidir");
            if (!Objects.equals(yeniSla, emri.getSlaDakika())) {
                emri.setSlaDakika(yeniSla);
                emri.setSlaHedef(now.plusMinutes(yeniSla));
            }
        } else if (emri.getSlaDakika() == null) {
            Integer yeniSla = SLA_ONCELIK.get(oncelik);
            emri.setSlaDakika(yeniSla);
            emri.setSlaHedef(now.plusMinutes(yeniSla));
        }
        emri.setGuncellemeTarihi(now);
        isEmriRepo.save(emri);
        return detay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> durumDegistir(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!DURUMLAR.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        IsEmri emri = emriBul(sirketId, id);
        Set<String> izinli = GECISLER.getOrDefault(emri.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + emri.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        emri.setDurum(yeniDurum);
        if ("TAMAMLANDI".equals(yeniDurum)) {
            emri.setTamamlanmaTarihi(now);
            BigDecimal toplam = BigDecimal.ZERO;
            for (IsEmriKalem k : kalemRepo.findByIsEmriIdOrderByIdAsc(emri.getId())) {
                if (k.getToplam() != null) toplam = toplam.add(k.getToplam());
            }
            emri.setUcret(toplam.setScale(2, RoundingMode.HALF_UP));
        }
        emri.setGuncellemeTarihi(now);
        isEmriRepo.save(emri);

        String aciklama = metin(body.get("aciklama"));
        if (aciklama == null || aciklama.isBlank()) aciklama = varsayilanDurumAciklamasi(yeniDurum);
        olayEkle(emri, yeniDurum, limit(aciklama, 500), kullaniciId, now);
        return detay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> kalemEkle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kalem bilgileri zorunludur");
        IsEmri emri = emriBul(sirketId, id);
        if (KAPALI_DURUMLAR.contains(emri.getDurum())) {
            throw new BusinessException("Tamamlanmis veya iptal edilmis is emrine kalem eklenemez");
        }
        String tur = normalize(metin(body.get("tur")));
        if (!"HIZMET".equals(tur) && !"PARCA".equals(tur)) {
            throw new BusinessException("Gecersiz kalem turu: " + (tur.isBlank() ? "bos" : tur));
        }
        BigDecimal adet = ondalik(body.get("adet"));
        if (adet == null || adet.signum() <= 0) throw new BusinessException("Kalem adedi 0'dan buyuk olmalidir");
        BigDecimal birimFiyat = ondalik(body.get("birimFiyat"));
        if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
        if (birimFiyat.signum() < 0) throw new BusinessException("Birim fiyat negatif olamaz");
        BigDecimal kdv = ondalik(body.get("kdvOrani"));
        if (kdv == null) kdv = new BigDecimal("20");
        if (kdv.signum() < 0 || kdv.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException("KDV orani 0-100 arasinda olmalidir");
        }
        BigDecimal toplam = kdvDahilToplam(adet, birimFiyat, kdv);
        IsEmriKalem kalem = IsEmriKalem.builder()
                .isEmriId(emri.getId())
                .sirketId(sirketId)
                .tur(tur)
                .stokId(sayi(body.get("stokId")))
                .aciklama(limit(nullIfBlank(metin(body.get("aciklama"))), 300))
                .adet(adet)
                .birimFiyat(birimFiyat)
                .kdvOrani(kdv)
                .toplam(toplam)
                .stokDusuldu(false)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        kalemRepo.save(kalem);
        emri.setGuncellemeTarihi(LocalDateTime.now());
        isEmriRepo.save(emri);
        return detay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> kalemSil(Long sirketId, Long id, Long kalemId) {
        sirketZorunlu(sirketId);
        IsEmri emri = emriBul(sirketId, id);
        IsEmriKalem kalem = kalemRepo.findByIdAndIsEmriIdAndSirketId(kalemId, emri.getId(), sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Is emri kalemi", kalemId));
        kalemRepo.delete(kalem);
        emri.setGuncellemeTarihi(LocalDateTime.now());
        isEmriRepo.save(emri);
        return detay(sirketId, emri.getId());
    }

    // ---------------------------------------------------------------- yardimcilar

    private IsEmri emriBul(Long sirketId, Long id) {
        return isEmriRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Is emri", id));
    }

    private void olayEkle(IsEmri emri, String tur, String aciklama, Long kullaniciId, LocalDateTime now) {
        olayRepo.save(ServisOlay.builder()
                .isEmriId(emri.getId())
                .sirketId(emri.getSirketId())
                .tur(tur)
                .aciklama(aciklama)
                .kullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .build());
    }

    private static String varsayilanDurumAciklamasi(String durum) {
        return switch (durum) {
            case "PLANLANDI" -> "Is emri planlandi";
            case "YOLDA" -> "Teknisyen yolda";
            case "SAHADA" -> "Teknisyen sahada";
            case "TAMAMLANDI" -> "Is emri tamamlandi";
            case "IPTAL" -> "Is emri iptal edildi";
            default -> "Durum " + durum + " olarak guncellendi";
        };
    }

    private Map<String, Object> ozetMap(IsEmri e, Map<Long, String> adlar, LocalDateTime now) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("isEmriNo", e.getIsEmriNo());
        m.put("baslik", e.getBaslik());
        m.put("durum", e.getDurum());
        m.put("oncelik", e.getOncelik());
        m.put("musteriAd", e.getMusteriAd());
        m.put("cihazAdi", e.getCihazAdi());
        m.put("atananKullaniciId", e.getAtananKullaniciId());
        m.put("atananAd", e.getAtananKullaniciId() != null ? adlar.get(e.getAtananKullaniciId()) : null);
        m.put("randevuBaslangic", e.getRandevuBaslangic());
        m.put("randevuBitis", e.getRandevuBitis());
        m.put("slaHedef", e.getSlaHedef());
        m.put("gecikmis", gecikmis(e, now));
        m.put("ucret", e.getUcret());
        m.put("olusturmaTarihi", e.getOlusturmaTarihi());
        return m;
    }

    private static boolean gecikmis(IsEmri e, LocalDateTime now) {
        if (e.getSlaHedef() == null) return false;
        if (KAPALI_DURUMLAR.contains(e.getDurum())) return false;
        return now.isAfter(e.getSlaHedef());
    }

    private Map<Long, String> adHaritasi(Collection<IsEmri> emirler) {
        Map<Long, String> sonuc = new HashMap<>();
        Set<Long> idler = new HashSet<>();
        for (IsEmri e : emirler) if (e.getAtananKullaniciId() != null) idler.add(e.getAtananKullaniciId());
        if (idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) sonuc.put(k.getId(), kullaniciAd(k));
        return sonuc;
    }

    private String kullaniciAdBul(Long id) {
        return kullaniciRepo.findById(id).map(ServisService::kullaniciAd).orElse(null);
    }

    private void kullaniciBul(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (k.getSirketId() != null && !Objects.equals(k.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kullanici", kullaniciId);
        }
    }

    private static String kullaniciAd(Kullanici k) {
        if (k == null) return null;
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
    }

    private static BigDecimal kdvDahilToplam(BigDecimal adet, BigDecimal birimFiyat, BigDecimal kdv) {
        BigDecimal carpan = BigDecimal.ONE.add(kdv.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        return adet.multiply(birimFiyat).multiply(carpan).setScale(2, RoundingMode.HALF_UP);
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String desen(String q) {
        if (q == null || q.trim().isEmpty()) return null;
        String escaped = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static Long sayi(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
        }
    }

    private static Integer tamSayi(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
        }
    }

    private static BigDecimal ondalik(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return new BigDecimal(String.valueOf(n));
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
        }
    }

    private static LocalDate tarih(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate d) return d;
        if (v instanceof LocalDateTime dt) return dt.toLocalDate();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (Exception e) {
            try {
                return OffsetDateTime.parse(s).toLocalDate();
            } catch (Exception ex) {
                throw new BusinessException("Gecersiz tarih degeri: " + s);
            }
        }
    }

    private static LocalDateTime zaman(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime dt) return dt;
        if (v instanceof LocalDate d) return d.atStartOfDay();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            try {
                return LocalDate.parse(s).atTime(LocalTime.MIDNIGHT);
            } catch (Exception ex) {
                try {
                    return OffsetDateTime.parse(s).toLocalDateTime();
                } catch (Exception ex2) {
                    throw new BusinessException("Gecersiz tarih/saat degeri: " + s);
                }
            }
        }
    }
}
