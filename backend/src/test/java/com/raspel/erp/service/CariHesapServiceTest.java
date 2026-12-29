package com.raspel.erp.service;

import com.raspel.erp.dto.finans.CariHesapDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.service.finans.CariHesapService;

@ExtendWith(MockitoExtension.class)
class CariHesapServiceTest {

    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private HareketRepository hareketRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.repository.ticaret.TeklifRepository teklifRepository;
    @Mock private com.raspel.erp.repository.ticaret.SiparisRepository siparisRepository;
    @Mock private com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository satinalmaSiparisRepository;
    @Mock private com.raspel.erp.repository.ticaret.CrmAktiviteRepository crmAktiviteRepository;
    @Mock private com.raspel.erp.repository.ticaret.CariFirsatRepository cariFirsatRepository;
    @Mock private com.raspel.erp.repository.finans.CekSenetRepository cekSenetRepository;
    @Mock private com.raspel.erp.repository.finans.TaksitRepository taksitRepository;
    @Mock private com.raspel.erp.repository.muhasebe.IrsaliyeRepository irsaliyeRepository;
    @Mock private com.raspel.erp.repository.envanter.StokHareketRepository stokHareketRepository;
    @Mock private com.raspel.erp.repository.sistem.NotRepository notRepository;
    @Mock private com.raspel.erp.repository.finans.CariFiyatRepository cariFiyatRepository;
    @Mock private com.raspel.erp.repository.envanter.StokRepository stokRepository;
    @Mock private com.raspel.erp.service.sistem.AuditLogService auditLogService;
    @Mock private TenantChecker tenantChecker;
    @Mock private CacheYardimci cacheYardimci;
    @InjectMocks private CariHesapService cariHesapService;

    private CariHesap createCariHesap(Long id) {
        CariHesap c = new CariHesap();
        c.setId(id);
        c.setAd("Test Cari");
        c.setVergiNumarasi("1234567890");
        c.setTelefon("5551234567");
        c.setBakiye(BigDecimal.ZERO);
        c.setOlusturmaTarihi(LocalDateTime.now());
        c.setGuncellemeTarihi(LocalDateTime.now());
        return c;
    }

    @Test
    void tumCariHesaplariGetir_returnsAll() {
        when(cariHesapRepository.findBySirketId(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createCariHesap(1L), createCariHesap(2L))));
        var result = cariHesapService.tumCariHesaplariGetir(1L, Pageable.unpaged());
        assertEquals(2, result.getContent().size());
    }

    @Test
    void cariHesapAra_returnsFiltered() {
        when(cariHesapRepository.findTop50BySirketIdAndAdContainingIgnoreCaseOrderByAdAsc(anyLong(), eq("test"))).thenReturn(List.of(createCariHesap(1L)));
        var result = cariHesapService.cariHesapAra("test", 1L);
        assertEquals(1, result.size());
    }

    @Test
    void cariHesapGetir_returnsCariHesap() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        var result = cariHesapService.cariHesapGetir(1L);
        assertEquals("Test Cari", result.getAd());
    }

    @Test
    void cariHesapGetir_throwsWhenNotFound() {
        when(cariHesapRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> cariHesapService.cariHesapGetir(99L));
    }

    @Test
    void cariHesapOlustur_creates() {
        CariHesapDTO dto = CariHesapDTO.builder().ad("Yeni Cari").vergiNumarasi("9876543210").telefon("5559876543").build();
        CariHesap saved = createCariHesap(1L);
        saved.setAd("Yeni Cari");
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(saved);
        var result = cariHesapService.cariHesapOlustur(dto, 1L);
        assertEquals("Yeni Cari", result.getAd());
    }

    @Test
    void cariHesapOlustur_mukerrerVergiNumarasiReddedilir() {
        // Faz 1.2: aynı şirkette aynı vergi numarası ikinci kez açılamaz.
        CariHesap mevcut = createCariHesap(5L);
        mevcut.setAd("Mevcut Cari");
        mevcut.setVergiNumarasi("9876543210");
        when(cariHesapRepository.findFirstBySirketIdAndVergiNumarasiIgnoreCase(1L, "9876543210"))
                .thenReturn(Optional.of(mevcut));

        CariHesapDTO dto = CariHesapDTO.builder().ad("Yeni Cari").vergiNumarasi("9876543210").build();

        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> cariHesapService.cariHesapOlustur(dto, 1L));
        verify(cariHesapRepository, never()).save(any(CariHesap.class));
    }

    @Test
    void cariHesapOlustur_vergiNumarasiBosIseKontrolEdilmez() {
        CariHesap saved = createCariHesap(1L);
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(saved);
        CariHesapDTO dto = CariHesapDTO.builder().ad("VKNsiz Cari").build();

        var result = cariHesapService.cariHesapOlustur(dto, 1L);

        assertEquals("Test Cari", result.getAd());
        verify(cariHesapRepository, never()).findFirstBySirketIdAndVergiNumarasiIgnoreCase(any(), any());
    }

    @Test
    void cariHesapGuncelle_updates() {
        CariHesap existing = createCariHesap(1L);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(existing));
        CariHesapDTO dto = CariHesapDTO.builder().ad("Guncel Cari").vergiNumarasi("111").telefon("222").build();
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(existing);
        var result = cariHesapService.cariHesapGuncelle(1L, dto);
        assertEquals("Guncel Cari", result.getAd());
    }

    @Test
    void cariHesapGuncelle_bosAlanlariTemizler() {
        CariHesap existing = createCariHesap(1L);
        existing.setKrediLimiti(new BigDecimal("5000"));
        existing.setOdemeVadesi(30);
        existing.setTemsilciId(9L);
        existing.setTemsilciAd("Ali");
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(existing);

        CariHesapDTO dto = CariHesapDTO.builder()
                .ad("Test Cari")
                .krediLimiti(null)
                .odemeVadesi(null)
                .temsilciId(null)
                .temsilciAd(null)
                .build();
        cariHesapService.cariHesapGuncelle(1L, dto);

        assertNull(existing.getKrediLimiti());
        assertEquals(0, existing.getOdemeVadesi());
        assertNull(existing.getTemsilciId());
        assertNull(existing.getTemsilciAd());
        assertNotNull(existing.getAd());
    }

    @Test
    void etiketler_ayristirirTekillestirirVeSiralar() {
        when(cariHesapRepository.etiketleriGetir(1L))
                .thenReturn(List.of("vip,bayi", "bayi, vip", "acil", ""));

        var sonuc = cariHesapService.etiketler(1L);

        assertEquals(List.of("acil", "bayi", "vip"), sonuc);
    }

    @Test
    void cariHesapGuncelle_throwsWhenNotFound() {
        when(cariHesapRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> cariHesapService.cariHesapGuncelle(99L, new CariHesapDTO()));
    }

    @Test
    void cariHesapSil_deletes() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        when(hareketRepository.countByCariHesapId(1L)).thenReturn(0L);
        when(faturaRepository.countByCariHesapId(1L)).thenReturn(0L);
        cariHesapService.cariHesapSil(1L);
        verify(cariHesapRepository).deleteById(1L);
    }

    @Test
    void cariHesapSil_throwsWhenHasHareket() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        when(hareketRepository.countByCariHesapId(1L)).thenReturn(3L);
        assertThrows(RuntimeException.class, () -> cariHesapService.cariHesapSil(1L));
    }

    @Test
    void cariHesapSil_throwsWhenHasFatura() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        when(hareketRepository.countByCariHesapId(1L)).thenReturn(0L);
        when(faturaRepository.countByCariHesapId(1L)).thenReturn(2L);
        assertThrows(RuntimeException.class, () -> cariHesapService.cariHesapSil(1L));
    }

    @Test
    void cariHesapSil_throwsWhenNotFound() {
        when(cariHesapRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> cariHesapService.cariHesapSil(99L));
    }

    @Test
    void bakiyeGuncelle_updatesBalance() {
        CariHesap cari = createCariHesap(1L);
        cari.setBakiye(BigDecimal.valueOf(100));
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(cari));
        when(cariHesapRepository.bakiyeArttir(1L, BigDecimal.valueOf(50))).thenReturn(1);

        cariHesapService.bakiyeGuncelle(1L, BigDecimal.valueOf(50));

        // Bakiye artik oku-degistir-yaz yerine atomik DB guncellemesiyle artirilir.
        verify(cariHesapRepository).bakiyeArttir(1L, BigDecimal.valueOf(50));
    }

    @Test
    void krediLimitiAsanlar_borcAsimVeRiskHesaplar() {
        CariHesap c = createCariHesap(7L);
        c.setAd("Riskli Cari");
        c.setKrediLimiti(BigDecimal.valueOf(1000));
        c.setBakiye(BigDecimal.valueOf(-1500));
        when(cariHesapRepository.findKrediLimitiAsanlar(1L)).thenReturn(List.of(c));

        var result = cariHesapService.krediLimitiAsanlar(1L);

        assertEquals(1, result.size());
        var r = result.get(0);
        assertEquals("Riskli Cari", r.getCariAd());
        assertEquals(0, r.getBorc().compareTo(BigDecimal.valueOf(1500)));
        assertEquals(0, r.getAsimTutari().compareTo(BigDecimal.valueOf(500)));
        assertEquals(0, r.getRiskOrani().compareTo(BigDecimal.valueOf(150)));
    }

    @Test
    void krediLimitiAsanlar_sirketYoksaBosDoner() {
        assertTrue(cariHesapService.krediLimitiAsanlar(null).isEmpty());
        verify(cariHesapRepository, never()).findKrediLimitiAsanlar(any());
    }

    @Test
    void cariHesapOlustur_etiketleriKaydeder() {
        // Faz 2.4: etiketler kalıcı olarak kaydedilir.
        org.mockito.ArgumentCaptor<CariHesap> cap = org.mockito.ArgumentCaptor.forClass(CariHesap.class);
        when(cariHesapRepository.save(cap.capture())).thenReturn(createCariHesap(1L));
        CariHesapDTO dto = CariHesapDTO.builder().ad("Etiketli Cari").etiketler("vip, bayilik").build();

        cariHesapService.cariHesapOlustur(dto, 1L);

        assertEquals("vip, bayilik", cap.getValue().getEtiketler());
    }

    @Test
    void cariHesapOlustur_paraBirimiKaydeder() {
        org.mockito.ArgumentCaptor<CariHesap> cap = org.mockito.ArgumentCaptor.forClass(CariHesap.class);
        when(cariHesapRepository.save(cap.capture())).thenReturn(createCariHesap(1L));
        cariHesapService.cariHesapOlustur(CariHesapDTO.builder().ad("Dövizli Cari").paraBirimi("USD").build(), 1L);
        assertEquals("USD", cap.getValue().getParaBirimi());
    }

    @Test
    void cariHesapOlustur_paraBirimiVarsayilanTRY() {
        org.mockito.ArgumentCaptor<CariHesap> cap = org.mockito.ArgumentCaptor.forClass(CariHesap.class);
        when(cariHesapRepository.save(cap.capture())).thenReturn(createCariHesap(1L));
        cariHesapService.cariHesapOlustur(CariHesapDTO.builder().ad("TL Cari").build(), 1L);
        assertEquals("TRY", cap.getValue().getParaBirimi());
    }

    @Test
    void cariHesaplariTopluGuncelle_yalnizcaGonderilenAlanlariUygular() {
        CariHesap c1 = createCariHesap(1L);
        CariHesap c2 = createCariHesap(2L);
        when(cariHesapRepository.findBySirketIdAndIdIn(eq(1L), anyList())).thenReturn(List.of(c1, c2));

        var dto = com.raspel.erp.dto.finans.CariTopluGuncelleDTO.builder()
                .idler(List.of(1L, 2L))
                .krediLimiti(BigDecimal.valueOf(5000))
                .aktif(false)
                .build();
        var sonuc = cariHesapService.cariHesaplariTopluGuncelle(dto, 1L);

        assertEquals(2, sonuc.get("guncellenen"));
        assertEquals(0, c1.getKrediLimiti().compareTo(BigDecimal.valueOf(5000)));
        assertEquals(Boolean.FALSE, c1.getAktif());
        // tur gönderilmediği için değişmemeli
        assertNull(c1.getTur());
        verify(cariHesapRepository).saveAll(anyList());
    }

    @Test
    void cariHesaplariTopluGuncelle_bosListeReddedilir() {
        var dto = com.raspel.erp.dto.finans.CariTopluGuncelleDTO.builder().idler(List.of()).build();
        assertThrows(com.raspel.erp.exception.BusinessException.class,
                () -> cariHesapService.cariHesaplariTopluGuncelle(dto, 1L));
        verify(cariHesapRepository, never()).saveAll(anyList());
    }

    @Test
    void toplamCariSayisiGetir_returnsCount() {
        when(cariHesapRepository.countBySirketId(1L)).thenReturn(5L);
        assertEquals(5L, cariHesapService.toplamCariSayisiGetir(1L));
    }

    @Test
    void toplamBakiyeGetir_returnsTotal() {
        when(cariHesapRepository.toplamBakiyeHesaplaBySirketId(1L)).thenReturn(BigDecimal.valueOf(50000));
        assertEquals(BigDecimal.valueOf(50000), cariHesapService.toplamBakiyeGetir(1L));
    }

    // BAKİYE İŞARET KURALI: negatif = cari bize borçlu (alacak), pozitif = biz
    // cariye borçluyuz. `ozet()` alacaklı/borçlu toplamlarını önceden ters
    // yönde döndürüyordu: "Alacaklı" kartı bizim ödeyeceğimiz tutarı gösteriyordu.
    @Test
    void ozet_alacakliNegatifBakiyeleriToplar() {
        when(cariHesapRepository.countBySirketId(1L)).thenReturn(4L);
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(new BigDecimal("-50000"));
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(new BigDecimal("12000"));

        var ozet = cariHesapService.ozet(1L);

        assertEquals(4L, ozet.get("toplamKayit"));
        assertEquals(0, ((BigDecimal) ozet.get("alacakli")).compareTo(new BigDecimal("50000")),
                "Bize alacaklı, negatif (tahsil edilecek) bakiyelerin mutlak toplamı olmalı");
        assertEquals(0, ((BigDecimal) ozet.get("borclu")).compareTo(new BigDecimal("12000")),
                "Bize borçlu, pozitif (ödenecek) bakiyelerin toplamı olmalı");
    }

    @Test
    void ozet_negatifToplamIsaretiniDuzeltir() {
        when(cariHesapRepository.countBySirketId(1L)).thenReturn(1L);
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(new BigDecimal("-7500"));
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(BigDecimal.ZERO);

        var ozet = cariHesapService.ozet(1L);

        assertEquals(0, ((BigDecimal) ozet.get("alacakli")).compareTo(new BigDecimal("7500")),
                "KPI kartı negatif işaret göstermemeli (mutlak değer) ");
    }

    @Test
    void ozet_nullToplamlariSifirSayar() {
        when(cariHesapRepository.countBySirketId(1L)).thenReturn(0L);
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(null);
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(null);

        var ozet = cariHesapService.ozet(1L);

        assertEquals(0, ((BigDecimal) ozet.get("alacakli")).compareTo(BigDecimal.ZERO));
        assertEquals(0, ((BigDecimal) ozet.get("borclu")).compareTo(BigDecimal.ZERO));
    }

    // Toplu seçim dışa aktarımı: `ids` verilirse yalnızca o kayıtlar aktarılmalı.
    // Önceden `ids` yok sayılıyor ve tüm şirket listesi (10.000 satır) iniyordu.
    @Test
    void disaAktarimListesi_idsVerildigindeSadeceSecilenleriDoner() {
        CariHesap a = new CariHesap();
        a.setId(3L); a.setAd("Secilen A"); a.setSirketId(1L);
        CariHesap b = new CariHesap();
        b.setId(7L); b.setAd("Secilen B"); b.setSirketId(1L);
        when(cariHesapRepository.findBySirketIdAndIdIn(eq(1L), any())).thenReturn(List.of(a, b));

        var liste = cariHesapService.disaAktarimListesi(1L, List.of(3L, 7L), 10000);

        assertEquals(2, liste.size());
        assertEquals("Secilen A", liste.get(0).getAd(), "Sonuç id sırasına göre kararlı olmalı");
        verify(cariHesapRepository, never()).findBySirketId(any(), any());
    }

    @Test
    void disaAktarimListesi_idsYoksaTumSirketiDoner() {
        when(cariHesapRepository.findBySirketId(eq(1L), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of()));

        var liste = cariHesapService.disaAktarimListesi(1L, null, 10000);

        assertTrue(liste.isEmpty());
        verify(cariHesapRepository).findBySirketId(eq(1L), any(org.springframework.data.domain.Pageable.class));
    }

    // ------------------------------------------------------------------
    // Cari defter mutabakatı: bakiye == SUM(hareket etkisi)
    // ------------------------------------------------------------------

    @Test
    void defterBakiyesi_artiranEksiAzaltan() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        when(hareketRepository.sumTutarByCariHesapIdAndTurIn(eq(1L), eq(com.raspel.erp.entity.finans.Hareket.BAKIYE_ARTIRAN)))
                .thenReturn(new BigDecimal("400"));
        when(hareketRepository.sumTutarByCariHesapIdAndTurIn(eq(1L), eq(com.raspel.erp.entity.finans.Hareket.BAKIYE_AZALTAN)))
                .thenReturn(new BigDecimal("1000"));

        BigDecimal defter = cariHesapService.defterBakiyesi(1L);

        assertEquals(0, defter.compareTo(new BigDecimal("-600")));
    }

    @Test
    void defterBakiyesi_onceTarih_donemBasiBakiyeyiVerir() {
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(createCariHesap(1L)));
        java.time.LocalDate bas = java.time.LocalDate.of(2026, 1, 1);
        when(hareketRepository.sumTutarByCariHesapIdAndTurInAndHareketTarihiBefore(
                eq(1L), eq(com.raspel.erp.entity.finans.Hareket.BAKIYE_ARTIRAN), eq(bas)))
                .thenReturn(new BigDecimal("300"));
        when(hareketRepository.sumTutarByCariHesapIdAndTurInAndHareketTarihiBefore(
                eq(1L), eq(com.raspel.erp.entity.finans.Hareket.BAKIYE_AZALTAN), eq(bas)))
                .thenReturn(new BigDecimal("100"));

        BigDecimal donemBasi = cariHesapService.defterBakiyesi(1L, bas);

        assertEquals(0, donemBasi.compareTo(new BigDecimal("200")));
    }

    @Test
    void cariHesapOlustur_aktifFalseKorunur() {
        CariHesapDTO dto = CariHesapDTO.builder().ad("Pasif Cari").aktif(false).build();
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> {
            CariHesap c = inv.getArgument(0);
            c.setId(5L);
            return c;
        });

        CariHesapDTO sonuc = cariHesapService.cariHesapOlustur(dto, 1L);

        assertEquals(Boolean.FALSE, sonuc.getAktif());
    }

    // ------------------------------------------------------------------
    // Ticari alanlar: MERSIS, ticaret sicil, web sitesi, KEP, e-fatura/e-arsiv
    // ------------------------------------------------------------------

    @Test
    void cariHesapOlustur_ticariAlanlariKaydeder() {
        org.mockito.ArgumentCaptor<CariHesap> cap = org.mockito.ArgumentCaptor.forClass(CariHesap.class);
        when(cariHesapRepository.save(cap.capture())).thenReturn(createCariHesap(1L));
        CariHesapDTO dto = CariHesapDTO.builder()
                .ad("Ticari Cari")
                .mersisNo("012345678901234567890123456789")
                .ticaretSicilNo("TS-12345")
                .webSitesi("https://ornek.com")
                .kepAdresi("firma@hs01.kep.tr")
                .eFaturaMukellefi(true)
                .eArsivMukellefi(true)
                .build();

        cariHesapService.cariHesapOlustur(dto, 1L);

        CariHesap kaydedilen = cap.getValue();
        assertEquals("012345678901234567890123456789", kaydedilen.getMersisNo());
        assertEquals("TS-12345", kaydedilen.getTicaretSicilNo());
        assertEquals("https://ornek.com", kaydedilen.getWebSitesi());
        assertEquals("firma@hs01.kep.tr", kaydedilen.getKepAdresi());
        assertEquals(Boolean.TRUE, kaydedilen.getEFaturaMukellefi());
        assertEquals(Boolean.TRUE, kaydedilen.getEArsivMukellefi());
    }

    @Test
    void cariHesapOlustur_ticariAlanlarNullIseVarsayilanFalse() {
        org.mockito.ArgumentCaptor<CariHesap> cap = org.mockito.ArgumentCaptor.forClass(CariHesap.class);
        when(cariHesapRepository.save(cap.capture())).thenReturn(createCariHesap(1L));
        CariHesapDTO dto = CariHesapDTO.builder().ad("Varsayilan Cari").build();

        cariHesapService.cariHesapOlustur(dto, 1L);

        CariHesap kaydedilen = cap.getValue();
        assertNull(kaydedilen.getMersisNo());
        assertNull(kaydedilen.getTicaretSicilNo());
        assertNull(kaydedilen.getWebSitesi());
        assertNull(kaydedilen.getKepAdresi());
        assertEquals(Boolean.FALSE, kaydedilen.getEFaturaMukellefi());
        assertEquals(Boolean.FALSE, kaydedilen.getEArsivMukellefi());
    }

    @Test
    void cariHesapGuncelle_ticariAlanlariGunceller() {
        CariHesap existing = createCariHesap(1L);
        existing.setEFaturaMukellefi(false);
        existing.setEArsivMukellefi(false);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(existing);
        CariHesapDTO dto = CariHesapDTO.builder()
                .ad("Test Cari")
                .mersisNo("MERSIS-999")
                .ticaretSicilNo("TS-999")
                .webSitesi("https://guncel.com")
                .kepAdresi("guncel@hs01.kep.tr")
                .eFaturaMukellefi(true)
                .eArsivMukellefi(true)
                .build();

        CariHesapDTO sonuc = cariHesapService.cariHesapGuncelle(1L, dto);

        assertEquals("MERSIS-999", existing.getMersisNo());
        assertEquals("TS-999", existing.getTicaretSicilNo());
        assertEquals("https://guncel.com", existing.getWebSitesi());
        assertEquals("guncel@hs01.kep.tr", existing.getKepAdresi());
        assertEquals(Boolean.TRUE, existing.getEFaturaMukellefi());
        assertEquals(Boolean.TRUE, existing.getEArsivMukellefi());
        assertEquals("MERSIS-999", sonuc.getMersisNo());
        assertEquals("TS-999", sonuc.getTicaretSicilNo());
        assertEquals("https://guncel.com", sonuc.getWebSitesi());
        assertEquals("guncel@hs01.kep.tr", sonuc.getKepAdresi());
        assertEquals(Boolean.TRUE, sonuc.getEFaturaMukellefi());
        assertEquals(Boolean.TRUE, sonuc.getEArsivMukellefi());
    }

    @Test
    void cariHesapGuncelle_ticariAlanlarNullIseTemizlerVeFalseYapar() {
        CariHesap existing = createCariHesap(1L);
        existing.setMersisNo("ESKI-MERSIS");
        existing.setTicaretSicilNo("ESKI-TS");
        existing.setWebSitesi("https://eski.com");
        existing.setKepAdresi("eski@hs01.kep.tr");
        existing.setEFaturaMukellefi(true);
        existing.setEArsivMukellefi(true);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(cariHesapRepository.save(any(CariHesap.class))).thenReturn(existing);

        CariHesapDTO dto = CariHesapDTO.builder().ad("Test Cari").build();
        cariHesapService.cariHesapGuncelle(1L, dto);

        assertNull(existing.getMersisNo());
        assertNull(existing.getTicaretSicilNo());
        assertNull(existing.getWebSitesi());
        assertNull(existing.getKepAdresi());
        assertEquals(Boolean.FALSE, existing.getEFaturaMukellefi());
        assertEquals(Boolean.FALSE, existing.getEArsivMukellefi());
    }

    @Test
    void cariHesapGetir_ticariAlanlariDoner() {
        CariHesap existing = createCariHesap(1L);
        existing.setMersisNo("MERSIS-1");
        existing.setTicaretSicilNo("TS-1");
        existing.setWebSitesi("https://ornek.com");
        existing.setKepAdresi("firma@hs01.kep.tr");
        existing.setEFaturaMukellefi(true);
        existing.setEArsivMukellefi(false);
        when(cariHesapRepository.findById(1L)).thenReturn(Optional.of(existing));

        CariHesapDTO sonuc = cariHesapService.cariHesapGetir(1L);

        assertEquals("MERSIS-1", sonuc.getMersisNo());
        assertEquals("TS-1", sonuc.getTicaretSicilNo());
        assertEquals("https://ornek.com", sonuc.getWebSitesi());
        assertEquals("firma@hs01.kep.tr", sonuc.getKepAdresi());
        assertEquals(Boolean.TRUE, sonuc.getEFaturaMukellefi());
        assertEquals(Boolean.FALSE, sonuc.getEArsivMukellefi());
    }

}
