package com.raspel.erp.util;

import java.util.Locale;

/**
 * Hata mesajlarını kullanıcı arayüzünde gösterilebilecek güvenli bir özete indirger.
 *
 * <p>Ham SQL, JDBC/Hibernate istisnaları ve sınıf adları sunucu loglarında kalır;
 * yönetici ekranına ("Son Hatalar") yalnızca anlaşılır bir açıklama çıkar.</p>
 */
public final class HataMesajiMaskeleyici {

    public static final String GENEL_MESAJ =
            "Sistem işlemi sırasında beklenmeyen bir hata oluştu. Ayrıntılar sunucu günlüklerinde.";

    private static final int MAKS_UZUNLUK = 240;

    private HataMesajiMaskeleyici() {
    }

    public static String maskele(String tur, String mesaj) {
        if (mesaj == null || mesaj.isBlank()) {
            return GENEL_MESAJ;
        }
        String temiz = mesaj.replaceAll("\\s+", " ").trim();
        if (teknikDetayMi(tur, temiz)) {
            return GENEL_MESAJ;
        }
        return temiz.length() > MAKS_UZUNLUK ? temiz.substring(0, MAKS_UZUNLUK - 3) + "..." : temiz;
    }

    static boolean teknikDetayMi(String tur, String mesaj) {
        String low = mesaj.toLowerCase(Locale.ROOT);
        if (tur != null) {
            String turLow = tur.toLowerCase(Locale.ROOT);
            if (turLow.contains("sql") || turLow.contains("jdbc")
                    || turLow.contains("hibernate") || turLow.contains("dataaccess")
                    || turLow.contains("persistence")) {
                return true;
            }
        }
        if (low.contains("jdbc") || low.contains("sql [") || low.contains("sqlexception")
                || low.contains("psqlexception") || low.contains("could not determine data type")
                || low.contains("exception executing sql") || low.contains("org.hibernate")
                || low.contains("java.lang.") || low.contains(" at ")
                || low.contains("select ") && low.contains(" from ")) {
            return true;
        }
        return mesaj.length() > 500;
    }
}
