package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.PosAyarDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.ticaret.PosAyar;
import com.raspel.erp.entity.ticaret.PosKampanya;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.ticaret.PosAyarRepository;
import com.raspel.erp.repository.ticaret.PosKampanyaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** POS kampanya tanimlari ve POS ayarlari (yonetici onay esigi) yonetimi. */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PosKampanyaService {

    private static final Set<String> TURLER = Set.of("YUZDE", "TUTAR", "AL_X_ODE_Y");
    private static final Set<String> KAPSAMLAR = Set.of("TUM_SEPET", "URUN", "KATEGORI", "MARKA");
    private static final BigDecimal YUZ = BigDecimal.valueOf(100);
    public static final BigDecimal VARSAYILAN_ONAY_TUTAR = new BigDecimal("100.00");
    public static final BigDecimal VARSAYILAN_ONAY_YUZDE = new BigDecimal("20.00");
    public static final BigDecimal VARSAYILAN_IADE_ONAY_ESIGI = new BigDecimal("1000.00");

    private final PosKampanyaRepository posKampanyaRepository;
    private final PosAyarRepository posAyarRepository;
    private final StokRepository stokRepository;
    private final TenantChecker tenantChecker;

    @Transactional(readOnly = true)
    public List<PosKampanyaDTO> liste(Long sirketId) {
        if (sirketId == null) return List.of();
        List<PosKampanya> kampanyalar = posKampanyaRepository.findBySirketIdOrderByOncelikDescIdAsc(sirketId);
        Map<Long, String> stokAdlari = new HashMap<>();
        List<Long> urunIdleri = kampanyalar.stream()
                .filter(k -> "URUN".equals(k.getKapsamTuru()) && k.getHedefDeger() != null)
                .map(k -> {
                    try { return Long.parseLong(k.getHedefDeger().trim()); } catch (Exception e) { return null; }
                })
                .filter(java.util.Objects::nonNull).collect(Collectors.toList());
        if (!urunIdleri.isEmpty()) {
            stokRepository.findAllById(urunIdleri).stream()
                    .filter(s -> s.getSirketId() == null || sirketId.equals(s.getSirketId()))
                    .forEach(s -> stokAdlari.put(s.getId(), s.getAd()));
        }
        return kampanyalar.stream().map(k -> dto(k, stokAdlari)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PosKampanyaDTO getir(Long id, Long sirketId) {
        PosKampanya k = tenantli(id, sirketId);
        return dto(k, stokAdlariHaritasi(List.of(k), sirketId));
    }

    public PosKampanyaDTO olustur(PosKampanyaDTO dto, Long sirketId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi zorunludur");
        if (dto == null) throw new BusinessException("Kampanya bilgisi zorunludur");
        PosKampanya k = new PosKampanya();
        k.setSirketId(sirketId);
        uygula(k, dto, sirketId, null);
        PosKampanya kaydedilen = posKampanyaRepository.save(k);
        return dto(kaydedilen, stokAdlariHaritasi(List.of(kaydedilen), sirketId));
    }

    public PosKampanyaDTO guncelle(Long id, PosKampanyaDTO dto, Long sirketId) {
        PosKampanya k = tenantli(id, sirketId);
        if (dto == null) return dto(k, stokAdlariHaritasi(List.of(k), sirketId));
        uygula(k, dto, k.getSirketId(), id);
        PosKampanya kaydedilen = posKampanyaRepository.save(k);
        return dto(kaydedilen, stokAdlariHaritasi(List.of(kaydedilen), sirketId));
    }

    public void sil(Long id, Long sirketId) {
        PosKampanya k = tenantli(id, sirketId);
        posKampanyaRepository.delete(k);
    }

    @Transactional(readOnly = true)
    public PosAyarDTO ayarGetir(Long sirketId) {
        if (sirketId == null) {
            return PosAyarDTO.builder()
                    .yoneticiOnayEsigiTutar(VARSAYILAN_ONAY_TUTAR)
                    .yoneticiOnayEsigiYuzde(VARSAYILAN_ONAY_YUZDE)
                    .iadeOnayEsigiTutar(VARSAYILAN_IADE_ONAY_ESIGI).build();
        }
        PosAyar ayar = posAyarRepository.findById(sirketId).orElse(null);
        return ayarDto(ayar);
    }

    public PosAyarDTO ayarGuncelle(PosAyarDTO dto, Long sirketId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi zorunludur");
        if (dto == null) throw new BusinessException("Ayar bilgisi zorunludur");
        BigDecimal tutar = dto.getYoneticiOnayEsigiTutar() != null
                ? dto.getYoneticiOnayEsigiTutar().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal yuzde = dto.getYoneticiOnayEsigiYuzde() != null
                ? dto.getYoneticiOnayEsigiYuzde().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (tutar.signum() < 0) throw new BusinessException("Yönetici onay eşiği tutar negatif olamaz");
        if (yuzde.signum() < 0 || yuzde.compareTo(YUZ) > 0) {
            throw new BusinessException("Yönetici onay eşiği yüzde 0-100 arasında olmalıdır");
        }
        BigDecimal iadeEsik = dto.getIadeOnayEsigiTutar() != null
                ? dto.getIadeOnayEsigiTutar().setScale(2, RoundingMode.HALF_UP)
                : (posAyarRepository.findById(sirketId).map(PosAyar::getIadeOnayEsigiTutar)
                        .orElse(VARSAYILAN_IADE_ONAY_ESIGI));
        if (iadeEsik == null) iadeEsik = VARSAYILAN_IADE_ONAY_ESIGI;
        if (iadeEsik.signum() < 0) throw new BusinessException("İade onay eşiği negatif olamaz");
        PosAyar ayar = posAyarRepository.findById(sirketId).orElseGet(() -> PosAyar.builder().sirketId(sirketId).build());
        ayar.setYoneticiOnayEsigiTutar(tutar);
        ayar.setYoneticiOnayEsigiYuzde(yuzde);
        ayar.setIadeOnayEsigiTutar(iadeEsik);
        PosAyar kaydedilen = posAyarRepository.save(ayar);
        return PosAyarDTO.builder()
                .yoneticiOnayEsigiTutar(kaydedilen.getYoneticiOnayEsigiTutar())
                .yoneticiOnayEsigiYuzde(kaydedilen.getYoneticiOnayEsigiYuzde())
                .iadeOnayEsigiTutar(kaydedilen.getIadeOnayEsigiTutar()).build();
    }

    /** Kilitli hesaplama icin ham ayar; kayit yoksa varsayilanlar. */
    @Transactional(readOnly = true)
    public PosAyar ayarEntity(Long sirketId) {
        if (sirketId == null) return null;
        return posAyarRepository.findById(sirketId).orElseGet(() -> PosAyar.builder()
                .sirketId(sirketId)
                .yoneticiOnayEsigiTutar(VARSAYILAN_ONAY_TUTAR)
                .yoneticiOnayEsigiYuzde(VARSAYILAN_ONAY_YUZDE)
                .iadeOnayEsigiTutar(VARSAYILAN_IADE_ONAY_ESIGI).build());
    }

    private void uygula(PosKampanya k, PosKampanyaDTO dto, Long sirketId, Long mevcutId) {
        String ad = dto.getAd() == null ? "" : dto.getAd().trim();
        if (ad.isEmpty()) throw new BusinessException("Kampanya adı zorunludur");
        if (ad.length() > 200) throw new BusinessException("Kampanya adı en fazla 200 karakter olabilir");
        k.setAd(ad);
        k.setAciklama(trimToNull(dto.getAciklama()));

        String tur = dto.getTur() == null ? "" : dto.getTur().trim().toUpperCase(java.util.Locale.ROOT);
        if (!TURLER.contains(tur)) throw new BusinessException("Geçersiz kampanya türü: " + dto.getTur());
        k.setTur(tur);

        String kapsam = dto.getKapsamTuru() == null || dto.getKapsamTuru().isBlank()
                ? "TUM_SEPET" : dto.getKapsamTuru().trim().toUpperCase(java.util.Locale.ROOT);
        if (!KAPSAMLAR.contains(kapsam)) throw new BusinessException("Geçersiz kampanya kapsamı: " + dto.getKapsamTuru());
        k.setKapsamTuru(kapsam);

        BigDecimal deger = dto.getDeger() != null ? dto.getDeger().setScale(2, RoundingMode.HALF_UP) : null;
        if ("YUZDE".equals(tur)) {
            if (deger == null || deger.signum() <= 0 || deger.compareTo(YUZ) > 0) {
                throw new BusinessException("Yüzde indirim oranı 0-100 arasında olmalıdır");
            }
            k.setDeger(deger);
            k.setAlAdet(null);
            k.setOdeAdet(null);
        } else if ("TUTAR".equals(tur)) {
            if (deger == null || deger.signum() <= 0) {
                throw new BusinessException("Tutar indirimi 0'dan büyük olmalıdır");
            }
            k.setDeger(deger);
            k.setAlAdet(null);
            k.setOdeAdet(null);
        } else {
            if (dto.getAlAdet() == null || dto.getOdeAdet() == null
                    || dto.getAlAdet() < 2 || dto.getOdeAdet() < 1 || dto.getOdeAdet() >= dto.getAlAdet()) {
                throw new BusinessException("X al Y öde kampanyasında al adedi en az 2 ve öde adedi 1 ile al-1 arasında olmalıdır");
            }
            k.setDeger(null);
            k.setAlAdet(dto.getAlAdet());
            k.setOdeAdet(dto.getOdeAdet());
        }

        String hedef = trimToNull(dto.getHedefDeger());
        if ("URUN".equals(kapsam)) {
            if (hedef == null) throw new BusinessException("Ürün kapsamı için ürün seçilmelidir");
            long stokId;
            try { stokId = Long.parseLong(hedef); } catch (NumberFormatException e) {
                throw new BusinessException("Geçersiz ürün hedefi: " + hedef);
            }
            Stok stok = stokRepository.findById(stokId)
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
            tenantChecker.check(stok.getSirketId(), "Stok");
            if (stok.getSirketId() != null && !stok.getSirketId().equals(sirketId)) {
                throw new ResourceNotFoundException("Stok", stokId);
            }
            k.setHedefDeger(String.valueOf(stokId));
        } else if ("KATEGORI".equals(kapsam) || "MARKA".equals(kapsam)) {
            if (hedef == null) throw new BusinessException("Kategori/marka kapsamı için hedef değer zorunludur");
            if (hedef.length() > 300) throw new BusinessException("Hedef değer en fazla 300 karakter olabilir");
            k.setHedefDeger(hedef);
        } else {
            k.setHedefDeger(null);
        }

        k.setMinTutar(kontrolSifir(dto.getMinTutar(), "Minimum tutar"));
        k.setMinAdet(kontrolSifir(dto.getMinAdet(), "Minimum adet"));
        k.setMaksimumIndirim(kontrolSifir(dto.getMaksimumIndirim(), "Maksimum indirim"));
        if (k.getMinTutar() != null) k.setMinTutar(k.getMinTutar().setScale(2, RoundingMode.HALF_UP));
        if (k.getMinAdet() != null) k.setMinAdet(k.getMinAdet().setScale(2, RoundingMode.HALF_UP));
        if (k.getMaksimumIndirim() != null) k.setMaksimumIndirim(k.getMaksimumIndirim().setScale(2, RoundingMode.HALF_UP));

        String kupon = dto.getKuponKodu() == null ? null : dto.getKuponKodu().trim().toUpperCase(java.util.Locale.ROOT);
        if (kupon != null && kupon.isEmpty()) kupon = null;
        if (kupon != null) {
            if (kupon.length() > 50) throw new BusinessException("Kupon kodu en fazla 50 karakter olabilir");
            if (!kupon.matches("[A-Z0-9_-]+")) {
                throw new BusinessException("Kupon kodu yalnızca harf, rakam, tire ve alt çizgi içerebilir");
            }
            final String kuponSon = kupon;
            final Long hariçId = mevcutId;
            posKampanyaRepository.findBySirketIdAndKuponKoduIgnoreCase(sirketId, kuponSon).ifPresent(diger -> {
                if (hariçId == null || !diger.getId().equals(hariçId)) {
                    throw new BusinessException("Bu kupon kodu zaten kullanılıyor: " + kuponSon);
                }
            });
        }
        k.setKuponKodu(kupon);

        String segment = dto.getHedefSegment() == null || dto.getHedefSegment().isBlank()
                ? null : dto.getHedefSegment().trim().toUpperCase(java.util.Locale.ROOT);
        if (segment != null && !MusteriSegmentService.gecerliMi(segment)) {
            throw new BusinessException("Geçersiz kampanya segmenti: " + dto.getHedefSegment());
        }
        if (MusteriSegmentService.TUM_MUSTERILER.equals(segment)) segment = null;
        k.setHedefSegment(segment);

        int oncelik = dto.getOncelik() != null ? dto.getOncelik() : 100;
        if (oncelik < 0 || oncelik > 10000) throw new BusinessException("Öncelik 0-10000 arasında olmalıdır");
        k.setOncelik(oncelik);
        k.setBirlesebilir(dto.getBirlesebilir() == null || dto.getBirlesebilir());
        LocalDate bas = dto.getGecerliBaslangic();
        LocalDate bit = dto.getGecerliBitis();
        if (bas != null && bit != null && bas.isAfter(bit)) {
            throw new BusinessException("Geçerlilik başlangıcı bitişten sonra olamaz");
        }
        k.setGecerliBaslangic(bas);
        k.setGecerliBitis(bit);
        k.setAktif(dto.getAktif() == null || dto.getAktif());
    }

    private BigDecimal kontrolSifir(BigDecimal deger, String alan) {
        if (deger == null) return null;
        if (deger.signum() < 0) throw new BusinessException(alan + " negatif olamaz");
        return deger;
    }

    private PosKampanya tenantli(Long id, Long sirketId) {
        PosKampanya k = posKampanyaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PosKampanya", id));
        tenantChecker.check(k.getSirketId(), "PosKampanya");
        if (sirketId != null && k.getSirketId() != null && !sirketId.equals(k.getSirketId())) {
            throw new ResourceNotFoundException("PosKampanya", id);
        }
        return k;
    }

    private Map<Long, String> stokAdlariHaritasi(List<PosKampanya> kampanyalar, Long sirketId) {
        Map<Long, String> sonuc = new HashMap<>();
        for (PosKampanya k : kampanyalar) {
            if (!"URUN".equals(k.getKapsamTuru()) || k.getHedefDeger() == null) continue;
            try {
                Long stokId = Long.parseLong(k.getHedefDeger().trim());
                Stok s = stokRepository.findById(stokId).orElse(null);
                if (s != null && (s.getSirketId() == null || sirketId == null || sirketId.equals(s.getSirketId()))) {
                    sonuc.put(stokId, s.getAd());
                }
            } catch (NumberFormatException ignored) {
                // eski/bozuk hedef; ad cozulmez
            }
        }
        return sonuc;
    }

    private PosKampanyaDTO dto(PosKampanya k, Map<Long, String> stokAdlari) {
        String hedefAd = null;
        if ("URUN".equals(k.getKapsamTuru()) && k.getHedefDeger() != null) {
            try { hedefAd = stokAdlari.get(Long.parseLong(k.getHedefDeger().trim())); } catch (Exception ignored) { }
        } else if ("KATEGORI".equals(k.getKapsamTuru()) || "MARKA".equals(k.getKapsamTuru())) {
            hedefAd = k.getHedefDeger();
        }
        return PosKampanyaDTO.builder()
                .id(k.getId()).sirketId(k.getSirketId()).ad(k.getAd()).aciklama(k.getAciklama())
                .tur(k.getTur()).kapsamTuru(k.getKapsamTuru()).hedefDeger(k.getHedefDeger()).hedefAd(hedefAd)
                .deger(k.getDeger()).alAdet(k.getAlAdet()).odeAdet(k.getOdeAdet())
                .minTutar(k.getMinTutar()).minAdet(k.getMinAdet()).maksimumIndirim(k.getMaksimumIndirim())
                .kuponKodu(k.getKuponKodu()).hedefSegment(k.getHedefSegment()).oncelik(k.getOncelik()).birlesebilir(k.getBirlesebilir())
                .gecerliBaslangic(k.getGecerliBaslangic()).gecerliBitis(k.getGecerliBitis())
                .aktif(k.getAktif()).olusturmaTarihi(k.getOlusturmaTarihi())
                .build();
    }

    private PosAyarDTO ayarDto(PosAyar ayar) {
        if (ayar == null) {
            return PosAyarDTO.builder()
                    .yoneticiOnayEsigiTutar(VARSAYILAN_ONAY_TUTAR)
                    .yoneticiOnayEsigiYuzde(VARSAYILAN_ONAY_YUZDE)
                    .iadeOnayEsigiTutar(VARSAYILAN_IADE_ONAY_ESIGI).build();
        }
        return PosAyarDTO.builder()
                .yoneticiOnayEsigiTutar(ayar.getYoneticiOnayEsigiTutar())
                .yoneticiOnayEsigiYuzde(ayar.getYoneticiOnayEsigiYuzde())
                .iadeOnayEsigiTutar(ayar.getIadeOnayEsigiTutar() != null
                        ? ayar.getIadeOnayEsigiTutar() : VARSAYILAN_IADE_ONAY_ESIGI).build();
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
