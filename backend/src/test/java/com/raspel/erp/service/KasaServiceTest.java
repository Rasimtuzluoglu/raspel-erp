package com.raspel.erp.service;

import com.raspel.erp.dto.finans.KasaDTO;
import com.raspel.erp.dto.finans.KasaHareketDTO;
import com.raspel.erp.config.TenantChecker;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.service.finans.KasaService;
import com.raspel.erp.repository.sistem.KategoriRepository;

@ExtendWith(MockitoExtension.class)
class KasaServiceTest {

    @Mock private KasaRepository kasaRepository;
    @Mock private KasaHareketRepository kasaHareketRepository;
    @Mock private BankaRepository bankaRepository;
    @Mock private com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    @Mock private KategoriRepository kategoriRepository;
    @Mock private com.raspel.erp.service.sistem.AuditLogService auditLogService;
    @Mock private TenantChecker tenantChecker;
    @Mock private com.raspel.erp.config.CacheYardimci cacheYardimci;
    @Mock private com.raspel.erp.service.sistem.DonemService donemService;
    @Mock private com.raspel.erp.repository.finans.HareketRepository hareketRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;
    @org.mockito.Spy private com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi =
            new com.raspel.erp.service.finans.DovizKurYardimcisi(null);
    @InjectMocks private KasaService kasaService;

    private Kasa createKasa(Long id) {
        Kasa k = new Kasa();
        k.setId(id);
        k.setAd("Kasa " + id);
        k.setBakiye(BigDecimal.valueOf(5000));
        k.setOlusturmaTarihi(LocalDateTime.now());
        return k;
    }

    @Test
    void tumKasalarGetir_returnsAll() {
        when(kasaRepository.findBySirketId(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createKasa(1L), createKasa(2L))));
        var result = kasaService.tumKasalarGetir(1L, Pageable.unpaged());
        assertEquals(2, result.getContent().size());
    }

    @Test
    void kasaGetir_returnsKasa() {
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(createKasa(1L)));
        var result = kasaService.kasaGetir(1L);
        assertEquals("Kasa 1", result.getAd());
    }

    @Test
    void kasaGetir_throwsWhenNotFound() {
        when(kasaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> kasaService.kasaGetir(99L));
    }

    @Test
    void kasaOlustur_creates() {
        KasaDTO dto = KasaDTO.builder().ad("Yeni Kasa").build();
        Kasa saved = createKasa(1L);
        saved.setAd("Yeni Kasa");
        when(kasaRepository.save(any(Kasa.class))).thenReturn(saved);
        var result = kasaService.kasaOlustur(dto, 1L);
        assertEquals("Yeni Kasa", result.getAd());
    }

    @Test
    void kasaGuncelle_updates() {
        Kasa existing = createKasa(1L);
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(existing));
        KasaDTO dto = KasaDTO.builder().ad("Guncel Kasa").build();
        when(kasaRepository.save(any(Kasa.class))).thenReturn(existing);
        var result = kasaService.kasaGuncelle(1L, dto);
        assertEquals("Guncel Kasa", result.getAd());
    }

    @Test
    void kasaGuncelle_throwsWhenNotFound() {
        when(kasaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> kasaService.kasaGuncelle(99L, new KasaDTO()));
    }

    @Test
    void kasaSil_deletes() {
        Kasa k = createKasa(1L);
        k.setBakiye(BigDecimal.ZERO);
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(k));
        when(kasaHareketRepository.countByKasaId(1L)).thenReturn(0L);
        kasaService.kasaSil(1L);
        verify(kasaRepository).deleteById(1L);
    }

    @Test
    void kasaSil_throwsWhenHasBakiye() {
        Kasa k = createKasa(1L);
        k.setBakiye(BigDecimal.valueOf(5000));
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(k));
        assertThrows(RuntimeException.class, () -> kasaService.kasaSil(1L));
    }

    @Test
    void kasaSil_throwsWhenHasHareket() {
        Kasa k = createKasa(1L);
        k.setBakiye(BigDecimal.ZERO);
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(k));
        when(kasaHareketRepository.countByKasaId(1L)).thenReturn(2L);
        assertThrows(RuntimeException.class, () -> kasaService.kasaSil(1L));
    }

    @Test
    void kasaHareketleriGetir_returnsHareketler() {
        Kasa kasa = createKasa(1L);
        KasaHareket h = KasaHareket.builder().id(1L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(kasa));
        when(kasaHareketRepository.findByKasaIdOrderByHareketTarihiDesc(1L)).thenReturn(List.of(h));
        var result = kasaService.kasaHareketleriGetir(1L);
        assertEquals(1, result.size());
    }

    @Test
    void hareketEkle_gelir_artirirBakiye() {
        Kasa kasa = createKasa(1L);
        kasa.setSirketId(1L);
        kasa.setBakiye(BigDecimal.valueOf(5000));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        KasaHareketDTO dto = KasaHareketDTO.builder().kasaId(1L).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        KasaHareket h = KasaHareket.builder().id(1L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenReturn(h);
        var result = kasaService.hareketEkle(dto);
        assertEquals(BigDecimal.valueOf(6000), kasa.getBakiye());
        assertNotNull(result);
        verify(dashboardYayinService).yayinla(eq(1L), eq("KASA"), contains("GELIR"));
    }

    @Test
    void hareketEkle_gider_azaltirBakiye() {
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(5000));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        KasaHareketDTO dto = KasaHareketDTO.builder().kasaId(1L).tur("GIDER")
                .tutar(BigDecimal.valueOf(2000)).hareketTarihi(LocalDate.now()).build();
        KasaHareket h = KasaHareket.builder().id(1L).kasa(kasa).tur("GIDER")
                .tutar(BigDecimal.valueOf(2000)).hareketTarihi(LocalDate.now()).build();
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenReturn(h);
        var result = kasaService.hareketEkle(dto);
        assertEquals(BigDecimal.valueOf(3000), kasa.getBakiye());
    }

    @Test
    void hareketSil_gerialir() {
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(5000));
        KasaHareket h = KasaHareket.builder().id(1L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        when(kasaHareketRepository.findById(1L)).thenReturn(Optional.of(h));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        kasaService.hareketSil(1L);
        assertEquals(BigDecimal.valueOf(4000), kasa.getBakiye());
        verify(kasaHareketRepository).deleteById(1L);
    }

    @Test
    void hareketEkle_kilitliDonem_reddedilir() {
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(5000));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        doThrow(new com.raspel.erp.exception.BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(any(), any(), anyString());
        KasaHareketDTO dto = KasaHareketDTO.builder().kasaId(1L).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();

        assertThrows(com.raspel.erp.exception.BusinessException.class, () -> kasaService.hareketEkle(dto));
        verify(kasaHareketRepository, never()).save(any());
    }

    @Test
    void hareketSil_kilitliDonem_reddedilir() {
        Kasa kasa = createKasa(1L);
        KasaHareket h = KasaHareket.builder().id(1L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now()).build();
        when(kasaHareketRepository.findById(1L)).thenReturn(Optional.of(h));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        doThrow(new com.raspel.erp.exception.BusinessException("Bu tarih kilitli"))
                .when(donemService).kilitKontrol(any(), any(), anyString());

        assertThrows(com.raspel.erp.exception.BusinessException.class, () -> kasaService.hareketSil(1L));
        verify(kasaHareketRepository, never()).deleteById(anyLong());
    }

    @Test
    void kasaAktar_aynıKasaHataFirlatir() {
        assertThrows(RuntimeException.class, () ->
                kasaService.kasaAktar(1L, 1L, BigDecimal.valueOf(100), null, 1L));
    }

    @Test
    void kasaAktar_yetersizBakiyeHataFirlatir() {
        Kasa kaynak = createKasa(1L);
        kaynak.setBakiye(BigDecimal.valueOf(50));
        Kasa hedef = createKasa(2L);
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kaynak));
        when(kasaRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(hedef));

        assertThrows(RuntimeException.class, () ->
                kasaService.kasaAktar(1L, 2L, BigDecimal.valueOf(100), null, 1L));
    }

    @Test
    void kasaAktar_basariliAktarim() {
        Kasa kaynak = createKasa(1L);
        kaynak.setBakiye(BigDecimal.valueOf(5000));
        Kasa hedef = createKasa(2L);
        hedef.setBakiye(BigDecimal.valueOf(1000));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kaynak));
        when(kasaRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(hedef));

        kasaService.kasaAktar(1L, 2L, BigDecimal.valueOf(1500), "Devir", 1L);

        assertEquals(BigDecimal.valueOf(3500), kaynak.getBakiye());
        assertEquals(BigDecimal.valueOf(2500), hedef.getBakiye());
        verify(kasaHareketRepository, times(2)).save(any(KasaHareket.class));
    }

    @Test
    void kasaBankayaAktar_basariliAktarim() {
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(5000));
        Banka banka = Banka.builder().id(3L).ad("Halkbank").bakiye(BigDecimal.valueOf(1000)).sirketId(1L).build();
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        when(bankaRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(banka));

        kasaService.kasaBankayaAktar(1L, 3L, BigDecimal.valueOf(2000), "Gün sonu", 1L);

        assertEquals(BigDecimal.valueOf(3000), kasa.getBakiye());
        assertEquals(BigDecimal.valueOf(3000), banka.getBakiye());
        verify(kasaHareketRepository).save(any(KasaHareket.class));
        // Banka tarafina da hareket yazilmali (kaynak izi).
        verify(bankaHareketiRepository).save(any(com.raspel.erp.entity.finans.BankaHareketi.class));
    }

    @Test
    void kasaBankayaAktar_yetersizBakiyeHataFirlatir() {
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(100));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        Banka banka = Banka.builder().id(3L).ad("Halkbank").bakiye(BigDecimal.ZERO).sirketId(1L).build();
        when(bankaRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(banka));

        assertThrows(RuntimeException.class, () ->
                kasaService.kasaBankayaAktar(1L, 3L, BigDecimal.valueOf(500), null, 1L));
    }

    @Test
    void bankaKasayaAktar_basariliAktarim() {
        Banka banka = Banka.builder().id(3L).ad("Halkbank").bakiye(BigDecimal.valueOf(5000)).sirketId(1L).build();
        Kasa kasa = createKasa(1L);
        kasa.setBakiye(BigDecimal.valueOf(1000));
        when(bankaRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(banka));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));

        kasaService.bankaKasayaAktar(3L, 1L, BigDecimal.valueOf(2000), "Para çekme", 1L);

        assertEquals(BigDecimal.valueOf(3000), banka.getBakiye());
        assertEquals(BigDecimal.valueOf(3000), kasa.getBakiye());
        verify(bankaHareketiRepository).save(any(com.raspel.erp.entity.finans.BankaHareketi.class));
        verify(kasaHareketRepository).save(any(KasaHareket.class));
    }

    @Test
    void bankaKasayaAktar_yetersizBakiyeHataFirlatir() {
        Banka banka = Banka.builder().id(3L).ad("Halkbank").bakiye(BigDecimal.valueOf(50)).sirketId(1L).build();
        Kasa kasa = createKasa(1L);
        when(bankaRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(banka));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));

        assertThrows(RuntimeException.class, () ->
                kasaService.bankaKasayaAktar(3L, 1L, BigDecimal.valueOf(500), null, 1L));
    }

    @Test
    void gunSonu_nakitTahsilatKirilimiVeBakiyeHesaplanir() {
        Kasa kasa = createKasa(1L);
        kasa.setSirketId(1L);
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(kasa));

        KasaHareket oncekiGun = KasaHareket.builder().id(10L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.of(2026, 9, 20)).build();
        KasaHareket tahsilat = KasaHareket.builder().id(11L).kasa(kasa).tur("GELIR")
                .tutar(BigDecimal.valueOf(500)).hareketTarihi(LocalDate.of(2026, 9, 21))
                .kaynakTip("TAHSILAT").kaynakId(77L).build();
        KasaHareket gider = KasaHareket.builder().id(12L).kasa(kasa).tur("GIDER")
                .tutar(BigDecimal.valueOf(100)).hareketTarihi(LocalDate.of(2026, 9, 21)).build();
        when(kasaHareketRepository.findByKasaIdOrderByHareketTarihiDesc(1L))
                .thenReturn(List.of(gider, tahsilat, oncekiGun));
        when(hareketRepository.findAllById(anyList())).thenReturn(List.of(
                com.raspel.erp.entity.finans.Hareket.builder().id(77L).odemeYontemi("NAKIT").build()));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());

        var sonuc = kasaService.gunSonu(1L, null, LocalDate.of(2026, 9, 21));

        assertEquals(1, sonuc.size());
        var z = sonuc.get(0);
        assertEquals(BigDecimal.valueOf(1000), z.getAcilisBakiye());
        assertEquals(BigDecimal.valueOf(500), z.getGunIciGiris());
        assertEquals(BigDecimal.valueOf(100), z.getGunIciCikis());
        assertEquals(BigDecimal.valueOf(1400), z.getKapanisBakiye());
        assertEquals(BigDecimal.valueOf(500), z.getNakitTahsilat());
        assertEquals(BigDecimal.valueOf(100), z.getGiderToplam());
        assertEquals(1, z.getTahsilatAdedi());
    }

    @Test
    void gunSonu_kasaYoksaBosListeDoner() {
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of());
        assertTrue(kasaService.gunSonu(1L, null, LocalDate.now()).isEmpty());
    }

    @Test
    void ozet_sayimlariDondurur() {
        when(kasaRepository.countBySirketId(1L)).thenReturn(3L);
        when(kasaRepository.sumBakiyeBySirketId(1L)).thenReturn(BigDecimal.valueOf(2500));
        when(kasaHareketRepository.sumBySirketVeTurVeTarih(eq(1L), eq("GELIR"), any(LocalDate.class)))
                .thenReturn(BigDecimal.valueOf(500));
        when(kasaHareketRepository.sumBySirketVeTurVeTarih(eq(1L), eq("GIDER"), any(LocalDate.class)))
                .thenReturn(BigDecimal.valueOf(200));

        var ozet = kasaService.ozet(1L);

        assertEquals(3, ozet.getToplamKasa());
        assertEquals(0, ozet.getToplamBakiye().compareTo(BigDecimal.valueOf(2500)));
        assertEquals(0, ozet.getBugunGelir().compareTo(BigDecimal.valueOf(500)));
        assertEquals(0, ozet.getBugunGider().compareTo(BigDecimal.valueOf(200)));
    }

    @Test
    void ozet_sirketYoksaSifirDoner() {
        var ozet = kasaService.ozet(null);
        assertEquals(0, ozet.getToplamKasa());
        assertEquals(0, ozet.getToplamBakiye().compareTo(BigDecimal.ZERO));
        verifyNoInteractions(kasaRepository);
    }

    // ---------- Kategori registry entegrasyonu ----------

    private com.raspel.erp.entity.sistem.Kategori kategori(Long id, String ad,
                                                          com.raspel.erp.entity.sistem.KategoriKapsam kapsam,
                                                          boolean aktif) {
        return com.raspel.erp.entity.sistem.Kategori.builder()
                .id(id).sirketId(1L).ad(ad).kapsam(kapsam).aktif(aktif).build();
    }

    private KasaHareketDTO kategoriDto(String tur, Long kategoriId) {
        return KasaHareketDTO.builder().kasaId(1L).tur(tur)
                .tutar(BigDecimal.valueOf(1000)).hareketTarihi(LocalDate.now())
                .kategoriId(kategoriId).build();
    }

    @Test
    void hareketEkle_gecerliKategoriBaglanir() {
        Kasa kasa = createKasa(1L);
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        com.raspel.erp.entity.sistem.Kategori kategori = kategori(5L, "Satış",
                com.raspel.erp.entity.sistem.KategoriKapsam.KASA_GELIR, true);
        when(kategoriRepository.findById(5L)).thenReturn(Optional.of(kategori));
        when(kasaHareketRepository.save(any(KasaHareket.class))).thenAnswer(inv -> {
            KasaHareket h = inv.getArgument(0);
            h.setId(1L);
            return h;
        });

        var sonuc = kasaService.hareketEkle(kategoriDto("GELIR", 5L));

        assertEquals(5L, sonuc.getKategoriId());
        assertEquals("Satış", sonuc.getKategoriAd());
    }

    @Test
    void hareketEkle_pasifKategoriReddedilir() {
        Kasa kasa = createKasa(1L);
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        when(kategoriRepository.findById(5L)).thenReturn(Optional.of(kategori(5L, "Eski",
                com.raspel.erp.entity.sistem.KategoriKapsam.KASA_GELIR, false)));

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> kasaService.hareketEkle(kategoriDto("GELIR", 5L)));
        verify(kasaHareketRepository, never()).save(any());
    }

    @Test
    void hareketEkle_turUyumsuzKategoriReddedilir() {
        Kasa kasa = createKasa(1L);
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        // GELIR hareketine GIDER kapsamlı kategori bağlanamaz.
        when(kategoriRepository.findById(5L)).thenReturn(Optional.of(kategori(5L, "Maaş",
                com.raspel.erp.entity.sistem.KategoriKapsam.KASA_GIDER, true)));

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> kasaService.hareketEkle(kategoriDto("GELIR", 5L)));
        verify(kasaHareketRepository, never()).save(any());
    }

    @Test
    void hareketEkle_olmayanKategoriHataFirlatir() {
        Kasa kasa = createKasa(1L);
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa));
        when(kategoriRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> kasaService.hareketEkle(kategoriDto("GELIR", 99L)));
    }
}
