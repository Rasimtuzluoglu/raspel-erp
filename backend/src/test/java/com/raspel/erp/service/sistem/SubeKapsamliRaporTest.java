package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.DashboardOzetDTO;
import com.raspel.erp.dto.sistem.RaporDTO;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.IadeKalemRepository;
import com.raspel.erp.repository.ticaret.IadeRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.service.sube.SubeErisimService;
import com.raspel.erp.service.sube.SubeKapsamYardimcisi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubeKapsamliRaporTest {

    @Mock private FaturaRepository faturaRepository;
    @Mock private FaturaKalemRepository faturaKalemRepository;
    @Mock private IadeRepository iadeRepository;
    @Mock private IadeKalemRepository iadeKalemRepository;
    @Mock private KasaRepository kasaRepository;
    @Mock private MasrafRepository masrafRepository;
    @Mock private HareketRepository hareketRepository;
    @Mock private SirketRepository sirketRepository;
    @InjectMocks private DashboardService dashboardService;
    @InjectMocks private RaporService raporService;

    @AfterEach
    void tearDown() {
        SubeKapsamYardimcisi.temizle();
    }

    private Fatura fatura(long id, Long subeId, String tutar, String maliyet, String kdv) {
        Fatura f = new Fatura();
        f.setId(id); f.setSirketId(1L); f.setSubeId(subeId);
        f.setFaturaNumarasi("F" + id); f.setTarih(LocalDate.now());
        f.setTur(Fatura.FaturaTur.SATIS); f.setDurum(Fatura.FaturaDurum.KESILDI);
        f.setGenelToplam(new BigDecimal(tutar)); f.setAraToplam(new BigDecimal(tutar));
        f.setKdv(new BigDecimal(kdv)); f.setKalanTutar(BigDecimal.ZERO);
        FaturaKalem k = new FaturaKalem();
        k.setStokId(50L + id); k.setAdet(BigDecimal.ONE);
        k.setTutar(new BigDecimal(tutar));
        if (maliyet != null) k.setBirimMaliyet(new BigDecimal(maliyet));
        f.setKalemler(List.of(k));
        return f;
    }

    @Test
    void dashboardOzeti_subeKapsamiUygularVeSirketGeneliBakiyeleriGizler() {
        SubeKapsamYardimcisi.baslat(new SubeErisimService.Kapsam(true, List.of(2L), 2L));
        Fatura sube2 = fatura(1, 2L, "1000", "400", "0");
        Fatura sube3 = fatura(2, 3L, "9999", "100", "0");
        when(faturaRepository.findBySirketIdAndTarihBetweenKalemli(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(sube2, sube3));
        when(faturaRepository.basliklariGetir(1L)).thenReturn(List.of(sube2, sube3));
        when(iadeRepository.findBySirketIdAndTarihBetween(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        when(hareketRepository.findBySirketIdAndHareketTarihiBetweenOrderByHareketTarihiAsc(eq(1L), any(), any()))
                .thenReturn(List.of());
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(
                Kasa.builder().id(1L).sirketId(1L).subeId(2L).bakiye(new BigDecimal("500")).build(),
                Kasa.builder().id(2L).sirketId(1L).subeId(3L).bakiye(new BigDecimal("9000")).build()));
        when(masrafRepository.findBySirketIdAndTarihBetween(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        when(sirketRepository.findById(1L)).thenReturn(java.util.Optional.empty());

        DashboardOzetDTO ozet = dashboardService.ozetGetir(1L, 9L, "Ali", "USER", "BU_AY");

        assertEquals(0, ozet.getKpi().getCiro().getDeger().compareTo(new BigDecimal("1000")));
        assertEquals(0, ozet.getKpi().getKar().getDeger().compareTo(new BigDecimal("600")));
        // Sirket geneli cari/banka bakiyeleri gizlenir.
        assertEquals(0, ozet.getKpi().getNetCari().getDeger().compareTo(BigDecimal.ZERO));
        assertEquals(0, ozet.getKpi().getLikidite().getBanka().compareTo(BigDecimal.ZERO));
        assertEquals(0, ozet.getKpi().getLikidite().getKasa().compareTo(new BigDecimal("500")));
        assertNull(ozet.getKpi().getCiro().getHedef());
    }

    @Test
    void kdvRaporu_subeKapsamiDisindakiFaturalariHaricTutar() {
        SubeKapsamYardimcisi.baslat(new SubeErisimService.Kapsam(true, List.of(2L), 2L));
        Fatura sube2 = fatura(1, 2L, "1000", "400", "200");
        Fatura sube3 = fatura(2, 3L, "9999", "100", "1800");
        when(faturaRepository.basliklariTarihAraligindaGetir(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(sube2, sube3));
        when(iadeRepository.findBySirketIdAndTurAndDurumAndTarihBetween(eq(1L), any(), any(), any(), any()))
                .thenReturn(List.of());

        RaporDTO.KdvRaporDTO rapor = raporService.kdvRaporu(LocalDate.now().minusDays(5), LocalDate.now(), 1L);

        assertEquals(0, rapor.getToplamKdvCikis().compareTo(new BigDecimal("200")));
        assertEquals(0, rapor.getToplamKdvGiris().compareTo(BigDecimal.ZERO));
    }

    @Test
    void stokDegerleme_subeKapsamliKullanicidaSirketGeneliDegerGizlenir() {
        SubeKapsamYardimcisi.baslat(new SubeErisimService.Kapsam(true, List.of(2L), 2L));
        var sonuc = raporService.stokDegerleme(1L);
        assertEquals(0, sonuc.getKalemSayisi());
        assertTrue(sonuc.getSatirlar().isEmpty());
        assertEquals(0, sonuc.getToplamOrtalamaDeger().compareTo(BigDecimal.ZERO));
    }

    @Test
    void kapsamYardimcisi_kisitliKapsamdaSubeFiltresiDondurur() {
        assertNull(SubeKapsamYardimcisi.subeIdFiltresi());
        SubeKapsamYardimcisi.baslat(new SubeErisimService.Kapsam(true, List.of(2L, 3L), 3L));
        assertEquals(java.util.Set.of(3L), SubeKapsamYardimcisi.subeIdFiltresi());
        SubeKapsamYardimcisi.baslat(new SubeErisimService.Kapsam(false, null, 3L));
        assertNull(SubeKapsamYardimcisi.subeIdFiltresi());
        assertFalse(SubeKapsamYardimcisi.kisitli());
    }
}
