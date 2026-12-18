package com.raspel.erp.service.envanter;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.envanter.StokSayimDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokBarkod;
import com.raspel.erp.entity.envanter.StokSayim;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokSayimRepository;
import com.raspel.erp.service.sistem.BildirimService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StokSayimServiceTest {

    @Mock private StokSayimRepository stokSayimRepository;
    @Mock private StokRepository stokRepository;
    @Mock private com.raspel.erp.repository.envanter.StokHareketRepository stokHareketRepository;
    @Mock private com.raspel.erp.repository.envanter.StokBarkodRepository stokBarkodRepository;
    @Mock private TenantChecker tenantChecker;
    @Mock private CacheYardimci cacheYardimci;
    @Mock private BildirimService bildirimService;
    @Mock private com.raspel.erp.service.sube.DepoStokService depoStokService;
    @Mock private com.raspel.erp.service.envanter.MaliyetService maliyetService;
    @Mock private com.raspel.erp.service.sistem.DonemService donemService;
    @Mock private com.raspel.erp.repository.sube.DepoRepository depoRepository;
    @InjectMocks private StokSayimService stokSayimService;

    @Test
    void filtreliGetir_sayfaliDonerVeDTOyaMapEder() {
        Stok stok = Stok.builder().id(10L).ad("Masa").build();
        StokSayim sayim = StokSayim.builder()
                .id(1L).stok(stok).sirketId(1L)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.ONE)
                .fark(BigDecimal.valueOf(-9)).durum("TASLAK")
                .build();
        Pageable pageable = PageRequest.of(0, 25);
        when(stokSayimRepository.filtreliGetir(eq(1L), any(), eq("TASLAK"), any(), any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(sayim)));

        var sonuc = stokSayimService.filtreliGetir(1L, "ma", "TASLAK", null, null, pageable);

        assertEquals(1, sonuc.getTotalElements());
        assertEquals("Masa", sonuc.getContent().get(0).getStokAdi());
        assertEquals("TASLAK", sonuc.getContent().get(0).getDurum());
    }

    @Test
    void ozet_sayimlariToplar() {
        when(stokSayimRepository.countBySirketId(1L)).thenReturn(5L);
        when(stokSayimRepository.countBySirketIdAndDurum(1L, "TASLAK")).thenReturn(2L);
        when(stokSayimRepository.countBySirketIdAndDurum(1L, "TAMAMLANDI")).thenReturn(2L);
        when(stokSayimRepository.countBySirketIdAndDurum(1L, "IPTAL")).thenReturn(1L);
        when(stokSayimRepository.countFarkliTamamlanan(1L)).thenReturn(1L);
        when(stokSayimRepository.countBySirketIdAndTarih(eq(1L), any())).thenReturn(3L);

        var sonuc = stokSayimService.ozet(1L);

        assertEquals(5L, sonuc.getToplam());
        assertEquals(2L, sonuc.getTaslak());
        assertEquals(2L, sonuc.getTamamlanan());
        assertEquals(1L, sonuc.getFarkli());
        assertEquals(3L, sonuc.getBugun());
    }

    @Test
    void olustur_farkiSunucudaHesaplarVeTaslakBaslatir() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.TEN).build();
        when(stokRepository.findById(10L)).thenReturn(Optional.of(stok));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StokSayimDTO dto = StokSayimDTO.builder()
                .tarih(LocalDate.of(2026, 10, 1)).stokId(10L)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.valueOf(7))
                .fark(BigDecimal.valueOf(999))
                .durum("TAMAMLANDI")
                .build();

        StokSayimDTO sonuc = stokSayimService.olustur(dto, 1L);

        assertEquals(0, sonuc.getFark().compareTo(BigDecimal.valueOf(-3)));
        assertEquals("TASLAK", sonuc.getDurum());
    }

    @Test
    void olustur_negatifSayilanReddedilir() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.TEN).build();
        when(stokRepository.findById(10L)).thenReturn(Optional.of(stok));
        StokSayimDTO dto = StokSayimDTO.builder()
                .tarih(LocalDate.now()).stokId(10L)
                .sayilanMiktar(BigDecimal.valueOf(-1))
                .build();

        assertThrows(BusinessException.class, () -> stokSayimService.olustur(dto, 1L));
        verify(stokSayimRepository, never()).save(any());
    }

    @Test
    void guncelle_tamamlanmisSayimReddedilir() {
        StokSayim sayim = StokSayim.builder().id(1L).sirketId(1L).durum("TAMAMLANDI").build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));

        assertThrows(BusinessException.class, () ->
                stokSayimService.guncelle(1L, StokSayimDTO.builder().sayilanMiktar(BigDecimal.ONE).build()));
        verify(stokSayimRepository, never()).save(any());
    }

    @Test
    void tara_ayniGunTaslakSayimaEkler() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.TEN).build();
        when(stokRepository.findBySirketIdAndBarkod(1L, "123")).thenReturn(List.of(stok));
        StokSayim sayim = StokSayim.builder()
                .id(1L).stok(stok).sirketId(1L)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.ONE).durum("TASLAK")
                .build();
        when(stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdIsNullAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                eq(1L), eq(10L), eq("TASLAK"), any())).thenReturn(Optional.of(sayim));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var sonuc = stokSayimService.tara("123", BigDecimal.ONE, 1L);

        assertEquals(0, sonuc.getSayilanMiktar().compareTo(BigDecimal.valueOf(2)));
    }

    // ------------------------------------------------------------------
    // Dönem kilidi + stok hareketi belge tarihi
    // ------------------------------------------------------------------

    @Test
    void olustur_kilitliDonemdeReddedilir() {
        doThrow(new BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(eq(1L), any(LocalDate.class), anyString());

        StokSayimDTO dto = StokSayimDTO.builder()
                .tarih(LocalDate.of(2026, 10, 1)).stokId(10L)
                .sayilanMiktar(BigDecimal.ONE).build();

        assertThrows(BusinessException.class, () -> stokSayimService.olustur(dto, 1L));
        verify(stokSayimRepository, never()).save(any());
    }

    @Test
    void sil_kilitliDonemdeReddedilir() {
        StokSayim sayim = StokSayim.builder().id(1L).sirketId(1L).durum("TASLAK")
                .tarih(LocalDate.of(2026, 10, 1)).build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        doThrow(new BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(eq(1L), any(LocalDate.class), anyString());

        assertThrows(BusinessException.class, () -> stokSayimService.sil(1L));
        verify(stokSayimRepository, never()).deleteById(any());
    }

    @Test
    void durumGuncelle_kilitliDonemdeReddedilir() {
        StokSayim sayim = StokSayim.builder().id(1L).sirketId(1L).durum("TASLAK")
                .tarih(LocalDate.of(2026, 10, 1)).build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        doThrow(new BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(eq(1L), any(LocalDate.class), anyString());

        assertThrows(BusinessException.class, () -> stokSayimService.durumGuncelle(1L, "TAMAMLANDI"));
        verify(stokRepository, never()).findByIdForUpdate(any());
        verify(stokSayimRepository, never()).save(any());
    }

    @Test
    void durumGuncelle_stokHareketiBelgeTarihiyleYazilir() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.TEN).build();
        LocalDate belgeTarihi = LocalDate.of(2026, 10, 1);
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L)
                .tarih(belgeTarihi)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.valueOf(7))
                .durum("TASLAK").build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        when(stokRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(stok));
        when(depoStokService.coz(null, 1L)).thenReturn(2L);
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        stokSayimService.durumGuncelle(1L, "TAMAMLANDI");

        org.mockito.ArgumentCaptor<com.raspel.erp.entity.envanter.StokHareket> captor =
                org.mockito.ArgumentCaptor.forClass(com.raspel.erp.entity.envanter.StokHareket.class);
        verify(stokHareketRepository).save(captor.capture());
        assertEquals(belgeTarihi, captor.getValue().getHareketTarihi(),
                "Sayım hareketi bugün değil sayım tarihiyle yazılmalı");
    }

    @Test
    void olustur_depoSeciliyseBeklenenDepoMiktaridir() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.valueOf(100)).sirketId(1L).build();
        com.raspel.erp.entity.sube.Depo depo = com.raspel.erp.entity.sube.Depo.builder()
                .id(2L).ad("Depo").sirketId(1L).build();
        when(stokRepository.findById(10L)).thenReturn(Optional.of(stok));
        when(depoRepository.findById(2L)).thenReturn(Optional.of(depo));
        when(depoStokService.miktarKilitle(2L, 10L)).thenReturn(BigDecimal.valueOf(7));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        StokSayimDTO dto = StokSayimDTO.builder()
                .tarih(LocalDate.of(2026, 10, 1)).stokId(10L).depoId(2L)
                .sayilanMiktar(BigDecimal.valueOf(6))
                .build();

        StokSayimDTO sonuc = stokSayimService.olustur(dto, 1L);

        assertEquals(2L, sonuc.getDepoId());
        assertEquals(0, sonuc.getBeklenenMiktar().compareTo(BigDecimal.valueOf(7)),
                "Depo sayımında beklenen, depodaki miktar olmalı (toplam 100 değil)");
        assertEquals(0, sonuc.getFark().compareTo(BigDecimal.valueOf(-1)));
    }

    @Test
    void durumGuncelle_depoSayimiDepoVeToplamiGunceller() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.valueOf(100)).sirketId(1L).build();
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L).depoId(2L)
                .tarih(LocalDate.now())
                .beklenenMiktar(BigDecimal.valueOf(7)).sayilanMiktar(BigDecimal.valueOf(6))
                .durum("TASLAK").build();
        com.raspel.erp.entity.sube.Depo depo = com.raspel.erp.entity.sube.Depo.builder()
                .id(2L).ad("Depo").sirketId(1L).build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        when(stokRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(stok));
        when(depoRepository.findById(2L)).thenReturn(Optional.of(depo));
        when(depoStokService.miktarKilitle(2L, 10L)).thenReturn(BigDecimal.valueOf(7));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        stokSayimService.durumGuncelle(1L, "TAMAMLANDI");

        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(99)),
                "Toplam stok yalnızca depo farkı kadar değişmeli");
        verify(depoStokService).guncelle(2L, 10L, BigDecimal.valueOf(-1));
        org.mockito.ArgumentCaptor<com.raspel.erp.entity.envanter.StokHareket> captor =
                org.mockito.ArgumentCaptor.forClass(com.raspel.erp.entity.envanter.StokHareket.class);
        verify(stokHareketRepository).save(captor.capture());
        assertEquals(2L, captor.getValue().getDepoId());
        assertEquals("CIKIS", captor.getValue().getTur());
    }

    @Test
    void durumGuncelle_depoSayimiIptalToplamiGeriAlir() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.valueOf(99)).sirketId(1L).build();
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L).depoId(2L)
                .tarih(LocalDate.now()).fark(BigDecimal.valueOf(-1))
                .beklenenMiktar(BigDecimal.valueOf(7)).sayilanMiktar(BigDecimal.valueOf(6))
                .durum("TAMAMLANDI").build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        when(stokRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(stok));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        stokSayimService.durumGuncelle(1L, "IPTAL");

        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(100)));
        verify(depoStokService).guncelle(2L, 10L, BigDecimal.ONE);
    }

    @Test
    void guncelle_depoTemizleninceBeklenenToplamaDoner() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.valueOf(50)).sirketId(1L).build();
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L).depoId(2L)
                .tarih(LocalDate.now()).beklenenMiktar(BigDecimal.valueOf(20))
                .sayilanMiktar(BigDecimal.valueOf(18)).durum("TASLAK").build();
        when(stokSayimRepository.findById(1L)).thenReturn(Optional.of(sayim));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StokSayimDTO dto = StokSayimDTO.builder().sayilanMiktar(BigDecimal.valueOf(18)).build();
        StokSayimDTO sonuc = stokSayimService.guncelle(1L, dto);

        assertNull(sonuc.getDepoId());
        assertEquals(0, sonuc.getBeklenenMiktar().compareTo(BigDecimal.valueOf(50)),
                "Depo temizlenince beklenen toplam stoğa dönmeli");
        assertEquals(0, sonuc.getFark().compareTo(BigDecimal.valueOf(-32)));
    }

    // ---------- IS PAKETI 2: depo bazli tarama, ek barkod, terazi ----------

    @Test
    void tara_depoSeciliyseDepoBazliTaslakOlusturur() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.valueOf(100)).sirketId(1L).build();
        com.raspel.erp.entity.sube.Depo depo = com.raspel.erp.entity.sube.Depo.builder()
                .id(2L).ad("Depo").sirketId(1L).build();
        when(stokRepository.findBySirketIdAndBarkod(1L, "123")).thenReturn(List.of(stok));
        when(depoRepository.findById(2L)).thenReturn(Optional.of(depo));
        when(depoStokService.miktarKilitle(2L, 10L)).thenReturn(BigDecimal.valueOf(7));
        when(stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                eq(1L), eq(10L), eq(2L), eq("TASLAK"), any())).thenReturn(Optional.empty());
        when(stokSayimRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StokSayimDTO sonuc = stokSayimService.tara("123", BigDecimal.ONE, 2L, 1L);

        assertEquals(2L, sonuc.getDepoId());
        assertEquals(0, sonuc.getBeklenenMiktar().compareTo(BigDecimal.valueOf(7)));
        assertEquals(0, sonuc.getSayilanMiktar().compareTo(BigDecimal.ONE));
    }

    @Test
    void tara_ekBarkoddanStokBulur() {
        Stok stok = Stok.builder().id(10L).ad("Masa").miktar(BigDecimal.TEN).sirketId(1L).build();
        when(stokRepository.findBySirketIdAndBarkod(1L, "EK-9")).thenReturn(List.of());
        when(stokBarkodRepository.findBySirketIdAndBarkod(1L, "EK-9"))
                .thenReturn(Optional.of(StokBarkod.builder().id(5L).stokId(10L).barkod("EK-9").build()));
        when(stokRepository.findById(10L)).thenReturn(Optional.of(stok));
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.ONE).durum("TASLAK").build();
        when(stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdIsNullAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                eq(1L), eq(10L), eq("TASLAK"), any())).thenReturn(Optional.of(sayim));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StokSayimDTO sonuc = stokSayimService.tara("EK-9", BigDecimal.ONE, 1L);

        assertEquals(0, sonuc.getSayilanMiktar().compareTo(BigDecimal.valueOf(2)));
    }

    @Test
    void tara_teraziAgirlikBarkoduKgOlarakEklenir() {
        Stok stok = Stok.builder().id(10L).ad("Kirmizi Et").miktar(BigDecimal.TEN).sirketId(1L)
                .pluKodu("42").teraziTipi("AGIRLIK").build();
        String kod = com.raspel.erp.util.TeraziBarkoduUtil.uret("42", 1250);
        when(stokRepository.findBySirketIdAndBarkod(1L, kod)).thenReturn(List.of());
        when(stokRepository.findBySirketIdAndStokKodu(1L, kod)).thenReturn(Optional.empty());
        when(stokRepository.findBySirketIdAndPluKodu(1L, "42")).thenReturn(Optional.of(stok));
        StokSayim sayim = StokSayim.builder().id(1L).stok(stok).sirketId(1L)
                .beklenenMiktar(BigDecimal.TEN).sayilanMiktar(BigDecimal.ZERO).durum("TASLAK").build();
        when(stokSayimRepository.findFirstBySirketIdAndStokIdAndDepoIdIsNullAndDurumAndTarihOrderByOlusturmaTarihiDesc(
                eq(1L), eq(10L), eq("TASLAK"), any())).thenReturn(Optional.of(sayim));
        when(stokSayimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StokSayimDTO sonuc = stokSayimService.tara(kod, null, 1L);

        assertEquals(Boolean.TRUE, sonuc.getTerazi());
        assertEquals("42", sonuc.getPluKodu());
        assertEquals(0, sonuc.getSayilanMiktar().compareTo(new BigDecimal("1.25")));
        assertEquals(0, sonuc.getFark().compareTo(new BigDecimal("-8.75")));
    }
}
