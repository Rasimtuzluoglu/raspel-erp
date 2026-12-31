package com.raspel.erp.service;

import com.raspel.erp.dto.finans.HareketDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DashboardYayinService;
import com.raspel.erp.service.finans.CariHesapService;
import com.raspel.erp.service.finans.HareketService;

@ExtendWith(MockitoExtension.class)
class HareketServiceTest {

    @Mock private HareketRepository hareketRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private CariHesapService cariHesapService;
    @Mock private BildirimService bildirimService;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.service.sistem.AuditLogService auditLogService;
    @Mock private com.raspel.erp.config.CacheYardimci cacheYardimci;
    @Mock private TenantChecker tenantChecker;
    @Mock private com.raspel.erp.service.sistem.DonemService donemService;
    @Mock private DashboardYayinService dashboardYayinService;
    @Mock private com.raspel.erp.repository.finans.KasaRepository kasaRepository;
    @Mock private com.raspel.erp.repository.finans.KasaHareketRepository kasaHareketRepository;
    @Mock private com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    @Mock private com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    @Mock private com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi;
    @InjectMocks private HareketService hareketService;

    private CariHesap createCariHesap() {
        CariHesap c = new CariHesap();
        c.setId(1L);
        c.setAd("Test Cari");
        c.setBakiye(BigDecimal.valueOf(1000));
        c.setOlusturmaTarihi(LocalDateTime.now());
        c.setGuncellemeTarihi(LocalDateTime.now());
        return c;
    }

    private Hareket createHareket(Long id) {
        CariHesap cari = createCariHesap();
        Hareket h = new Hareket();
        h.setId(id);
        h.setCariHesap(cari);
        h.setTur(Hareket.HareketTuru.TAHSILAT);
        h.setTutar(BigDecimal.valueOf(500));
        h.setHareketTarihi(LocalDate.now());
        h.setOlusturmaTarihi(LocalDateTime.now());
        return h;
    }

    @Test
    void cariHesapHareketleriGetir_returnsHareketler() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        when(hareketRepository.findByCariHesapId(eq(1L), any(Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(createHareket(1L))));
        var result = hareketService.cariHesapHareketleriGetir(1L);
        assertEquals(1, result.size());
    }

    @Test
    void hareketIptal_bakiyeyiTerslerVeKaydeder() {
        Hareket h = createHareket(1L);
        h.getCariHesap().setId(7L);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(h));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> inv.getArgument(0));

        var sonuc = hareketService.hareketIptal(1L);

        assertTrue(h.getIptal());
        assertNotNull(h.getIptalTarihi());
        assertEquals("TAHSILAT", sonuc.getTur());
        // TAHSILAT iptalinde bakiye -tutar kadar geri alınır.
        verify(cariHesapService).bakiyeGuncelle(eq(7L), eq(BigDecimal.valueOf(-500)));
        verify(hareketRepository).save(h);
    }

    @Test
    void hareketIptal_zatenIptalIseReddeder() {
        Hareket h = createHareket(1L);
        h.setIptal(true);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(h));

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketIptal(1L));
        verify(hareketRepository, never()).save(any(Hareket.class));
    }

    @Test
    void acilisKaydet_pozitifTutarTahsilatOlarakIslenir() {
        Hareket h = createHareket(1L);
        h.getCariHesap().setId(7L);
        when(cariHesapRepository.findById(7L)).thenReturn(Optional.of(h.getCariHesap()));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> {
            Hareket x = inv.getArgument(0);
            if (x.getId() == null) x.setId(50L);
            return x;
        });
        when(hareketRepository.findById(50L)).thenReturn(Optional.of(h));

        var dto = hareketService.acilisKaydet(7L, BigDecimal.valueOf(1000), LocalDate.now(), "Devir", 1L);

        assertEquals("TAHSILAT", dto.getTur());
        assertTrue(Boolean.TRUE.equals(dto.getAcilis()));
        // TAHSILAT: bakiye +tutar (biz cariye borçluyuz).
        verify(cariHesapService).bakiyeGuncelle(eq(7L), eq(BigDecimal.valueOf(1000)));
    }

    @Test
    void acilisKaydet_negatifTutarBorcOlarakIslenir() {
        Hareket h = createHareket(1L);
        h.getCariHesap().setId(7L);
        when(cariHesapRepository.findById(7L)).thenReturn(Optional.of(h.getCariHesap()));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> {
            Hareket x = inv.getArgument(0);
            if (x.getId() == null) x.setId(51L);
            return x;
        });
        when(hareketRepository.findById(51L)).thenReturn(Optional.of(h));

        var dto = hareketService.acilisKaydet(7L, BigDecimal.valueOf(-500), LocalDate.now(), null, 1L);

        assertEquals("BORC", dto.getTur());
        verify(cariHesapService).bakiyeGuncelle(eq(7L), eq(BigDecimal.valueOf(-500)));
    }

    @Test
    void acilisKaydet_sifirTutarReddedilir() {
        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.acilisKaydet(7L, BigDecimal.ZERO, LocalDate.now(), null, 1L));
    }

    @Test
    void cariHesapHareketleriGetir_throwsWhenCariNotFound() {
        when(cariHesapRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> hareketService.cariHesapHareketleriGetir(99L));
    }

    @Test
    void sonHareketleriGetir_returnsRecent() {
        when(hareketRepository.findBySirketIdOrderByHareketTarihiDescOlusturmaTarihiDesc(eq(1L), eq(PageRequest.of(0, 5))))
                .thenReturn(List.of(createHareket(1L)));
        var result = hareketService.sonHareketleriGetir(5, 1L);
        assertEquals(1, result.size());
    }

    @Test
    void hareketOlustur_creates() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        Hareket saved = createHareket(1L);
        saved.setTutar(BigDecimal.valueOf(1000));
        when(hareketRepository.save(any(Hareket.class))).thenReturn(saved);
        doNothing().when(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(1000));
        var result = hareketService.hareketOlustur(dto, 1L);
        assertEquals(Hareket.HareketTuru.TAHSILAT.name(), result.getTur());
        verify(dashboardYayinService).yayinla(eq(1L), eq("HAREKET"), contains("TAHSILAT"));
    }

    @Test
    void hareketOlustur_borclandirma_cariyiBorclandirir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("BORC")
                .tutar(BigDecimal.valueOf(750)).hareketTarihi(LocalDate.now())
                .aciklama("Kart faizi").build();
        Hareket saved = createHareket(1L);
        saved.setTur(Hareket.HareketTuru.BORC);
        saved.setTutar(BigDecimal.valueOf(750));
        when(hareketRepository.save(any(Hareket.class))).thenReturn(saved);
        doNothing().when(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(750).negate());

        var result = hareketService.hareketOlustur(dto, 1L);

        assertEquals(Hareket.HareketTuru.BORC.name(), result.getTur());
        // Borçlandırma cari bakiyesini negatife çeker (borç artar)
        verify(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(750).negate());
        // Borçlandırma faturaya bağlanmaz
        verify(faturaRepository, never()).save(any());
    }

    @Test
    void hareketOlustur_kilitliDonem_reddedilir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        doThrow(new com.raspel.erp.exception.BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(any(), any(), anyString());
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketOlustur(dto, 1L));
        verify(hareketRepository, never()).save(any());
    }

    @Test
    void hareketSil_kilitliDonem_reddedilir() {
        Hareket hareket = createHareket(1L);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(hareket));
        doThrow(new com.raspel.erp.exception.BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(any(), any(), anyString());

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketSil(1L));
        verify(hareketRepository, never()).deleteById(anyLong());
    }

    @Test
    void hareketOlustur_throwsWhenInvalidTur() {
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("INVALID").tutar(BigDecimal.valueOf(100)).build();
        assertThrows(RuntimeException.class, () -> hareketService.hareketOlustur(dto, 1L));
    }

    @Test
    void hareketOlustur_throwsWhenCariNotFound() {
        when(cariHesapRepository.findById(99L)).thenReturn(Optional.empty());
        HareketDTO dto = HareketDTO.builder().cariHesapId(99L).tur("TAHSILAT")
                .tutar(BigDecimal.valueOf(100)).build();
        assertThrows(RuntimeException.class, () -> hareketService.hareketOlustur(dto, 1L));
    }

    @Test
    void hareketOlustur_baskaSirketCarisineHareketEklenemez() {
        CariHesap cari = createCariHesap();
        cari.setSirketId(2L);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        doThrow(new com.raspel.erp.exception.ResourceNotFoundException("Cari Hesap bu sirkete ait degil"))
                .when(tenantChecker).check(2L, "Cari Hesap");
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT")
                .tutar(BigDecimal.valueOf(100)).build();
        assertThrows(RuntimeException.class, () -> hareketService.hareketOlustur(dto, 1L));
        verify(hareketRepository, never()).save(any());
    }

    @Test
    void hareketOlustur_faturaBaglantili_FaturaOdemeDurumuGuncellenir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Fatura fatura = new Fatura();
        fatura.setId(5L);
        fatura.setGenelToplam(BigDecimal.valueOf(10000));
        fatura.setOdenenTutar(BigDecimal.ZERO);
        fatura.setKalanTutar(BigDecimal.valueOf(10000));
        fatura.setOdemeDurumu("ODENMEDI");
        when(faturaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(fatura));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT").faturaId(5L)
                .tutar(BigDecimal.valueOf(4000)).hareketTarihi(LocalDate.now()).build();
        Hareket saved = createHareket(1L);
        saved.setFaturaId(5L);
        when(hareketRepository.save(any(Hareket.class))).thenReturn(saved);
        doNothing().when(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(4000));

        hareketService.hareketOlustur(dto, 1L);

        assertEquals(0, fatura.getOdenenTutar().compareTo(BigDecimal.valueOf(4000)));
        assertEquals(0, fatura.getKalanTutar().compareTo(BigDecimal.valueOf(6000)));
        assertEquals("KISMI_ODENDI", fatura.getOdemeDurumu());
        verify(faturaRepository).save(fatura);
    }

    @Test
    void hareketOlustur_faturaTutariniAsincaOdendiOlur() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Fatura fatura = new Fatura();
        fatura.setId(5L);
        fatura.setGenelToplam(BigDecimal.valueOf(10000));
        fatura.setOdenenTutar(BigDecimal.valueOf(6000));
        fatura.setKalanTutar(BigDecimal.valueOf(4000));
        fatura.setOdemeDurumu("KISMI_ODENDI");
        when(faturaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(fatura));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT").faturaId(5L)
                .tutar(BigDecimal.valueOf(4000)).hareketTarihi(LocalDate.now()).build();
        Hareket saved = createHareket(1L);
        saved.setFaturaId(5L);
        when(hareketRepository.save(any(Hareket.class))).thenReturn(saved);
        doNothing().when(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(4000));

        hareketService.hareketOlustur(dto, 1L);

        assertEquals("ODENDI", fatura.getOdemeDurumu());
        assertEquals(0, fatura.getKalanTutar().compareTo(BigDecimal.ZERO));
    }

    @Test
    void hareketOlustur_baskaSirketFaturasinaBaglanamaz() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Fatura fatura = new Fatura();
        fatura.setId(9L);
        fatura.setSirketId(2L);
        when(faturaRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(fatura));
        doThrow(new com.raspel.erp.exception.ResourceNotFoundException("Fatura bu sirkete ait degil"))
                .when(tenantChecker).check(2L, "Fatura");
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("ODEME").faturaId(9L)
                .tutar(BigDecimal.valueOf(100)).build();
        assertThrows(RuntimeException.class, () -> hareketService.hareketOlustur(dto, 1L));
        verify(hareketRepository, never()).save(any());
    }

    @Test
    void hareketSil_faturaOdemesiniGeriAlir() {
        CariHesap cari = createCariHesap();
        Hareket hareket = createHareket(1L);
        hareket.setFaturaId(5L);
        hareket.setTutar(BigDecimal.valueOf(4000));
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(hareket));
        Fatura fatura = new Fatura();
        fatura.setId(5L);
        fatura.setGenelToplam(BigDecimal.valueOf(10000));
        fatura.setOdenenTutar(BigDecimal.valueOf(4000));
        fatura.setKalanTutar(BigDecimal.valueOf(6000));
        fatura.setOdemeDurumu("KISMI_ODENDI");
        when(faturaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(fatura));

        hareketService.hareketSil(1L);

        assertEquals(0, fatura.getOdenenTutar().compareTo(BigDecimal.ZERO));
        assertEquals("ODENMEDI", fatura.getOdemeDurumu());
        verify(hareketRepository).deleteById(1L);
    }

    @Test
    void tumHareketleriGetir_returnsAll() {
        when(hareketRepository.findBySirketIdOrderByHareketTarihiDesc(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createHareket(1L))));
        var result = hareketService.tumHareketleriGetir(1L, Pageable.unpaged());
        assertEquals(1, result.getContent().size());
    }

    @Test
    void hareketleriFiltrele_withCari() {
        LocalDate bas = LocalDate.of(2026, 1, 1);
        LocalDate bit = LocalDate.of(2026, 12, 31);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        when(hareketRepository.findBySirketIdAndCariHesapIdAndHareketTarihiBetween(eq(1L), eq(1L), eq(bas), eq(bit), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createHareket(1L))));
        var result = hareketService.hareketleriFiltrele(1L, bas, bit, Pageable.unpaged(), 1L);
        assertEquals(1, result.getContent().size());
    }

    @Test
    void hareketleriFiltrele_withoutCari() {
        LocalDate bas = LocalDate.of(2026, 1, 1);
        when(hareketRepository.findBySirketIdAndHareketTarihiBetween(eq(1L), eq(bas), any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createHareket(1L))));
        var result = hareketService.hareketleriFiltrele(null, bas, null, Pageable.unpaged(), 1L);
        assertEquals(1, result.getContent().size());
    }

    @Test
    void hareketGuncelle_updates() {
        Hareket existing = createHareket(1L);
        existing.setTur(Hareket.HareketTuru.ODEME);
        existing.setTutar(BigDecimal.valueOf(300));
        CariHesap cari = createCariHesap();
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("TAHSILAT")
                .tutar(BigDecimal.valueOf(500)).hareketTarihi(LocalDate.now()).build();
        when(hareketRepository.save(any(Hareket.class))).thenReturn(existing);
        doNothing().when(cariHesapService).bakiyeGuncelle(1L, BigDecimal.valueOf(800));
        var result = hareketService.hareketGuncelle(1L, dto);
        assertNotNull(result);
    }

    @Test
    void hareketGuncelle_throwsWhenNotFound() {
        when(hareketRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> hareketService.hareketGuncelle(99L, new HareketDTO()));
    }

    @Test
    void hareketSil_deletes() {
        Hareket hareket = createHareket(1L);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(hareket));
        hareketService.hareketSil(1L);
        verify(hareketRepository).deleteById(1L);
    }

    @Test
    void hareketSil_throwsWhenNotFound() {
        when(hareketRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> hareketService.hareketSil(99L));
    }

    // ------------------------------------------------------------------
    // Otomatik cari defter satırları (fatura/iade kaynaklı)
    // ------------------------------------------------------------------

    @Test
    void kaynakHareketiYaz_deftereKaynakBagiylaYazar() {
        when(cariHesapRepository.findById(7L)).thenReturn(Optional.of(createCariHesap()));
        when(hareketRepository.existsByKaynakTipAndKaynakIdAndTur(
                "FATURA", 5L, Hareket.HareketTuru.BORC)).thenReturn(false);
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> inv.getArgument(0));

        Hareket sonuc = hareketService.kaynakHareketiYaz(7L, Hareket.HareketTuru.BORC,
                new BigDecimal("1000"), LocalDate.now(), "Satış faturası: FTR-5",
                Hareket.KAYNAK_FATURA, 5L, 1L);

        assertNotNull(sonuc);
        assertEquals(Hareket.KAYNAK_FATURA, sonuc.getKaynakTip());
        assertEquals(5L, sonuc.getKaynakId());
        assertEquals(0, sonuc.getTutar().compareTo(new BigDecimal("1000")));
        assertEquals(0, sonuc.bakiyeEtkisi().compareTo(new BigDecimal("-1000")));
        verify(cacheYardimci).commitSonrasiTemizle("cariHesaplar", "dashboard");
    }

    /** İdempotentlik: aynı kaynak + tür için ikinci satır yazılmaz. */
    @Test
    void kaynakHareketiYaz_ayniKaynakIcinIkinciKezYazmaz() {
        when(hareketRepository.existsByKaynakTipAndKaynakIdAndTur(
                "FATURA", 5L, Hareket.HareketTuru.BORC)).thenReturn(true);

        Hareket sonuc = hareketService.kaynakHareketiYaz(7L, Hareket.HareketTuru.BORC,
                new BigDecimal("1000"), LocalDate.now(), null, Hareket.KAYNAK_FATURA, 5L, 1L);

        assertNull(sonuc);
        verify(hareketRepository, never()).save(any(Hareket.class));
    }

    @Test
    void kaynakHareketleriniIptalEt_softIptalEderVeEtkiToplaminiDoner() {
        Hareket borc = createHareket(1L);
        borc.setTur(Hareket.HareketTuru.BORC);
        borc.setTutar(new BigDecimal("1000"));
        borc.setKaynakTip("FATURA");
        borc.setKaynakId(5L);
        Hareket tahsilat = createHareket(2L);
        tahsilat.setTur(Hareket.HareketTuru.TAHSILAT);
        tahsilat.setTutar(new BigDecimal("400"));
        tahsilat.setKaynakTip("FATURA");
        tahsilat.setKaynakId(5L);
        when(hareketRepository.findByKaynakTipAndKaynakId("FATURA", 5L))
                .thenReturn(List.of(borc, tahsilat));

        BigDecimal etki = hareketService.kaynakHareketleriniIptalEt("FATURA", 5L);

        // -1000 (borç) + 400 (tahsilat) = -600
        assertEquals(0, etki.compareTo(new BigDecimal("-600")));
        assertTrue(borc.getIptal());
        assertTrue(tahsilat.getIptal());
        verify(hareketRepository, times(2)).save(any(Hareket.class));
    }

    @Test
    void hareketSil_otomatikDefterSatiriReddedilir() {
        Hareket h = createHareket(1L);
        h.setKaynakTip(Hareket.KAYNAK_FATURA);
        h.setKaynakId(5L);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(h));

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketSil(1L));
        verify(hareketRepository, never()).deleteById(anyLong());
    }

    @Test
    void hareketIptal_otomatikDefterSatiriReddedilir() {
        Hareket h = createHareket(1L);
        h.setKaynakTip(Hareket.KAYNAK_IADE);
        h.setKaynakId(9L);
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(h));

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketIptal(1L));
        assertFalse(h.getIptal());
    }

    @Test
    void hareketOlustur_alacakTuruBakiyeyiArtirir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("ALACAK")
                .tutar(new BigDecimal("250")).hareketTarihi(LocalDate.now()).build();
        Hareket saved = createHareket(1L);
        saved.setTur(Hareket.HareketTuru.ALACAK);
        saved.setTutar(new BigDecimal("250"));
        when(hareketRepository.save(any(Hareket.class))).thenReturn(saved);

        var result = hareketService.hareketOlustur(dto, 1L);

        assertEquals("ALACAK", result.getTur());
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("250"));
        // Alacaklandırma faturaya bağlanmaz (ödeme yöntemi de yoktur).
        verify(faturaRepository, never()).save(any());
    }

    @Test
    void hareketOlustur_odemeKasaCikisiYazar() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        com.raspel.erp.entity.finans.Kasa kasa = new com.raspel.erp.entity.finans.Kasa();
        kasa.setId(5L);
        kasa.setSirketId(1L);
        kasa.setBakiye(new BigDecimal("500"));
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> {
            Hareket h = inv.getArgument(0);
            h.setId(11L);
            return h;
        });

        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("ODEME")
                .tutar(new BigDecimal("100")).odemeYontemi("NAKIT").kasaId(5L)
                .hareketTarihi(LocalDate.now()).build();
        hareketService.hareketOlustur(dto, 1L);

        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("400")));
        var kh = org.mockito.ArgumentCaptor.forClass(com.raspel.erp.entity.finans.KasaHareket.class);
        verify(kasaHareketRepository).save(kh.capture());
        assertEquals("GIDER", kh.getValue().getTur());
        assertEquals(0, kh.getValue().getTutar().compareTo(new BigDecimal("100")));
        assertEquals("ODEME", kh.getValue().getKaynakTip());
        assertEquals(11L, kh.getValue().getKaynakId());
    }

    @Test
    void hareketOlustur_odemeBankaCikisiYazar() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        com.raspel.erp.entity.finans.Banka banka = new com.raspel.erp.entity.finans.Banka();
        banka.setId(6L);
        banka.setSirketId(1L);
        banka.setBakiye(new BigDecimal("1000"));
        when(bankaRepository.findByIdForUpdate(6L)).thenReturn(Optional.of(banka));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> {
            Hareket h = inv.getArgument(0);
            h.setId(12L);
            return h;
        });

        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("ODEME")
                .tutar(new BigDecimal("200")).odemeYontemi("HAVALE").bankaId(6L)
                .hareketTarihi(LocalDate.now()).build();
        hareketService.hareketOlustur(dto, 1L);

        assertEquals(0, banka.getBakiye().compareTo(new BigDecimal("800")));
        var bh = org.mockito.ArgumentCaptor.forClass(com.raspel.erp.entity.finans.BankaHareketi.class);
        verify(bankaHareketiRepository).save(bh.capture());
        assertEquals(0, bh.getValue().getBorc().compareTo(new BigDecimal("200")));
        assertEquals(0, bh.getValue().getAlacak().compareTo(BigDecimal.ZERO));
        assertEquals("ODEME", bh.getValue().getKaynakTip());
        assertEquals(12L, bh.getValue().getKaynakId());
    }

    @Test
    void hareketOlustur_odemeHemKasaHemBankaReddedilir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        HareketDTO dto = HareketDTO.builder().cariHesapId(1L).tur("ODEME")
                .tutar(new BigDecimal("100")).odemeYontemi("NAKIT")
                .kasaId(5L).bankaId(6L).hareketTarihi(LocalDate.now()).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> hareketService.hareketOlustur(dto, 1L));
        verify(hareketRepository, never()).save(any());
    }

    @Test
    void hareketIptal_odemeKasaCikisiniTersKaydeder() {
        Hareket hareket = createHareket(1L);
        hareket.setTur(Hareket.HareketTuru.ODEME);
        hareket.setTutar(new BigDecimal("100"));
        when(hareketRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(hareketRepository.save(any(Hareket.class))).thenAnswer(inv -> inv.getArgument(0));
        com.raspel.erp.entity.finans.Kasa kasa = new com.raspel.erp.entity.finans.Kasa();
        kasa.setId(5L);
        kasa.setBakiye(new BigDecimal("400"));
        com.raspel.erp.entity.finans.KasaHareket kh =
                com.raspel.erp.entity.finans.KasaHareket.builder()
                        .id(9L).kasa(kasa).tur("GIDER").tutar(new BigDecimal("100")).build();
        when(kasaHareketRepository.findByKaynakTipAndKaynakId("TAHSILAT", 1L)).thenReturn(List.of());
        when(kasaHareketRepository.findByKaynakTipAndKaynakId("ODEME", 1L)).thenReturn(List.of(kh));
        when(bankaHareketiRepository.findByKaynakTipAndKaynakId(anyString(), anyLong()))
                .thenReturn(List.of());

        hareketService.hareketIptal(1L);

        verify(kasaHareketRepository).findByKaynakTipAndKaynakId("ODEME", 1L);
        verify(kasaRepository).save(kasa);
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("500")));
        verify(kasaHareketRepository).delete(kh);
    }
}