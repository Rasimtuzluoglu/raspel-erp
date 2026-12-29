package com.raspel.erp.controller;

import com.raspel.erp.dto.finans.CariHesapDTO;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.finans.CariHesapService;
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
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.raspel.erp.controller.finans.CariHesapController;

@WebMvcTest(CariHesapController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class CariHesapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    
    @MockitoBean
    private CariHesapService cariHesapService;

    @MockitoBean
    private com.raspel.erp.service.finans.CariKartService cariKartService;

    @MockitoBean
    private com.raspel.erp.service.finans.CariAdresService cariAdresService;

    @Test
    void shouldGetKart() throws Exception {
        var kart = com.raspel.erp.dto.finans.CariKartDTO.builder()
                .cariId(1L).cariAd("ABC Müşteri")
                .ozet(com.raspel.erp.dto.finans.CariKartDTO.Ozet.builder().faturaSayisi(2).build())
                .build();
        when(cariKartService.kartGetir(eq(1L), eq(1L))).thenReturn(kart);

        mockMvc.perform(get("/api/cari-hesaplar/1/kart").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cariAd").value("ABC Müşteri"))
                .andExpect(jsonPath("$.ozet.faturaSayisi").value(2));
    }

    @Test
    void shouldGetAll() throws Exception {
        var list = List.of(CariHesapDTO.builder().id(1L).ad("ABC Müşteri").bakiye(BigDecimal.valueOf(5000)).build());
        when(cariHesapService.tumCariHesaplariGetir(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/cari-hesaplar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ad").value("ABC Müşteri"));
    }

    @Test
    void shouldSearch() throws Exception {
        var list = List.of(CariHesapDTO.builder().id(1L).ad("ABC Müşteri").build());
        when(cariHesapService.cariHesapAra(eq("ABC"), anyLong())).thenReturn(list);

        mockMvc.perform(get("/api/cari-hesaplar/search").param("q", "ABC").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ad").value("ABC Müşteri"));
    }

    @Test
    void shouldGetById() throws Exception {
        var dto = CariHesapDTO.builder().id(1L).ad("ABC Müşteri").telefon("5551234567").build();
        when(cariHesapService.cariHesapGetir(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/cari-hesaplar/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefon").value("5551234567"));
    }

    @Test
    void shouldReturnNotFoundWhenGetById() throws Exception {
        when(cariHesapService.cariHesapGetir(anyLong())).thenThrow(new ResourceNotFoundException("Cari Hesap", 999L));

        mockMvc.perform(get("/api/cari-hesaplar/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreate() throws Exception {
        var dto = CariHesapDTO.builder().id(1L).ad("Yeni Müşteri").vergiNumarasi("1234567890").build();
        when(cariHesapService.cariHesapOlustur(any(CariHesapDTO.class), anyLong())).thenReturn(dto);

        mockMvc.perform(post("/api/cari-hesaplar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ad").value("Yeni Müşteri"));
    }

    @Test
    void shouldBindTicariAlanlarOnCreate() throws Exception {
        String govde = """
                {
                  "ad": "Ticari Musteri",
                  "mersisNo": "012345678901234567890123456789",
                  "ticaretSicilNo": "TS-12345",
                  "webSitesi": "https://ornek.com",
                  "kepAdresi": "firma@hs01.kep.tr",
                  "eFaturaMukellefi": true,
                  "eArsivMukellefi": true
                }
                """;
        org.mockito.ArgumentCaptor<CariHesapDTO> cap =
                org.mockito.ArgumentCaptor.forClass(CariHesapDTO.class);
        when(cariHesapService.cariHesapOlustur(cap.capture(), anyLong()))
                .thenReturn(CariHesapDTO.builder().id(1L).ad("Ticari Musteri")
                        .mersisNo("012345678901234567890123456789")
                        .ticaretSicilNo("TS-12345")
                        .webSitesi("https://ornek.com")
                        .kepAdresi("firma@hs01.kep.tr")
                        .eFaturaMukellefi(true)
                        .eArsivMukellefi(true)
                        .build());

        mockMvc.perform(post("/api/cari-hesaplar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(govde)
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mersisNo").value("012345678901234567890123456789"))
                .andExpect(jsonPath("$.ticaretSicilNo").value("TS-12345"))
                .andExpect(jsonPath("$.webSitesi").value("https://ornek.com"))
                .andExpect(jsonPath("$.kepAdresi").value("firma@hs01.kep.tr"))
                .andExpect(jsonPath("$.eFaturaMukellefi").value(true))
                .andExpect(jsonPath("$.eArsivMukellefi").value(true));

        CariHesapDTO yakalanan = cap.getValue();
        assertEquals("012345678901234567890123456789", yakalanan.getMersisNo());
        assertEquals("TS-12345", yakalanan.getTicaretSicilNo());
        assertEquals("https://ornek.com", yakalanan.getWebSitesi());
        assertEquals("firma@hs01.kep.tr", yakalanan.getKepAdresi());
        assertEquals(Boolean.TRUE, yakalanan.getEFaturaMukellefi());
        assertEquals(Boolean.TRUE, yakalanan.getEArsivMukellefi());
    }

    @Test
    void shouldUpdate() throws Exception {
        var dto = CariHesapDTO.builder().id(1L).ad("Güncel Müşteri").build();
        when(cariHesapService.cariHesapGuncelle(eq(1L), any(CariHesapDTO.class))).thenReturn(dto);

        mockMvc.perform(put("/api/cari-hesaplar/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ad").value("Güncel Müşteri"));
    }

    @Test
    void shouldDelete() throws Exception {
        doNothing().when(cariHesapService).cariHesapSil(1L);

        mockMvc.perform(delete("/api/cari-hesaplar/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldExportCsv() throws Exception {
        var list = List.of(CariHesapDTO.builder().id(1L).ad("Test").build());
        when(cariHesapService.tumCariHesaplariGetir(anyLong(), any(Pageable.class))).thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/cari-hesaplar/export/csv").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"cari-hesaplar.csv\""));
    }
}





