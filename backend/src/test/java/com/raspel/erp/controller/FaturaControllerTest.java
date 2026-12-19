package com.raspel.erp.controller;

import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.ticaret.FaturaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.controller.ticaret.FaturaController;

@WebMvcTest(FaturaController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class FaturaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FaturaService faturaService;

    @MockitoBean
    private com.raspel.erp.service.ticaret.FaturaGecmisService faturaGecmisService;

    @MockitoBean
    private com.raspel.erp.service.sistem.IdempotencyService idempotencyService;

    @MockitoBean
    private com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    @Test
    void shouldGetAll() throws Exception {
        var list = List.of(FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tur("SATIS").build());
        when(faturaService.tumFaturalariGetir(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/faturalar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].faturaNumarasi").value("FTR-001"));
    }

    @Test
    void shouldFilterByDateRange() throws Exception {
        var list = List.of(FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tur("SATIS").build());
        when(faturaService.ara(eq(1L), isNull(), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)),
                isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/faturalar?bas=2026-01-01&bit=2026-01-31").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].faturaNumarasi").value("FTR-001"));

        verify(faturaService).ara(eq(1L), isNull(), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)),
                isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void shouldFilterByTurAndDurum() throws Exception {
        var list = List.of(FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tur("SATIS").durum("KESILDI").build());
        when(faturaService.ara(eq(1L), isNull(), isNull(), isNull(),
                eq(Fatura.FaturaTur.SATIS), eq(Fatura.FaturaDurum.KESILDI), isNull(), isNull(), isNull(),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/faturalar?tur=SATIS&durum=KESILDI").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].durum").value("KESILDI"));
    }

    @Test
    void shouldGetOzetWithAllFilters() throws Exception {
        var ozet = com.raspel.erp.dto.ticaret.FaturaOzetDTO.builder()
                .adet(3L).ciro(new BigDecimal("1500")).tahsilEdilen(new BigDecimal("1000"))
                .kalan(new BigDecimal("500")).build();
        when(faturaService.ozet(eq(1L), eq("acme"), eq("SATIS"), eq("KESILDI"),
                eq("KISMI"), eq(true), eq(true), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31))))
                .thenReturn(ozet);

        mockMvc.perform(get("/api/faturalar/ozet?search=acme&tur=SATIS&durum=KESILDI&odemeDurumu=KISMI"
                        + "&vadesiGecen=true&teslimatVar=true&bas=2026-01-01&bit=2026-01-31")
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adet").value(3));

        verify(faturaService).ozet(eq(1L), eq("acme"), eq("SATIS"), eq("KESILDI"),
                eq("KISMI"), eq(true), eq(true), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31)));
    }

    @Test
    void shouldTopluYenidenHesaplaOnizleme() throws Exception {
        var ozet = com.raspel.erp.dto.ticaret.FaturaTopluHesaplaDTO.builder()
                .kaydet(false).taranan(10).degisecek(2).build();
        when(faturaService.faturaTopluYenidenHesapla(eq(1L), isNull(), isNull(), isNull(), eq(false)))
                .thenReturn(ozet);

        mockMvc.perform(get("/api/faturalar/yeniden-hesapla/toplu").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.degisecek").value(2));
    }

    @Test
    void shouldGetById() throws Exception {
        var dto = FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tur("SATIS").build();
        when(faturaService.faturaGetir(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/faturalar/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faturaNumarasi").value("FTR-001"));
    }

    @Test
    void shouldReturnNotFoundWhenGetById() throws Exception {
        when(faturaService.faturaGetir(anyLong())).thenThrow(new ResourceNotFoundException("Fatura", 999L));

        mockMvc.perform(get("/api/faturalar/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreate() throws Exception {
        var kalem = FaturaKalemDTO.builder().aciklama("Ürün").adet(java.math.BigDecimal.valueOf(2)).birimFiyat(BigDecimal.valueOf(100)).build();
        var dto = FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tarih(LocalDate.now()).tur("SATIS").kalemler(List.of(kalem)).build();
        when(faturaService.faturaOlustur(any(FaturaDTO.class), anyLong(), any(), any())).thenReturn(dto);

        mockMvc.perform(post("/api/faturalar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.faturaNumarasi").value("FTR-001"));
    }

    @Test
    void shouldIgnoreClientStockSkipFlagOnCreate() throws Exception {
        // K3: API sözleşmesinde stok atlama alanı yok; eski istemci gönderse bile yok sayılır.
        var kalem = FaturaKalemDTO.builder().aciklama("Ürün").adet(BigDecimal.valueOf(1))
                .birimFiyat(BigDecimal.valueOf(100)).build();
        String govde = "{\"tarih\":\"" + LocalDate.now() + "\",\"tur\":\"SATIS\",\"durum\":\"KESILDI\","
                + "\"cariHesapId\":1,\"stokIslemeAtla\":true,"
                + "\"kalemler\":[" + objectMapper.writeValueAsString(kalem) + "]}";
        var olusan = FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tarih(LocalDate.now())
                .tur("SATIS").kalemler(List.of(kalem)).build();
        when(faturaService.faturaOlustur(any(FaturaDTO.class), eq(1L), any(), any())).thenReturn(olusan);

        mockMvc.perform(post("/api/faturalar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(govde)
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isCreated());

        org.mockito.ArgumentCaptor<FaturaDTO> captor = org.mockito.ArgumentCaptor.forClass(FaturaDTO.class);
        verify(faturaService).faturaOlustur(captor.capture(), eq(1L), any(), any());
        org.junit.jupiter.api.Assertions.assertTrue(
                java.util.Arrays.stream(FaturaDTO.class.getDeclaredFields())
                        .noneMatch(f -> f.getName().equals("stokIslemeAtla")),
                "FaturaDTO'da istemci kaynaklı stok atlama alanı olmamalı");
    }

    @Test
    void shouldReturnExistingFaturaWhenIdempotencyKeyRepeated() throws Exception {
        var kalem = FaturaKalemDTO.builder().aciklama("Ürün").adet(java.math.BigDecimal.valueOf(1)).birimFiyat(BigDecimal.valueOf(100)).build();
        var dto = FaturaDTO.builder().id(7L).faturaNumarasi("FTR-007").tarih(LocalDate.now()).tur("SATIS").kalemler(List.of(kalem)).build();
        when(idempotencyService.deneKilit(anyString())).thenReturn(false);
        when(idempotencyService.tamamlananSonuc(anyString())).thenReturn(java.util.Optional.of(7L));
        when(faturaService.faturaGetir(7L)).thenReturn(dto);

        mockMvc.perform(post("/api/faturalar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Idempotency-Key", "abc-123")
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faturaNumarasi").value("FTR-007"));
    }

    @Test
    void shouldReleaseIdempotencyLockWhenCreateFails() throws Exception {
        var kalem = FaturaKalemDTO.builder().aciklama("Ürün").adet(java.math.BigDecimal.valueOf(1)).birimFiyat(BigDecimal.valueOf(100)).build();
        var dto = FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tarih(LocalDate.now()).tur("SATIS").kalemler(List.of(kalem)).build();
        when(idempotencyService.deneKilit(anyString())).thenReturn(true);
        when(faturaService.faturaOlustur(any(FaturaDTO.class), anyLong(), any(), any()))
                .thenThrow(new com.raspel.erp.exception.BusinessException("hata"));

        mockMvc.perform(post("/api/faturalar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Idempotency-Key", "abc-456")
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isBadRequest());
        verify(idempotencyService).serbestBirak(anyString());
    }

    @Test
    void shouldUpdate() throws Exception {
        var kalem = FaturaKalemDTO.builder().aciklama("Guncel Kalem").adet(java.math.BigDecimal.valueOf(1)).birimFiyat(BigDecimal.valueOf(200)).build();
        var dto = FaturaDTO.builder().id(1L).tur("SATIS").tarih(LocalDate.now()).kalemler(List.of(kalem)).build();
        when(faturaService.faturaGuncelle(eq(1L), any(FaturaDTO.class))).thenReturn(dto);

        mockMvc.perform(put("/api/faturalar/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());
    }

    @Test
    void shouldUpdateDurum() throws Exception {
        var dto = FaturaDTO.builder().id(1L).durum("KESILDI").build();
        when(faturaService.faturaDurumGuncelle(eq(1L), anyString())).thenReturn(dto);

        mockMvc.perform(put("/api/faturalar/1/durum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("durum", "KESILDI"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("KESILDI"));
    }

    @Test
    void shouldDelete() throws Exception {
        doNothing().when(faturaService).faturaSil(1L);

        mockMvc.perform(delete("/api/faturalar/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldScopeListToActiveSubeForRestrictedUser() throws Exception {
        var list = List.of(FaturaDTO.builder().id(1L).faturaNumarasi("FTR-001").tur("SATIS").subeId(10L).build());
        when(subeErisimService.kapsam(any(), eq(1L))).thenReturn(
                new com.raspel.erp.service.sube.SubeErisimService.Kapsam(true, List.of(10L), 10L));
        when(faturaService.tumFaturalariGetir(eq(1L), eq(10L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/faturalar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].subeId").value(10));

        verify(faturaService).tumFaturalariGetir(eq(1L), eq(10L), any(Pageable.class));
        verify(faturaService, never()).tumFaturalariGetir(eq(1L), any(Pageable.class));
    }

    @Test
    void shouldRejectInvoiceFromOtherSube() throws Exception {
        when(subeErisimService.kapsam(any(), eq(1L))).thenReturn(
                new com.raspel.erp.service.sube.SubeErisimService.Kapsam(true, List.of(10L), 10L));
        when(faturaService.faturaGetir(5L)).thenReturn(
                FaturaDTO.builder().id(5L).faturaNumarasi("FTR-005").tur("SATIS").subeId(20L).build());

        mockMvc.perform(get("/api/faturalar/5").requestAttr("sirketId", 1L))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAssignActiveSubeOnCreate() throws Exception {
        var kalem = FaturaKalemDTO.builder().aciklama("Urun").adet(java.math.BigDecimal.ONE)
                .birimFiyat(BigDecimal.valueOf(100)).build();
        var dto = FaturaDTO.builder().tur("SATIS").tarih(LocalDate.now()).kalemler(List.of(kalem)).build();
        var kayit = FaturaDTO.builder().id(9L).faturaNumarasi("FTR-009").tur("SATIS").subeId(10L).build();
        when(subeErisimService.kapsam(any(), eq(1L))).thenReturn(
                new com.raspel.erp.service.sube.SubeErisimService.Kapsam(true, List.of(10L), 10L));
        when(faturaService.faturaOlustur(any(FaturaDTO.class), eq(1L), any(), any())).thenReturn(kayit);

        mockMvc.perform(post("/api/faturalar")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 3L)
                        .requestAttr("displayName", "Kasiyer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subeId").value(10));

        org.mockito.ArgumentCaptor<FaturaDTO> yakali = org.mockito.ArgumentCaptor.forClass(FaturaDTO.class);
        verify(faturaService).faturaOlustur(yakali.capture(), eq(1L), eq(3L), eq("Kasiyer"));
        org.junit.jupiter.api.Assertions.assertEquals(10L, yakali.getValue().getSubeId());
    }
}




