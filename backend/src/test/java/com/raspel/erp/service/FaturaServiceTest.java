package com.raspel.erp.service;

import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.dto.ticaret.FaturaOdemeDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DashboardYayinService;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.finans.CariHesapService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.ticaret.FaturaService;
import com.raspel.erp.service.sistem.PdfRaporService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;

@ExtendWith(MockitoExtension.class)
class FaturaServiceTest {

    @Mock private FaturaRepository faturaRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private CariHesapService cariHesapService;
    @Mock private com.raspel.erp.repository.sube.DepoRepository depoRepository;
    @Mock private com.raspel.erp.service.sube.DepoStokService depoStokService;
    @Mock private com.raspel.erp.service.sistem.TcmbKurService tcmbKurService;
    @Mock private StokRepository stokRepository;
    @Mock private StokHareketRepository stokHareketRepository;
    @Mock private SeriNoServisi seriNoServisi;
    @Mock private BildirimService bildirimService;
    @Mock private EmailService emailService;
    @Mock private PdfRaporService pdfRaporService;
    @Mock private com.raspel.erp.repository.sistem.SirketRepository sirketRepository;
    @Mock private com.raspel.erp.repository.sistem.ProjeRepository projeRepository;
    @Mock private TenantChecker tenantChecker;
    @Mock private CacheYardimci cacheYardimci;
    @Mock private com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi;
    @Mock private com.raspel.erp.service.envanter.StokSeriService stokSeriService;
    @Mock private com.raspel.erp.service.ticaret.FaturaGecmisService faturaGecmisService;
    @Mock private com.raspel.erp.service.envanter.MaliyetService maliyetService;
    @Mock private com.raspel.erp.repository.ticaret.FaturaKalemRepository faturaKalemRepository;
    @Mock private com.raspel.erp.service.sistem.DonemService donemService;
    @Mock private com.raspel.erp.service.ticaret.IskontoMotoruService iskontoMotoruService;
    @Mock private com.raspel.erp.service.ticaret.PosKampanyaMotoruService posKampanyaMotoruService;
    @Mock private com.raspel.erp.service.ticaret.HediyeCekiService hediyeCekiService;
    @Mock private com.raspel.erp.service.ticaret.SadakatService sadakatService;
    @Mock private com.raspel.erp.repository.muhasebe.IrsaliyeRepository irsaliyeRepository;
    @Mock private com.raspel.erp.repository.ticaret.SiparisRepository siparisRepository;
    @Mock private com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository satinalmaSiparisRepository;
    @Mock private com.raspel.erp.repository.finans.HareketRepository hareketRepository;
    @Mock private com.raspel.erp.repository.finans.KasaRepository kasaRepository;
    @Mock private com.raspel.erp.repository.finans.KasaHareketRepository kasaHareketRepository;
    @Mock private com.raspel.erp.repository.finans.PosTerminaliRepository posTerminaliRepository;
    @Mock private com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    @Mock private com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    @Mock private com.raspel.erp.service.finans.TaksitService taksitService;
    @Mock private com.raspel.erp.repository.ticaret.IadeRepository iadeRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaOdemeRepository faturaOdemeRepository;
    @Mock private com.raspel.erp.repository.ticaret.TeslimatRepository teslimatRepository;
    @Mock private com.raspel.erp.repository.sistem.KullaniciRepository kullaniciRepository;
    @Mock private com.raspel.erp.service.muhasebe.IrsaliyeStokDurumu irsaliyeStokDurumu;
    @Mock private jakarta.persistence.EntityManager entityManager;
    @Mock private com.raspel.erp.service.muhasebe.OtomatikMuhasebeService otomatikMuhasebeService;
    @Mock private DashboardYayinService dashboardYayinService;
    @Mock private com.raspel.erp.service.finans.HareketService hareketService;
    @InjectMocks private FaturaService faturaService;

    @org.junit.jupiter.api.BeforeEach
    void entityManagerBagla() {
        org.springframework.test.util.ReflectionTestUtils.setField(faturaService, "entityManager", entityManager);
        // Fatura olusturma/guncelleme artik kalem stoklarini onceden dogrular
        // (QA-06); testlerde tekrar eden stok stub'i.
        lenient().when(stokRepository.findAllById(anyList())).thenReturn(List.of(createStok()));
    }

    private CariHesap createCariHesap() {
        CariHesap c = new CariHesap();
        c.setId(1L);
        c.setAd("Test Cari");
        c.setBakiye(BigDecimal.ZERO);
        c.setOlusturmaTarihi(LocalDateTime.now());
        c.setGuncellemeTarihi(LocalDateTime.now());
        return c;
    }

    private Stok createStok() {
        Stok s = new Stok();
        s.setId(1L);
        s.setAd("Test Stok");
        s.setStokKodu("STK001");
        s.setMiktar(BigDecimal.valueOf(100));
        s.setFiyat(BigDecimal.valueOf(50));
        s.setOlusturmaTarihi(LocalDateTime.now());
        return s;
    }

    private Fatura createFatura(Long id) {
        CariHesap c = createCariHesap();
        Fatura f = new Fatura();
        f.setId(id);
        f.setFaturaNumarasi("FTR-202607-0001");
        f.setTarih(LocalDate.now());
        f.setTur(Fatura.FaturaTur.SATIS);
        f.setDurum(Fatura.FaturaDurum.TASLAK);
        f.setCariHesap(c);
        f.setAraToplam(BigDecimal.valueOf(100));
        f.setKdv(BigDecimal.valueOf(20));
        f.setGenelToplam(BigDecimal.valueOf(120));
        f.setOdenenTutar(BigDecimal.ZERO);
        f.setKalanTutar(BigDecimal.valueOf(120));
        f.setOlusturmaTarihi(LocalDateTime.now());
        f.setKalemler(new ArrayList<>());
        return f;
    }

    @Test
    void tumFaturalariGetir_returnsAll() {
        when(faturaRepository.findBySirketId(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createFatura(1L))));
        var result = faturaService.tumFaturalariGetir(1L, Pageable.unpaged());
        assertEquals(1, result.getContent().size());
    }

    @Test
    void tumFaturalariGetir_varsayilanOlarakTariheGoreSiralar() {
        when(faturaRepository.findBySirketId(anyLong(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        faturaService.tumFaturalariGetir(1L, Pageable.unpaged());

        org.mockito.ArgumentCaptor<Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(faturaRepository).findBySirketId(eq(1L), captor.capture());
        var sort = captor.getValue().getSort();
        assertEquals("tarih: DESC,id: DESC", sort.toString());
    }

    @Test
    void tumFaturalariGetir_izinVerilenAlanaGoreSiralar() {
        when(faturaRepository.findBySirketId(anyLong(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        faturaService.tumFaturalariGetir(1L,
                org.springframework.data.domain.PageRequest.of(0, 10,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Order.asc("genelToplam"))));

        org.mockito.ArgumentCaptor<Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(faturaRepository).findBySirketId(eq(1L), captor.capture());
        assertEquals("genelToplam: ASC", captor.getValue().getSort().toString());
    }

    @Test
    void tumFaturalariGetir_beyazListeDisiAlaniYokSayar() {
        when(faturaRepository.findBySirketId(anyLong(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        faturaService.tumFaturalariGetir(1L,
                org.springframework.data.domain.PageRequest.of(0, 10,
                        org.springframework.data.domain.Sort.by("sirketId")));

        org.mockito.ArgumentCaptor<Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(faturaRepository).findBySirketId(eq(1L), captor.capture());
        assertEquals("tarih: DESC,id: DESC", captor.getValue().getSort().toString());
    }

    @Test
    void tumFaturalariGetir_teslimatVarBayraginiDoldurur() {
        when(faturaRepository.findBySirketId(anyLong(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L), createFatura(2L))));
        when(teslimatRepository.findByFaturaIdIn(anyCollection()))
                .thenReturn(List.of(com.raspel.erp.entity.ticaret.Teslimat.builder()
                        .id(9L).faturaId(1L).driverId(5L).durum("YOLDA").build()));
        when(kullaniciRepository.findAllById(anyCollection()))
                .thenReturn(List.of(com.raspel.erp.entity.sistem.Kullanici.builder()
                        .id(5L).displayName("Ali Şoför").build()));

        var result = faturaService.tumFaturalariGetir(1L, Pageable.unpaged());

        var f1 = result.getContent().stream().filter(f -> f.getId().equals(1L)).findFirst().orElseThrow();
        var f2 = result.getContent().stream().filter(f -> f.getId().equals(2L)).findFirst().orElseThrow();
        assertTrue(f1.getTeslimatVar());
        assertEquals("YOLDA", f1.getTeslimatDurum());
        assertEquals("Ali Şoför", f1.getDriverAd());
        assertFalse(f2.getTeslimatVar());
        assertNull(f2.getTeslimatDurum());
    }

    @Test
    void ara_tarihAraligiIleRepoCagirir() {
        LocalDate bas = LocalDate.of(2026, 1, 1);
        LocalDate bit = LocalDate.of(2026, 1, 31);
        when(faturaRepository.ara(eq(1L), isNull(), eq(bas), eq(bit), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        var result = faturaService.ara(1L, null, bas, bit, Pageable.unpaged());

        assertEquals(1, result.getContent().size());
        verify(faturaRepository).ara(eq(1L), isNull(), eq(bas), eq(bit), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(LocalDate.class), any(Pageable.class));
    }

    @Test
    void ara_ucArgOverload_tarihsizRepoCagirir() {
        when(faturaRepository.ara(eq(1L), eq("%xy%"), isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        var result = faturaService.ara(1L, "xy", Pageable.unpaged());

        assertEquals(1, result.getContent().size());
        // Arama terimi AramaTemizleyici ile normalize edilir (%xy%).
        verify(faturaRepository).ara(eq(1L), eq("%xy%"), isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(LocalDate.class), any(Pageable.class));
    }

    @Test
    void ara_turVeDurumFiltreleriniRepoYaGecirir() {
        when(faturaRepository.ara(eq(1L), isNull(), isNull(), isNull(),
                eq(Fatura.FaturaTur.SATIS), eq(Fatura.FaturaDurum.KESILDI), isNull(),
                eq(true), eq(false), any(LocalDate.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(createFatura(1L))));

        var result = faturaService.ara(1L, null, null, null,
                Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, null, true, false, Pageable.unpaged());

        assertEquals(1, result.getContent().size());
    }

    @Test
    void faturaGetir_returnsFatura() {
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(createFatura(1L)));
        var result = faturaService.faturaGetir(1L);
        assertNotNull(result);
        assertEquals("FTR-202607-0001", result.getFaturaNumarasi());
    }

    @Test
    void faturaGetir_throwsWhenNotFound() {
        when(faturaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> faturaService.faturaGetir(99L));
    }

    @Test
    void faturaOlustur_creates() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);
        var result = faturaService.faturaOlustur(dto, 1L, null, null);
        assertNotNull(result);
        verify(dashboardYayinService).yayinla(eq(1L), eq("FATURA"), contains("Yeni fatura"));
    }

    @Test
    void faturaOlustur_kampanyaVeHediyeCekiSunucudaUygulanir() {
        CariHesap cari = createCariHesap();
        cari.setKrediLimiti(null);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .stokId(null).adet(BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem))
                .kampanyaUygula(true).indirim(BigDecimal.TEN).hediyeCekiKodu("gc1").build();
        com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO hesap =
                com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO.builder()
                        .araToplam(new BigDecimal("200.00"))
                        .kampanyaIndirimi(new BigDecimal("20.00"))
                        .manuelIndirim(new BigDecimal("10.00"))
                        .hediyeCekiTutari(new BigDecimal("30.00"))
                        .genelToplam(new BigDecimal("140.00"))
                        .hediyeCeki(com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO.HediyeCekiSonuc.builder()
                                .kod("GC1").gecerli(true).kullanilacakTutar(new BigDecimal("30.00")).build())
                        .build();
        when(posKampanyaMotoruService.hesapla(eq(1L), any())).thenReturn(hesap);
        when(hediyeCekiService.kullan(eq("gc1"), eq(1L), any())).thenReturn(new BigDecimal("30.00"));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(99L);
            return f;
        });

        faturaService.faturaOlustur(dto, 1L, null, null);

        org.mockito.ArgumentCaptor<Fatura> captor = org.mockito.ArgumentCaptor.forClass(Fatura.class);
        verify(faturaRepository).save(captor.capture());
        Fatura kaydedilen = captor.getValue();
        assertEquals(0, kaydedilen.getGenelToplam().compareTo(new BigDecimal("140.00")));
        assertEquals(0, kaydedilen.getKampanyaIndirimi().compareTo(new BigDecimal("20.00")));
        assertEquals(0, kaydedilen.getHediyeCekiTutari().compareTo(new BigDecimal("30.00")));
        assertEquals(0, kaydedilen.getGenelIskontoTutari().compareTo(new BigDecimal("60.00")));
        assertEquals("GC1", kaydedilen.getHediyeCekiKodu());
    }

    @Test
    void faturaOlustur_yoneticiOnayiGerekenIndirimdeOnaysizReddedilir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .adet(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem))
                .kampanyaUygula(true).indirim(new BigDecimal("30")).build();
        var hesap = com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO.builder()
                .araToplam(new BigDecimal("100.00")).kampanyaIndirimi(BigDecimal.ZERO)
                .manuelIndirim(new BigDecimal("30.00")).hediyeCekiTutari(BigDecimal.ZERO)
                .genelToplam(new BigDecimal("70.00")).yoneticiOnayiGerekli(true).build();
        when(posKampanyaMotoruService.hesapla(eq(1L), any())).thenReturn(hesap);
        when(posKampanyaMotoruService.yoneticiOnayiDogrula(eq(1L), any())).thenReturn(false);

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_veresiyeCariYoksaReddedilir() {
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .adet(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).durum("KESILDI")
                .odemeYontemi("VERESIYE").kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_veresiyePesinTahsilatKabulEtmez() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .adet(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).durum("KESILDI")
                .cariHesapId(1L).odemeYontemi("VERESIYE").odenenTutar(BigDecimal.TEN)
                .kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_sadakatPuanKullanirVeKazandirir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .adet(BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).durum("KESILDI")
                .cariHesapId(1L).kampanyaUygula(true).odemeYontemi("NAKIT")
                .sadakatKullanPuan(BigDecimal.valueOf(30)).kalemler(List.of(kalem)).build();
        var hesap = com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO.builder()
                .araToplam(new BigDecimal("200.00")).kampanyaIndirimi(BigDecimal.ZERO)
                .manuelIndirim(BigDecimal.ZERO).hediyeCekiTutari(BigDecimal.ZERO)
                .genelToplam(new BigDecimal("200.00")).build();
        when(posKampanyaMotoruService.hesapla(eq(1L), any())).thenReturn(hesap);
        when(sadakatService.puanKullan(eq(1L), any(), anyString(), eq("FATURA"), org.mockito.ArgumentMatchers.isNull()))
                .thenAnswer(inv -> inv.getArgument(1));
        when(sadakatService.puanKazandir(eq(1L), any(), anyString(), eq("FATURA"), org.mockito.ArgumentMatchers.isNull()))
                .thenReturn(new BigDecimal("17"));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(99L);
            return f;
        });

        faturaService.faturaOlustur(dto, 1L, null, null);

        org.mockito.ArgumentCaptor<Fatura> captor = org.mockito.ArgumentCaptor.forClass(Fatura.class);
        verify(faturaRepository).save(captor.capture());
        Fatura kaydedilen = captor.getValue();
        assertEquals(0, kaydedilen.getGenelToplam().compareTo(new BigDecimal("170.00")));
        assertEquals(0, kaydedilen.getSadakatKullanilanPuan().compareTo(new BigDecimal("30")));
        assertEquals(0, kaydedilen.getSadakatKazanilanPuan().compareTo(new BigDecimal("17")));
        verify(sadakatService).puanKullan(eq(1L), eq(new BigDecimal("30")), anyString(), eq("FATURA"),
                org.mockito.ArgumentMatchers.isNull());
        verify(sadakatService).puanKazandir(eq(1L), eq(new BigDecimal("170.00")), anyString(), eq("FATURA"),
                org.mockito.ArgumentMatchers.isNull());
    }

    @Test
    void faturaOlustur_krediLimitiAsilirsaReddedilir() {
        CariHesap cari = createCariHesap();
        cari.setKrediLimiti(BigDecimal.valueOf(500));
        cari.setBakiye(BigDecimal.ZERO);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(BigDecimal.valueOf(6))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).durum("KESILDI")
                .emailGonder(false)
                .cariHesapId(1L).kalemler(List.of(kalem)).build();

        // 600 TL açık hesap borcu, 500 TL limiti aşar: sunucu faturanın oluşmasını engeller.
        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_krediLimitiOnayliGecirir() {
        CariHesap cari = createCariHesap();
        cari.setKrediLimiti(BigDecimal.valueOf(500));
        cari.setBakiye(BigDecimal.ZERO);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(BigDecimal.valueOf(6))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).durum("KESILDI")
                .emailGonder(false).krediLimitiGormezdenGel(true)
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        var result = faturaService.faturaOlustur(dto, 1L, null, null);

        assertNotNull(result);
        verify(faturaRepository).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_baskaSirketStoguReddedilir() {
        CariHesap cari = createCariHesap();
        cari.setSirketId(1L);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Stok yabanciStok = createStok();
        yabanciStok.setSirketId(2L);
        when(stokRepository.findAllById(anyList())).thenReturn(List.of(yabanciStok));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1")
                .adet(BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();

        // Çapraz-tenant yazma engeli: başka şirketin stoğu ile fatura oluşturulamaz.
        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_emailBasarsaDurumuYanitaEkler() {
        CariHesap cari = createCariHesap();
        cari.setEmail("cari@example.com");
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);
        when(emailService.faturaBildirimiGonder(eq("cari@example.com"), any(), any())).thenReturn(true);

        var result = faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals("GONDERILDI", result.getEmailGonderimDurumu());
        verify(emailService).faturaBildirimiGonder(eq("cari@example.com"), any(), any());
    }

    @Test
    void faturaOlustur_emailBasarisizsaDurumuYanitaEklerVeFaturaYineOlusur() {
        CariHesap cari = createCariHesap();
        cari.setEmail("cari@example.com");
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);
        when(emailService.faturaBildirimiGonder(eq("cari@example.com"), any(), any())).thenReturn(false);

        var result = faturaService.faturaOlustur(dto, 1L, null, null);

        assertNotNull(result);
        assertEquals("GONDERILEMEDI", result.getEmailGonderimDurumu());
    }

    @Test
    void faturaOlustur_emailYoksaDurumNullKalir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        var result = faturaService.faturaOlustur(dto, 1L, null, null);

        assertNull(result.getEmailGonderimDurumu());
        verify(emailService, never()).faturaBildirimiGonder(anyString(), anyString(), anyString());
    }

    @Test
    void faturaOlustur_throwsWhenInvalidTur() {
        FaturaDTO dto = FaturaDTO.builder().tur("INVALID").tarih(LocalDate.now()).kalemler(List.of()).build();
        assertThrows(RuntimeException.class, () -> faturaService.faturaOlustur(dto, 1L, null, null));
    }

    @Test
    void faturaOlustur_irsaliyeKesilmisseStokTekrarDusulmez() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        com.raspel.erp.entity.muhasebe.Irsaliye irsaliye = new com.raspel.erp.entity.muhasebe.Irsaliye();
        irsaliye.setId(7L);
        irsaliye.setDurum("KESILDI");
        irsaliye.setSirketId(1L);
        when(irsaliyeRepository.findById(7L)).thenReturn(Optional.of(irsaliye));
        when(irsaliyeStokDurumu.stokIslenmis(7L)).thenReturn(true);
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).irsaliyeId(7L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlustur(dto, 1L, null, null);

        // İrsaliye zaten stok işlediği için faturada stok hareketi oluşmamalı.
        verify(stokHareketRepository, never()).saveAll(any());
        verify(stokRepository, never()).save(any());
    }

    @Test
    void faturaOlustur_sevkEdilmisIrsaliyedeStokTekrarDusulmez() {
        // K1: yeni yaşam döngüsü SEVK_EDILDI. Stok sevk anında düşmüştür.
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        com.raspel.erp.entity.muhasebe.Irsaliye irsaliye = new com.raspel.erp.entity.muhasebe.Irsaliye();
        irsaliye.setId(7L);
        irsaliye.setDurum("SEVK_EDILDI");
        irsaliye.setSirketId(1L);
        when(irsaliyeRepository.findById(7L)).thenReturn(Optional.of(irsaliye));
        when(irsaliyeStokDurumu.stokIslenmis(7L)).thenReturn(true);
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).irsaliyeId(7L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlustur(dto, 1L, null, null);

        verify(stokHareketRepository, never()).saveAll(any());
        verify(stokRepository, never()).save(any());
    }

    @Test
    void faturaOlustur_stokHerZamanDuser() {
        // K3: istemciden stok atlama bayrağı gelemez; normal akışta stok düşer.
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Stok stok = createStok();
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(98)));
        verify(stokHareketRepository).saveAll(any());
    }

    @Test
    void faturaOlusturStokIslendi_sunucuIciAkimdaStokIslenmez() {
        // K3: satınalma teslimi stoğu işlediğinde kullanılan sunucu içi metot.
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setTur(Fatura.FaturaTur.ALIS);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlusturStokIslendi(dto, 1L, null, null);

        verify(stokHareketRepository, never()).saveAll(any());
        verify(stokRepository, never()).save(any());
    }

    @Test
    void faturaDTO_stokAtlamaBayragiSozlesmedeYok() {
        // K3: API sözleşmesinden çıkarıldı; istemci stok düşümünü atlayamaz.
        assertTrue(java.util.Arrays.stream(FaturaDTO.class.getDeclaredFields())
                        .noneMatch(f -> f.getName().equals("stokIslemeAtla")),
                "FaturaDTO'da istemci kaynaklı stok atlama alanı olmamalı");
    }

    @Test
    void faturaOlustur_irsaliyeBaskaFaturayaBagliysaReddeder() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        com.raspel.erp.entity.muhasebe.Irsaliye irsaliye = new com.raspel.erp.entity.muhasebe.Irsaliye();
        irsaliye.setId(7L);
        irsaliye.setDurum("KESILDI");
        irsaliye.setSirketId(1L);
        irsaliye.setCariHesapId(1L);
        irsaliye.setFaturaId(99L);
        when(irsaliyeRepository.findById(7L)).thenReturn(Optional.of(irsaliye));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(java.math.BigDecimal.ONE)
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).irsaliyeId(7L).kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
    }

    @Test
    void faturaOlustur_siparisCariUyusmazliginiReddeder() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        com.raspel.erp.entity.ticaret.Siparis siparis = new com.raspel.erp.entity.ticaret.Siparis();
        siparis.setId(4L);
        siparis.setSirketId(1L);
        siparis.setCariHesapId(2L);
        when(siparisRepository.findById(4L)).thenReturn(Optional.of(siparis));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(java.math.BigDecimal.ONE)
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .cariHesapId(1L).siparisId(4L).kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
    }

    @Test
    void faturaGuncelle_depoDegisinceDepoStokTasinir() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setDepoId(1L);
        FaturaKalem eskiKalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K")
                .adet(java.math.BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(eskiKalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        when(depoStokService.coz(eq(1L), any())).thenReturn(1L);
        when(depoStokService.coz(eq(2L), any())).thenReturn(2L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).depoId(2L).kalemler(List.of(kalem)).build();

        faturaService.faturaGuncelle(1L, dto);

        verify(depoStokService).guncelle(eq(1L), eq(1L), eq(java.math.BigDecimal.valueOf(2)));
        verify(depoStokService).guncelle(eq(2L), eq(1L), eq(java.math.BigDecimal.valueOf(-2)));
    }

    @Test
    void faturaDurumGuncelle_updatesToKesildi() {
        Fatura fatura = createFatura(1L);
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        var result = faturaService.faturaDurumGuncelle(1L, "KESILDI");
        assertEquals("KESILDI", result.getDurum());
    }

    @Test
    void faturaDurumGuncelle_alis_increasesStock() {
        Fatura fatura = createFatura(1L);
        fatura.setTur(Fatura.FaturaTur.ALIS);
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        var result = faturaService.faturaDurumGuncelle(1L, "KESILDI");
        assertEquals("KESILDI", result.getDurum());
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(102)));
        assertEquals(1L, stok.getTedarikciId());
        assertEquals(0, stok.getFiyat().compareTo(new BigDecimal("50.98")));
        assertEquals(0, stok.getTedarikciFiyat().compareTo(BigDecimal.valueOf(100)));
        ArgumentCaptor<List<com.raspel.erp.entity.envanter.StokHareket>> captor = ArgumentCaptor.forClass(List.class);
        verify(stokHareketRepository).saveAll(captor.capture());
        assertEquals("GIRIS", captor.getValue().get(0).getTur());
        // Alış faturası tedarikçiyi alacaklandırır -> bakiye pozitif (alacak)
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("120"));
    }

    @Test
    void faturaDurumGuncelle_stokIslendiIptal_stokDegismez() {
        Fatura fatura = createFatura(1L);
        fatura.setTur(Fatura.FaturaTur.ALIS);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setStokIslendi(true); // satinalma kabulunde stok zaten islendi
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        // Kabulde islenen stok iptalde geri alinmamali (cift dusum).
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(100)));
        verify(stokHareketRepository, never()).saveAll(any());
    }

    @Test
    void faturaDurumGuncelle_alisFaturaIptal_satinalmaSiparisiGeriDoner() {
        Fatura fatura = createFatura(1L);
        fatura.setTur(Fatura.FaturaTur.ALIS);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setStokIslendi(true);
        fatura.setSatinalmaSiparisId(77L);
        Stok stok = createStok();
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        com.raspel.erp.entity.ticaret.SatinalmaSiparis siparis =
                com.raspel.erp.entity.ticaret.SatinalmaSiparis.builder()
                        .id(77L).siparisNo("SAS-77").durum("FATURALANDI").sirketId(1L).build();
        when(satinalmaSiparisRepository.findById(77L)).thenReturn(Optional.of(siparis));

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        assertEquals("TESLIM_ALINDI", siparis.getDurum());
        verify(satinalmaSiparisRepository).save(siparis);
    }

    @Test
    void faturaDurumGuncelle_satis_updatesCariBakiyeNegative() {        Fatura fatura = createFatura(1L);
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        faturaService.faturaDurumGuncelle(1L, "KESILDI");
        // Satış faturası müşteriyi borçlandırır -> bakiye negatif (borçlu)
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("-120"));
    }

    @Test
    void faturaDurumGuncelle_kesildidenTaslakGeriAlinir() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        Stok stok = createStok();
        stok.setMiktar(BigDecimal.valueOf(98)); // satis kesilince dusulmus varsayimi
        stok.setTedarikciFiyat(BigDecimal.valueOf(40));
        stok.setTedarikciId(99L);
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        var result = faturaService.faturaDurumGuncelle(1L, "TASLAK");

        assertEquals("TASLAK", result.getDurum());
        // Stok geri eklendi (98 + 2)
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(100)));
        // Satis iptali alis fiyatini/tedarikcisini ezmemeli (yalnizca gercek alis gunceller).
        assertEquals(0, stok.getFiyat().compareTo(BigDecimal.valueOf(50)));
        assertEquals(0, stok.getTedarikciFiyat().compareTo(BigDecimal.valueOf(40)));
        assertEquals(99L, stok.getTedarikciId());
        // Cari borcu geri alindi (ters kayit +120)
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("120"));
        // Satış iptalinde FEFO ile tüketilen seriler de geri yüklenir.
        verify(stokSeriService).tuketimleriGeriYukle("FATURA", 1L);
    }

    @Test
    void faturaDurumGuncelle_odenenFaturaIptal_kasaTersKayit() {
        Fatura fatura = createFatura(1L);
        fatura.setId(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setKasaId(1L);
        fatura.setOdenenTutar(BigDecimal.valueOf(120));
        fatura.setKalanTutar(BigDecimal.ZERO);

        com.raspel.erp.entity.finans.Kasa kasa = new com.raspel.erp.entity.finans.Kasa();
        kasa.setId(1L);
        kasa.setBakiye(BigDecimal.valueOf(500));
        com.raspel.erp.entity.finans.KasaHareket kh = com.raspel.erp.entity.finans.KasaHareket.builder()
                .id(9L).kasa(kasa).tur("GELIR").tutar(BigDecimal.valueOf(120)).faturaId(1L).build();

        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(hareketRepository.countByFaturaId(1L)).thenReturn(0L);
        when(kasaHareketRepository.findByFaturaId(1L)).thenReturn(java.util.List.of(kh));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        // Peşin tahsilat kasaya girmişti; iptalde kasadan düşülür (500 - 120 = 380).
        assertEquals(0, kasa.getBakiye().compareTo(BigDecimal.valueOf(380)));
        verify(kasaHareketRepository).save(any(com.raspel.erp.entity.finans.KasaHareket.class));
    }

    private Kasa kasaHazirla(Long id, String bakiye) {
        return Kasa.builder().id(id).ad("Merkez Kasa").bakiye(new BigDecimal(bakiye)).sirketId(1L).build();
    }

    private Banka bankaHazirla(Long id, String bakiye) {
        return Banka.builder().id(id).ad("Ziraat").bakiye(new BigDecimal(bakiye)).sirketId(1L).build();
    }

    // --- Kasa/banka yönü: satışta tahsilat GİRİŞ, alışta tedarikçi ödemesi ÇIKIŞ ---

    @Test
    void faturaOlustur_satisDovizliPesinTahsilat_kasayaTLKarsiligiGirer() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Danışmanlık").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kasaId(5L)
                .paraBirimi("USD").kur(new BigDecimal("30"))
                .odenenTutar(new BigDecimal("100"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        // 100 USD @30 = 3.000 TL kasaya girer (cari bakiyeyle aynı kayıt kuru).
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("4000.00")),
                "Dövizli tahsilat kasa bakiyesine TL karşılığı yazılmalı");
        ArgumentCaptor<KasaHareket> captor = ArgumentCaptor.forClass(KasaHareket.class);
        verify(kasaHareketRepository).save(captor.capture());
        assertEquals("GELIR", captor.getValue().getTur());
        assertEquals(0, captor.getValue().getTutar().compareTo(new BigDecimal("3000.00")),
                "Kasa hareketi döviz değil TL tutarı taşımalı");
    }

    @Test
    void faturaOlustur_alisPesinOdenen_kasadanCikarVeCariBorcunuKapatir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Hammadde").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("500")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kasaId(5L).odenenTutar(new BigDecimal("500"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        // Alışta tedarikçiye ödeme kasadan çıkar (1000 - 500).
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("500.00")),
                "Alış ödemesi kasa bakiyesini azaltmalı");
        ArgumentCaptor<KasaHareket> captor = ArgumentCaptor.forClass(KasaHareket.class);
        verify(kasaHareketRepository).save(captor.capture());
        assertEquals("GIDER", captor.getValue().getTur());
        assertEquals(0, captor.getValue().getTutar().compareTo(new BigDecimal("500")));
        assertTrue(captor.getValue().getAciklama().startsWith("Alış ödemesi"),
                "Alış ödemesi açıklaması ayırt edilebilir olmalı: " + captor.getValue().getAciklama());

        // Peşin ödenen 500 tedarikçi borcunu kapatır; cariye kalan borç 0 yazılır.
        verify(cariHesapService).bakiyeGuncelle(eq(1L),
                argThat(t -> t.compareTo(BigDecimal.ZERO) == 0));
    }

    @Test
    void faturaOlustur_alisDovizliPesinOdenen_kasadanTLKarsiligiCikar() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Kasa kasa = kasaHazirla(5L, "5000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("İthal ürün").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).kasaId(5L)
                .paraBirimi("USD").kur(new BigDecimal("30"))
                .odenenTutar(new BigDecimal("100"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("2000.00")),
                "Dövizli alış ödemesi kasadan TL karşılığı (3.000) çıkmalı");
        ArgumentCaptor<KasaHareket> captor = ArgumentCaptor.forClass(KasaHareket.class);
        verify(kasaHareketRepository).save(captor.capture());
        assertEquals("GIDER", captor.getValue().getTur());
        assertEquals(0, captor.getValue().getTutar().compareTo(new BigDecimal("3000.00")));
    }

    @Test
    void faturaOlustur_alisBankaPesinOdenen_bankaBorcuOlarakYazilir() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Banka banka = bankaHazirla(7L, "2000.00");
        when(bankaRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(banka));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Hammadde").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("500")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).bankaId(7L).odenenTutar(new BigDecimal("500"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals(0, banka.getBakiye().compareTo(new BigDecimal("1500.00")));
        ArgumentCaptor<BankaHareketi> captor = ArgumentCaptor.forClass(BankaHareketi.class);
        verify(bankaHareketiRepository).save(captor.capture());
        assertEquals(0, captor.getValue().getBorc().compareTo(new BigDecimal("500")));
        assertEquals(0, captor.getValue().getAlacak().compareTo(BigDecimal.ZERO));
    }

    @Test
    void faturaDurumGuncelle_alisIptali_kasaOdemesiniGeriEkler() {
        Fatura fatura = createFatura(1L);
        fatura.setTur(Fatura.FaturaTur.ALIS);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setKasaId(5L);
        fatura.setOdenenTutar(new BigDecimal("500"));
        fatura.setKalanTutar(BigDecimal.ZERO);
        fatura.setGenelToplam(new BigDecimal("500"));

        // Alış ödemesi kasadan çıkmıştı: başlangıç 1000 -> 500.
        Kasa kasa = kasaHazirla(5L, "500.00");
        KasaHareket odeme = KasaHareket.builder().id(9L).kasa(kasa).tur("GIDER")
                .tutar(new BigDecimal("500")).faturaId(1L).build();

        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(hareketRepository.countByFaturaId(1L)).thenReturn(0L);
        when(kasaHareketRepository.findByFaturaId(1L)).thenReturn(List.of(odeme));
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        // GIDER tersi GELIR ile geri eklenir; bakiye başlangıca (1000) döner.
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("1000.00")),
                "Alış ödemesi iptalinde kasa bakiyesi geri eklenmeli");
        ArgumentCaptor<KasaHareket> captor = ArgumentCaptor.forClass(KasaHareket.class);
        verify(kasaHareketRepository).save(captor.capture());
        assertEquals("GELIR", captor.getValue().getTur());
        assertEquals(0, captor.getValue().getTutar().compareTo(new BigDecimal("500")));
        assertEquals("FATURA_IPTAL", captor.getValue().getKaynakTip());
    }

    @Test
    void tahsilatKaydetGerekirse_satisIkinciKezHareketYazmaz() {
        Fatura fatura = createFatura(1L);
        fatura.setKasaId(5L);
        fatura.setOdenenTutar(new BigDecimal("100"));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        List<KasaHareket> yazilanlar = new ArrayList<>();
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenAnswer(inv -> {
            KasaHareket kh = inv.getArgument(0);
            yazilanlar.add(kh);
            return kh;
        });
        when(kasaHareketRepository.findByFaturaId(1L)).thenAnswer(inv -> new ArrayList<>(yazilanlar));

        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);

        assertEquals(1, yazilanlar.size(), "Satış tahsilatı mükerrer yazılmamalı");
        assertEquals("GELIR", yazilanlar.get(0).getTur());
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("1100.00")));
    }

    @Test
    void tahsilatKaydetGerekirse_alisIkinciKezHareketYazmaz() {
        Fatura fatura = createFatura(1L);
        fatura.setTur(Fatura.FaturaTur.ALIS);
        fatura.setKasaId(5L);
        fatura.setOdenenTutar(new BigDecimal("100"));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        List<KasaHareket> yazilanlar = new ArrayList<>();
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenAnswer(inv -> {
            KasaHareket kh = inv.getArgument(0);
            yazilanlar.add(kh);
            return kh;
        });
        when(kasaHareketRepository.findByFaturaId(1L)).thenAnswer(inv -> new ArrayList<>(yazilanlar));

        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);

        // Alışta net etki negatif (çıkış); eski >0 kontrolü bunu kaçırıp ikinci kez yazardı.
        assertEquals(1, yazilanlar.size(), "Alış ödemesi mükerrer yazılmamalı");
        assertEquals("GIDER", yazilanlar.get(0).getTur());
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("900.00")));
    }

    @Test
    void tahsilatKaydetGerekirse_iptalSonrasiYenidenKesmedeTekHareketOlusur() {
        // KESILDI -> TASLAK (ters kayıt) -> KESILDI (yeniden kayıt): net sıfırken
        // tahsilat yeniden yazılır, ters kayıt sonrası mükerrer hareket oluşmaz.
        Fatura fatura = createFatura(1L);
        fatura.setKasaId(5L);
        fatura.setOdenenTutar(new BigDecimal("100"));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        List<KasaHareket> yazilanlar = new ArrayList<>();
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenAnswer(inv -> {
            KasaHareket kh = inv.getArgument(0);
            yazilanlar.add(kh);
            return kh;
        });
        when(kasaHareketRepository.findByFaturaId(1L)).thenAnswer(inv -> new ArrayList<>(yazilanlar));

        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);
        // İptal ters kaydı (GELIR -> GIDER) simüle edilir: kayıt ve bakiye eski haline döner.
        yazilanlar.add(KasaHareket.builder().kasa(kasa).tur("GIDER")
                .tutar(new BigDecimal("100")).faturaId(1L).build());
        kasa.setBakiye(new BigDecimal("1000.00"));
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                faturaService, "tahsilatKaydetGerekirse", fatura);

        assertEquals(3, yazilanlar.size(), "Yeniden kesmede tahsilat bir kez yeniden yazılmalı");
        assertEquals("GELIR", yazilanlar.get(2).getTur());
        // 1000 + 100 (ilk) - 100 (ters) + 100 (yeniden) = 1100
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("1100.00")));
    }

    @Test
    void faturaDurumGuncelle_kesildidenTeklifeGecisReddedilir() {
        // K2: KESILDI'den TEKLIF'e geçiş ters kayıt üretmediği için ikinci kesmede
        // finansal etkiyi çift uyguluyordu; geçiş açıkça reddedilir.
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));

        var hata = assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaDurumGuncelle(1L, "TEKLIF"));

        assertTrue(hata.getMessage().contains("iptal"), "Mesaj iptal yolunu göstermeli: " + hata.getMessage());
        verify(faturaRepository, never()).save(any(Fatura.class));
        verify(cariHesapService, never()).bakiyeGuncelle(anyLong(), any());
    }

    @Test
    void faturaDurumGuncelle_irsaliyeyeBagliFaturaIptaliStoguIadeEtmez() {
        // K1/K2: stok irsaliyede düşmüştü; fatura iptali ikinci kez stok eklememeli.
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setIrsaliyeId(7L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(irsaliyeStokDurumu.stokIslenmis(7L)).thenReturn(true);
        when(hareketRepository.countByFaturaId(1L)).thenReturn(0L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        var sonuc = faturaService.faturaDurumGuncelle(1L, "IPTAL");

        assertEquals("IPTAL", sonuc.getDurum());
        verify(stokRepository, never()).save(any());
        verify(stokHareketRepository, never()).saveAll(any());
        // Cari bakiyesi ters kayıtla başlangıca döner (satış: -120 -> +120).
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("120"));
    }

    @Test
    void faturaDurumGuncelle_geriAlipYenidenKesmekEtkiyiCiftUygulamaz() {
        Fatura fatura = createFatura(1L);
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K")
                .adet(java.math.BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> inv.getArgument(0));

        faturaService.faturaDurumGuncelle(1L, "KESILDI");
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(98)));

        faturaService.faturaDurumGuncelle(1L, "TASLAK");
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(100)));

        faturaService.faturaDurumGuncelle(1L, "KESILDI");
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(98)),
                "Yeniden kesme stok etkisini yalnızca bir kez uygulamalı");

        verify(cariHesapService, times(2)).bakiyeGuncelle(1L, new BigDecimal("-120"));
        verify(cariHesapService, times(1)).bakiyeGuncelle(1L, new BigDecimal("120"));
    }

    @Test
    void faturaDurumGuncelle_ayniDurumIdempotent() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));

        var sonuc = faturaService.faturaDurumGuncelle(1L, "KESILDI");

        assertEquals("KESILDI", sonuc.getDurum());
        verify(cariHesapService, never()).bakiyeGuncelle(anyLong(), any());
        verify(stokRepository, never()).save(any());
    }

    @Test
    void faturaDurumGuncelle_bagliHareketVarsaIptalReddedilir() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(hareketRepository.countByFaturaId(1L)).thenReturn(2L);

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaDurumGuncelle(1L, "IPTAL"));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_alis_withDepo_updatesDepoStok() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        Stok stok = createStok();
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(depoStokService.coz(any(), any())).thenReturn(5L);

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Kalem 1").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).depoId(5L).kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setTur(Fatura.FaturaTur.ALIS);
        saved.setDurum(Fatura.FaturaDurum.KESILDI);
        saved.setDepoId(5L);
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlustur(dto, 1L, null, null);

        verify(depoStokService).guncelle(any(), any(), any());
    }

    @Test
    void faturaDurumGuncelle_iptalFaturadanTaslakGecisiReddedilir() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.IPTAL);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));

        var hata = assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaDurumGuncelle(1L, "TASLAK"));
        assertTrue(hata.getMessage().contains("İptali Geri Al"),
                "Kullanıcı doğru yola yönlendirilmeli: " + hata.getMessage());
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaDurumGuncelle_iptalFaturayiYenidenKeser() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.IPTAL);
        Stok stok = createStok();
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K")
                .adet(java.math.BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        var sonuc = faturaService.faturaDurumGuncelle(1L, "KESILDI");

        assertEquals("KESILDI", sonuc.getDurum());
        // İptali geri alma stoğu yeniden düşer ve cariye yeniden borç yazar.
        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(98)));
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("-120"));
    }

    @Test
    void faturaDurumGuncelle_throwsWhenInvalidDurum() {
        Fatura fatura = createFatura(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        assertThrows(RuntimeException.class, () -> faturaService.faturaDurumGuncelle(1L, "INVALID"));
    }

    @Test
    void faturaGuncelle_updatesDraft() {
        Fatura fatura = createFatura(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Yeni Kalem").adet(java.math.BigDecimal.valueOf(1))
                .birimFiyat(BigDecimal.valueOf(200)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        var result = faturaService.faturaGuncelle(1L, dto);
        assertNotNull(result);
    }

    @Test
    void faturaGuncelle_throwsWhenIptal() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.IPTAL);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        assertThrows(RuntimeException.class, () -> faturaService.faturaGuncelle(1L, new FaturaDTO()));
    }

    @Test
    void faturaGuncelle_kesilmisRevize_stokFarkiniIsler() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        FaturaKalem eskiKalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K").adet(java.math.BigDecimal.valueOf(2))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20))
                .tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(eskiKalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Stok stok = createStok();
        when(stokRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(stok));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(java.math.BigDecimal.valueOf(5))
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();

        faturaService.faturaGuncelle(1L, dto);

        assertEquals(0, stok.getMiktar().compareTo(BigDecimal.valueOf(97)));
    }

    @Test
    void faturaGuncelle_kesilmisOdemeli_throws() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setOdenenTutar(BigDecimal.valueOf(50));
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of()).build();
        assertThrows(RuntimeException.class, () -> faturaService.faturaGuncelle(1L, dto));
    }

    @Test
    void faturaSil_deletesDraft() {
        Fatura fatura = createFatura(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        faturaService.faturaSil(1L);
        verify(faturaRepository).deleteById(1L);
    }

    @Test
    void faturaSil_throwsWhenKesildi() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        assertThrows(RuntimeException.class, () -> faturaService.faturaSil(1L));
    }

    @Test
    void faturaSil_bagliHareketVarsaReddeder() {
        Fatura fatura = createFatura(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(hareketRepository.countByFaturaId(1L)).thenReturn(1L);

        assertThrows(RuntimeException.class, () -> faturaService.faturaSil(1L));
        verify(faturaRepository, never()).deleteById(anyLong());
    }

    @Test
    void faturaSil_bagliHareketYoksaSiler() {
        Fatura fatura = createFatura(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(kasaHareketRepository.findByFaturaId(1L)).thenReturn(List.of());
        when(bankaHareketiRepository.findByKaynakFaturaId(1L)).thenReturn(List.of());
        when(hareketRepository.countByFaturaId(1L)).thenReturn(0L);

        faturaService.faturaSil(1L);

        verify(faturaRepository).deleteById(1L);
    }

    @Test
    void tlKarsiligi_kayitliKuruKullanir() {
        Fatura fatura = createFatura(1L);
        fatura.setParaBirimi("USD");
        fatura.setKur(new BigDecimal("30"));

        BigDecimal sonuc = org.springframework.test.util.ReflectionTestUtils
                .invokeMethod(faturaService, "tlKarsiliginaCevir", fatura, new BigDecimal("10"));

        assertNotNull(sonuc);
        assertEquals(0, new BigDecimal("300.00").compareTo(sonuc));
        // Kayitli kur varken canli kur servisine gidilmemeli.
        verify(tcmbKurService, never()).cevir(any(), anyString(), anyString());
    }

    @Test
    void tlKarsiligi_kayitliKurYoksaCanliKuruKullanir() {
        Fatura fatura = createFatura(1L);
        fatura.setParaBirimi("USD");
        when(tcmbKurService.cevir(any(), eq("USD"), eq("TRY"))).thenReturn(new BigDecimal("320"));

        BigDecimal sonuc = org.springframework.test.util.ReflectionTestUtils
                .invokeMethod(faturaService, "tlKarsiliginaCevir", fatura, new BigDecimal("10"));

        assertNotNull(sonuc);
        assertEquals(0, new BigDecimal("320").compareTo(sonuc));
    }

    @Test
    void faturaSil_throwsWhenNotFound() {
        when(faturaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> faturaService.faturaSil(99L));
    }

    @Test
    void faturaSil_kilitliDonemdeReddedilir() {
        Fatura fatura = createFatura(1L);
        fatura.setSirketId(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        doThrow(new com.raspel.erp.exception.BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(eq(1L), any(LocalDate.class), anyString());

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaSil(1L));

        verify(faturaRepository, never()).deleteById(anyLong());
    }

    @Test
    void faturaSil_kilitKontroluFaturaTarihineGoreYapilir() {
        Fatura fatura = createFatura(1L);
        fatura.setSirketId(1L);
        LocalDate belgeTarihi = LocalDate.now().minusDays(40);
        fatura.setTarih(belgeTarihi);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(kasaHareketRepository.findByFaturaId(1L)).thenReturn(List.of());
        when(bankaHareketiRepository.findByKaynakFaturaId(1L)).thenReturn(List.of());
        when(hareketRepository.countByFaturaId(1L)).thenReturn(0L);

        faturaService.faturaSil(1L);

        verify(donemService).kilitKontrol(eq(1L), eq(belgeTarihi), anyString());
        verify(faturaRepository).deleteById(1L);
    }

    @Test
    void faturaOlusturBelgeden_sifirFiyatiStokFiyatiylaDegistirmez() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Stok stok = createStok();
        stok.setSatisFiyati(BigDecimal.valueOf(500));
        when(stokRepository.findAllById(anyList())).thenReturn(List.of(stok));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.ONE)
                .birimFiyat(BigDecimal.ZERO).kdvOrani(BigDecimal.valueOf(20)).stokId(1L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura kayit = inv.getArgument(0);
            kayit.setId(1L);
            return kayit;
        });

        faturaService.faturaOlusturBelgeden(dto, 1L, null, null);

        ArgumentCaptor<Fatura> captor = ArgumentCaptor.forClass(Fatura.class);
        verify(faturaRepository).save(captor.capture());
        // Belge fiyatı 0 ise güncel stok fiyatı (500) devreye girmemeli.
        assertEquals(0, captor.getValue().getKalemler().get(0).getBirimFiyat()
                .compareTo(BigDecimal.ZERO));
        assertEquals(0, captor.getValue().getGenelToplam().compareTo(BigDecimal.ZERO));
    }

    @Test
    void cariFaturalari_listeler() {
        Fatura f = createFatura(1L);
        when(faturaRepository.findByCariHesapIdAndSirketIdOrderByTarihDesc(eq(1L), eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(f)));

        var result = faturaService.cariFaturalari(1L, 1L, Pageable.unpaged());

        assertEquals(1, result.getContent().size());
    }

    @Test
    void faturaYenidenHesapla_dryRunKaydetmezVeYeniToplamlariDoner() {
        Fatura fatura = createFatura(1L);
        fatura.setId(1L);
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K")
                .adet(BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(120))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));

        var dto = faturaService.faturaYenidenHesapla(1L, false);

        // 120 (KDV dahil) x2 = 240; net 200, kdv 40
        assertEquals(0, dto.getGenelToplam().compareTo(new BigDecimal("240")));
        assertEquals(0, dto.getAraToplam().compareTo(new BigDecimal("200")));
        assertEquals(0, dto.getKdv().compareTo(new BigDecimal("40")));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaYenidenHesapla_kaydetFaturayiGunceller() {
        Fatura fatura = createFatura(1L);
        fatura.setId(1L);
        FaturaKalem kalem = FaturaKalem.builder().id(1L).fatura(fatura).aciklama("K")
                .adet(BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(120))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).stokId(1L).build();
        fatura.getKalemler().add(kalem);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);

        faturaService.faturaYenidenHesapla(1L, true);

        assertEquals(0, fatura.getGenelToplam().compareTo(new BigDecimal("240")));
        assertEquals(0, fatura.getAraToplam().compareTo(new BigDecimal("200")));
        assertEquals(0, kalem.getTutar().compareTo(new BigDecimal("240")));
        verify(faturaRepository).save(fatura);
    }

    @Test
    void faturaOlustur_taksit_satisindaPlanOlusturulur() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.ONE)
                .birimFiyat(BigDecimal.valueOf(1200)).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).odemeYontemi("TAKSIT").taksitKurum("Banka").taksitSayisi(3)
                .kalemler(List.of(kalem)).build();
        Fatura saved = createFatura(1L);
        saved.setId(1L);
        saved.setOdemeYontemi("TAKSIT");
        when(faturaRepository.save(any(Fatura.class))).thenReturn(saved);

        faturaService.faturaOlustur(dto, 1L, null, null);

        verify(taksitService).planOlustur(any(com.raspel.erp.dto.finans.TaksitPlanDTO.class), eq(1L));
    }

    @Test
    void faturaNumarasiIleGetir_bulur() {
        Fatura fatura = createFatura(1L);
        fatura.setFaturaNumarasi("FTR-1-2026-000001");
        when(faturaRepository.findFirstBySirketIdAndFaturaNumarasiIgnoreCase(1L, "FTR-1-2026-000001"))
                .thenReturn(Optional.of(fatura));

        var dto = faturaService.faturaNumarasiIleGetir("FTR-1-2026-000001", 1L);

        assertEquals("FTR-1-2026-000001", dto.getFaturaNumarasi());
    }

    @Test
    void faturaNumarasiIleGetir_bulunamazsaHata() {
        when(faturaRepository.findFirstBySirketIdAndFaturaNumarasiIgnoreCase(1L, "YOK"))
                .thenReturn(Optional.empty());

        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> faturaService.faturaNumarasiIleGetir("YOK", 1L));
    }

    @Test
    void faturaParaIzi_kasaBankaVeIadeBirlestirir() {
        Fatura fatura = createFatura(1L);
        fatura.setKasaId(10L);
        fatura.setBankaId(20L);
        fatura.setIrsaliyeId(30L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));

        com.raspel.erp.entity.finans.Kasa kasa =
                com.raspel.erp.entity.finans.Kasa.builder().id(10L).ad("Merkez Kasa").build();
        com.raspel.erp.entity.finans.KasaHareket kh =
                com.raspel.erp.entity.finans.KasaHareket.builder()
                        .id(100L).kasa(kasa).tur("GIRIS").tutar(BigDecimal.valueOf(500))
                        .hareketTarihi(LocalDate.of(2026, 1, 1)).aciklama("Tahsilat")
                        .kaynakTip("FATURA").build();
        when(kasaHareketRepository.findByFaturaId(1L)).thenReturn(List.of(kh));

        com.raspel.erp.entity.finans.BankaHareketi bh =
                com.raspel.erp.entity.finans.BankaHareketi.builder()
                        .id(200L).bankaId(20L).tarih(LocalDate.of(2026, 1, 2))
                        .borc(BigDecimal.ZERO).alacak(BigDecimal.valueOf(300)).eslestirildi(false)
                        .aciklama("Havale").kaynakTip("FATURA").build();
        when(bankaHareketiRepository.findByKaynakFaturaId(1L)).thenReturn(List.of(bh));
        when(bankaRepository.findById(20L)).thenReturn(Optional.of(
                com.raspel.erp.entity.finans.Banka.builder().id(20L).ad("Ziraat").build()));
        when(kasaRepository.findById(10L)).thenReturn(Optional.of(kasa));

        com.raspel.erp.entity.ticaret.Iade iade =
                com.raspel.erp.entity.ticaret.Iade.builder()
                        .id(300L).faturaId(1L).tur("SATIS").tarih(LocalDate.of(2026, 1, 3))
                        .tutar(BigDecimal.valueOf(50)).durum("ONAYLANDI").aciklama("Iade").build();
        when(iadeRepository.findByFaturaIdInAndSirketId(anyList(), any())).thenReturn(List.of(iade));

        var sonuc = faturaService.faturaParaIzi(1L);

        assertEquals(1, sonuc.getKasaHareketleri().size());
        assertEquals("Merkez Kasa", sonuc.getKasaHareketleri().get(0).getHesapAd());
        assertEquals(1, sonuc.getBankaHareketleri().size());
        assertEquals("GIRIS", sonuc.getBankaHareketleri().get(0).getTur());
        assertEquals("Ziraat", sonuc.getBankaHareketleri().get(0).getHesapAd());
        assertEquals(1, sonuc.getIadeler().size());
        assertEquals(30L, sonuc.getIrsaliyeId());
    }

    // ------------------------------------------------------------------
    // Cari defter (mutabakat): fatura + peşin tahsilat satırları
    // ------------------------------------------------------------------

    /** KaynakHareketiYaz çağrılarını gerçek satırlara çeviren yardımcı. */
    private List<Hareket> defteriSimuleEt() {
        List<Hareket> yazilanlar = new ArrayList<>();
        when(hareketService.kaynakHareketiYaz(anyLong(), any(Hareket.HareketTuru.class), any(),
                any(), any(), anyString(), anyLong(), any()))
                .thenAnswer(inv -> {
                    Hareket h = Hareket.builder()
                            .cariHesap(createCariHesap())
                            .tur(inv.getArgument(1, Hareket.HareketTuru.class))
                            .tutar(inv.getArgument(2))
                            .hareketTarihi(inv.getArgument(3))
                            .aciklama(inv.getArgument(4))
                            .kaynakTip(inv.getArgument(5))
                            .kaynakId(inv.getArgument(6))
                            .build();
                    h.setId((long) (yazilanlar.size() + 1));
                    yazilanlar.add(h);
                    return h;
                });
        return yazilanlar;
    }

    private BigDecimal bakiyeEtkileriToplami(List<Hareket> hareketler) {
        return hareketler.stream().map(Hareket::bakiyeEtkisi)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * DEĞİŞMEZ: peşin ödemeli faturada cari bakiyeye uygulanan toplam, deftere
     * yazılan satırların işaretli toplamına eşit olmalı; ayrıca ekstrede
     * fatura ve peşin tahsilat AYRI satır olarak görünmeli.
     */
    @Test
    void faturaOlustur_pesinTahsilatli_defterBakiyeIleMutabik() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });
        List<Hareket> defter = defteriSimuleEt();

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Hizmet").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("1000")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).odenenTutar(new BigDecimal("400"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals(2, defter.size(), "Fatura borcu ve peşin tahsilat ayrı defter satırı olmalı");
        Hareket faturaSatiri = defter.get(0);
        assertEquals(Hareket.HareketTuru.BORC, faturaSatiri.getTur());
        assertEquals(0, faturaSatiri.getTutar().compareTo(new BigDecimal("1000")));
        assertEquals(Hareket.KAYNAK_FATURA, faturaSatiri.getKaynakTip());
        assertEquals(1L, faturaSatiri.getKaynakId());
        Hareket tahsilatSatiri = defter.get(1);
        assertEquals(Hareket.HareketTuru.TAHSILAT, tahsilatSatiri.getTur());
        assertEquals(0, tahsilatSatiri.getTutar().compareTo(new BigDecimal("400")));
        assertEquals(Hareket.KAYNAK_FATURA, tahsilatSatiri.getKaynakTip());

        ArgumentCaptor<BigDecimal> bakiyeCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(cariHesapService).bakiyeGuncelle(eq(1L), bakiyeCaptor.capture());
        BigDecimal bakiyeEtkisi = bakiyeCaptor.getValue();
        // 1000 borç - 400 peşin tahsilat = 600 borç (negatif bakiye)
        assertEquals(0, bakiyeEtkisi.compareTo(new BigDecimal("-600")));
        assertEquals(0, bakiyeEtkileriToplami(defter).compareTo(bakiyeEtkisi),
                "cari.bakiye == SUM(hareket etkisi) korunmalı");
    }

    /** Alış faturasında yön terstir: ALACAK (borç) satırı + ODEME satırı. */
    @Test
    void faturaOlustur_alisPesinOdemeli_defterBakiyeIleMutabik() {
        CariHesap cari = createCariHesap();
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(9L);
            return f;
        });
        List<Hareket> defter = defteriSimuleEt();

        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("Hammadde").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("1000")).kdvOrani(BigDecimal.ZERO).build();
        FaturaDTO dto = FaturaDTO.builder().tur("ALIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L).odenenTutar(new BigDecimal("400"))
                .kalemler(List.of(kalem)).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        assertEquals(2, defter.size());
        assertEquals(Hareket.HareketTuru.ALACAK, defter.get(0).getTur());
        assertEquals(Hareket.HareketTuru.ODEME, defter.get(1).getTur());
        ArgumentCaptor<BigDecimal> bakiyeCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(cariHesapService).bakiyeGuncelle(eq(1L), bakiyeCaptor.capture());
        assertEquals(0, bakiyeCaptor.getValue().compareTo(new BigDecimal("600")));
        assertEquals(0, bakiyeEtkileriToplami(defter).compareTo(bakiyeCaptor.getValue()));
    }

    /** İptalde defter satırları soft-iptal edilir ve bakiye tam o etki kadar geri alınır. */
    @Test
    void faturaDurumGuncelle_iptal_defterSatirlariniTersKaydeder() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setGenelToplam(new BigDecimal("1000"));
        fatura.setOdenenTutar(new BigDecimal("400"));
        fatura.setKalanTutar(new BigDecimal("600"));
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        // Defterdeki aktif satırların işaretli toplamı: -1000 + 400 = -600
        when(hareketService.kaynakHareketleriniIptalEt(Hareket.KAYNAK_FATURA, 1L))
                .thenReturn(new BigDecimal("-600"));

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        verify(hareketService).kaynakHareketleriniIptalEt(Hareket.KAYNAK_FATURA, 1L);
        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("600"));
    }

    /** Defter satırı olmayan (bu düzeltmeden önce kesilmiş) faturada eski hesap korunur. */
    @Test
    void faturaDurumGuncelle_iptal_legacyDefterYoksaKalanUzerindenTersKayit() {
        Fatura fatura = createFatura(1L);
        fatura.setDurum(Fatura.FaturaDurum.KESILDI);
        fatura.setKalanTutar(new BigDecimal("120"));
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaRepository.save(any(Fatura.class))).thenReturn(fatura);
        when(hareketService.kaynakHareketleriniIptalEt(Hareket.KAYNAK_FATURA, 1L))
                .thenReturn(BigDecimal.ZERO);

        faturaService.faturaDurumGuncelle(1L, "IPTAL");

        verify(cariHesapService).bakiyeGuncelle(1L, new BigDecimal("120"));
    }

    private Fatura topluTestFaturasi() {
        Fatura f = createFatura(1L);
        f.setGenelToplam(BigDecimal.valueOf(100));
        f.setAraToplam(BigDecimal.valueOf(100));
        f.setKdv(BigDecimal.ZERO);
        FaturaKalem k = FaturaKalem.builder().fatura(f).aciklama("Kalem")
                .adet(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(120))
                .kdvOrani(BigDecimal.valueOf(20)).build();
        f.setKalemler(new ArrayList<>(List.of(k)));
        return f;
    }

    private void topluRepoHazirla(Fatura f) {
        when(faturaRepository.faturaIdleriniGetir(eq(1L), eq(0L), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(List.of(1L));
        when(faturaRepository.kalemlerleGetir(List.of(1L))).thenReturn(List.of(f));
        when(donemService.kilitliDonemler(1L)).thenReturn(List.of());
    }

    @Test
    void topluYenidenHesapla_dryRun_degisecekleriRaporlar() {
        Fatura f = topluTestFaturasi();
        topluRepoHazirla(f);

        var sonuc = faturaService.faturaTopluYenidenHesapla(1L, null, null, null, false);

        assertFalse(sonuc.isKaydet());
        assertEquals(1, sonuc.getDegisecek());
        assertEquals(0, sonuc.getKilitliAtlanan());
        assertEquals(0, BigDecimal.valueOf(120).compareTo(sonuc.getYeniToplam()));
        verify(faturaRepository, never()).save(any());
    }

    @Test
    void topluYenidenHesapla_kaydet_uygularVeGecmisYazar() {
        Fatura f = topluTestFaturasi();
        topluRepoHazirla(f);
        when(faturaGecmisService.snapshot(any())).thenReturn("{}");
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(i -> i.getArgument(0));

        var sonuc = faturaService.faturaTopluYenidenHesapla(1L, null, null, null, true);

        assertTrue(sonuc.isKaydet());
        assertEquals(1, sonuc.getDegisecek());
        assertEquals(0, BigDecimal.valueOf(120).compareTo(f.getGenelToplam()));
        verify(faturaRepository).save(any(Fatura.class));
        verify(faturaGecmisService).kaydet(any(), any(), any(), any(), any());
    }

    @Test
    void topluYenidenHesapla_kilitliDonemAtlanir() {
        Fatura f = topluTestFaturasi();
        when(faturaRepository.faturaIdleriniGetir(eq(1L), eq(0L), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(List.of(1L));
        when(faturaRepository.kalemlerleGetir(List.of(1L))).thenReturn(List.of(f));
        when(donemService.kilitliDonemler(1L)).thenReturn(List.of(
                com.raspel.erp.entity.sistem.Donem.builder()
                        .baslangic(LocalDate.of(2020, 1, 1))
                        .bitis(LocalDate.of(2030, 12, 31))
                        .build()));

        var sonuc = faturaService.faturaTopluYenidenHesapla(1L, null, null, null, true);

        assertEquals(1, sonuc.getKilitliAtlanan());
        assertEquals(0, sonuc.getDegisecek());
        verify(faturaRepository, never()).save(any());
    }

    @Test
    void topluYenidenHesapla_gecersizTurHataVerir() {
        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaTopluYenidenHesapla(1L, null, null, "GECERSIZ", false));
    }

    @Test
    void faturaParaIzi_bulunamazsaHata() {
        when(faturaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> faturaService.faturaParaIzi(99L));
    }

    @Test
    void ozet_toplamlariDoner() {
        when(faturaRepository.ozetFiltreli(eq(1L), isNull(), any(), any(),
                eq(Fatura.FaturaTur.SATIS), eq(Fatura.FaturaDurum.KESILDI), isNull(), isNull(), isNull(), any(LocalDate.class)))
                .thenReturn(new Object[]{ 7L, new BigDecimal("125000"), new BigDecimal("90000"), new BigDecimal("35000") });

        var ozet = faturaService.ozet(1L, "SATIS", LocalDate.now().minusMonths(1), LocalDate.now());

        assertEquals(7L, ozet.getAdet());
        assertEquals(0, ozet.getCiro().compareTo(new BigDecimal("125000")));
        assertEquals(0, ozet.getTahsilEdilen().compareTo(new BigDecimal("90000")));
        assertEquals(0, ozet.getKalan().compareTo(new BigDecimal("35000")));
    }

    @Test
    void ozet_tumAktifFiltreleriRepoYaGecirir() {
        when(faturaRepository.ozetFiltreli(eq(1L), eq("%acme%"), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)),
                eq(Fatura.FaturaTur.ALIS), eq(Fatura.FaturaDurum.TASLAK), eq("KISMI"), eq(true), eq(true), any(LocalDate.class)))
                .thenReturn(new Object[]{ 2L, new BigDecimal("1000"), new BigDecimal("400"), new BigDecimal("600") });

        var ozet = faturaService.ozet(1L, "acme", "ALIS", "TASLAK", "KISMI", true, true,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

        assertEquals(2L, ozet.getAdet());
        verify(faturaRepository).ozetFiltreli(eq(1L), eq("%acme%"), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)),
                eq(Fatura.FaturaTur.ALIS), eq(Fatura.FaturaDurum.TASLAK), eq("KISMI"), eq(true), eq(true), any(LocalDate.class));
    }

    @Test
    void ozet_durumVerilmezseKesildiKullanir() {
        when(faturaRepository.ozetFiltreli(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new Object[]{ 0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO });

        faturaService.ozet(1L, null, null, null, null, null, null, null, null);

        verify(faturaRepository).ozetFiltreli(eq(1L), isNull(), isNull(), isNull(),
                eq(Fatura.FaturaTur.SATIS), eq(Fatura.FaturaDurum.KESILDI), isNull(), isNull(), isNull(), any(LocalDate.class));
    }

    @Test
    void ozet_bosSonucSifirDoner() {
        when(faturaRepository.ozetFiltreli(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new Object[]{});

        var ozet = faturaService.ozet(1L, null, null, null);

        assertEquals(0L, ozet.getAdet());
        assertEquals(0, ozet.getCiro().compareTo(BigDecimal.ZERO));
    }

    // N+1 regresyonu: kritik stok uyarisi icin her stok icin ayri findById
    // cagriliyordu; kalem sayisi kadar ek sorgu uretiliyordu. Artik tek
    // findAllById cagrisi yeterlidir.
    @Test
    void kritikStokUyarisiGonder_stoklariTekSorgudaYukler() throws Exception {
        Stok s1 = new Stok();
        s1.setId(10L);
        s1.setAd("Ürün A");
        s1.setMiktar(BigDecimal.ONE);
        s1.setMinMiktar(new BigDecimal("5"));
        Stok s2 = new Stok();
        s2.setId(11L);
        s2.setAd("Ürün B");
        s2.setMiktar(BigDecimal.ZERO);
        s2.setMinMiktar(new BigDecimal("5"));

        when(sirketRepository.findById(1L)).thenReturn(Optional.of(
                com.raspel.erp.entity.sistem.Sirket.builder().email("info@abc.com").build()));
        when(stokRepository.findAllById(any())).thenReturn(List.of(s1, s2));

        java.lang.reflect.Method m = FaturaService.class.getDeclaredMethod(
                "kritikStokUyarisiGonder", List.class, Long.class);
        m.setAccessible(true);
        m.invoke(faturaService, List.of(10L, 11L), 1L);

        ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(stokRepository, times(1)).findAllById(captor.capture());
        assertEquals(Set.of(10L, 11L), new java.util.HashSet<>(captor.getValue()));
        verify(stokRepository, never()).findById(any());
    }

    @Test
    void kritikStokUyarisiGonder_bosListeSorguYapmaz() throws Exception {
        java.lang.reflect.Method m = FaturaService.class.getDeclaredMethod(
                "kritikStokUyarisiGonder", List.class, Long.class);
        m.setAccessible(true);
        m.invoke(faturaService, List.of(), 1L);
        m.invoke(faturaService, null, 1L);

        verify(stokRepository, never()).findAllById(any());
        verify(stokRepository, never()).findById(any());
    }

    @Test
    void faturaOlustur_pasifCariReddedilir() {
        com.raspel.erp.entity.finans.CariHesap cari = createCariHesap();
        cari.setAktif(false);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.ONE)
                .birimFiyat(BigDecimal.TEN).kdvOrani(BigDecimal.valueOf(20)).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_taslaktaOlmayanStokReddedilir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        FaturaKalemDTO kalem = FaturaKalemDTO.builder().aciklama("K").adet(BigDecimal.ONE)
                .birimFiyat(BigDecimal.TEN).kdvOrani(BigDecimal.valueOf(20)).stokId(999L).build();
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .cariHesapId(1L).kalemler(List.of(kalem)).build();

        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    // --- Karma / parçalı ödeme (v1.49) ---

    private FaturaKalemDTO yuzKalemi() {
        return FaturaKalemDTO.builder().aciklama("Kalem").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100")).kdvOrani(BigDecimal.ZERO).build();
    }

    @Test
    void faturaOlustur_karmaNakitVeVeresiye_ozetVeTahsilatDogrulanir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        Fatura[] kaydedilen = new Fatura[1];
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            kaydedilen[0] = f;
            return f;
        });
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L)
                .odemeler(List.of(
                        FaturaOdemeDTO.builder().odemeYontemi("NAKIT").tutar(new BigDecimal("40")).kasaId(5L).build(),
                        FaturaOdemeDTO.builder().odemeYontemi("VERESIYE").tutar(new BigDecimal("60")).build()))
                .kalemler(List.of(yuzKalemi())).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        Fatura f = kaydedilen[0];
        assertEquals("KARMA", f.getOdemeYontemi());
        assertEquals("KISMI_ODENDI", f.getOdemeDurumu());
        assertEquals(0, f.getOdenenTutar().compareTo(new BigDecimal("40")));
        assertEquals(0, f.getKalanTutar().compareTo(new BigDecimal("60")));
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("1040.00")), "Sadece nakit kısım kasaya girmeli");
        verify(faturaOdemeRepository).saveAll(argThat(list -> {
            var it = list.iterator();
            boolean ilk = it.hasNext() && "NAKIT".equals(it.next().getOdemeYontemi());
            boolean ikinci = it.hasNext() && "VERESIYE".equals(it.next().getOdemeYontemi());
            return ilk && ikinci && !it.hasNext();
        }));
    }

    @Test
    void faturaOlustur_karmaKartPosVeNakit_komisyonHesaplanirBankaHareketiYazilmaz() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Kasa kasa = kasaHazirla(5L, "1000.00");
        when(kasaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(kasa));
        var pos = com.raspel.erp.entity.finans.PosTerminali.builder()
                .id(3L).ad("Ziraat POS").komisyonOrani(new BigDecimal("2")).sirketId(1L).build();
        when(posTerminaliRepository.findById(3L)).thenReturn(Optional.of(pos));
        Fatura[] kaydedilen = new Fatura[1];
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            kaydedilen[0] = f;
            return f;
        });
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L)
                .odemeler(List.of(
                        FaturaOdemeDTO.builder().odemeYontemi("NAKIT").tutar(new BigDecimal("40")).kasaId(5L).build(),
                        FaturaOdemeDTO.builder().odemeYontemi("KART").tutar(new BigDecimal("60"))
                                .posTerminaliId(3L).build()))
                .kalemler(List.of(yuzKalemi())).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        Fatura f = kaydedilen[0];
        assertEquals("KARMA", f.getOdemeYontemi());
        assertEquals("ODENDI", f.getOdemeDurumu());
        assertEquals(0, f.getOdenenTutar().compareTo(new BigDecimal("100")));
        assertEquals(0, f.getKalanTutar().compareTo(BigDecimal.ZERO));
        assertEquals(0, f.getKomisyonTutar().compareTo(new BigDecimal("1.20")));
        assertEquals("Ziraat POS", f.getPosAd());
        assertEquals(0, kasa.getBakiye().compareTo(new BigDecimal("1040.00")));
        verify(bankaHareketiRepository, never()).save(any(BankaHareketi.class));
    }

    @Test
    void faturaOlustur_veresiyeSatirindaCariYoksaReddedilir() {
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .odemeler(List.of(FaturaOdemeDTO.builder().odemeYontemi("VERESIYE")
                        .tutar(new BigDecimal("100")).build()))
                .kalemler(List.of(yuzKalemi())).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_tenderToplamiUyusmazsaReddedilir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L)
                .odemeler(List.of(FaturaOdemeDTO.builder().odemeYontemi("NAKIT")
                        .tutar(new BigDecimal("30")).build()))
                .kalemler(List.of(yuzKalemi())).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_gecersizTenderYontemiReddedilir() {
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .odemeler(List.of(FaturaOdemeDTO.builder().odemeYontemi("BITCOIN")
                        .tutar(new BigDecimal("100")).build()))
                .kalemler(List.of(yuzKalemi())).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> faturaService.faturaOlustur(dto, 1L, null, null));
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void faturaOlustur_yalnizVeresiyeTenderi_odenmediVeKalanTamdir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap()));
        Fatura[] kaydedilen = new Fatura[1];
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(inv -> {
            Fatura f = inv.getArgument(0);
            f.setId(1L);
            kaydedilen[0] = f;
            return f;
        });
        FaturaDTO dto = FaturaDTO.builder().tur("SATIS").durum("KESILDI").tarih(LocalDate.now())
                .cariHesapId(1L)
                .odemeler(List.of(FaturaOdemeDTO.builder().odemeYontemi("VERESIYE")
                        .tutar(new BigDecimal("100")).build()))
                .kalemler(List.of(yuzKalemi())).build();

        faturaService.faturaOlustur(dto, 1L, null, null);

        Fatura f = kaydedilen[0];
        assertEquals("VERESIYE", f.getOdemeYontemi());
        assertEquals("ODENMEDI", f.getOdemeDurumu());
        assertEquals(0, f.getOdenenTutar().compareTo(BigDecimal.ZERO));
        assertEquals(0, f.getKalanTutar().compareTo(new BigDecimal("100")));
        verify(kasaHareketRepository, never()).save(any(KasaHareket.class));
        verify(bankaHareketiRepository, never()).save(any(BankaHareketi.class));
    }

}
