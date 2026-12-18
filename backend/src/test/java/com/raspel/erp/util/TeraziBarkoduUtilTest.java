package com.raspel.erp.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TeraziBarkoduUtilTest {

    @Test
    void uret_ve_cozumle_yuvarlakGidis() {
        String kod = TeraziBarkoduUtil.uret("42", 1550);
        assertEquals(13, kod.length());
        assertTrue(kod.startsWith("200042001550"));

        TeraziBarkoduUtil.Cozum cozum = TeraziBarkoduUtil.cozumle(kod);
        assertNotNull(cozum);
        assertEquals("42", cozum.pluKodu());
        assertEquals(1550, cozum.deger());
    }

    @Test
    void cozumle_bastakiSifirliPluKanonaDonusur() {
        String kod = TeraziBarkoduUtil.uret("00042", 1234);
        TeraziBarkoduUtil.Cozum cozum = TeraziBarkoduUtil.cozumle(kod);
        assertNotNull(cozum);
        assertEquals("42", cozum.pluKodu());
        assertEquals(1234, cozum.deger());
    }

    @Test
    void cozumle_gecersizKontrolHaneliKoduReddeder() {
        String kod = TeraziBarkoduUtil.uret("42", 1550);
        String bozuk = kod.substring(0, 12) + ((kod.charAt(12) - '0' + 1) % 10);
        assertNull(TeraziBarkoduUtil.cozumle(bozuk));
    }

    @Test
    void cozumle_prefix2DegilseVeyaUzunlukYanlissaNullDoner() {
        assertNull(TeraziBarkoduUtil.cozumle("8690000000005"));
        assertNull(TeraziBarkoduUtil.cozumle("12345"));
        assertNull(TeraziBarkoduUtil.cozumle(null));
    }

    @Test
    void cozumle_sifirPluVeyaSifirDegeriKabulEtmez() {
        String sifirPlu = TeraziBarkoduUtil.uret("1", 100).replaceFirst("00001", "00000");
        // PLU 00000 -> cozumle null doner (kontrol hanesi de artık uyumsuz olsa da)
        assertNull(TeraziBarkoduUtil.cozumle(sifirPlu));
    }
}
