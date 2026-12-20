package com.raspel.erp.service.muhasebe;

import com.raspel.erp.dto.muhasebe.DemirbasAmortismanDTO;
import com.raspel.erp.dto.muhasebe.DemirbasCikisIstek;
import com.raspel.erp.dto.muhasebe.DemirbasDTO;
import com.raspel.erp.dto.muhasebe.DemirbasIslemSonucDTO;
import com.raspel.erp.entity.muhasebe.Demirbas;
import com.raspel.erp.entity.muhasebe.DemirbasAmortisman;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.muhasebe.DemirbasAmortismanRepository;
import com.raspel.erp.repository.muhasebe.DemirbasRepository;
import com.raspel.erp.service.sistem.ExcelExportService;
import com.raspel.erp.service.sube.SubeErisimService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemirbasServiceTest {

    @Mock private DemirbasRepository demirbasRepository;
    @Mock private DemirbasAmortismanRepository amortismanRepository;
    @Mock private OtomatikMuhasebeService otomatikMuhasebeService;
    @Mock private ExcelExportService excelExportService;
    @InjectMocks private DemirbasService service;

    private static final SubeErisimService.Kapsam TUMU = SubeErisimService.Kapsam.tumu();

    private Demirbas demirbas(Long id, String durum, String yontem, boolean kist) {
        return Demirbas.builder()
                .id(id).sirketId(1L).subeId(10L)
                .demirbasKodu("DM-" + id).ad("Makine " + id)
                .alisTarihi(LocalDate.of(2026, 1, 10))
                .maliyetBedeli(new BigDecimal("12000.00"))
                .faydaliOmurYil(2).amortismanYontemi(yontem).kistUygula(kist)
                .kalintiDeger(BigDecimal.ZERO)
                .birikmisAmortisman(BigDecimal.ZERO)
                .netDefterDegeri(new BigDecimal("12000.00"))
                .durum(durum).build();
    }

    @Test
    void olustur_kaydederVeAlisFisiCagirir() {
        when(demirbasRepository.existsBySirketIdAndDemirbasKoduIgnoreCase(1L, "DM-1")).thenReturn(false);
        when(demirbasRepository.save(any(Demirbas.class))).thenAnswer(inv -> {
            Demirbas d = inv.getArgument(0);
            d.setId(5L);
            return d;
        });
        DemirbasDTO dto = DemirbasDTO.builder()
                .demirbasKodu("DM-1").ad("Makine").alisTarihi(LocalDate.of(2026, 1, 10))
                .maliyetBedeli(new BigDecimal("12000")).faydaliOmurYil(2).build();

        DemirbasDTO sonuc = service.olustur(dto, 1L, 7L, TUMU);

        assertEquals(5L, sonuc.getId());
        assertEquals("AKTIF", sonuc.getDurum());
        assertEquals(0, sonuc.getNetDefterDegeri().compareTo(new BigDecimal("12000.00")));
        verify(otomatikMuhasebeService).demirbasAlisIsle(any(Demirbas.class));
    }

    @Test
    void olustur_mukerrerKodReddedilir() {
        when(demirbasRepository.existsBySirketIdAndDemirbasKoduIgnoreCase(1L, "DM-1")).thenReturn(true);
        DemirbasDTO dto = DemirbasDTO.builder()
                .demirbasKodu("DM-1").ad("Makine").alisTarihi(LocalDate.of(2026, 1, 10))
                .maliyetBedeli(new BigDecimal("12000")).faydaliOmurYil(2).build();
        assertThrows(BusinessException.class, () -> service.olustur(dto, 1L, 7L, TUMU));
        verify(demirbasRepository, never()).save(any());
    }

    @Test
    void planOnizleme_satirlariOnizlemeOlarakDoner() {
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(demirbas(1L, "AKTIF", "NORMAL", false)));
        List<DemirbasAmortismanDTO> plan = service.planOnizleme(1L, 1L, TUMU);
        assertEquals(24, plan.size());
        assertTrue(plan.get(0).getOnizleme());
        assertEquals(2026, plan.get(0).getYil());
        assertEquals(1, plan.get(0).getAy());
    }

    @Test
    void donemIsle_idempotentVeFisUretir() {
        Demirbas d = demirbas(1L, "AKTIF", "NORMAL", false);
        when(demirbasRepository.aktiflerBySirketIdAndAlisTarihiBefore(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(d));
        when(amortismanRepository.existsByDemirbasIdAndYilAndAy(1L, 2026, 1)).thenReturn(false);
        when(otomatikMuhasebeService.demirbasAmortismanIsle(eq(1L), eq(1L), eq(2026), eq(1),
                any(BigDecimal.class), any(LocalDate.class), anyString())).thenReturn(77L);
        when(demirbasRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(amortismanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DemirbasIslemSonucDTO sonuc = service.donemIsle(1L, 2026, 1, 7L, TUMU);

        assertEquals(1, sonuc.getIslenenAdet());
        assertEquals(0, sonuc.getAtlananAdet());
        assertEquals(0, sonuc.getToplamTutar().compareTo(new BigDecimal("500.00")));
        assertEquals(77L, sonuc.getFisId());
        ArgumentCaptor<DemirbasAmortisman> captor = ArgumentCaptor.forClass(DemirbasAmortisman.class);
        verify(amortismanRepository).save(captor.capture());
        assertEquals(1L, captor.getValue().getDemirbasId());
        assertEquals(2026, captor.getValue().getYil());
        assertEquals(1, captor.getValue().getAy());
        assertEquals(77L, captor.getValue().getFisId());
        assertEquals(0, d.getBirikmisAmortisman().compareTo(new BigDecimal("500.00")));
    }

    @Test
    void donemIsle_ikinciKezAtlar() {
        Demirbas d = demirbas(1L, "AKTIF", "NORMAL", false);
        when(demirbasRepository.aktiflerBySirketIdAndAlisTarihiBefore(eq(1L), any(LocalDate.class)))
                .thenReturn(List.of(d));
        when(amortismanRepository.existsByDemirbasIdAndYilAndAy(1L, 2026, 1)).thenReturn(true);

        DemirbasIslemSonucDTO sonuc = service.donemIsle(1L, 2026, 1, 7L, TUMU);

        assertEquals(0, sonuc.getIslenenAdet());
        assertEquals(1, sonuc.getAtlananAdet());
        verify(otomatikMuhasebeService, never()).demirbasAmortismanIsle(any(), any(), anyInt(), anyInt(), any(), any(), any());
        verify(amortismanRepository, never()).save(any());
    }

    @Test
    void satisYap_durumVeFisGuncellenir() {
        Demirbas d = demirbas(1L, "AKTIF", "NORMAL", false);
        d.setBirikmisAmortisman(new BigDecimal("2000.00"));
        d.setNetDefterDegeri(new BigDecimal("10000.00"));
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(d));
        when(demirbasRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DemirbasDTO sonuc = service.satisYap(1L, DemirbasCikisIstek.builder()
                .tarih(LocalDate.of(2026, 6, 1)).bedel(new BigDecimal("9000")).iskarta(false).build(),
                1L, 7L, TUMU);

        assertEquals("SATILDI", sonuc.getDurum());
        assertEquals(0, sonuc.getCikisBedeli().compareTo(new BigDecimal("9000.00")));
        verify(otomatikMuhasebeService).demirbasCikisIsle(d);
    }

    @Test
    void satisYap_zatenCikmisVarlikReddedilir() {
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(demirbas(1L, "SATILDI", "NORMAL", false)));
        assertThrows(BusinessException.class, () -> service.satisYap(1L,
                DemirbasCikisIstek.builder().build(), 1L, 7L, TUMU));
    }

    @Test
    void guncelle_amortismanKaydiVarsaFinansalAlanlariKilitler() {
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(demirbas(1L, "AKTIF", "NORMAL", false)));
        when(amortismanRepository.countByDemirbasId(1L)).thenReturn(2L);
        DemirbasDTO dto = DemirbasDTO.builder().maliyetBedeli(new BigDecimal("15000")).build();
        assertThrows(BusinessException.class, () -> service.guncelle(1L, dto, 1L, TUMU));
    }

    @Test
    void sil_amortismanKaydiVarsaReddeder() {
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(demirbas(1L, "AKTIF", "NORMAL", false)));
        when(amortismanRepository.countByDemirbasId(1L)).thenReturn(1L);
        assertThrows(BusinessException.class, () -> service.sil(1L, 1L, TUMU));
        verify(demirbasRepository, never()).delete(any());
    }

    @Test
    void sil_kayitYoksaAlisFisiniIptalEder() {
        Demirbas d = demirbas(1L, "AKTIF", "NORMAL", false);
        when(demirbasRepository.findById(1L)).thenReturn(Optional.of(d));
        when(amortismanRepository.countByDemirbasId(1L)).thenReturn(0L);

        service.sil(1L, 1L, TUMU);

        verify(otomatikMuhasebeService).kaynakFisIptal(1L, OtomatikMuhasebeService.KAYNAK_DEMIRBAS_ALIS, 1L);
        verify(demirbasRepository).delete(d);
    }

    @Test
    void excel_exportCagirilir() {
        when(demirbasRepository.findBySirketIdOrderByAlisTarihiDescIdDesc(1L))
                .thenReturn(List.of(demirbas(1L, "AKTIF", "NORMAL", false)));
        when(excelExportService.export(eq("Demirbaslar"), any(String[].class), anyList()))
                .thenReturn(new byte[]{1, 2, 3});
        byte[] xlsx = service.excel(1L, TUMU);
        assertArrayEquals(new byte[]{1, 2, 3}, xlsx);
    }
}
