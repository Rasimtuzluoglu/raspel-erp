package com.raspel.erp.service;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.SiparisDTO;
import com.raspel.erp.dto.ticaret.SiparisKalemDTO;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.SiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DashboardYayinService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.ticaret.FaturaService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.ticaret.SiparisService;

@ExtendWith(MockitoExtension.class)
class SiparisServiceTest {

    @Mock private SiparisRepository siparisRepository;
    @Mock private SiparisKalemRepository kalemRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private StokRepository stokRepository;
    @Mock private FaturaService faturaService;
    @Mock private SeriNoServisi seriNoServisi;
    @Mock private BildirimService bildirimService;
    @Mock private EmailService emailService;
    @Mock private TenantChecker tenantChecker;
    @Mock private com.raspel.erp.repository.sistem.GorevRepository gorevRepository;
    @Mock private com.raspel.erp.repository.ik.PersonelRepository personelRepository;
    @Mock private com.raspel.erp.config.CacheYardimci cacheYardimci;
    @Mock private com.raspel.erp.service.sistem.DonemService donemService;
    @Mock private com.raspel.erp.repository.muhasebe.IrsaliyeRepository irsaliyeRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.repository.sistem.KullaniciRepository kullaniciRepository;
    @Mock private com.raspel.erp.service.ticaret.TeslimatService teslimatService;
    @Mock private DashboardYayinService dashboardYayinService;
    @Mock private com.raspel.erp.service.muhasebe.IrsaliyeStokDurumu irsaliyeStokDurumu;
    @InjectMocks private SiparisService siparisService;

    private Siparis createSiparis(Long id) {
        Siparis s = new Siparis();
        s.setId(id);
        s.setSiparisNo("SPR-000" + id);
        s.setTarih(LocalDate.now());
        s.setCariHesapId(1L);
        s.setTur("SATIS");
        s.setDurum("TEKLIF");
        s.setAraToplam(BigDecimal.valueOf(1000));
        s.setKdv(BigDecimal.valueOf(200));
        s.setGenelToplam(BigDecimal.valueOf(1200));
        s.setSirketId(1L);
        s.setOlusturmaTarihi(LocalDateTime.now());
        return s;
    }

    @Test
    void tumunuGetir_returnsAll() {
        when(siparisRepository.findBySirketIdOrderByTarihDesc(1L, Pageable.unpaged())).thenReturn(new PageImpl<>(List.of(createSiparis(1L))));
        var result = siparisService.tumunuGetir(1L, Pageable.unpaged());
        assertEquals(1, result.getContent().size());
    }

    @Test
    void getir_returnsSiparis() {
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(createSiparis(1L)));
        var result = siparisService.getir(1L);
        assertEquals("SPR-0001", result.getSiparisNo());
    }

    @Test
    void getir_throwsWhenNotFound() {
        when(siparisRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> siparisService.getir(99L));
    }

    @Test
    void olustur_creates() {
        SiparisKalemDTO kalem = SiparisKalemDTO.builder().stokId(1L).aciklama("K").miktar(BigDecimal.valueOf(2))
                .birim("Adet").birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).build();
        SiparisDTO dto = SiparisDTO.builder().siparisNo("SPR-999").tarih(LocalDate.now())
                .cariHesapId(1L).aciklama("Test").araToplam(BigDecimal.valueOf(1000)).kdv(BigDecimal.valueOf(200))
                .genelToplam(BigDecimal.valueOf(1200)).sirketId(1L).kalemler(List.of(kalem)).build();
        Siparis saved = createSiparis(1L);
        when(siparisRepository.save(any(Siparis.class))).thenReturn(saved);
        var result = siparisService.olustur(dto, 1L);
        assertNotNull(result);
    }

    @Test
    void olustur_krediLimitiAsilirsaUyariGonderir() {
        // Faz 2.1: proaktif kredi limiti uyarısı (engellemez).
        SiparisKalemDTO kalem = SiparisKalemDTO.builder().stokId(1L).aciklama("K").miktar(BigDecimal.ONE)
                .birim("Adet").birimFiyat(BigDecimal.valueOf(1200)).kdvOrani(BigDecimal.ZERO)
                .tutar(BigDecimal.valueOf(1200)).build();
        SiparisDTO dto = SiparisDTO.builder().siparisNo("SPR-777").tarih(LocalDate.now())
                .cariHesapId(1L).sirketId(1L).kalemler(List.of(kalem)).build();
        Siparis saved = createSiparis(1L);
        when(siparisRepository.save(any(Siparis.class))).thenReturn(saved);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(
                com.raspel.erp.entity.finans.CariHesap.builder().id(1L).ad("Riskli Cari")
                        .krediLimiti(BigDecimal.valueOf(1000)).bakiye(BigDecimal.valueOf(-500)).build()));

        siparisService.olustur(dto, 1L);

        verify(bildirimService).bildirimGonder(eq(1L), eq("KREDI_LIMITI"), anyString(), anyString());
    }

    @Test
    void olustur_krediLimitiAsilmazsaUyariGondermez() {
        SiparisKalemDTO kalem = SiparisKalemDTO.builder().stokId(1L).aciklama("K").miktar(BigDecimal.ONE)
                .birim("Adet").birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.ZERO)
                .tutar(BigDecimal.valueOf(100)).build();
        SiparisDTO dto = SiparisDTO.builder().siparisNo("SPR-778").tarih(LocalDate.now())
                .cariHesapId(1L).sirketId(1L).kalemler(List.of(kalem)).build();
        when(siparisRepository.save(any(Siparis.class))).thenReturn(createSiparis(1L));
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(
                com.raspel.erp.entity.finans.CariHesap.builder().id(1L).ad("Normal Cari")
                        .krediLimiti(BigDecimal.valueOf(10000)).bakiye(BigDecimal.ZERO).build()));

        siparisService.olustur(dto, 1L);

        verify(bildirimService, never()).bildirimGonder(eq(1L), eq("KREDI_LIMITI"), anyString(), anyString());
    }

    @Test
    void durumGuncelle_updates() {
        Siparis siparis = createSiparis(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(siparis));
        when(siparisRepository.save(any(Siparis.class))).thenReturn(siparis);
        var result = siparisService.durumGuncelle(1L, "SIPARIS");
        assertEquals("SIPARIS", result.getDurum());
    }

    @Test
    void durumGuncelle_throwsWhenNotFound() {
        when(siparisRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> siparisService.durumGuncelle(99L, "SIPARIS"));
    }

    @Test
    void durumGuncelle_faturaKesilirkenSevkEdilmisIrsaliyeFaturayaBaglanir() {
        // K1: irsaliye durumu SEVK_EDILDI olsa da fatura bulunup bağlanmalı; böylece
        // fatura stok düşümünü tekrar yapmaz.
        Siparis siparis = createSiparis(1L);
        siparis.setDurum("SIPARIS");
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(siparis));
        when(faturaRepository.findBySiparisId(1L)).thenReturn(List.of());
        com.raspel.erp.entity.muhasebe.Irsaliye irsaliye = new com.raspel.erp.entity.muhasebe.Irsaliye();
        irsaliye.setId(9L);
        irsaliye.setDurum("SEVK_EDILDI");
        irsaliye.setSirketId(1L);
        when(irsaliyeRepository.findBySirketIdAndSiparisId(1L, 1L)).thenReturn(List.of(irsaliye));
        when(irsaliyeStokDurumu.stokIslenmis(irsaliye)).thenReturn(true);
        when(kalemRepository.findBySiparisId(1L)).thenReturn(List.of(
                com.raspel.erp.entity.ticaret.SiparisKalem.builder().id(1L).siparisId(1L).stokId(10L)
                        .miktar(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(100))
                        .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(120)).build()));
        when(faturaService.faturaOlusturBelgeden(any(), eq(1L), any(), any()))
                .thenReturn(com.raspel.erp.dto.ticaret.FaturaDTO.builder()
                        .id(50L).faturaNumarasi("FTR-50").build());
        when(irsaliyeRepository.findById(9L)).thenReturn(Optional.of(irsaliye));
        when(irsaliyeRepository.save(any(com.raspel.erp.entity.muhasebe.Irsaliye.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(siparisRepository.save(any(Siparis.class))).thenAnswer(inv -> inv.getArgument(0));

        var sonuc = siparisService.durumGuncelle(1L, "FATURA_KESILDI");

        assertEquals("FATURA_KESILDI", sonuc.getDurum());
        assertEquals(50L, irsaliye.getFaturaId());
        org.mockito.ArgumentCaptor<com.raspel.erp.dto.ticaret.FaturaDTO> captor =
                org.mockito.ArgumentCaptor.forClass(com.raspel.erp.dto.ticaret.FaturaDTO.class);
        verify(faturaService).faturaOlusturBelgeden(captor.capture(), eq(1L), any(), any());
        assertEquals(9L, captor.getValue().getIrsaliyeId());
    }

    // soforAta icindeki teslimat kaydi ayni @Transactional'a katilir. Beklenmeyen
    // bir hata yutulursa rollback zaten isaretlenmis olur ve commit aninda
    // UnexpectedRollbackException firlatilir; ayrica kullaniciya basarili sonuc
    // donerken teslimat kaydi hic olusmaz. Bu yuzden yalnizca eszamanli kayit
    // (unique kisit) durumu yutulur.
    @Test
    void soforAta_teslimatKaydiBeklenmeyenHataIseYutulmaz() {
        Siparis s = createSiparis(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(s));
        when(siparisRepository.save(any(Siparis.class))).thenReturn(s);
        when(kullaniciRepository.findById(5L)).thenReturn(Optional.of(
                com.raspel.erp.entity.sistem.Kullanici.builder().id(5L).role("DRIVER").displayName("Ali").build()));
        when(teslimatService.gecerliSurucu(any())).thenReturn(true);
        doThrow(new IllegalStateException("beklenmeyen hata"))
                .when(teslimatService).siparisTeslimatiUpsert(eq(1L), eq(5L), any(), any(), any());

        assertThrows(IllegalStateException.class, () -> siparisService.soforAta(1L, 5L, 1L));
    }

    @Test
    void soforAta_eszamanliTeslimatKaydiYutulur() {
        Siparis s = createSiparis(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(s));
        when(siparisRepository.save(any(Siparis.class))).thenReturn(s);
        when(kullaniciRepository.findById(5L)).thenReturn(Optional.of(
                com.raspel.erp.entity.sistem.Kullanici.builder().id(5L).role("DRIVER").displayName("Ali").build()));
        when(teslimatService.gecerliSurucu(any())).thenReturn(true);
        doThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate key"))
                .when(teslimatService).siparisTeslimatiUpsert(eq(1L), eq(5L), any(), any(), any());

        SiparisDTO sonuc = siparisService.soforAta(1L, 5L, 1L);

        assertEquals(5L, sonuc.getDriverId());
        assertEquals("Ali", sonuc.getDriverAd());
    }

    @Test
    void sil_deletes() {
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(createSiparis(1L)));
        siparisService.sil(1L);
        verify(kalemRepository).deleteBySiparisId(1L);
        verify(siparisRepository).deleteById(1L);
    }

    @Test
    void sil_throwsWhenFaturaKesildi() {
        Siparis s = createSiparis(1L);
        s.setDurum("FATURA_KESILDI");
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(s));
        assertThrows(RuntimeException.class, () -> siparisService.sil(1L));
    }

    @Test
    void isEmriOlustur_gorevOlusturur() {
        Siparis s = createSiparis(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(s));
        when(gorevRepository.save(any(com.raspel.erp.entity.sistem.Gorev.class))).thenAnswer(inv -> {
            com.raspel.erp.entity.sistem.Gorev g = inv.getArgument(0);
            g.setId(1L);
            return g;
        });

        var gorev = siparisService.isEmriOlustur(1L, null, "Test iş emri");

        assertNotNull(gorev);
        assertEquals("İş Emri: " + s.getSiparisNo(), gorev.getAd());
        assertEquals("YAPILACAK", gorev.getDurum());
        verify(gorevRepository).save(any(com.raspel.erp.entity.sistem.Gorev.class));
    }

    // ------------------------------------------------------------------
    // Fatura tarihi = sipariş tarihi, fiyat = sipariş kalemindeki fiyat
    // ------------------------------------------------------------------

    @Test
    void durumGuncelle_faturaTarihiVeFiyatiSiparistenAlinir() {
        LocalDate siparisTarihi = LocalDate.now().minusDays(10);
        Siparis siparis = createSiparis(1L);
        siparis.setTarih(siparisTarihi);
        siparis.setDurum("SIPARIS");
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(siparis));
        when(faturaRepository.findBySiparisId(1L)).thenReturn(List.of());
        when(irsaliyeRepository.findBySirketIdAndSiparisId(1L, 1L)).thenReturn(List.of());
        when(kalemRepository.findBySiparisId(1L)).thenReturn(List.of(
                com.raspel.erp.entity.ticaret.SiparisKalem.builder().id(1L).siparisId(1L).stokId(10L)
                        .miktar(BigDecimal.ONE).birimFiyat(BigDecimal.valueOf(100))
                        .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(120)).build()));
        when(faturaService.faturaOlusturBelgeden(any(), eq(1L), any(), any()))
                .thenReturn(com.raspel.erp.dto.ticaret.FaturaDTO.builder()
                        .id(50L).faturaNumarasi("FTR-50").build());
        when(siparisRepository.save(any(Siparis.class))).thenAnswer(inv -> inv.getArgument(0));

        siparisService.durumGuncelle(1L, "FATURA_KESILDI");

        org.mockito.ArgumentCaptor<com.raspel.erp.dto.ticaret.FaturaDTO> captor =
                org.mockito.ArgumentCaptor.forClass(com.raspel.erp.dto.ticaret.FaturaDTO.class);
        verify(faturaService).faturaOlusturBelgeden(captor.capture(), eq(1L), any(), any());
        assertEquals(siparisTarihi, captor.getValue().getTarih(),
                "Fatura tarihi bugün değil sipariş tarihi olmalı");
        assertEquals(0, captor.getValue().getKalemler().get(0).getBirimFiyat()
                .compareTo(BigDecimal.valueOf(100)), "Fiyat sipariş kaleminden taşınmalı");
    }

    @Test
    void guncelle_siparisNoYoksaMevcutNumarayiKorur() {
        Siparis siparis = createSiparis(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(siparis));
        when(siparisRepository.save(any(Siparis.class))).thenAnswer(inv -> inv.getArgument(0));
        SiparisKalemDTO kalem = SiparisKalemDTO.builder().aciklama("Kalem").miktar(BigDecimal.ONE)
                .birimFiyat(BigDecimal.valueOf(100)).kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(120)).build();
        SiparisDTO dto = SiparisDTO.builder().cariHesapId(1L).tarih(LocalDate.now())
                .durum("SIPARIS").aciklama("guncel").kalemler(List.of(kalem)).build();

        SiparisDTO sonuc = siparisService.guncelle(1L, dto);

        assertEquals("SPR-0001", sonuc.getSiparisNo());
        assertEquals("guncel", sonuc.getAciklama());
    }

}
