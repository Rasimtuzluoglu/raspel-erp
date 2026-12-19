package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.AiKullanim;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.AiKullanimRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiMaliyetKontrolServiceTest {

    @Mock private AiKullanimRepository repository;
    private AiMaliyetKontrolService service;

    @BeforeEach
    void setUp() {
        service = new AiMaliyetKontrolService(repository);
        ReflectionTestUtils.setField(service, "gunlukSorguLimiti", 5);
        ReflectionTestUtils.setField(service, "aylikMaliyetButcesi", new BigDecimal("10.00"));
        ReflectionTestUtils.setField(service, "tokenMaliyeti", new BigDecimal("0.001"));
    }

    @Test
    void gunlukLimitDoluncaLlmEngellenir() {
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any(LocalDateTime.class)))
                .thenReturn(5L);
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.kontrolEt(1L, 2L, "SORGU"));
        assertEquals("AI_GUNLUK_LIMIT", e.getKod());
        verify(repository, never()).toplamMaliyet(any(), any());
    }

    @Test
    void aylikButceDoluncaLlmEngellenir() {
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any())).thenReturn(1L);
        when(repository.toplamMaliyet(eq(1L), any())).thenReturn(new BigDecimal("10.00"));
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.kontrolEt(1L, 2L, "SORGU"));
        assertEquals("AI_AYLIK_BUTCE", e.getKod());
    }

    @Test
    void limitAltindaKontrolGecer() {
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any())).thenReturn(2L);
        when(repository.toplamMaliyet(eq(1L), any())).thenReturn(new BigDecimal("3.00"));
        assertDoesNotThrow(() -> service.kontrolEt(1L, 2L, "SORGU"));
    }

    @Test
    void kaydetTokenVeMaliyetHesaplarMetrikUretir() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(service, "meterRegistry", registry);
        when(repository.save(any(AiKullanim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any())).thenReturn(1L);
        when(repository.toplamMaliyet(eq(1L), any())).thenReturn(new BigDecimal("1.00"));

        BigDecimal maliyet = service.kaydet(1L, 2L, "SORGU", "gpt-4o",
                "a".repeat(100), "b".repeat(100), true, "test");

        // 200 karakter / 4 = 50 token * 0.001 TL = 0.05 TL
        assertEquals(0, maliyet.compareTo(new BigDecimal("0.0500")));
        var captor = org.mockito.ArgumentCaptor.forClass(AiKullanim.class);
        verify(repository).save(captor.capture());
        assertEquals(50, captor.getValue().getTokenTahmini());
        assertEquals(true, captor.getValue().getBasarili());
        assertEquals("SORGU", captor.getValue().getTur());
        assertEquals(0, registry.get("raspel.ai.kullanim").tag("tur", "SORGU").tag("sonuc", "basarili")
                .counter().count() - 1.0, 0.001);
        assertTrue(registry.get("raspel.ai.maliyet").tag("tur", "SORGU").counter().count() > 0);
        assertNotNull(registry.get("raspel.ai.butce.orani").tag("sirket", "1").gauge());
    }

    @Test
    void ozetOranVeLimitDurumunuHesaplar() {
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any())).thenReturn(2L);
        when(repository.toplamMaliyet(eq(1L), any())).thenReturn(new BigDecimal("8.00"));
        when(repository.sonKullanim(1L)).thenReturn(LocalDateTime.of(2026, 12, 19, 10, 0));

        var ozet = service.ozet(1L);

        assertEquals(2L, ozet.getGunlukKullanim());
        assertEquals(5, ozet.getGunlukLimit());
        assertEquals(0, ozet.getAylikMaliyet().compareTo(new BigDecimal("8.00")));
        assertEquals(0, ozet.getButceKullanimOrani().compareTo(new BigDecimal("0.8000")));
        assertEquals(0, ozet.getKalanButce().compareTo(new BigDecimal("2.00")));
        assertFalse(ozet.getLimitAsildi());
    }

    @Test
    void ozetLimitAsilincaUyariDoner() {
        when(repository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(eq(1L), any())).thenReturn(5L);
        when(repository.toplamMaliyet(eq(1L), any())).thenReturn(new BigDecimal("12.00"));
        var ozet = service.ozet(1L);
        assertTrue(ozet.getLimitAsildi());
        assertEquals(0, ozet.getKalanButce().compareTo(BigDecimal.ZERO));
        assertEquals(0, ozet.getButceKullanimOrani().compareTo(BigDecimal.ONE));
    }
}
