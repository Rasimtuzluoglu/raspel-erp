package com.raspel.erp.service.finans;

import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.DovizKuru;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.DovizKuruRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

/**
 * Faz 9C-3: Dovizli banka/kasa hesaplari icin para birimi ve kur yardimcilari.
 */
@Component
@RequiredArgsConstructor
public class DovizKurYardimcisi {

    public static final Set<String> GECERLI = Set.of("TRY", "USD", "EUR", "GBP");

    private final DovizKuruRepository dovizKuruRepository;

    /** Bos/null -> TRY; trim + buyuk harf; desteklenmeyen para birimi reddedilir. */
    public String normalizeParaBirimi(String s) {
        if (s == null || s.isBlank()) return "TRY";
        String norm = s.trim().toUpperCase(Locale.ROOT);
        if (!GECERLI.contains(norm)) {
            throw new BusinessException("Geçersiz para birimi: " + s
                    + ". Desteklenen para birimleri: TRY, USD, EUR, GBP");
        }
        return norm;
    }

    public boolean dovizMi(String pb) {
        return !"TRY".equals(normalizeParaBirimi(pb));
    }

    /** 1 doviz = ? TL (satis kuru). TRY icin 1. */
    public BigDecimal kurGetir(String pb, LocalDate tarih) {
        String norm = normalizeParaBirimi(pb);
        if ("TRY".equals(norm)) return BigDecimal.ONE;
        LocalDate gun = tarih != null ? tarih : LocalDate.now();
        DovizKuru kur = dovizKuruRepository.findByDovizKoduAndTarih(norm, gun)
                .or(() -> dovizKuruRepository.findFirstByDovizKoduOrderByTarihDesc(norm))
                .orElseThrow(() -> new BusinessException(
                        "Döviz kuru bulunamadı: " + norm + " (" + gun + ")"));
        BigDecimal satis = kur.getSatisKuru();
        if (satis == null || satis.signum() <= 0) {
            throw new BusinessException("Döviz kuru geçersiz: " + norm + " (" + gun + ")");
        }
        return satis.setScale(6, RoundingMode.HALF_UP);
    }

    /** Doviz tutarin TL karsiligi (scale 2, HALF_UP). */
    public BigDecimal tlKarsilik(BigDecimal dovizTutar, BigDecimal kur) {
        if (dovizTutar == null) return BigDecimal.ZERO;
        BigDecimal k = kur != null ? kur : BigDecimal.ONE;
        return dovizTutar.multiply(k).setScale(2, RoundingMode.HALF_UP);
    }

    /** TL tutarin doviz karsiligi (scale 2, HALF_UP). */
    public BigDecimal dovizKarsilik(BigDecimal tlTutar, BigDecimal kur) {
        if (tlTutar == null) return BigDecimal.ZERO;
        if (kur == null || kur.signum() <= 0) {
            throw new BusinessException("Geçersiz döviz kuru");
        }
        return tlTutar.divide(kur, 2, RoundingMode.HALF_UP);
    }

    /** Opsiyonel kullanici kuru: null ise null; <=0 veya 6'dan fazla ondalik reddedilir. */
    public BigDecimal kurDogrula(BigDecimal kur) {
        if (kur == null) return null;
        if (kur.signum() <= 0) {
            throw new BusinessException("Döviz kuru 0'dan büyük olmalıdır");
        }
        if (kur.stripTrailingZeros().scale() > 6) {
            throw new BusinessException("Döviz kuru en fazla 6 ondalık basamak içerebilir");
        }
        return kur;
    }

    /** TL akislarinda dovizli banka hesabi kullanilamaz. */
    public void tryHesapZorunlu(Banka b, String islem) {
        if (b == null) return;
        String pb = normalizeParaBirimi(b.getParaBirimi());
        if (!"TRY".equals(pb)) {
            throw new BusinessException(dovizliHesapMesaji(pb, islem));
        }
    }

    /** TL akislarinda dovizli kasa hesabi kullanilamaz. */
    public void tryHesapZorunlu(Kasa k, String islem) {
        if (k == null) return;
        String pb = normalizeParaBirimi(k.getParaBirimi());
        if (!"TRY".equals(pb)) {
            throw new BusinessException(dovizliHesapMesaji(pb, islem));
        }
    }

    private String dovizliHesapMesaji(String pb, String islem) {
        return "Dövizli banka/kasa hesapları bu işlemde kullanılamaz (" + pb
                + " - " + islem + "). Dövizli işlemler için Virman veya manuel döviz hareketini kullanın.";
    }
}
