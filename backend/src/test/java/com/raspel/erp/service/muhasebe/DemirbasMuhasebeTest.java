package com.raspel.erp.service.muhasebe;

import com.raspel.erp.dto.muhasebe.MuhasebeFisKalemDTO;
import com.raspel.erp.dto.muhasebe.MuhasebeFisiDTO;
import com.raspel.erp.entity.muhasebe.Demirbas;
import com.raspel.erp.entity.muhasebe.MuhasebeFisi;
import com.raspel.erp.repository.muhasebe.HesapPlaniRepository;
import com.raspel.erp.repository.muhasebe.MuhasebeFisiRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemirbasMuhasebeTest {

    @Mock private MuhasebeService muhasebeService;
    @Mock private MuhasebeFisiRepository muhasebeFisiRepository;
    @Mock private HesapPlaniRepository hesapPlaniRepository;
    @Mock private com.raspel.erp.repository.envanter.StokMaliyetHareketRepository stokMaliyetHareketRepository;
    @Mock private com.raspel.erp.repository.ticaret.IadeKalemRepository iadeKalemRepository;
    @Mock private com.raspel.erp.repository.muhasebe.MuhasebeFisKalemRepository muhasebeFisKalemRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.service.sistem.TcmbKurService tcmbKurService;
    @InjectMocks private OtomatikMuhasebeService service;

    private static BigDecimal toplamBorc(MuhasebeFisiDTO dto) {
        return dto.getKalemler().stream().map(MuhasebeFisKalemDTO::getBorc)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal toplamAlacak(MuhasebeFisiDTO dto) {
        return dto.getKalemler().stream().map(MuhasebeFisKalemDTO::getAlacak)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Demirbas demirbas(String durum, String birikmis, String cikisBedeli) {
        return Demirbas.builder().id(3L).sirketId(1L).demirbasKodu("DM-3").ad("Pres")
                .alisTarihi(LocalDate.of(2026, 1, 10))
                .maliyetBedeli(new BigDecimal("10000.00"))
                .birikmisAmortisman(new BigDecimal(birikmis))
                .cikisTarihi(LocalDate.of(2026, 8, 1))
                .cikisBedeli(new BigDecimal(cikisBedeli))
                .durum(durum).build();
    }

    @Test
    void demirbasAlisIsle_dengeliFisUretir() {
        when(muhasebeFisiRepository.findFirstBySirketIdAndKaynakTipAndKaynakIdAndDurumNot(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(hesapPlaniRepository.findBySirketIdAndKod(anyLong(), any())).thenReturn(Optional.empty());
        service.demirbasAlisIsle(demirbas("AKTIF", "0", "0"));
        ArgumentCaptor<MuhasebeFisiDTO> captor = ArgumentCaptor.forClass(MuhasebeFisiDTO.class);
        verify(muhasebeService).fisOlustur(captor.capture());
        MuhasebeFisiDTO dto = captor.getValue();
        assertEquals(OtomatikMuhasebeService.KAYNAK_DEMIRBAS_ALIS, dto.getKaynakTip());
        assertEquals(0, toplamBorc(dto).compareTo(new BigDecimal("10000.00")));
        assertEquals(0, toplamAlacak(dto).compareTo(new BigDecimal("10000.00")));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "255".equals(k.getHesapKodu())));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "320".equals(k.getHesapKodu())));
    }

    @Test
    void demirbasAmortismanIsle_donemKaynagiylaFisUretir() {
        when(muhasebeFisiRepository.findFirstBySirketIdAndKaynakTipAndKaynakIdAndDurumNot(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(hesapPlaniRepository.findBySirketIdAndKod(anyLong(), any())).thenReturn(Optional.empty());
        when(muhasebeService.fisOlustur(any())).thenReturn(MuhasebeFisiDTO.builder().id(88L).build());

        Long fisId = service.demirbasAmortismanIsle(1L, 3L, 2026, 2, new BigDecimal("500.00"),
                LocalDate.of(2026, 2, 28), "Amortisman 2026-02");

        assertEquals(88L, fisId);
        ArgumentCaptor<MuhasebeFisiDTO> captor = ArgumentCaptor.forClass(MuhasebeFisiDTO.class);
        verify(muhasebeService).fisOlustur(captor.capture());
        MuhasebeFisiDTO dto = captor.getValue();
        assertEquals("DEMIRBAS_AMORTISMAN_202602", dto.getKaynakTip());
        assertEquals(3L, dto.getKaynakId());
        assertEquals(0, toplamBorc(dto).compareTo(new BigDecimal("500.00")));
        assertEquals(0, toplamAlacak(dto).compareTo(new BigDecimal("500.00")));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "770".equals(k.getHesapKodu())));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "257".equals(k.getHesapKodu())));
    }

    @Test
    void demirbasAmortismanIsle_mevcutFisiDondurur() {
        MuhasebeFisi mevcut = MuhasebeFisi.builder().id(55L).build();
        when(muhasebeFisiRepository.findFirstBySirketIdAndKaynakTipAndKaynakIdAndDurumNot(any(), any(), any(), any()))
                .thenReturn(Optional.of(mevcut));
        Long fisId = service.demirbasAmortismanIsle(1L, 3L, 2026, 2, new BigDecimal("500.00"), null, null);
        assertEquals(55L, fisId);
        verify(muhasebeService, never()).fisOlustur(any());
    }

    @Test
    void demirbasCikisIsle_karVeyaZararDengelenir() {
        when(muhasebeFisiRepository.findFirstBySirketIdAndKaynakTipAndKaynakIdAndDurumNot(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        when(hesapPlaniRepository.findBySirketIdAndKod(anyLong(), any())).thenReturn(Optional.empty());
        // Birikmis 6000 + bedel 5000 = 11000 > maliyet 10000 => 1000 kar
        service.demirbasCikisIsle(demirbas("SATILDI", "6000", "5000"));
        ArgumentCaptor<MuhasebeFisiDTO> captor = ArgumentCaptor.forClass(MuhasebeFisiDTO.class);
        verify(muhasebeService).fisOlustur(captor.capture());
        MuhasebeFisiDTO dto = captor.getValue();
        assertEquals(OtomatikMuhasebeService.KAYNAK_DEMIRBAS_CIKIS, dto.getKaynakTip());
        assertEquals(0, toplamBorc(dto).compareTo(toplamAlacak(dto)));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "257".equals(k.getHesapKodu()) && k.getBorc() != null));
        assertTrue(dto.getKalemler().stream().anyMatch(k -> "679".equals(k.getHesapKodu())
                && k.getAlacak().compareTo(new BigDecimal("1000.00")) == 0));
    }
}
