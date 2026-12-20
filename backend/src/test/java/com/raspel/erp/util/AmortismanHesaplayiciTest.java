package com.raspel.erp.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AmortismanHesaplayiciTest {

    private static BigDecimal toplam(List<AmortismanHesaplayici.Satir> satirlar) {
        return satirlar.stream().map(AmortismanHesaplayici.Satir::tutar)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void normalYontem_esitTaksitlerleTamamlanir() {
        List<AmortismanHesaplayici.Satir> plan = AmortismanHesaplayici.plan(
                new BigDecimal("12000"), BigDecimal.ZERO, 4, "NORMAL", false, LocalDate.of(2026, 1, 15));
        assertEquals(48, plan.size());
        assertEquals(0, toplam(plan).compareTo(new BigDecimal("12000.00")));
        assertEquals(0, plan.get(plan.size() - 1).net().compareTo(BigDecimal.ZERO));
        assertEquals("2026", String.valueOf(plan.get(0).yil()));
        assertEquals(1, plan.get(0).ay());
    }

    @Test
    void kistAmortisman_ilkYilKismiVeSonraTamamlanir() {
        List<AmortismanHesaplayici.Satir> plan = AmortismanHesaplayici.plan(
                new BigDecimal("12000"), BigDecimal.ZERO, 2, "KIST", false, LocalDate.of(2026, 7, 10));
        // 2026: 6 ay * (6000/12=500) = 3000; 2027: 9000 (kalan)
        long ilkYilToplam = plan.stream().filter(s -> s.yil() == 2026).mapToLong(s -> s.tutar().longValue()).sum();
        assertEquals(3000L, ilkYilToplam);
        assertEquals(18, plan.size());
        assertEquals(0, toplam(plan).compareTo(new BigDecimal("12000.00")));
        assertEquals(0, plan.get(plan.size() - 1).net().compareTo(BigDecimal.ZERO));
    }

    @Test
    void azalanBakiyeler_oranVeKapanisDogrulanir() {
        List<AmortismanHesaplayici.Satir> plan = AmortismanHesaplayici.plan(
                new BigDecimal("10000"), BigDecimal.ZERO, 5, "AZALAN_BAKIYELER", false, LocalDate.of(2026, 1, 1));
        BigDecimal ilkYil = plan.stream().filter(s -> s.yil() == 2026)
                .map(AmortismanHesaplayici.Satir::tutar).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, ilkYil.compareTo(new BigDecimal("4000.00")));
        assertEquals(0, toplam(plan).compareTo(new BigDecimal("10000.00")));
        assertEquals(0, plan.get(plan.size() - 1).net().compareTo(BigDecimal.ZERO));
    }

    @Test
    void kalintiDegerKorunur() {
        List<AmortismanHesaplayici.Satir> plan = AmortismanHesaplayici.plan(
                new BigDecimal("10000"), new BigDecimal("2000"), 2, "NORMAL", false, LocalDate.of(2026, 1, 1));
        assertEquals(0, toplam(plan).compareTo(new BigDecimal("8000.00")));
        assertEquals(0, plan.get(plan.size() - 1).net().compareTo(new BigDecimal("2000.00")));
    }

    @Test
    void gecersizGirdilerdeBosPlanDoner() {
        assertTrue(AmortismanHesaplayici.plan(BigDecimal.ZERO, BigDecimal.ZERO, 5, "NORMAL", false,
                LocalDate.of(2026, 1, 1)).isEmpty());
        assertTrue(AmortismanHesaplayici.plan(new BigDecimal("1000"), BigDecimal.ZERO, 0, "NORMAL", false,
                LocalDate.of(2026, 1, 1)).isEmpty());
        assertTrue(AmortismanHesaplayici.plan(new BigDecimal("1000"), BigDecimal.ZERO, 5, "NORMAL", false,
                null).isEmpty());
    }
}
