package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.security.JwtUtil;
import com.raspel.erp.dto.ticaret.PosKampanyaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaIstek;
import com.raspel.erp.dto.ticaret.YoneticiOnayDTO;
import com.raspel.erp.dto.ticaret.YoneticiOnayIstek;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.PosAyar;
import com.raspel.erp.entity.ticaret.PosKampanya;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.ticaret.PosAyarRepository;
import com.raspel.erp.repository.ticaret.PosKampanyaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * POS kampanya ve indirim motoru.
 *
 * <p>Sepet kalemleri uzerinde aktif kampanyalari oncelik sirasiyla (yuksek
 * oncelik once) uygular. {@code birlesebilir=false} olan bir kampanya yalnizca
 * daha once baska kampanya uygulanmamissa devreye girer ve sonrasinda baska
 * kampanya uygulanmaz. YUZDE/TUTAR kampanyalari kapsamdaki kalan tutara
 * oransal dagitilir; AL_X_ODE_Y kapsamdaki urunlerde en ucuz birimlerden
 * {@code floor(toplam adet / X) * (X - Y)} adet bedava sayilir.</p>
 *
 * <p>Ayni hesaplama hem POS onizlemesinde hem de fatura olusturulurken
 * calisir; istemciden gelen kampanya/hediye ceki tutarina guvenilmez.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PosKampanyaMotoruService {

    private static final BigDecimal YUZ = BigDecimal.valueOf(100);
    private static final long ONAY_GECERLILIK_MS = 5 * 60 * 1000L;
    private static final int ONAY_GECERLILIK_SANIYE = 300;

    private final PosKampanyaRepository posKampanyaRepository;
    private final PosAyarRepository posAyarRepository;
    private final StokRepository stokRepository;
    private final HediyeCekiService hediyeCekiService;
    private final MusteriSegmentService musteriSegmentService;
    private final KullaniciRepository kullaniciRepository;
    private final SirketRepository sirketRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // ------------------------------------------------------------------
    // Hesaplama
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PosKampanyaHesaplamaDTO hesapla(Long sirketId, PosKampanyaHesaplamaIstek istek) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        if (istek == null || istek.getKalemler() == null || istek.getKalemler().isEmpty()) {
            throw new BusinessException("Sepet kalemleri boş olamaz");
        }
        List<PosKampanyaHesaplamaIstek.Kalem> istekKalemleri = istek.getKalemler();
        Set<Long> stokIdleri = istekKalemleri.stream()
                .map(PosKampanyaHesaplamaIstek.Kalem::getStokId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, Stok> stokHaritasi = stokRepository.findAllById(stokIdleri).stream()
                .filter(s -> s.getSirketId() == null || sirketId.equals(s.getSirketId()))
                .collect(Collectors.toMap(Stok::getId, s -> s, (a, b) -> a));

        List<HesapSatiri> satirlar = new ArrayList<>();
        BigDecimal araToplam = BigDecimal.ZERO;
        int sira = 0;
        for (PosKampanyaHesaplamaIstek.Kalem kalem : istekKalemleri) {
            if (kalem == null || kalem.getStokId() == null) {
                throw new BusinessException("Sepet kaleminde stok seçilmelidir");
            }
            Stok stok = stokHaritasi.get(kalem.getStokId());
            if (stok == null) {
                throw new BusinessException("Stok bulunamadı: " + kalem.getStokId());
            }
            BigDecimal adet = kalem.getAdet() == null ? BigDecimal.ZERO : kalem.getAdet();
            if (adet.signum() <= 0) throw new BusinessException("Sepet kalem adedi 0'dan büyük olmalıdır");
            BigDecimal fiyat = kalem.getBirimFiyat() == null ? BigDecimal.ZERO : kalem.getBirimFiyat();
            if (fiyat.signum() < 0) throw new BusinessException("Birim fiyat negatif olamaz");
            BigDecimal brut = fiyat.multiply(adet).setScale(2, RoundingMode.HALF_UP);
            HesapSatiri satir = new HesapSatiri(sira, stok, adet, fiyat, brut);
            satirlar.add(satir);
            araToplam = araToplam.add(brut);
            sira++;
        }
        araToplam = araToplam.setScale(2, RoundingMode.HALF_UP);

        String kuponKodu = normalizeKod(istek.getKuponKodu());
        String hediyeCekiKodu = normalizeKod(istek.getHediyeCekiKodu());
        LocalDate bugun = LocalDate.now();

        List<PosKampanya> tumAdaylar = posKampanyaRepository
                .findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(sirketId);
        if (tumAdaylar == null) tumAdaylar = List.of();
        List<PosKampanya> kuponEslesenler = kuponKodu == null ? List.of()
                : tumAdaylar.stream()
                .filter(k -> k.getKuponKodu() != null && kuponKodu.equalsIgnoreCase(k.getKuponKodu()))
                .collect(Collectors.toList());
        boolean kuponKampanyasiVar = kuponEslesenler.stream().anyMatch(k -> tarihUygun(k, bugun));

        Map<Integer, BigDecimal> satirIndirimleri = new HashMap<>();
        List<PosKampanyaHesaplamaDTO.UygulananKampanya> uygulananlar = new ArrayList<>();
        boolean kuponUygandi = false;
        boolean kilitli = false;

        for (PosKampanya kampanya : tumAdaylar) {
            if (kilitli) break;
            if (!tarihUygun(kampanya, bugun)) continue;
            boolean kuponlu = kampanya.getKuponKodu() != null && !kampanya.getKuponKodu().isBlank();
            if (kuponlu && (kuponKodu == null || !kuponKodu.equalsIgnoreCase(kampanya.getKuponKodu()))) {
                continue;
            }
            if (kampanya.getHedefSegment() != null && !kampanya.getHedefSegment().isBlank()) {
                if (musteriSegmentService == null || !musteriSegmentService.uygunMu(
                        sirketId, istek.getCariHesapId(), kampanya.getHedefSegment())) {
                    continue;
                }
            }
            boolean birlesebilir = kampanya.getBirlesebilir() == null || kampanya.getBirlesebilir();
            if (!uygulananlar.isEmpty() && !birlesebilir) {
                continue;
            }
            List<Integer> kapsam = kapsamIndeksleri(kampanya, satirlar);
            if (kapsam.isEmpty()) continue;

            BigDecimal kapsamBrut = BigDecimal.ZERO;
            BigDecimal kapsamAdet = BigDecimal.ZERO;
            for (int idx : kapsam) {
                kapsamBrut = kapsamBrut.add(satirlar.get(idx).brut);
                kapsamAdet = kapsamAdet.add(satirlar.get(idx).adet);
            }
            if (kampanya.getMinTutar() != null && kapsamBrut.compareTo(kampanya.getMinTutar()) < 0) continue;
            if (kampanya.getMinAdet() != null && kapsamAdet.compareTo(kampanya.getMinAdet()) < 0) continue;

            BigDecimal indirim;
            String tur = kampanya.getTur();
            if ("YUZDE".equals(tur)) {
                BigDecimal taban = kalanToplam(satirlar, kapsam);
                if (taban.signum() <= 0 || kampanya.getDeger() == null || kampanya.getDeger().signum() <= 0) continue;
                BigDecimal hesaplanan = taban.multiply(kampanya.getDeger())
                        .divide(YUZ, 2, RoundingMode.HALF_UP);
                if (kampanya.getMaksimumIndirim() != null
                        && hesaplanan.compareTo(kampanya.getMaksimumIndirim()) > 0) {
                    hesaplanan = kampanya.getMaksimumIndirim();
                }
                indirim = dagit(hesaplanan, kapsam, satirlar, satirIndirimleri);
            } else if ("TUTAR".equals(tur)) {
                BigDecimal taban = kalanToplam(satirlar, kapsam);
                if (taban.signum() <= 0 || kampanya.getDeger() == null || kampanya.getDeger().signum() <= 0) continue;
                BigDecimal hesaplanan = kampanya.getDeger().min(taban);
                if (kampanya.getMaksimumIndirim() != null
                        && hesaplanan.compareTo(kampanya.getMaksimumIndirim()) > 0) {
                    hesaplanan = kampanya.getMaksimumIndirim();
                }
                indirim = dagit(hesaplanan, kapsam, satirlar, satirIndirimleri);
            } else if ("AL_X_ODE_Y".equals(tur)) {
                Integer al = kampanya.getAlAdet();
                Integer ode = kampanya.getOdeAdet();
                if (al == null || ode == null || al < 2 || ode < 1 || ode >= al) continue;
                long toplamAdet = 0;
                for (int idx : kapsam) {
                    toplamAdet += satirlar.get(idx).adet.setScale(0, RoundingMode.FLOOR).longValue();
                }
                long bedavaAdet = (toplamAdet / al) * (al - ode);
                if (bedavaAdet <= 0) continue;
                List<Integer> ucuzdanPahaliya = new ArrayList<>(kapsam);
                ucuzdanPahaliya.sort(Comparator
                        .comparing((Integer idx) -> satirlar.get(idx).birimFiyat)
                        .thenComparingInt(idx -> satirlar.get(idx).sira));
                long kalanBedava = bedavaAdet;
                BigDecimal toplamIndirim = BigDecimal.ZERO;
                for (int idx : ucuzdanPahaliya) {
                    if (kalanBedava <= 0) break;
                    HesapSatiri satir = satirlar.get(idx);
                    long satirAdet = satir.adet.setScale(0, RoundingMode.FLOOR).longValue();
                    long alinacak = Math.min(kalanBedava, Math.max(0, satirAdet));
                    if (alinacak <= 0) continue;
                    BigDecimal hedef = satir.birimFiyat.multiply(BigDecimal.valueOf(alinacak))
                            .setScale(2, RoundingMode.HALF_UP);
                    BigDecimal gercek = hedef.min(satir.kalan).max(BigDecimal.ZERO);
                    if (gercek.signum() <= 0) continue;
                    satir.kalan = satir.kalan.subtract(gercek);
                    satirIndirimleri.merge(idx, gercek, BigDecimal::add);
                    toplamIndirim = toplamIndirim.add(gercek);
                    kalanBedava -= alinacak;
                }
                indirim = toplamIndirim.setScale(2, RoundingMode.HALF_UP);
            } else {
                continue;
            }
            if (indirim.signum() <= 0) continue;

            uygulananlar.add(PosKampanyaHesaplamaDTO.UygulananKampanya.builder()
                    .id(kampanya.getId()).ad(kampanya.getAd()).tur(kampanya.getTur())
                    .kapsamTuru(kampanya.getKapsamTuru()).kuponKodu(kampanya.getKuponKodu())
                    .indirimTutari(indirim).aciklama(kampanya.getAciklama()).build());
            if (kuponlu) kuponUygandi = true;
            if (!birlesebilir) kilitli = true;
        }

        BigDecimal kampanyaIndirimi = uygulananlar.stream()
                .map(PosKampanyaHesaplamaDTO.UygulananKampanya::getIndirimTutari)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (kampanyaIndirimi.compareTo(araToplam) > 0) kampanyaIndirimi = araToplam;

        BigDecimal manuelGiris = istek.getManuelIndirim() == null ? BigDecimal.ZERO : istek.getManuelIndirim();
        if (manuelGiris.signum() < 0) throw new BusinessException("Manuel indirim negatif olamaz");
        BigDecimal manuelUstSinir = araToplam.subtract(kampanyaIndirimi).max(BigDecimal.ZERO);
        BigDecimal manuelIndirim = manuelGiris.min(manuelUstSinir).setScale(2, RoundingMode.HALF_UP);

        BigDecimal kalanSonra = araToplam.subtract(kampanyaIndirimi).subtract(manuelIndirim).max(BigDecimal.ZERO);

        PosKampanyaHesaplamaDTO.HediyeCekiSonuc hediyeSonuc = null;
        BigDecimal hediyeTutari = BigDecimal.ZERO;
        if (hediyeCekiKodu != null) {
            HediyeCekiService.Dogrulama dogrulama = hediyeCekiService.dogrulaDetay(hediyeCekiKodu, sirketId);
            if (dogrulama.gecerli()) {
                BigDecimal kullanilacak = dogrulama.cek().getKalanTutar().min(kalanSonra)
                        .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                hediyeTutari = kullanilacak;
                hediyeSonuc = PosKampanyaHesaplamaDTO.HediyeCekiSonuc.builder()
                        .kod(hediyeCekiKodu).gecerli(true).kullanilacakTutar(kullanilacak)
                        .kalanBakiye(dogrulama.cek().getKalanTutar())
                        .mesaj(kullanilacak.signum() <= 0 ? "Ödenecek tutar kalmadı" : null)
                        .build();
            } else {
                hediyeSonuc = PosKampanyaHesaplamaDTO.HediyeCekiSonuc.builder()
                        .kod(hediyeCekiKodu).gecerli(false).kullanilacakTutar(BigDecimal.ZERO)
                        .mesaj(dogrulama.hata()).build();
            }
        }

        BigDecimal genelToplam = kalanSonra.subtract(hediyeTutari).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        PosKampanyaHesaplamaDTO.KuponSonuc kuponSonuc = null;
        if (kuponKodu != null) {
            PosKampanya kuponKampanya = kuponEslesenler.stream().findFirst().orElse(null);
            String mesaj = null;
            if (!kuponKampanyasiVar) {
                mesaj = "Geçersiz veya süresi dolmuş kupon kodu";
            } else if (!kuponUygandi) {
                mesaj = "Kupon bu sepet için geçerli değil";
            }
            kuponSonuc = PosKampanyaHesaplamaDTO.KuponSonuc.builder()
                    .kod(kuponKodu).gecerli(kuponKampanyasiVar).uygulandi(kuponUygandi)
                    .mesaj(mesaj)
                    .kampanyaId(kuponUygandi && kuponKampanya != null ? kuponKampanya.getId() : null)
                    .build();
        }

        PosAyar ayar = posAyarRepository.findById(sirketId).orElse(null);
        BigDecimal esikTutar = ayar != null && ayar.getYoneticiOnayEsigiTutar() != null
                ? ayar.getYoneticiOnayEsigiTutar() : PosKampanyaService.VARSAYILAN_ONAY_TUTAR;
        BigDecimal esikYuzde = ayar != null && ayar.getYoneticiOnayEsigiYuzde() != null
                ? ayar.getYoneticiOnayEsigiYuzde() : PosKampanyaService.VARSAYILAN_ONAY_YUZDE;
        BigDecimal manuelOran = araToplam.signum() > 0
                ? manuelIndirim.multiply(YUZ).divide(araToplam, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        boolean yoneticiGerekli = manuelIndirim.signum() > 0
                && ((esikTutar.signum() > 0 && manuelIndirim.compareTo(esikTutar) >= 0)
                || (esikYuzde.signum() > 0 && manuelOran.compareTo(esikYuzde) >= 0));

        List<PosKampanyaHesaplamaDTO.SatirIndirimi> satirSonuc = satirlar.stream()
                .map(s -> PosKampanyaHesaplamaDTO.SatirIndirimi.builder()
                        .sira(s.sira).stokId(s.stok.getId())
                        .kampanyaIndirimi(satirIndirimleri.getOrDefault(s.sira, BigDecimal.ZERO)
                                .setScale(2, RoundingMode.HALF_UP))
                        .build())
                .collect(Collectors.toList());

        return PosKampanyaHesaplamaDTO.builder()
                .araToplam(araToplam)
                .kampanyaIndirimi(kampanyaIndirimi)
                .manuelIndirim(manuelIndirim)
                .hediyeCekiTutari(hediyeTutari)
                .genelToplam(genelToplam)
                .kampanyalar(uygulananlar)
                .kupon(kuponSonuc)
                .hediyeCeki(hediyeSonuc)
                .satirIndirimleri(satirSonuc)
                .yoneticiOnayiGerekli(yoneticiGerekli)
                .yoneticiOnayEsigiTutar(esikTutar)
                .yoneticiOnayEsigiYuzde(esikYuzde)
                .manuelIndirimOrani(manuelOran)
                .build();
    }

    // ------------------------------------------------------------------
    // Yonetici onayi
    // ------------------------------------------------------------------

    public YoneticiOnayDTO yoneticiOnayla(Long sirketId, YoneticiOnayIstek istek) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        if (istek == null || istek.getKullaniciAdi() == null || istek.getKullaniciAdi().isBlank()
                || istek.getSifre() == null || istek.getSifre().isBlank()) {
            throw new BusinessException("Yönetici kullanıcı adı ve şifresi zorunludur");
        }
        String username = istek.getKullaniciAdi().trim();
        Kullanici kullanici = kullaniciRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("Yönetici kullanıcı adı veya şifre hatalı"));
        if (Boolean.FALSE.equals(kullanici.getActive())
                || !passwordEncoder.matches(istek.getSifre(), kullanici.getPassword())) {
            throw new BusinessException("Yönetici kullanıcı adı veya şifre hatalı");
        }
        if (!"ADMIN".equalsIgnoreCase(kullanici.getRole())) {
            throw new BusinessException("Bu işlem için yönetici yetkisi gerekli");
        }
        if (!sirketeUyeMi(kullanici, sirketId)) {
            throw new BusinessException("Yönetici bu şirkete yetkili değil");
        }
        String sirketAdi = sirketRepository.findById(sirketId).map(s -> s.getAd()).orElse(null);
        String token = jwtUtil.generateToken(kullanici, sirketId, sirketAdi, ONAY_GECERLILIK_MS);
        log.info("POS yönetici onayı verildi: kullanici={} sirket={}", kullanici.getUsername(), sirketId);
        return YoneticiOnayDTO.builder()
                .onayToken(token).kullaniciId(kullanici.getId())
                .kullaniciAd(kullanici.getDisplayName() != null && !kullanici.getDisplayName().isBlank()
                        ? kullanici.getDisplayName() : kullanici.getUsername())
                .gecerlilikSaniye(ONAY_GECERLILIK_SANIYE)
                .build();
    }

    @Transactional(readOnly = true)
    public boolean yoneticiOnayiDogrula(Long sirketId, String token) {
        Long id = yoneticiOnaylayanId(sirketId, token);
        return id != null && id > 0;
    }

    /** Token gecerliyse onaylayan yonetici kullanici id'sini, degilse null doner. */
    @Transactional(readOnly = true)
    public Long yoneticiOnaylayanId(Long sirketId, String token) {
        if (sirketId == null || token == null || token.isBlank()) return null;
        try {
            if (!jwtUtil.validateToken(token)) return null;
            Long tokenSirket = jwtUtil.getSirketIdFromToken(token);
            if (tokenSirket != null && !tokenSirket.equals(sirketId)) return null;
            Long userId = jwtUtil.getUserIdFromToken(token);
            if (userId == null) return null;
            Kullanici kullanici = kullaniciRepository.findById(userId).orElse(null);
            if (kullanici == null || Boolean.FALSE.equals(kullanici.getActive())) return null;
            if (!"ADMIN".equalsIgnoreCase(kullanici.getRole())) return null;
            return sirketeUyeMi(kullanici, sirketId) ? userId : null;
        } catch (Exception e) {
            log.debug("Yönetici onay token doğrulaması başarısız: {}", e.getMessage());
            return null;
        }
    }

    /** Iade tamamlama icin yonetici onay esigi (TL); kayit yoksa varsayilan 1000 TL. */
    @Transactional(readOnly = true)
    public BigDecimal iadeOnayEsigiTutar(Long sirketId) {
        if (sirketId == null) return PosKampanyaService.VARSAYILAN_IADE_ONAY_ESIGI;
        PosAyar ayar = posAyarRepository.findById(sirketId).orElse(null);
        BigDecimal esik = ayar != null ? ayar.getIadeOnayEsigiTutar() : null;
        return esik != null ? esik : PosKampanyaService.VARSAYILAN_IADE_ONAY_ESIGI;
    }

    private boolean sirketeUyeMi(Kullanici kullanici, Long sirketId) {
        if (kullanici.getSirketId() != null && kullanici.getSirketId().equals(sirketId)) return true;
        try {
            return kullanici.getSirketler() != null
                    && kullanici.getSirketler().stream().anyMatch(s -> s != null && sirketId.equals(s.getId()));
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Yardimcilar
    // ------------------------------------------------------------------

    private static class HesapSatiri {
        final int sira;
        final Stok stok;
        final BigDecimal adet;
        final BigDecimal birimFiyat;
        final BigDecimal brut;
        BigDecimal kalan;

        HesapSatiri(int sira, Stok stok, BigDecimal adet, BigDecimal birimFiyat, BigDecimal brut) {
            this.sira = sira;
            this.stok = stok;
            this.adet = adet;
            this.birimFiyat = birimFiyat;
            this.brut = brut;
            this.kalan = brut;
        }
    }

    private boolean tarihUygun(PosKampanya k, LocalDate gun) {
        if (k.getGecerliBaslangic() != null && gun.isBefore(k.getGecerliBaslangic())) return false;
        if (k.getGecerliBitis() != null && gun.isAfter(k.getGecerliBitis())) return false;
        return true;
    }

    private List<Integer> kapsamIndeksleri(PosKampanya k, List<HesapSatiri> satirlar) {
        String kapsam = k.getKapsamTuru() == null ? "TUM_SEPET" : k.getKapsamTuru().trim().toUpperCase(java.util.Locale.ROOT);
        String hedef = k.getHedefDeger() == null ? "" : k.getHedefDeger().trim();
        List<Integer> indeksler = new ArrayList<>();
        for (HesapSatiri satir : satirlar) {
            boolean uygun;
            switch (kapsam) {
                case "URUN" -> uygun = hedef.equals(String.valueOf(satir.stok.getId()));
                case "KATEGORI" -> uygun = !hedef.isEmpty() && satir.stok.getKategori() != null
                        && hedef.equalsIgnoreCase(satir.stok.getKategori().trim());
                case "MARKA" -> uygun = !hedef.isEmpty() && satir.stok.getMarka() != null
                        && hedef.equalsIgnoreCase(satir.stok.getMarka().trim());
                default -> uygun = true;
            }
            if (uygun) indeksler.add(satir.sira);
        }
        return indeksler;
    }

    private BigDecimal kalanToplam(List<HesapSatiri> satirlar, List<Integer> indeksler) {
        BigDecimal toplam = BigDecimal.ZERO;
        for (int idx : indeksler) toplam = toplam.add(satirlar.get(idx).kalan);
        return toplam;
    }

    /**
     * Verilen tutari kapsam satirlarina kalan tutarlari oraninda (2 ondalik)
     * dagitir ve gercekten dagitilan tutari doner. Son satir yuvarlama farkini alir.
     */
    private BigDecimal dagit(BigDecimal hedefTutar, List<Integer> indeksler,
                             List<HesapSatiri> satirlar, Map<Integer, BigDecimal> indirimMap) {
        BigDecimal kalanToplam = kalanToplam(satirlar, indeksler);
        BigDecimal hedef = hedefTutar.min(kalanToplam).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (hedef.signum() <= 0 || kalanToplam.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal dagitilan = BigDecimal.ZERO;
        for (int p = 0; p < indeksler.size(); p++) {
            int idx = indeksler.get(p);
            HesapSatiri satir = satirlar.get(idx);
            if (satir.kalan.signum() <= 0) continue;
            BigDecimal pay;
            if (p == indeksler.size() - 1) {
                pay = hedef.subtract(dagitilan);
            } else {
                BigDecimal oran = satir.kalan.divide(kalanToplam, 8, RoundingMode.HALF_UP);
                pay = hedef.multiply(oran).setScale(2, RoundingMode.HALF_UP);
            }
            if (pay.compareTo(satir.kalan) > 0) pay = satir.kalan;
            BigDecimal kalanHedef = hedef.subtract(dagitilan);
            if (pay.compareTo(kalanHedef) > 0) pay = kalanHedef;
            if (pay.signum() <= 0) continue;
            satir.kalan = satir.kalan.subtract(pay);
            indirimMap.merge(idx, pay, BigDecimal::add);
            dagitilan = dagitilan.add(pay);
            if (dagitilan.compareTo(hedef) >= 0) break;
        }
        return dagitilan.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeKod(String kod) {
        if (kod == null) return null;
        String t = kod.trim().toUpperCase(java.util.Locale.ROOT);
        return t.isEmpty() ? null : t;
    }
}
