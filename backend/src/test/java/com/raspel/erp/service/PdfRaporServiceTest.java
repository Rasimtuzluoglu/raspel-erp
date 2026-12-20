package com.raspel.erp.service;

import com.raspel.erp.entity.muhasebe.Irsaliye;
import com.raspel.erp.entity.muhasebe.IrsaliyeKalem;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.entity.ticaret.SiparisKalem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.repository.muhasebe.IrsaliyeKalemRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import com.raspel.erp.service.sistem.PdfRaporService;
import com.raspel.erp.repository.ticaret.SiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;

@ExtendWith(MockitoExtension.class)
class PdfRaporServiceTest {

    @Mock private SiparisRepository siparisRepository;
    @Mock private SiparisKalemRepository siparisKalemRepository;
    @Mock private IrsaliyeRepository irsaliyeRepository;
    @Mock private IrsaliyeKalemRepository irsaliyeKalemRepository;
    @Mock private com.raspel.erp.repository.finans.CariHesapRepository cariHesapRepository;
    @Mock private com.raspel.erp.repository.sistem.SirketRepository sirketRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaRepository faturaRepository;
    @Mock private com.raspel.erp.repository.ticaret.FaturaKalemRepository faturaKalemRepository;
    @Mock private com.raspel.erp.config.TenantChecker tenantChecker;
    @InjectMocks private PdfRaporService pdfRaporService;

    @Test
    void siparisRaporu_returnsPdfBytes() {
        Siparis siparis = new Siparis();
        siparis.setId(1L);
        siparis.setSiparisNo("SPR-001");
        siparis.setTarih(LocalDate.now());
        siparis.setDurum("TEKLIF");
        siparis.setCariHesapId(1L);
        when(siparisRepository.findById(1L)).thenReturn(Optional.of(siparis));
        SiparisKalem kalem = new SiparisKalem();
        kalem.setId(1L);
        kalem.setAciklama("Test Urun");
        kalem.setMiktar(BigDecimal.valueOf(2));
        kalem.setBirimFiyat(BigDecimal.valueOf(100));
        when(siparisKalemRepository.findBySiparisId(1L)).thenReturn(List.of(kalem));
        var result = pdfRaporService.siparisRaporu(1L);
        assertNotNull(result);
        assertTrue(result.length > 0);
    }

    @Test
    void siparisRaporu_throwsWhenNotFound() {
        when(siparisRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> pdfRaporService.siparisRaporu(99L));
    }

    @Test
    void irsaliyeRaporu_returnsPdfBytes() {
        Irsaliye irsaliye = new Irsaliye();
        irsaliye.setId(1L);
        irsaliye.setIrsaliyeNo("IRS-001");
        irsaliye.setTarih(LocalDate.now());
        irsaliye.setDurum("TASLAK");
        irsaliye.setCariHesapId(1L);
        when(irsaliyeRepository.findById(1L)).thenReturn(Optional.of(irsaliye));
        IrsaliyeKalem kalem = new IrsaliyeKalem();
        kalem.setId(1L);
        kalem.setAciklama("Test Urun");
        kalem.setMiktar(java.math.BigDecimal.valueOf(10));
        when(irsaliyeKalemRepository.findByIrsaliyeId(1L)).thenReturn(List.of(kalem));
        var result = pdfRaporService.irsaliyeRaporu(1L);
        assertNotNull(result);
        assertTrue(result.length > 0);
    }

    @Test
    void irsaliyeRaporu_throwsWhenNotFound() {
        when(irsaliyeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> pdfRaporService.irsaliyeRaporu(99L));
    }

    @Test
    void stokEtiketi_turkceKarakterlerlePdfUretir() {        com.raspel.erp.entity.envanter.Stok stok = new com.raspel.erp.entity.envanter.Stok();
        stok.setId(1L);
        stok.setAd("Şişe Çeşmesi Ürünü ĞİÖÇÜ");
        stok.setStokKodu("STK-ŞĞÜ");
        stok.setBarkod("8690001");
        stok.setRafNo("A-12");
        stok.setSatisFiyati(BigDecimal.valueOf(99.90));

        var result = pdfRaporService.stokEtiketi(stok, null);

        assertNotNull(result);
        assertTrue(result.length > 0);
        assertEquals('%', result[0]);
    }

    @Test
    void stokEtiketi_fiyatiKodunAltindaGosterirVeQrIcerir() throws Exception {
        com.raspel.erp.entity.envanter.Stok stok = new com.raspel.erp.entity.envanter.Stok();
        stok.setId(2L);
        stok.setAd("Raf Ürünü");
        stok.setStokKodu("MDF-18");
        stok.setSatisFiyati(BigDecimal.valueOf(620));

        byte[] barkod = new com.raspel.erp.service.sistem.BarkodService().barkodPng("MDF-18", 600, 150);
        byte[] qr = new com.raspel.erp.service.sistem.QRService().qrPng("MDF-18", 200);
        byte[] pdf = pdfRaporService.stokEtiketi(stok, qr, barkod, "QR");

        try (var doc = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            String metin = new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
            // Fiyat artik kodun altinda buyuk puntoyla; eski "Fiyat:" etiketi kaldirildi.
            assertTrue(metin.contains("620,00"), "Fiyat metni bulunamadi: " + metin);
            assertFalse(metin.contains("Fiyat:"), "Eski fiyat satiri hala var: " + metin);
            assertTrue(metin.contains("MDF-18"), "Kod metni bulunamadi: " + metin);
        }
    }

    @Test
    void faturaRaporu_lazyCariProxySiniSessionDisindaCozer() {
        com.raspel.erp.entity.ticaret.Fatura fatura = new com.raspel.erp.entity.ticaret.Fatura();
        fatura.setId(2L);
        fatura.setFaturaNumarasi("FTR-002");
        fatura.setTur(com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS);
        fatura.setSirketId(1L);

        // Lazy proxy: getId() calisir; alan erisimine gerek kalmadan cari yeniden yuklenmeli.
        com.raspel.erp.entity.finans.CariHesap proxy = mock(com.raspel.erp.entity.finans.CariHesap.class);
        when(proxy.getId()).thenReturn(4L);
        fatura.setCariHesap(proxy);

        when(faturaRepository.findById(2L)).thenReturn(Optional.of(fatura));
        when(faturaKalemRepository.findByFaturaId(2L)).thenReturn(List.of());
        com.raspel.erp.entity.sistem.Sirket sirket = new com.raspel.erp.entity.sistem.Sirket();
        sirket.setId(1L);
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(sirket));
        com.raspel.erp.entity.finans.CariHesap gercek = new com.raspel.erp.entity.finans.CariHesap();
        gercek.setId(4L);
        gercek.setAd("Müşteri A");
        when(cariHesapRepository.findById(4L)).thenReturn(Optional.of(gercek));

        byte[] pdf = pdfRaporService.faturaRaporu(2L);

        assertNotNull(pdf);
        assertTrue(pdf.length > 0);
        verify(cariHesapRepository).findById(4L);
    }

    @Test
    void pdfUretimi_eszamanliTutarlariBozmaz() throws Exception {
        com.raspel.erp.entity.ticaret.Fatura fatura = new com.raspel.erp.entity.ticaret.Fatura();
        fatura.setId(1L);
        fatura.setFaturaNumarasi("FTR-001");
        fatura.setTur(com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS);
        fatura.setSirketId(1L);
        fatura.setGenelToplam(new BigDecimal("1234.56"));
        fatura.setAraToplam(new BigDecimal("1234.56"));
        fatura.setKdv(BigDecimal.ZERO);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        com.raspel.erp.entity.ticaret.FaturaKalem kalem = new com.raspel.erp.entity.ticaret.FaturaKalem();
        kalem.setId(1L);
        kalem.setAciklama("Test");
        kalem.setAdet(BigDecimal.ONE);
        kalem.setBirimFiyat(new BigDecimal("1234.56"));
        kalem.setTutar(new BigDecimal("1234.56"));
        when(faturaKalemRepository.findByFaturaId(1L)).thenReturn(List.of(kalem));
        when(sirketRepository.findById(1L)).thenReturn(Optional.empty());

        java.util.concurrent.ExecutorService havuz = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            List<java.util.concurrent.Callable<Boolean>> isler = new java.util.ArrayList<>();
            for (int i = 0; i < 32; i++) {
                isler.add(() -> {
                    byte[] pdf = pdfRaporService.faturaRaporu(1L);
                    try (var doc = org.apache.pdfbox.Loader.loadPDF(pdf)) {
                        String metin = new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
                        return metin.contains("1.234,56");
                    }
                });
            }
            for (var future : havuz.invokeAll(isler)) {
                assertTrue(future.get(), "Eşzamanlı PDF üretiminde tutar biçimi bozulmamalı");
            }
        } finally {
            havuz.shutdownNow();
        }
    }

    @Test
    void faturaRaporu_sunucudakiSablonuUygular() {
        com.raspel.erp.entity.ticaret.Fatura fatura = new com.raspel.erp.entity.ticaret.Fatura();
        fatura.setId(1L);
        fatura.setFaturaNumarasi("FTR-001");
        fatura.setTur(com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS);
        fatura.setSirketId(1L);
        when(faturaRepository.findById(1L)).thenReturn(Optional.of(fatura));
        when(faturaKalemRepository.findByFaturaId(1L)).thenReturn(List.of());
        com.raspel.erp.entity.sistem.Sirket sirket = new com.raspel.erp.entity.sistem.Sirket();
        sirket.setId(1L);
        sirket.setFaturaSablonu("{\"faturaBasligi\":\"ÖZEL BAŞLIK\",\"renk\":\"#ff0000\",\"kagitBoyutu\":\"a5\",\"logoGoster\":false}");
        when(sirketRepository.findById(1L)).thenReturn(Optional.of(sirket));

        byte[] pdf = pdfRaporService.faturaRaporu(1L);

        assertNotNull(pdf);
        assertTrue(pdf.length > 0);
    }
}