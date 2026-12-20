package com.raspel.erp.service;

import com.raspel.erp.dto.sistem.SirketDTO;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.sistem.SirketService;

@ExtendWith(MockitoExtension.class)
class SirketServiceTest {

    @Mock private SirketRepository sirketRepository;
    @Mock private com.raspel.erp.service.sistem.KullaniciService kullaniciService;
    // V191: yeni şirket varsayılan rollerle açılır; servis mock'lanır (kopyalama
    // davranışı YetkiServiceTest ve H2 entegrasyon testinde doğrulanır).
    @Mock private com.raspel.erp.service.sistem.YetkiService yetkiService;
    @Mock private com.raspel.erp.config.TenantChecker tenantChecker;
    @Mock private com.raspel.erp.repository.sistem.KullaniciRepository kullaniciRepository;
    @Mock private com.raspel.erp.repository.envanter.StokRepository stokRepository;
    @Mock private com.raspel.erp.repository.finans.CariHesapRepository cariHesapRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.service.sistem.DosyaDepolamaService dosyaDepolamaService;
    @InjectMocks private SirketService sirketService;

    /**
     * Mockito sarmalayıcı (Long) dönüşlerde null değil 0 döner. Tenant
     * bağlamının yokluğu testlerde null ile temsil edilir; varsayılan olarak
     * "request bağlamı yok" kabul edilir. Tenant gerektiren testler kendi
     * değerini stub'lar.
     */
    @BeforeEach
    void varsayilanTenantYok() {
        lenient().when(tenantChecker.getCurrentSirketId()).thenReturn(null);
    }

    private Sirket createSirket(Long id) {        Sirket s = new Sirket();
        s.setId(id);
        s.setAd("Sirket " + id);
        s.setVergiNo("1234567890");
        s.setVergiDairesi("Istanbul");
        s.setAktif(true);
        s.setOlusturmaTarihi(LocalDateTime.now());
        return s;
    }

    @Test
    void tumunuGetir_returnsAll() {
        when(sirketRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createSirket(1L), createSirket(2L))));
        var result = sirketService.tumunuGetir(Pageable.unpaged());
        assertEquals(2, result.getContent().size());
    }

    @Test
    void aktifOlanlariGetir_returnsActive() {
        when(sirketRepository.findByAktifTrue()).thenReturn(List.of(createSirket(1L)));
        var result = sirketService.aktifOlanlariGetir();
        assertEquals(1, result.size());
    }

    @Test
    void getir_returnsSirket() {
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(createSirket(1L)));
        var result = sirketService.getir(1L);
        assertEquals("Sirket 1", result.getAd());
    }

    @Test
    void getir_throwsWhenNotFound() {
        when(sirketRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> sirketService.getir(99L));
    }

    @Test
    void olustur_creates() {
        SirketDTO dto = SirketDTO.builder().ad("Yeni Sirket").vergiNo("9876543210")
                .vergiDairesi("Ankara").telefon("5550000000").email("info@test.com").build();
        Sirket saved = createSirket(1L);
        saved.setAd("Yeni Sirket");
        when(sirketRepository.save(any(Sirket.class))).thenReturn(saved);
        var result = sirketService.olustur(dto);
        assertEquals("Yeni Sirket", result.getAd());
    }

    /** V191: yeni kiracı varsayılan (şablon) rollerle açılmalı. */
    @Test
    void olustur_varsayilanRolleriKopyalar() {
        SirketDTO dto = SirketDTO.builder().ad("Yeni Sirket").build();
        Sirket saved = createSirket(5L);
        when(sirketRepository.save(any(Sirket.class))).thenReturn(saved);

        sirketService.olustur(dto);

        verify(yetkiService).rolSablonlariniKopyala(5L);
    }

    @Test
    void guncelle_updates() {
        Sirket existing = createSirket(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        SirketDTO dto = SirketDTO.builder().ad("Guncel Sirket").telefon("5551112222").build();
        when(sirketRepository.save(any(Sirket.class))).thenReturn(existing);
        var result = sirketService.guncelle(1L, dto);
        assertEquals("Guncel Sirket", result.getAd());
    }

    @Test
    void guncelle_throwsWhenNotFound() {
        when(sirketRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> sirketService.guncelle(99L, new SirketDTO()));
    }

    @Test
    void sil_deletes() {
        when(sirketRepository.existsById(1L)).thenReturn(true);
        sirketService.sil(1L);
        verify(sirketRepository).deleteById(1L);
    }

    @Test
    void sil_throwsWhenNotFound() {
        when(sirketRepository.existsById(99L)).thenReturn(false);
        assertThrows(RuntimeException.class, () -> sirketService.sil(99L));
    }

    @Test
    void faturaSablonuKaydet_veGetir() {
        Sirket existing = createSirket(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sirketRepository.save(any(Sirket.class))).thenReturn(existing);

        String json = "{\"renk\":\"#ff0000\"}";
        String kayitli = sirketService.faturaSablonuKaydet(1L, json);

        assertEquals(json, kayitli);
        assertEquals(json, sirketService.faturaSablonuGetir(1L));
    }

    @Test
    void posFisAyarlariKaydet_veGetir() {
        Sirket existing = createSirket(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sirketRepository.save(any(Sirket.class))).thenReturn(existing);

        String json = "{\"fisFiyatli\":false}";
        String kayitli = sirketService.posFisAyarlariKaydet(1L, json);

        assertEquals(json, kayitli);
        assertEquals(json, sirketService.posFisAyarlariGetir(1L));
    }

    @Test
    void olustur_addanBenzersizKodUretir() {
        when(sirketRepository.existsByKodIgnoreCase("yeni-sirket")).thenReturn(false);
        when(sirketRepository.save(any(Sirket.class))).thenAnswer(inv -> inv.getArgument(0));

        SirketDTO dto = SirketDTO.builder().ad("Yeni Şirket").build();
        SirketDTO sonuc = sirketService.olustur(dto);

        assertEquals("yeni-sirket", sonuc.getKod());
    }

    @Test
    void olustur_kodCakismasindaSonEkEkler() {
        when(sirketRepository.existsByKodIgnoreCase("yeni-sirket")).thenReturn(true);
        when(sirketRepository.existsByKodIgnoreCase("yeni-sirket-2")).thenReturn(false);
        when(sirketRepository.save(any(Sirket.class))).thenAnswer(inv -> inv.getArgument(0));

        SirketDTO sonuc = sirketService.olustur(SirketDTO.builder().ad("Yeni Şirket").build());

        assertEquals("yeni-sirket-2", sonuc.getKod());
    }

    @Test
    void olustur_gecersizKoduReddeder() {
        SirketDTO dto = SirketDTO.builder().ad("Test").kod("Büyük Harf").build();
        assertThrows(BusinessException.class, () -> sirketService.olustur(dto));
        verify(sirketRepository, never()).save(any(Sirket.class));
    }

    @Test
    void olustur_rezerveKoduReddeder() {
        SirketDTO dto = SirketDTO.builder().ad("Test").kod("admin").build();
        assertThrows(BusinessException.class, () -> sirketService.olustur(dto));
    }

    @Test
    void guncelle_koduGunceller() {
        Sirket existing = createSirket(1L);
        existing.setKod("eski-kod");
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sirketRepository.existsByKodIgnoreCaseAndIdNot("yeni-kod", 1L)).thenReturn(false);
        when(sirketRepository.save(any(Sirket.class))).thenAnswer(inv -> inv.getArgument(0));

        SirketDTO sonuc = sirketService.guncelle(1L, SirketDTO.builder().kod("yeni-kod").build());

        assertEquals("yeni-kod", sonuc.getKod());
    }

    @Test
    void guncelle_baskaSirketinKodunuReddeder() {
        Sirket existing = createSirket(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sirketRepository.existsByKodIgnoreCaseAndIdNot("baskasinin", 1L)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> sirketService.guncelle(1L, SirketDTO.builder().kod("baskasinin").build()));
    }

    // ------------------------------------------------------------------
    // K3: şirket oluşturma/güncelleme/silme tenant sınırı
    // ------------------------------------------------------------------

    /** K3: şirket oluşturma platform yöneticisi işidir; normal ADMIN reddedilir. */
    @Test
    void olustur_platformYoneticisiDegilseReddedilir() {
        doThrow(new BusinessException("Bu işlem yalnızca platform yöneticisi tarafından gerçekleştirilebilir"))
                .when(kullaniciService).platformYoneticisiGerekir("şirket oluşturma");

        assertThrows(BusinessException.class,
                () -> sirketService.olustur(SirketDTO.builder().ad("Yeni Şirket").build()));
        verify(sirketRepository, never()).save(any(Sirket.class));
    }

    /** K3: şirket silme yalnızca platform yöneticisindedir; A admin'i B'yi silemez. */
    @Test
    void sil_platformYoneticisiDegilseReddedilir() {
        doThrow(new BusinessException("Bu işlem yalnızca platform yöneticisi tarafından gerçekleştirilebilir"))
                .when(kullaniciService).platformYoneticisiGerekir("şirket silme");

        assertThrows(BusinessException.class, () -> sirketService.sil(2L));
        verify(sirketRepository, never()).deleteById(any());
    }

    /** K3: platform yöneticisi olmayan aktör başka şirketi güncelleyemez (A admin'i -> B şirketi). */
    @Test
    void guncelle_baskaSirketiReddeder() {
        when(sirketRepository.findById(2L)).thenReturn(Optional.of(createSirket(2L)));
        when(kullaniciService.platformYoneticisiMi()).thenReturn(false);
        when(tenantChecker.getCurrentSirketId()).thenReturn(1L);

        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> sirketService.guncelle(2L, SirketDTO.builder().telefon("555").build()));
        verify(sirketRepository, never()).save(any(Sirket.class));
    }

    /** K3: kendi şirketini güncellemek meşru akıştır (bozulmamalı). */
    @Test
    void guncelle_kendiSirketindeIzinVerilir() {
        Sirket existing = createSirket(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(kullaniciService.platformYoneticisiMi()).thenReturn(false);
        when(tenantChecker.getCurrentSirketId()).thenReturn(1L);
        when(sirketRepository.save(any(Sirket.class))).thenAnswer(inv -> inv.getArgument(0));

        SirketDTO sonuc = sirketService.guncelle(1L, SirketDTO.builder().telefon("5551112233").build());

        assertEquals("5551112233", sonuc.getTelefon());
    }

    private void istekKullanicisi(Long kullaniciId) {
        org.springframework.mock.web.MockHttpServletRequest req = new org.springframework.mock.web.MockHttpServletRequest();
        req.setAttribute("kullaniciId", kullaniciId);
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
                new org.springframework.web.context.request.ServletRequestAttributes(req));
    }

    /** QA-01: kiracı ADMIN'i baska bir sirketin ayarlarini okuyamaz. */
    @Test
    void getir_baskaKiracininSirketiAdminIcin404() {
        try {
            com.raspel.erp.entity.sistem.Kullanici k = new com.raspel.erp.entity.sistem.Kullanici();
            k.setId(10L);
            k.setRole("ADMIN");
            k.setSirketId(1L);
            when(kullaniciRepository.findById(10L)).thenReturn(Optional.of(k));
            when(kullaniciService.platformYoneticisiMi()).thenReturn(false);
            when(sirketRepository.findById(2L)).thenReturn(Optional.of(createSirket(2L)));
            istekKullanicisi(10L);

            assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                    () -> sirketService.getir(2L));
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }
    }

    /**
     * Isaret kurali: negatif cari bakiye = cari bize borclu (alacak), pozitif =
     * biz cariye borcluyuz (borc). Konsolide toplamlar ve sirket bazli net bakiye
     * (alacak - borc) bu yone gore hesaplanmalidir.
     */
    @Test
    void konsolideOzet_cariIsaretKuraliniDogruUygular() {
        Sirket ana = createSirket(1L);
        Sirket alt = createSirket(2L);
        alt.setParentId(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(ana));
        when(sirketRepository.findAll()).thenReturn(List.of(ana, alt));

        when(stokRepository.toplamStokDegeriBySirketId(1L)).thenReturn(new java.math.BigDecimal("5000"));
        when(stokRepository.toplamStokDegeriBySirketId(2L)).thenReturn(new java.math.BigDecimal("3000"));
        when(stokRepository.countBySirketId(1L)).thenReturn(10L);
        when(stokRepository.countBySirketId(2L)).thenReturn(5L);

        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(1L)).thenReturn(new java.math.BigDecimal("-20000"));
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(1L)).thenReturn(new java.math.BigDecimal("50000"));
        when(cariHesapRepository.toplamNegatifBakiyeBySirketId(2L)).thenReturn(new java.math.BigDecimal("-3000"));
        when(cariHesapRepository.toplamPozitifBakiyeBySirketId(2L)).thenReturn(new java.math.BigDecimal("1000"));
        when(cariHesapRepository.countBySirketId(1L)).thenReturn(4L);
        when(cariHesapRepository.countBySirketId(2L)).thenReturn(2L);

        when(faturaRepository.sumKesilmisSatisCiro(1L)).thenReturn(new java.math.BigDecimal("100000"));
        when(faturaRepository.sumKesilmisSatisCiro(2L)).thenReturn(new java.math.BigDecimal("50000"));

        var sonuc = sirketService.konsolideOzet(1L);

        assertEquals(1, sonuc.getAltSirketSayisi());
        assertEquals(0, sonuc.getToplamStokDegeri().compareTo(new java.math.BigDecimal("8000")));
        assertEquals(0, sonuc.getToplamAlacakBakiye().compareTo(new java.math.BigDecimal("23000")));
        assertEquals(0, sonuc.getToplamBorcBakiye().compareTo(new java.math.BigDecimal("51000")));
        assertEquals(0, sonuc.getToplamCiro().compareTo(new java.math.BigDecimal("150000")));

        var anaOzet = sonuc.getSirketler().stream().filter(s -> s.getSirketId().equals(1L)).findFirst().orElseThrow();
        var altOzet = sonuc.getSirketler().stream().filter(s -> s.getSirketId().equals(2L)).findFirst().orElseThrow();
        assertEquals(0, anaOzet.getBakiye().compareTo(new java.math.BigDecimal("-30000")));
        assertEquals(0, altOzet.getBakiye().compareTo(new java.math.BigDecimal("2000")));
    }

    /** QA-01: platform yoneticisi tum sirketlere erisebilir. */
    @Test
    void getir_platformYoneticisiBaskaSirketiOkuyabilir() {
        try {
            com.raspel.erp.entity.sistem.Kullanici k = new com.raspel.erp.entity.sistem.Kullanici();
            k.setId(1L);
            k.setRole("ADMIN");
            when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(k));
            when(kullaniciService.platformYoneticisiMi()).thenReturn(true);
            when(sirketRepository.findById(2L)).thenReturn(Optional.of(createSirket(2L)));
            istekKullanicisi(1L);

            assertEquals("Sirket 2", sirketService.getir(2L).getAd());
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }
    }

}
