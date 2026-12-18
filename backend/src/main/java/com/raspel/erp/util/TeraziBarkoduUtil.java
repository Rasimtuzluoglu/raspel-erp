package com.raspel.erp.util;

/**
 * Terazi barkodu (EAN-13, ilk hane 2) cozumleme ve uretme yardimcisi.
 *
 * <p>Format: 13 hane (12 veri + EAN-13 kontrol); 1. hane prefix '2',
 * 2-6. haneler 5 haneli PLU kodu, 7-12. haneler 6 haneli gomulu deger
 * (FIYAT tipinde kurus, AGIRLIK tipinde gram), 13. hane kontrol hanesi.
 * Ornek: PLU 42, 15,50 TL -> 2 + 00042 + 001550 + kontrol.</p>
 */
public final class TeraziBarkoduUtil {

    private TeraziBarkoduUtil() {
    }

    public record Cozum(String pluKodu, int deger, String barkod) {
    }

    public static Cozum cozumle(String barkod) {
        if (barkod == null) return null;
        String b = barkod.trim();
        if (b.length() != 13) return null;
        for (int i = 0; i < 13; i++) {
            if (!Character.isDigit(b.charAt(i))) return null;
        }
        if (b.charAt(0) != '2') return null;
        if (!ean13GecerliMi(b)) return null;
        int plu = Integer.parseInt(b.substring(1, 6));
        if (plu <= 0) return null;
        int deger = Integer.parseInt(b.substring(6, 12));
        return new Cozum(String.valueOf(plu), deger, b);
    }

    public static boolean ean13GecerliMi(String kod) {
        if (kod == null || kod.length() != 13) return false;
        for (int i = 0; i < 13; i++) {
            if (!Character.isDigit(kod.charAt(i))) return false;
        }
        int toplam = 0;
        for (int i = 0; i < 12; i++) {
            int d = kod.charAt(i) - '0';
            toplam += (i % 2 == 0) ? d : d * 3;
        }
        int kontrol = (10 - (toplam % 10)) % 10;
        return kontrol == (kod.charAt(12) - '0');
    }

    public static String uret(String pluKodu, int deger) {
        if (pluKodu == null || !pluKodu.trim().matches("\\d{1,5}")) {
            throw new IllegalArgumentException("PLU kodu 1-5 haneli sayi olmalidir");
        }
        int plu = Integer.parseInt(pluKodu.trim());
        if (plu <= 0) throw new IllegalArgumentException("PLU kodu 0'dan buyuk olmalidir");
        if (deger < 0 || deger > 999999) {
            throw new IllegalArgumentException("Terazi degeri 0-999999 araliginda olmalidir");
        }
        String govde = "2" + String.format("%05d", plu) + String.format("%06d", deger);
        int toplam = 0;
        for (int i = 0; i < 12; i++) {
            int d = govde.charAt(i) - '0';
            toplam += (i % 2 == 0) ? d : d * 3;
        }
        int kontrol = (10 - (toplam % 10)) % 10;
        return govde + kontrol;
    }
}
