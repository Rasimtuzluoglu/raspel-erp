package com.raspel.erp.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Demirbaş amortisman planı hesaplayıcısı (saf, yan etkisiz).
 *
 * <p>Yöntemler:
 * <ul>
 *   <li>{@code NORMAL}: eşit tutarlı amortisman; yıllık tutar faydalı ömre bölünür.</li>
 *   <li>{@code AZALAN_BAKIYELER}: azalan bakiyeler; yıllık oran {@code min(0.40, 2/ömür)}.</li>
 *   <li>{@code KIST}: kıst amortisman; ilk yıl alış ayından yıl sonuna kadar aylık tutar
 *       yıllık tutarın 1/12'sidir.</li>
 * </ul>
 * {@code kistUygula=true} ise ilk yıl her yöntemde kıst mantığıyla hesaplanır.
 * Kalıntı değerin altına amortisman ayrılmaz; son yılda kalan tutar tamamlanır.</p>
 */
public final class AmortismanHesaplayici {

    public static final String NORMAL = "NORMAL";
    public static final String AZALAN_BAKIYELER = "AZALAN_BAKIYELER";
    public static final String KIST = "KIST";
    private static final BigDecimal MAKS_AZALAN_ORAN = new BigDecimal("0.40");

    private AmortismanHesaplayici() {
    }

    public record Satir(int yil, int ay, BigDecimal tutar, BigDecimal birikmis, BigDecimal net) {
    }

    public static List<Satir> plan(BigDecimal maliyetBedeli, BigDecimal kalintiDeger, Integer faydaliOmurYil,
                                   String yontem, Boolean kistUygula, LocalDate alisTarihi) {
        BigDecimal maliyet = nz(maliyetBedeli).setScale(2, RoundingMode.HALF_UP);
        if (maliyet.signum() <= 0 || alisTarihi == null) return List.of();
        int omur = faydaliOmurYil == null ? 0 : faydaliOmurYil;
        if (omur <= 0) return List.of();

        BigDecimal kalinti = nz(kalintiDeger).setScale(2, RoundingMode.HALF_UP);
        if (kalinti.signum() < 0) kalinti = BigDecimal.ZERO;
        if (kalinti.compareTo(maliyet) > 0) kalinti = maliyet;
        BigDecimal amortismanaTabi = maliyet.subtract(kalinti);
        if (amortismanaTabi.signum() <= 0) return List.of();

        String y = yontem == null || yontem.isBlank() ? NORMAL : yontem.trim().toUpperCase(java.util.Locale.ROOT);
        boolean kist = Boolean.TRUE.equals(kistUygula) || KIST.equals(y);
        boolean azalan = AZALAN_BAKIYELER.equals(y);

        int basYil = alisTarihi.getYear();
        int basAy = alisTarihi.getMonthValue();

        BigDecimal birikmis = BigDecimal.ZERO;
        List<Satir> satirlar = new ArrayList<>();
        BigDecimal yillikNormal = amortismanaTabi.divide(BigDecimal.valueOf(omur), 2, RoundingMode.HALF_UP);
        BigDecimal azalanOran = azalanOran(omur);

        for (int yilIndex = 0; yilIndex < omur; yilIndex++) {
            int yil = basYil + yilIndex;
            BigDecimal kalan = amortismanaTabi.subtract(birikmis);
            if (kalan.signum() <= 0) break;

            int ilkAy = yilIndex == 0 ? basAy : 1;
            int aySayisi = 12 - ilkAy + 1;

            BigDecimal yillikHedef;
            if (yilIndex == omur - 1) {
                // Son yıl: kalan amortismana tabi tutarın tamamı kapatılır.
                yillikHedef = kalan;
            } else if (azalan) {
                BigDecimal acilisNet = maliyet.subtract(birikmis);
                yillikHedef = acilisNet.multiply(azalanOran).setScale(2, RoundingMode.HALF_UP);
                if (kist && yilIndex == 0) {
                    yillikHedef = yillikHedef.multiply(BigDecimal.valueOf(aySayisi))
                            .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
                }
                if (yillikHedef.compareTo(kalan) > 0) yillikHedef = kalan;
            } else {
                yillikHedef = yillikNormal;
                if (kist && yilIndex == 0) {
                    yillikHedef = yillikNormal.multiply(BigDecimal.valueOf(aySayisi))
                            .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
                }
                if (yillikHedef.compareTo(kalan) > 0) yillikHedef = kalan;
            }

            BigDecimal aylik = yillikHedef.divide(BigDecimal.valueOf(aySayisi), 2, RoundingMode.HALF_UP);
            BigDecimal yilToplami = BigDecimal.ZERO;
            for (int ay = ilkAy; ay <= 12; ay++) {
                BigDecimal kalanSon = amortismanaTabi.subtract(birikmis);
                if (kalanSon.signum() <= 0) break;
                BigDecimal tutar;
                if (ay == 12) {
                    tutar = yillikHedef.subtract(yilToplami);
                } else {
                    tutar = aylik;
                }
                if (tutar.signum() <= 0) continue;
                if (tutar.compareTo(kalanSon) > 0) tutar = kalanSon;
                tutar = tutar.setScale(2, RoundingMode.HALF_UP);
                birikmis = birikmis.add(tutar);
                yilToplami = yilToplami.add(tutar);
                satirlar.add(new Satir(yil, ay, tutar, birikmis, maliyet.subtract(birikmis)));
            }
        }
        return satirlar;
    }

    private static BigDecimal azalanOran(int omur) {
        BigDecimal iki = BigDecimal.valueOf(2).divide(BigDecimal.valueOf(omur), 6, RoundingMode.HALF_UP);
        return iki.compareTo(MAKS_AZALAN_ORAN) > 0 ? MAKS_AZALAN_ORAN : iki;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
