package com.raspel.erp.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HataMesajiMaskeleyiciTest {

    @Test
    void hamSqlVeJdbcMesajiGenelMesajaIndirgenir() {
        String ham = "JDBC exception executing SQL [select kh1_0.id from muhasebe.kasa_hareket kh1_0 where kh1_0.kasa_id=?] "
                + "[ERROR: could not determine data type of parameter $3]";
        assertEquals(HataMesajiMaskeleyici.GENEL_MESAJ,
                HataMesajiMaskeleyici.maskele("RuntimeException", ham));
    }

    @Test
    void bosMesajGenelMesajDoner() {
        assertEquals(HataMesajiMaskeleyici.GENEL_MESAJ, HataMesajiMaskeleyici.maskele("RuntimeException", null));
        assertEquals(HataMesajiMaskeleyici.GENEL_MESAJ, HataMesajiMaskeleyici.maskele("RuntimeException", "  "));
    }

    @Test
    void isDostuMesajKorunurVeKirpilir() {
        assertEquals("Stok bulunamadı", HataMesajiMaskeleyici.maskele("BusinessException", " Stok   bulunamadı "));
        String uzun = "a".repeat(600);
        assertEquals(HataMesajiMaskeleyici.GENEL_MESAJ,
                HataMesajiMaskeleyici.maskele("RuntimeException", uzun));

        String orta = "x".repeat(300);
        String kirpik = HataMesajiMaskeleyici.maskele("Info", orta);
        assertEquals(240, kirpik.length());
        assertTrue(kirpik.endsWith("..."));
    }
}
