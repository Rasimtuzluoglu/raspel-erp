package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MusteriSegmentServiceTest {

    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private FaturaRepository faturaRepository;
    private MusteriSegmentService service;

    @BeforeEach
    void setUp() {
        service = new MusteriSegmentService(cariHesapRepository, faturaRepository);
    }

    private CariHesap cari(String bakiye, String puan, Long sirketId) {
        return CariHesap.builder().id(5L).sirketId(sirketId).ad("Test")
                .bakiye(new BigDecimal(bakiye)).sadakatPuan(new BigDecimal(puan)).build();
    }

    @Test
    void bosVeyaTumMusterilerHerZamanUygundur() {
        assertTrue(service.uygunMu(1L, null, null));
        assertTrue(service.uygunMu(1L, null, "TUM_MUSTERILER"));
        verifyNoInteractions(cariHesapRepository, faturaRepository);
    }

    @Test
    void yeniMusteriHicKesilmisSatisiOlanDegildir() {
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(cari("0", "0", 1L)));
        when(faturaRepository.countBySirketIdAndCariHesapIdAndTurAndDurum(
                1L, 5L, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI)).thenReturn(0L, 2L);
        assertTrue(service.uygunMu(1L, 5L, "YENI_MUSTERI"));
        assertFalse(service.uygunMu(1L, 5L, "YENI_MUSTERI"));
    }

    @Test
    void sadikMusteriUcVeFazlaKesilmisSatisIster() {
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(cari("0", "0", 1L)));
        when(faturaRepository.countBySirketIdAndCariHesapIdAndTurAndDurum(
                1L, 5L, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI)).thenReturn(3L);
        assertTrue(service.uygunMu(1L, 5L, "SADIK_MUSTERI"));
    }

    @Test
    void borcluVePuanliSegmentleriCariAlanlarindanHesaplanir() {
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(cari("-100", "15", 1L)));
        when(faturaRepository.countBySirketIdAndCariHesapIdAndTurAndDurum(
                1L, 5L, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI)).thenReturn(0L);
        assertTrue(service.uygunMu(1L, 5L, "BORCLU_MUSTERI"));
        assertTrue(service.uygunMu(1L, 5L, "PUANLI_MUSTERI"));
        assertFalse(service.uygunMu(1L, 5L, "SADIK_MUSTERI"));
    }

    @Test
    void bilinmeyenSegmentVeyaBaskaSirketCarisiReddedilir() {
        assertFalse(service.uygunMu(1L, 5L, "BILINMEYEN"));
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(cari("0", "0", 2L)));
        assertFalse(service.uygunMu(1L, 5L, "PUANLI_MUSTERI"));
        assertFalse(service.uygunMu(1L, null, "YENI_MUSTERI"));
        assertTrue(MusteriSegmentService.gecerliMi("sadik_musteri"));
        assertFalse(MusteriSegmentService.gecerliMi("X"));
    }
}
