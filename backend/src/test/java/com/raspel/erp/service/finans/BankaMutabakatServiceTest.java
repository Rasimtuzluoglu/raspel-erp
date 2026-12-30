package com.raspel.erp.service.finans;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.HareketDTO;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankaMutabakatServiceTest {

    @Mock private BankaHareketiRepository bankaHareketiRepository;
    @Mock private FaturaRepository faturaRepository;
    @Mock private TenantChecker tenantChecker;
    @Mock private BankaRepository bankaRepository;
    @Mock private com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;
    @Mock private HareketService hareketService;
    @org.mockito.Spy private com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi =
            new com.raspel.erp.service.finans.DovizKurYardimcisi(null);

    @InjectMocks private BankaMutabakatService bankaMutabakatService;

    private Banka banka(Long id) {
        return Banka.builder().id(id).ad("Test Banka").sirketId(1L).build();
    }

    private CariHesap cari(Long id) {
        return CariHesap.builder().id(id).ad("Test Cari").sirketId(1L).build();
    }

    private Fatura fatura(Long id, BigDecimal tutar, LocalDate tarih, String durum) {
        return fatura(id, tutar, tarih, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "ODENMEDI");
    }

    private Fatura fatura(Long id, BigDecimal tutar, LocalDate tarih, Fatura.FaturaTur tur,
                          Fatura.FaturaDurum faturaDurum, String odemeDurumu) {
        return Fatura.builder()
                .id(id).faturaNumarasi("FTR-" + id)
                .tur(tur).durum(faturaDurum)
                .tarih(tarih).vadeTarihi(tarih.plusDays(30))
                .genelToplam(tutar).kalanTutar(tutar)
                .odemeDurumu(odemeDurumu).sirketId(1L)
                .cariHesap(cari(3L))
                .build();
    }

    private BankaHareketi hareket(Long id, LocalDate tarih, BigDecimal borc, BigDecimal alacak) {
        return BankaHareketi.builder()
                .id(id).bankaId(10L).tarih(tarih)
                .borc(borc).alacak(alacak)
                .eslestirildi(false).sirketId(1L).build();
    }

    @Test
    void otomatikEslestir_tutarVeTarihEslesirseEslestirirVeCariHareketiYazar() {
        LocalDate bugun = LocalDate.now();
        BankaHareketi hareket = hareket(1L, bugun, BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura eslesenFatura = fatura(5L, BigDecimal.valueOf(1000), bugun.minusDays(1), "ODENMEDI");

        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of(hareket));
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of(eslesenFatura));
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of());
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(hareketService.hareketOlustur(any(HareketDTO.class), eq(1L)))
                .thenReturn(HareketDTO.builder().id(99L).build());
        when(bankaHareketiRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenReturn(List.of(hareket));

        bankaMutabakatService.otomatikEslestir(10L, 1L);

        assertTrue(hareket.getEslestirildi());
        assertEquals(5L, hareket.getEslesenFaturaId());
        assertEquals("MUTABAKAT", hareket.getKaynakTip());
        assertEquals(99L, hareket.getKaynakId());
        ArgumentCaptor<HareketDTO> captor = ArgumentCaptor.forClass(HareketDTO.class);
        verify(hareketService).hareketOlustur(captor.capture(), eq(1L));
        assertEquals("TAHSILAT", captor.getValue().getTur());
        assertEquals(5L, captor.getValue().getFaturaId());
        assertEquals(0, captor.getValue().getTutar().compareTo(BigDecimal.valueOf(1000)));
    }

    @Test
    void otomatikEslestir_tutarEslesmezseEslestirmez() {
        LocalDate bugun = LocalDate.now();
        BankaHareketi hareket = hareket(1L, bugun, BigDecimal.ZERO, BigDecimal.valueOf(750));
        Fatura farkliFatura = fatura(5L, BigDecimal.valueOf(1000), bugun, "ODENMEDI");

        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of(hareket));
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of(farkliFatura));
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of());
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenReturn(List.of(hareket));

        bankaMutabakatService.otomatikEslestir(10L, 1L);

        assertFalse(hareket.getEslestirildi());
        assertNull(hareket.getEslesenFaturaId());
        verify(hareketService, never()).hareketOlustur(any(), any());
        verify(bankaHareketiRepository, never()).saveAll(anyList());
    }

    @Test
    void otomatikEslestir_yonUyumsuzFaturayiEslestirmez() {
        LocalDate bugun = LocalDate.now();
        // Banka çıkışı (borç) alış faturası ödemesidir; satış faturasıyla eşleşmez.
        BankaHareketi hareket = hareket(1L, bugun, BigDecimal.valueOf(1000), BigDecimal.ZERO);
        Fatura satisFaturasi = fatura(5L, BigDecimal.valueOf(1000), bugun,
                Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "ODENMEDI");

        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of(hareket));
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of(satisFaturasi));
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of());
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenReturn(List.of(hareket));

        bankaMutabakatService.otomatikEslestir(10L, 1L);

        assertFalse(hareket.getEslestirildi());
        verify(hareketService, never()).hareketOlustur(any(), any());
    }

    @Test
    void otomatikEslestir_ayniFaturayiIkiHareketeBaglamaz() {
        LocalDate bugun = LocalDate.now();
        BankaHareketi h1 = hareket(1L, bugun, BigDecimal.ZERO, BigDecimal.valueOf(1000));
        BankaHareketi h2 = hareket(2L, bugun, BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura tekFatura = fatura(5L, BigDecimal.valueOf(1000), bugun, "ODENMEDI");

        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of(h1, h2));
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of(tekFatura));
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of());
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(hareketService.hareketOlustur(any(HareketDTO.class), eq(1L)))
                .thenReturn(HareketDTO.builder().id(99L).build());
        when(bankaHareketiRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenReturn(List.of(h1, h2));

        bankaMutabakatService.otomatikEslestir(10L, 1L);

        assertTrue(h1.getEslestirildi());
        assertFalse(h2.getEslestirildi());
        verify(hareketService, times(1)).hareketOlustur(any(), eq(1L));
    }

    @Test
    void otomatikEslestir_dahaOnceEslesmisFaturayiYenidenKullanmaz() {
        LocalDate bugun = LocalDate.now();
        BankaHareketi hareket = hareket(1L, bugun, BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura fatura = fatura(5L, BigDecimal.valueOf(1000), bugun, "ODENMEDI");
        BankaHareketi baska = BankaHareketi.builder().id(4L).bankaId(10L).tarih(bugun)
                .borc(BigDecimal.ZERO).alacak(BigDecimal.valueOf(1000))
                .eslestirildi(true).eslesenFaturaId(5L).sirketId(1L).build();

        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of(hareket));
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of(fatura));
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of(baska));
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenReturn(List.of(hareket));

        bankaMutabakatService.otomatikEslestir(10L, 1L);

        assertFalse(hareket.getEslestirildi());
        verify(hareketService, never()).hareketOlustur(any(), any());
    }

    @Test
    void eslestir_manuelEslesmeKurarVeCariHareketiYazar() {
        BankaHareketi hareket = hareket(1L, LocalDate.now(), BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura fatura = fatura(5L, BigDecimal.valueOf(1000), LocalDate.now(), "ODENMEDI");
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(faturaRepository.findById(5L)).thenReturn(Optional.of(fatura));
        when(bankaHareketiRepository.existsByEslesenFaturaIdAndEslestirildiTrueAndIdNot(5L, 1L)).thenReturn(false);
        when(hareketService.hareketOlustur(any(HareketDTO.class), eq(1L)))
                .thenReturn(HareketDTO.builder().id(77L).build());
        when(bankaHareketiRepository.save(any(BankaHareketi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = bankaMutabakatService.eslestir(1L, 5L);

        assertTrue(dto.getEslestirildi());
        assertEquals(5L, dto.getEslesenFaturaId());
        assertEquals("MUTABAKAT", hareket.getKaynakTip());
        assertEquals(77L, hareket.getKaynakId());
        verify(hareketService).hareketOlustur(any(HareketDTO.class), eq(1L));
    }

    @Test
    void eslestir_alisFaturasiIcinOdemeHareketiOlusturur() {
        BankaHareketi hareket = hareket(1L, LocalDate.now(), BigDecimal.valueOf(1000), BigDecimal.ZERO);
        Fatura alis = fatura(5L, BigDecimal.valueOf(1000), LocalDate.now(),
                Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI, "ODENMEDI");
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(faturaRepository.findById(5L)).thenReturn(Optional.of(alis));
        when(bankaHareketiRepository.existsByEslesenFaturaIdAndEslestirildiTrueAndIdNot(5L, 1L)).thenReturn(false);
        when(hareketService.hareketOlustur(any(HareketDTO.class), eq(1L)))
                .thenReturn(HareketDTO.builder().id(88L).build());
        when(bankaHareketiRepository.save(any(BankaHareketi.class))).thenAnswer(inv -> inv.getArgument(0));

        bankaMutabakatService.eslestir(1L, 5L);

        ArgumentCaptor<HareketDTO> captor = ArgumentCaptor.forClass(HareketDTO.class);
        verify(hareketService).hareketOlustur(captor.capture(), eq(1L));
        assertEquals("ODEME", captor.getValue().getTur());
        assertEquals(5L, captor.getValue().getFaturaId());
        assertEquals(88L, hareket.getKaynakId());
    }

    @Test
    void eslestir_taslakVeyaOdenmisFaturayiReddeder() {
        BankaHareketi hareket = hareket(1L, LocalDate.now(), BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura taslak = fatura(5L, BigDecimal.valueOf(1000), LocalDate.now(),
                Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.TASLAK, "ODENMEDI");
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(faturaRepository.findById(5L)).thenReturn(Optional.of(taslak));

        assertThrows(BusinessException.class, () -> bankaMutabakatService.eslestir(1L, 5L));
        verify(hareketService, never()).hareketOlustur(any(), any());
        verify(bankaHareketiRepository, never()).save(any());
    }

    @Test
    void eslestir_yonUyumsuzFaturayiReddeder() {
        BankaHareketi hareket = hareket(1L, LocalDate.now(), BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura alis = fatura(5L, BigDecimal.valueOf(1000), LocalDate.now(),
                Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI, "ODENMEDI");
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(faturaRepository.findById(5L)).thenReturn(Optional.of(alis));

        assertThrows(BusinessException.class, () -> bankaMutabakatService.eslestir(1L, 5L));
        verify(hareketService, never()).hareketOlustur(any(), any());
    }

    @Test
    void eslestir_baskaHareketleEslesmisFaturayiReddeder() {
        BankaHareketi hareket = hareket(1L, LocalDate.now(), BigDecimal.ZERO, BigDecimal.valueOf(1000));
        Fatura fatura = fatura(5L, BigDecimal.valueOf(1000), LocalDate.now(), "ODENMEDI");
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(faturaRepository.findById(5L)).thenReturn(Optional.of(fatura));
        when(bankaHareketiRepository.existsByEslesenFaturaIdAndEslestirildiTrueAndIdNot(5L, 1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> bankaMutabakatService.eslestir(1L, 5L));
        verify(hareketService, never()).hareketOlustur(any(), any());
    }

    @Test
    void eslestirmeyiKaldir_eslesmeyiSifirlar() {
        BankaHareketi hareket = BankaHareketi.builder().id(1L).bankaId(10L)
                .eslestirildi(true).eslesenFaturaId(5L).sirketId(1L).build();
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(bankaHareketiRepository.save(any(BankaHareketi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = bankaMutabakatService.eslestirmeyiKaldir(1L);

        assertFalse(dto.getEslestirildi());
        assertNull(dto.getEslesenFaturaId());
    }

    @Test
    void eslestirmeyiKaldir_mutabakatHareketiniDeGeriAlir() {
        BankaHareketi hareket = BankaHareketi.builder().id(1L).bankaId(10L)
                .eslestirildi(true).eslesenFaturaId(5L)
                .kaynakTip("MUTABAKAT").kaynakId(77L).sirketId(1L).build();
        when(bankaHareketiRepository.findById(1L)).thenReturn(Optional.of(hareket));
        when(bankaHareketiRepository.save(any(BankaHareketi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = bankaMutabakatService.eslestirmeyiKaldir(1L);

        assertFalse(dto.getEslestirildi());
        verify(hareketService).hareketSil(77L);
        assertNull(hareket.getKaynakTip());
        assertNull(hareket.getKaynakId());
    }

    @Test
    void yukle_excelSayisalVeTarihHucreleriniDogruOkur() throws Exception {
        byte[] xlsx;
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Ekstre");
            Row baslik = sheet.createRow(0);
            baslik.createCell(0).setCellValue("Tarih");
            baslik.createCell(1).setCellValue("Aciklama");
            baslik.createCell(2).setCellValue("Borc");
            baslik.createCell(3).setCellValue("Alacak");
            baslik.createCell(4).setCellValue("Bakiye");
            Row satir = sheet.createRow(1);
            CellStyle tarihStili = wb.createCellStyle();
            tarihStili.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("dd.MM.yyyy"));
            satir.createCell(0).setCellValue(LocalDate.of(2026, 12, 17));
            satir.getCell(0).setCellStyle(tarihStili);
            satir.createCell(1).setCellValue("Havale");
            satir.createCell(2).setCellValue(0);
            satir.createCell(3).setCellValue(1234.56);
            satir.createCell(4).setCellValue(5234.56);
            wb.write(out);
            xlsx = out.toByteArray();
        }
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ekstre.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsx);

        List<BankaHareketi> kaydedilen = new ArrayList<>();
        when(bankaRepository.findById(10L)).thenReturn(Optional.of(banka(10L)));
        when(bankaHareketiRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<BankaHareketi> liste = inv.getArgument(0);
            kaydedilen.addAll(liste);
            return liste;
        });
        when(bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(10L)).thenReturn(List.of());
        when(bankaHareketiRepository.findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(1L))
                .thenReturn(List.of());
        when(faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(eq(1L), eq(Fatura.FaturaDurum.IPTAL), anyList()))
                .thenReturn(List.of());
        when(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(10L)).thenAnswer(inv -> kaydedilen);

        int sonuc = bankaMutabakatService.yukle(10L, dosya, 1L);

        assertEquals(1, sonuc);
        assertEquals(1, kaydedilen.size());
        BankaHareketi h = kaydedilen.get(0);
        assertEquals(LocalDate.of(2026, 12, 17), h.getTarih());
        assertEquals("Havale", h.getAciklama());
        assertEquals(0, h.getBorc().compareTo(BigDecimal.ZERO));
        assertEquals(0, h.getAlacak().compareTo(new BigDecimal("1234.56")));
        assertEquals(0, h.getBakiye().compareTo(new BigDecimal("5234.56")));
    }

    @Test
    void parseTutar_turkceVeUluslararasiBicimleriCozer() {
        assertEquals(new BigDecimal("1234.56"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "1.234,56"));
        assertEquals(new BigDecimal("1234.56"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "1234.56"));
        assertEquals(new BigDecimal("1234"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "1.234"));
        assertEquals(new BigDecimal("1234567"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "1.234.567"));
        assertEquals(new BigDecimal("12.5"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", " 12,5 TL "));
        assertEquals(new BigDecimal("-250.75"),
                ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "-250.75"));
        assertEquals(0, ((BigDecimal) ReflectionTestUtils.invokeMethod(bankaMutabakatService, "parseTutar", "abc"))
                .compareTo(BigDecimal.ZERO));
    }
}
