package com.raspel.erp.util;

import com.raspel.erp.dto.ticaret.FaturaOdemeDTO;
import com.raspel.erp.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Karma/parçalı ödeme satırlarının doğrulama ve özet hesabı.
 *
 * <p>Kural: NAKIT/KART/HAVALE/TAKSIT "tahsil edilen" tenderlardır; VERESIYE
 * kalan (cari borç) tenderıdır. Satır toplamı, değişim kredisi sonrası ödenecek
 * tutara eşit olmalıdır. Satırlar doluysa fatura üzerindeki özet alanlar
 * (odemeYontemi/odenenTutar/kalanTutar/odemeDurumu) buradan türetilir.</p>
 */
public final class OdemeTenderHesaplayici {

    public static final String NAKIT = "NAKIT";
    public static final String KART = "KART";
    public static final String HAVALE = "HAVALE";
    public static final String TAKSIT = "TAKSIT";
    public static final String VERESIYE = "VERESIYE";
    public static final String KARMA = "KARMA";

    public static final Set<String> GECERLI_YONTEMLER =
            Set.of(NAKIT, KART, HAVALE, TAKSIT, VERESIYE);

    private OdemeTenderHesaplayici() {
    }

    public record Ozet(List<FaturaOdemeDTO> satirlar, BigDecimal odenenTutar, BigDecimal kalanTutar,
                       BigDecimal nakitOdenen, BigDecimal veresiyeTutar,
                       String odemeYontemi, String odemeDurumu) {
    }

    /**
     * Satırları normalize eder ve toplamını ödenecek tutarla doğrular.
     *
     * @param ham         istekteki ödeme satırları
     * @param satis       fatura SATIS mi (VERESIYE yalnız satışta)
     * @param cariVar     cari hesap seçili mi (VERESIYE için zorunlu)
     * @param hedefToplam değişim kredisi sonrası ödenecek tutar
     */
    public static List<FaturaOdemeDTO> normalize(List<FaturaOdemeDTO> ham, boolean satis, boolean cariVar,
                                                  BigDecimal hedefToplam) {
        if (ham == null || ham.isEmpty()) return new ArrayList<>();
        List<FaturaOdemeDTO> sonuc = new ArrayList<>();
        BigDecimal toplam = BigDecimal.ZERO;
        int veresiyeSayisi = 0;
        int sira = 1;
        for (FaturaOdemeDTO satir : ham) {
            if (satir == null) {
                throw new BusinessException("Ödeme satırı boş olamaz");
            }
            String yontem = satir.getOdemeYontemi() != null
                    ? satir.getOdemeYontemi().trim().toUpperCase(Locale.ROOT) : "";
            if (!GECERLI_YONTEMLER.contains(yontem)) {
                throw new BusinessException("Geçersiz ödeme yöntemi: " + satir.getOdemeYontemi());
            }
            if (VERESIYE.equals(yontem)) {
                if (!satis) {
                    throw new BusinessException("Veresiye yalnızca satış faturalarında kullanılabilir");
                }
                if (!cariVar) {
                    throw new BusinessException("Veresiye için cari hesap seçilmelidir");
                }
                veresiyeSayisi++;
                if (veresiyeSayisi > 1) {
                    throw new BusinessException("Birden fazla veresiye satırı eklenemez");
                }
            }
            BigDecimal tutar = satir.getTutar();
            if (tutar == null || tutar.signum() <= 0) {
                throw new BusinessException("Ödeme satırı tutarı sıfırdan büyük olmalıdır");
            }
            tutar = tutar.setScale(2, RoundingMode.HALF_UP);
            toplam = toplam.add(tutar);
            sonuc.add(FaturaOdemeDTO.builder()
                    .id(satir.getId())
                    .sira(sira++)
                    .odemeYontemi(yontem)
                    .tutar(tutar)
                    .kasaId(satir.getKasaId())
                    .bankaId(satir.getBankaId())
                    .posTerminaliId(satir.getPosTerminaliId())
                    .posAd(satir.getPosAd())
                    .taksitKurum(satir.getTaksitKurum())
                    .taksitTutar(satir.getTaksitTutar())
                    .taksitSayisi(satir.getTaksitSayisi())
                    .periyotAy(satir.getPeriyotAy())
                    .komisyonTutar(satir.getKomisyonTutar())
                    .valorTarihi(satir.getValorTarihi())
                    .aciklama(satir.getAciklama())
                    .build());
        }
        BigDecimal hedef = hedefToplam != null ? hedefToplam.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (toplam.compareTo(hedef) != 0) {
            throw new BusinessException("Ödeme satırları toplamı " + toplam
                    + " TL, ödenecek tutar " + hedef + " TL ile eşit olmalıdır");
        }
        return sonuc;
    }

    /** Normalize edilmiş satırlardan fatura özet alanlarını türetir. */
    public static Ozet ozetle(List<FaturaOdemeDTO> satirlar, BigDecimal genelToplam, BigDecimal degisimKrediTutari) {
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal veresiye = BigDecimal.ZERO;
        for (FaturaOdemeDTO s : satirlar) {
            if (VERESIYE.equalsIgnoreCase(s.getOdemeYontemi())) {
                veresiye = veresiye.add(s.getTutar());
            } else {
                paid = paid.add(s.getTutar());
            }
        }
        BigDecimal toplam = genelToplam != null ? genelToplam : BigDecimal.ZERO;
        BigDecimal kredi = degisimKrediTutari != null ? degisimKrediTutari.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        BigDecimal odenen = paid.add(kredi).min(toplam).setScale(2, RoundingMode.HALF_UP);
        BigDecimal kalan = toplam.subtract(odenen).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        String durum = kalan.signum() <= 0 ? "ODENDI" : odenen.signum() > 0 ? "KISMI_ODENDI" : "ODENMEDI";
        String yontem;
        if (satirlar.size() == 1) {
            yontem = satirlar.get(0).getOdemeYontemi().toUpperCase(Locale.ROOT);
        } else {
            yontem = KARMA;
        }
        return new Ozet(satirlar, odenen, kalan, paid.setScale(2, RoundingMode.HALF_UP),
                veresiye.setScale(2, RoundingMode.HALF_UP), yontem, durum);
    }
}
