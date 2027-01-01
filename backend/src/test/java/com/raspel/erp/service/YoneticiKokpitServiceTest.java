package com.raspel.erp.service;

import com.raspel.erp.dto.sistem.SirketHedefDTO;
import com.raspel.erp.dto.sistem.YoneticiKokpitDTO;
import com.raspel.erp.entity.sistem.SirketHedef;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.SirketHedefRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.KarAnalizOzetProjeksiyon;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.service.sistem.YoneticiKokpitService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class YoneticiKokpitServiceTest {

    @Mock private SirketHedefRepository sirketHedefRepository;
    @Mock private FaturaRepository faturaRepository;
    @Mock private FaturaKalemRepository faturaKalemRepository;
    @Mock private MasrafRepository masrafRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private KasaRepository kasaRepository;
    @Mock private BankaRepository bankaRepository;
    @Mock private com.raspel.erp.repository.envanter.StokRepository stokRepository;
    @Mock private com.raspel.erp.config.CacheYardimci cacheYardimci;
    @InjectMocks private YoneticiKokpitService kokpitService;

    @Test
    void shouldGetKokpitVerileri() {
        SirketHedef hedef = SirketHedef.builder()
                .sirketId(1L)
                .yil(2026)
                .ay(8)
                .hedefCiro(BigDecimal.valueOf(100000))
                .hedefKar(BigDecimal.valueOf(30000))
                .build();

        when(sirketHedefRepository.findBySirketIdAndYilAndAy(eq(1L), eq(2026), eq(8)))
                .thenReturn(Optional.of(hedef));
        when(masrafRepository.findBySirketIdAndTarihBetween(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(
                com.raspel.erp.entity.finans.Kasa.builder().bakiye(BigDecimal.valueOf(15000)).build()
        ));
        when(bankaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(
                com.raspel.erp.entity.finans.Banka.builder().bakiye(BigDecimal.valueOf(85000)).build()
        ));
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(BigDecimal.valueOf(50000));
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(BigDecimal.valueOf(-20000));
        when(faturaRepository.findVadesiGecen(eq(1L), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());
        when(faturaKalemRepository.karAnaliziOzet(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(karOzeti(BigDecimal.ZERO, BigDecimal.ZERO));

        YoneticiKokpitDTO result = kokpitService.getKokpitVerileri(1L, 2026, 8);

        assertNotNull(result);
        assertEquals(BigDecimal.valueOf(100000), result.getHedefCiro());
        assertEquals(BigDecimal.valueOf(100000), result.getKasaBankaToplam());
        assertEquals(BigDecimal.valueOf(20000), result.getToplamAlacak(),
                "Negatif bakiyeler (cari bize borclu) alacak olarak toplanmali");
        assertEquals(BigDecimal.valueOf(50000), result.getToplamBorc(),
                "Pozitif bakiyeler (biz cariye borcluyuz) borc olarak toplanmali");
        assertEquals(31, result.getGunlukCiroTrendi().size());
    }

    @Test
    void karVeMarjKalemMaliyetindenHesaplanir_alisFaturalariGiderSayilmaz() {
        // Anasayfa (DashboardService) ile aynı kaynak: kalem cirosu − kalem maliyeti − masraf.
        // Eski hatalı formül ALIS faturalarını gider sayıyordu; bu test onu engeller.
        when(sirketHedefRepository.findBySirketIdAndYilAndAy(1L, 2026, 8)).thenReturn(Optional.empty());
        when(faturaKalemRepository.karAnaliziOzet(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(karOzeti(new BigDecimal("10000"), new BigDecimal("6000")));
        when(masrafRepository.findBySirketIdAndTarihBetween(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(com.raspel.erp.entity.finans.Masraf.builder().tutar(new BigDecimal("1000")).build()));
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(Collections.emptyList());
        when(bankaRepository.findBySirketIdOrderByAd(1L)).thenReturn(Collections.emptyList());
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(BigDecimal.ZERO);
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(BigDecimal.ZERO);
        when(faturaRepository.findVadesiGecen(eq(1L), any(), any(), any(), any())).thenReturn(Collections.emptyList());

        YoneticiKokpitDTO sonuc = kokpitService.getKokpitVerileri(1L, 2026, 8);

        assertEquals(0, sonuc.getGerceklesenCiro().compareTo(new BigDecimal("10000")));
        // toplamAlisMaliyeti alanı artık satılan malın maliyetini (COGS) taşır.
        assertEquals(0, sonuc.getToplamAlisMaliyeti().compareTo(new BigDecimal("6000")));
        assertEquals(0, sonuc.getGerceklesenKar().compareTo(new BigDecimal("3000")));
        assertEquals(0, sonuc.getNetKarMarji().compareTo(new BigDecimal("30.0")));
    }

    @Test
    void topluMusteriUrunVeGunlukCiroProjeksiyonlariKullanilir() {
        when(sirketHedefRepository.findBySirketIdAndYilAndAy(1L, 2026, 8)).thenReturn(Optional.empty());
        when(faturaKalemRepository.karAnaliziOzet(eq(1L), any(), any(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(karOzeti(new BigDecimal("5000"), new BigDecimal("3000")));
        when(faturaRepository.countSatisFaturalari(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(7L);
        when(faturaRepository.topMusteriler(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class), any()))
                .thenReturn(List.of(new com.raspel.erp.repository.ticaret.TopMusteriSatisProjeksiyon() {
                    @Override public Long getCariId() { return 11L; }
                    @Override public String getUnvan() { return "Musteri A"; }
                    @Override public BigDecimal getToplamCiro() { return new BigDecimal("4200"); }
                    @Override public Long getFaturaSayisi() { return 3L; }
                }));
        when(faturaKalemRepository.topSatilanUrunler(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class), any()))
                .thenReturn(List.of(new com.raspel.erp.repository.ticaret.TopUrunSatisProjeksiyon() {
                    @Override public Long getStokId() { return 21L; }
                    @Override public String getStokKodu() { return "STK-21"; }
                    @Override public String getStokAdi() { return "Urun X"; }
                    @Override public String getAciklama() { return "aciklama"; }
                    @Override public BigDecimal getSatisMiktari() { return BigDecimal.valueOf(4); }
                    @Override public BigDecimal getToplamCiro() { return new BigDecimal("1200"); }
                }));
        when(faturaRepository.gunlukSatisCirosu(eq(1L), eq(Fatura.FaturaTur.SATIS),
                eq(Fatura.FaturaDurum.KESILDI), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(new com.raspel.erp.repository.ticaret.GunlukSatisProjeksiyon() {
                    @Override public Integer getGun() { return 10; }
                    @Override public BigDecimal getCiro() { return new BigDecimal("900"); }
                }));
        when(masrafRepository.findBySirketIdAndTarihBetween(eq(1L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(Collections.emptyList());
        when(bankaRepository.findBySirketIdOrderByAd(1L)).thenReturn(Collections.emptyList());
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(BigDecimal.ZERO);
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(BigDecimal.ZERO);
        when(faturaRepository.findVadesiGecen(eq(1L), any(), any(), any(), any()))
                .thenReturn(Collections.emptyList());

        YoneticiKokpitDTO sonuc = kokpitService.getKokpitVerileri(1L, 2026, 8);

        assertEquals(7, sonuc.getToplamSatisAdedi());
        assertEquals(1, sonuc.getTopMusteriler().size());
        assertEquals("Musteri A", sonuc.getTopMusteriler().get(0).getUnvan());
        assertEquals(3, sonuc.getTopMusteriler().get(0).getFaturaSayisi());
        assertEquals(1, sonuc.getTopUrunler().size());
        assertEquals("STK-21", sonuc.getTopUrunler().get(0).getStokKodu());
        assertEquals(0, sonuc.getTopUrunler().get(0).getSatisMiktari().compareTo(BigDecimal.valueOf(4)));
        assertEquals(0, sonuc.getGunlukCiroTrendi().get(9).getCiro().compareTo(new BigDecimal("900")),
                "10. gun (index 9) 900 olmali");
        assertEquals(BigDecimal.ZERO, sonuc.getGunlukCiroTrendi().get(0).getCiro());
    }

    private KarAnalizOzetProjeksiyon karOzeti(BigDecimal ciro, BigDecimal maliyet) {
        return new KarAnalizOzetProjeksiyon() {
            @Override public BigDecimal getCiro() { return ciro; }
            @Override public BigDecimal getMaliyet() { return maliyet; }
        };
    }

    @Test
    void shouldSaveHedef() {
        when(sirketHedefRepository.findBySirketIdAndYilAndAy(1L, 2026, 8))
                .thenReturn(Optional.empty());
        when(sirketHedefRepository.save(any(SirketHedef.class))).thenAnswer(inv -> {
            SirketHedef h = inv.getArgument(0);
            h.setId(10L);
            return h;
        });

        SirketHedefDTO dto = SirketHedefDTO.builder()
                .yil(2026)
                .ay(8)
                .hedefCiro(BigDecimal.valueOf(500000))
                .hedefKar(BigDecimal.valueOf(150000))
                .build();

        SirketHedefDTO result = kokpitService.hedefKaydet(dto, 1L);

        assertNotNull(result);
        assertEquals(BigDecimal.valueOf(500000), result.getHedefCiro());
        verify(sirketHedefRepository).save(any(SirketHedef.class));
    }
}
