package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnomaliTespitEngineTest {

    @Mock
    private FaturaRepository faturaRepository;

    @Mock
    private HareketRepository hareketRepository;

    @Mock
    private StokHareketRepository stokHareketRepository;

    @Mock
    private AnomaliKuralAyarService kuralAyarService;

    @InjectMocks
    private AnomaliTespitEngine anomaliTespitEngine;

    @Test
    void testAnomalileriTara_MukerrerFaturaTespitEder() {
        CariHesap cari = CariHesap.builder().id(10L).ad("Test Cari").build();
        Fatura f1 = Fatura.builder().id(1L).cariHesap(cari).genelToplam(BigDecimal.valueOf(5000)).build();
        Fatura f2 = Fatura.builder().id(2L).cariHesap(cari).genelToplam(BigDecimal.valueOf(5000)).build();

        when(faturaRepository.mukerrerFaturaGruplari(100L)).thenReturn(List.of(
                java.util.Map.of("cariId", 10L, "cariAd", "Test Cari", "tutar", BigDecimal.valueOf(5000),
                        "adet", 2L, "ilkId", 1L, "tarih", java.time.LocalDate.now(),
                        "faturaNumarasi", "F-1")));
        when(hareketRepository.mukerrerHareketGruplari(100L)).thenReturn(List.of());
        when(kuralAyarService.yuksekTutarEsik(100L)).thenReturn(BigDecimal.valueOf(500000));
        when(faturaRepository.yuksekTutarliFaturalar(eq(100L), any())).thenReturn(List.of());

        List<AnomaliDTO> list = anomaliTespitEngine.anomalileriTara(100L);

        assertNotNull(list);
        assertFalse(list.isEmpty());
        assertTrue(list.stream().anyMatch(a -> a.getTur().equals("MUKERRER_FATURA")));
    }

    @Test
    void testAnomalileriTara_AnormalYuksekTutarTespitEder() {
        CariHesap cari = CariHesap.builder().id(10L).ad("Test Cari").build();
        Fatura f1 = Fatura.builder().id(1L).cariHesap(cari).faturaNumarasi("FTR-999").genelToplam(BigDecimal.valueOf(75000)).build();

        when(faturaRepository.mukerrerFaturaGruplari(100L)).thenReturn(List.of());
        when(hareketRepository.mukerrerHareketGruplari(100L)).thenReturn(List.of());
        when(kuralAyarService.yuksekTutarEsik(100L)).thenReturn(BigDecimal.valueOf(500000));
        when(faturaRepository.yuksekTutarliFaturalar(eq(100L), any())).thenReturn(List.of(f1));

        List<AnomaliDTO> list = anomaliTespitEngine.anomalileriTara(100L);

        assertNotNull(list);
        AnomaliDTO yuksek = list.stream()
                .filter(a -> a.getTur().equals("YUKSEK_TUTAR"))
                .findFirst().orElseThrow();
        assertEquals("DUSUK", yuksek.getSeviye(), "Yuksek tutar anomali degil, izleme sinyali olmali");
    }

    @Test
    void testAnomalileriTara_MukerrerOdemedeFaturaNumarasiTasinir() {
        when(faturaRepository.mukerrerFaturaGruplari(100L)).thenReturn(List.of());
        when(hareketRepository.mukerrerHareketGruplari(100L)).thenReturn(List.of(
                java.util.Map.of("cariId", 10L, "cariAd", "Test Cari", "tutar", BigDecimal.valueOf(120000),
                        "tur", "TAHSILAT", "adet", 2L, "ilkId", 36L,
                        "tarih", java.time.LocalDate.now(), "faturaId", 11L)));
        when(kuralAyarService.yuksekTutarEsik(100L)).thenReturn(BigDecimal.valueOf(500000));
        when(faturaRepository.yuksekTutarliFaturalar(eq(100L), any())).thenReturn(List.of());
        when(faturaRepository.findById(11L)).thenReturn(java.util.Optional.of(
                Fatura.builder().id(11L).faturaNumarasi("FTR-11").build()));

        List<AnomaliDTO> list = anomaliTespitEngine.anomalileriTara(100L);

        AnomaliDTO odeme = list.stream()
                .filter(a -> a.getTur().equals("MUKERRER_ODEME"))
                .findFirst().orElseThrow();
        assertEquals("FTR-11", odeme.getIlgiliKayitNo());
    }

}
