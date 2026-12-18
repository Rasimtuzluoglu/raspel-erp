package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.HediyeCekiDTO;
import com.raspel.erp.entity.ticaret.HediyeCeki;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ticaret.HediyeCekiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Hediye ceki yonetimi ve kullanim/geri yukleme islemleri.
 *
 * <p>Kodlar sirket icinde buyuk/kucuk harf duyarsiz benzersizdir ve buyuk
 * harfe normalize edilir. Bakiye ({@code kalanTutar}) yalnizca kilitli satirda
 * degistirilir; fatura iptalinde kullanilan tutar geri yuklenir.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class HediyeCekiService {

    private static final String KOD_ALFABE = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RASTGELE = new SecureRandom();

    private final HediyeCekiRepository hediyeCekiRepository;
    private final TenantChecker tenantChecker;

    public record Dogrulama(HediyeCeki cek, String hata) {
        public boolean gecerli() {
            return cek != null;
        }
    }

    @Transactional(readOnly = true)
    public List<HediyeCekiDTO> liste(Long sirketId) {
        if (sirketId == null) return List.of();
        return hediyeCekiRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId)
                .stream().map(this::dto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public HediyeCekiDTO getir(Long id, Long sirketId) {
        return dto(tenantli(id, sirketId));
    }

    @Transactional(readOnly = true)
    public HediyeCekiDTO getirKod(String kod, Long sirketId) {
        String normalize = normalizeKod(kod);
        if (normalize == null) throw new BusinessException("Hediye çeki kodu boş olamaz");
        HediyeCeki cek = hediyeCekiRepository.findBySirketIdAndKodIgnoreCase(sirketId, normalize)
                .orElseThrow(() -> new ResourceNotFoundException("Hediye çeki bulunamadı: " + normalize));
        tenantChecker.check(cek.getSirketId(), "HediyeÇeki");
        return dto(cek);
    }

    public HediyeCekiDTO olustur(HediyeCekiDTO dto, Long sirketId) {
        if (sirketId == null) throw new BusinessException("Şirket bilgisi zorunludur");
        if (dto == null || dto.getTutar() == null) throw new BusinessException("Hediye çeki tutarı zorunludur");
        BigDecimal tutar = dto.getTutar().setScale(2, RoundingMode.HALF_UP);
        if (tutar.signum() <= 0) throw new BusinessException("Hediye çeki tutarı 0'dan büyük olmalıdır");
        String kod = normalizeKod(dto.getKod());
        if (kod == null) kod = yeniKodUret(sirketId);
        if (kod.length() > 50) throw new BusinessException("Hediye çeki kodu en fazla 50 karakter olabilir");
        if (hediyeCekiRepository.existsBySirketIdAndKodIgnoreCase(sirketId, kod)) {
            throw new BusinessException("Bu hediye çeki kodu zaten kullanılıyor: " + kod);
        }
        tarihDogrula(dto.getGecerliBaslangic(), dto.getGecerliBitis());
        HediyeCeki cek = HediyeCeki.builder()
                .sirketId(sirketId)
                .kod(kod)
                .tutar(tutar)
                .kalanTutar(tutar)
                .gecerliBaslangic(dto.getGecerliBaslangic())
                .gecerliBitis(dto.getGecerliBitis())
                .aktif(dto.getAktif() == null || dto.getAktif())
                .aciklama(trimToNull(dto.getAciklama()))
                .build();
        HediyeCeki kaydedilen = hediyeCekiRepository.save(cek);
        log.info("Hediye çeki oluşturuldu: {} (şirket {})", kod, sirketId);
        return dto(kaydedilen);
    }

    public HediyeCekiDTO guncelle(Long id, HediyeCekiDTO dto, Long sirketId) {
        HediyeCeki cek = tenantli(id, sirketId);
        if (dto == null) return dto(cek);
        if (dto.getAktif() != null) cek.setAktif(dto.getAktif());
        if (dto.getAciklama() != null) cek.setAciklama(trimToNull(dto.getAciklama()));
        if (dto.getGecerliBaslangic() != null) cek.setGecerliBaslangic(dto.getGecerliBaslangic());
        if (dto.getGecerliBitis() != null) cek.setGecerliBitis(dto.getGecerliBitis());
        tarihDogrula(cek.getGecerliBaslangic(), cek.getGecerliBitis());
        return dto(hediyeCekiRepository.save(cek));
    }

    /**
     * Kodu ister bazinda dogrular (kilit almaz). Kullanilamazsa hata mesaji doner.
     * Para birimi tutarlari KDV dahil TL kabul edilir.
     */
    @Transactional(readOnly = true)
    public Dogrulama dogrulaDetay(String kod, Long sirketId) {
        if (sirketId == null) return new Dogrulama(null, "Şirket bilgisi eksik");
        String normalize = normalizeKod(kod);
        if (normalize == null) return new Dogrulama(null, "Hediye çeki kodu boş olamaz");
        Optional<HediyeCeki> bulunan = hediyeCekiRepository.findBySirketIdAndKodIgnoreCase(sirketId, normalize);
        if (bulunan.isEmpty()) return new Dogrulama(null, "Hediye çeki bulunamadı: " + normalize);
        HediyeCeki cek = bulunan.get();
        tenantChecker.check(cek.getSirketId(), "HediyeÇeki");
        if (!Boolean.TRUE.equals(cek.getAktif())) {
            return new Dogrulama(null, "Hediye çeki pasif durumda");
        }
        LocalDate bugun = LocalDate.now();
        if (cek.getGecerliBaslangic() != null && bugun.isBefore(cek.getGecerliBaslangic())) {
            return new Dogrulama(null, "Hediye çeki henüz geçerli değil");
        }
        if (cek.getGecerliBitis() != null && bugun.isAfter(cek.getGecerliBitis())) {
            return new Dogrulama(null, "Hediye çekinin süresi dolmuş");
        }
        if (cek.getKalanTutar() == null || cek.getKalanTutar().signum() <= 0) {
            return new Dogrulama(null, "Hediye çeki bakiyesi tükenmiş");
        }
        return new Dogrulama(cek, null);
    }

    /**
     * Hediye cekinden en fazla {@code maxTutar} kadar duser ve dusulen tutari doner.
     * Kilitli satir uzerinde calisir; fatura ile ayni transaction icinde cagrilmalidir.
     */
    public BigDecimal kullan(String kod, Long sirketId, BigDecimal maxTutar) {
        String normalize = normalizeKod(kod);
        if (normalize == null) throw new BusinessException("Hediye çeki kodu boş olamaz");
        if (sirketId == null) throw new BusinessException("Şirket bilgisi eksik");
        HediyeCeki cek = hediyeCekiRepository.findBySirketIdAndKodForUpdate(sirketId, normalize)
                .orElseThrow(() -> new BusinessException("Hediye çeki bulunamadı: " + normalize));
        tenantChecker.check(cek.getSirketId(), "HediyeÇeki");
        Dogrulama dogrulama = dogrulaKayit(cek);
        if (!dogrulama.gecerli()) throw new BusinessException(dogrulama.hata());
        BigDecimal limit = maxTutar == null ? BigDecimal.ZERO : maxTutar.max(BigDecimal.ZERO);
        if (limit.signum() <= 0) throw new BusinessException("Hediye çeki için uygulanacak tutar kalmadı");
        BigDecimal kullanilan = cek.getKalanTutar().min(limit).setScale(2, RoundingMode.HALF_UP);
        if (kullanilan.signum() <= 0) throw new BusinessException("Hediye çeki bakiyesi tükenmiş");
        cek.setKalanTutar(cek.getKalanTutar().subtract(kullanilan).setScale(2, RoundingMode.HALF_UP));
        hediyeCekiRepository.save(cek);
        return kullanilan;
    }

    /** Iptal edilen faturada kullanilan hediye ceki tutarini bakiyeye geri ekler. */
    public void geriYukle(String kod, Long sirketId, BigDecimal tutar) {
        String normalize = normalizeKod(kod);
        if (normalize == null || sirketId == null || tutar == null || tutar.signum() <= 0) return;
        Optional<HediyeCeki> bulunan = hediyeCekiRepository.findBySirketIdAndKodForUpdate(sirketId, normalize);
        if (bulunan.isEmpty()) {
            log.warn("Geri yüklenecek hediye çeki bulunamadı: {} (şirket {})", normalize, sirketId);
            return;
        }
        HediyeCeki cek = bulunan.get();
        BigDecimal yeniKalan = cek.getKalanTutar().add(tutar).setScale(2, RoundingMode.HALF_UP);
        if (cek.getTutar() != null && yeniKalan.compareTo(cek.getTutar()) > 0) {
            yeniKalan = cek.getTutar();
        }
        cek.setKalanTutar(yeniKalan);
        hediyeCekiRepository.save(cek);
    }

    private Dogrulama dogrulaKayit(HediyeCeki cek) {
        if (!Boolean.TRUE.equals(cek.getAktif())) return new Dogrulama(null, "Hediye çeki pasif durumda");
        LocalDate bugun = LocalDate.now();
        if (cek.getGecerliBaslangic() != null && bugun.isBefore(cek.getGecerliBaslangic())) {
            return new Dogrulama(null, "Hediye çeki henüz geçerli değil");
        }
        if (cek.getGecerliBitis() != null && bugun.isAfter(cek.getGecerliBitis())) {
            return new Dogrulama(null, "Hediye çekinin süresi dolmuş");
        }
        if (cek.getKalanTutar() == null || cek.getKalanTutar().signum() <= 0) {
            return new Dogrulama(null, "Hediye çeki bakiyesi tükenmiş");
        }
        return new Dogrulama(cek, null);
    }

    private String yeniKodUret(Long sirketId) {
        for (int deneme = 0; deneme < 20; deneme++) {
            StringBuilder sb = new StringBuilder("HDY-");
            for (int i = 0; i < 8; i++) {
                sb.append(KOD_ALFABE.charAt(RASTGELE.nextInt(KOD_ALFABE.length())));
            }
            String kod = sb.toString();
            if (!hediyeCekiRepository.existsBySirketIdAndKodIgnoreCase(sirketId, kod)) return kod;
        }
        throw new BusinessException("Benzersiz hediye çeki kodu üretilemedi; lütfen kod girin");
    }

    private HediyeCeki tenantli(Long id, Long sirketId) {
        HediyeCeki cek = hediyeCekiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("HediyeÇeki", id));
        tenantChecker.check(cek.getSirketId(), "HediyeÇeki");
        if (sirketId != null && cek.getSirketId() != null && !sirketId.equals(cek.getSirketId())) {
            throw new ResourceNotFoundException("HediyeÇeki", id);
        }
        return cek;
    }

    private void tarihDogrula(LocalDate baslangic, LocalDate bitis) {
        if (baslangic != null && bitis != null && baslangic.isAfter(bitis)) {
            throw new BusinessException("Geçerlilik başlangıcı bitişten sonra olamaz");
        }
    }

    private String normalizeKod(String kod) {
        if (kod == null) return null;
        String t = kod.trim().toUpperCase(java.util.Locale.ROOT);
        return t.isEmpty() ? null : t;
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private HediyeCekiDTO dto(HediyeCeki cek) {
        return HediyeCekiDTO.builder()
                .id(cek.getId()).sirketId(cek.getSirketId()).kod(cek.getKod())
                .tutar(cek.getTutar()).kalanTutar(cek.getKalanTutar())
                .gecerliBaslangic(cek.getGecerliBaslangic()).gecerliBitis(cek.getGecerliBitis())
                .aktif(cek.getAktif()).aciklama(cek.getAciklama())
                .olusturmaTarihi(cek.getOlusturmaTarihi())
                .build();
    }
}
