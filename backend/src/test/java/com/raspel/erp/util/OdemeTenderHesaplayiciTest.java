package com.raspel.erp.util;

import com.raspel.erp.dto.ticaret.FaturaOdemeDTO;
import com.raspel.erp.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OdemeTenderHesaplayiciTest {

    private FaturaOdemeDTO satir(String yontem, String tutar) {
        return FaturaOdemeDTO.builder().odemeYontemi(yontem).tutar(new BigDecimal(tutar)).build();
    }

    @Test
    void normalize_toplamHedefeEsitseSiralarVeOzetDondurur() {
        var satirlar = OdemeTenderHesaplayici.normalize(List.of(
                satir("NAKIT", "40"), satir("VERESIYE", "60")), true, true, new BigDecimal("100"));
        assertEquals(2, satirlar.size());
        assertEquals(1, satirlar.get(0).getSira());
        assertEquals(2, satirlar.get(1).getSira());
        var ozet = OdemeTenderHesaplayici.ozetle(satirlar, new BigDecimal("100"), BigDecimal.ZERO);
        assertEquals(0, ozet.odenenTutar().compareTo(new BigDecimal("40")));
        assertEquals(0, ozet.kalanTutar().compareTo(new BigDecimal("60")));
        assertEquals("KARMA", ozet.odemeYontemi());
        assertEquals("KISMI_ODENDI", ozet.odemeDurumu());
    }

    @Test
    void normalize_toplamUyusmazsaHataVerir() {
        assertThrows(BusinessException.class, () -> OdemeTenderHesaplayici.normalize(
                List.of(satir("NAKIT", "40"), satir("VERESIYE", "50")), true, true, new BigDecimal("100")));
    }

    @Test
    void normalize_veresiyeCarisizReddedilir() {
        assertThrows(BusinessException.class, () -> OdemeTenderHesaplayici.normalize(
                List.of(satir("VERESIYE", "100")), true, false, new BigDecimal("100")));
    }

    @Test
    void normalize_veresiyeSatisDisiReddedilir() {
        assertThrows(BusinessException.class, () -> OdemeTenderHesaplayici.normalize(
                List.of(satir("VERESIYE", "100")), false, true, new BigDecimal("100")));
    }

    @Test
    void normalize_ciftVeresiyeReddedilir() {
        assertThrows(BusinessException.class, () -> OdemeTenderHesaplayici.normalize(
                List.of(satir("VERESIYE", "50"), satir("VERESIYE", "50")), true, true, new BigDecimal("100")));
    }

    @Test
    void normalize_sifirTutarliSatirReddedilir() {
        assertThrows(BusinessException.class, () -> OdemeTenderHesaplayici.normalize(
                List.of(satir("NAKIT", "0")), true, false, BigDecimal.ZERO));
    }

    @Test
    void ozet_tekTenderYontemAdiniKorur() {
        var satirlar = OdemeTenderHesaplayici.normalize(
                List.of(satir("NAKIT", "100")), true, false, new BigDecimal("100"));
        var ozet = OdemeTenderHesaplayici.ozetle(satirlar, new BigDecimal("100"), BigDecimal.ZERO);
        assertEquals("NAKIT", ozet.odemeYontemi());
        assertEquals("ODENDI", ozet.odemeDurumu());
        assertEquals(0, ozet.kalanTutar().compareTo(BigDecimal.ZERO));
    }

    @Test
    void ozet_degisimKredisiOdenenTutaraDahilEdilir() {
        var satirlar = OdemeTenderHesaplayici.normalize(
                List.of(satir("VERESIYE", "70")), true, true, new BigDecimal("70"));
        var ozet = OdemeTenderHesaplayici.ozetle(satirlar, new BigDecimal("100"), new BigDecimal("30"));
        assertEquals(0, ozet.odenenTutar().compareTo(new BigDecimal("30")));
        assertEquals(0, ozet.kalanTutar().compareTo(new BigDecimal("70")));
        assertEquals("KISMI_ODENDI", ozet.odemeDurumu());
    }

    @Test
    void ozet_yalnizVeresiyeOdenmediSayilir() {
        var satirlar = OdemeTenderHesaplayici.normalize(
                List.of(satir("VERESIYE", "100")), true, true, new BigDecimal("100"));
        var ozet = OdemeTenderHesaplayici.ozetle(satirlar, new BigDecimal("100"), BigDecimal.ZERO);
        assertEquals("VERESIYE", ozet.odemeYontemi());
        assertEquals("ODENMEDI", ozet.odemeDurumu());
        assertEquals(0, ozet.odenenTutar().compareTo(BigDecimal.ZERO));
    }
}
