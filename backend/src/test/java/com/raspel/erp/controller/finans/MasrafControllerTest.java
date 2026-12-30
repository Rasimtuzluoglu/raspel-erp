package com.raspel.erp.controller.finans;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.service.finans.MasrafService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MasrafController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class MasrafControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private MasrafService masrafService;

    private MasrafDTO ornek() {
        return MasrafDTO.builder().id(1L).tarih(LocalDate.now())
                .tutar(new BigDecimal("750")).aciklama("Kırtasiye").kategori("Ofis").build();
    }

    @Test
    void shouldGetAll() throws Exception {
        when(masrafService.tumunuGetir(anyLong(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ornek())));
        mockMvc.perform(get("/api/masraflar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].aciklama").value("Kırtasiye"));
    }

    @Test
    void shouldGetById() throws Exception {
        when(masrafService.getir(1L)).thenReturn(ornek());
        mockMvc.perform(get("/api/masraflar/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kategori").value("Ofis"));
    }

    @Test
    void shouldCreate() throws Exception {
        when(masrafService.olustur(any(MasrafDTO.class), anyLong())).thenReturn(ornek());
        mockMvc.perform(post("/api/masraflar")
                        .requestAttr("sirketId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ornek())))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldGetFiltreli() throws Exception {
        var list = List.of(MasrafDTO.builder().id(1L).kategori("OFIS").tutar(new BigDecimal("750")).build());
        when(masrafService.filtreli(eq(1L), eq("OFIS"), any(), any(), eq("kirtasiye"),
                eq("Merkez"), eq(7L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(list));

        mockMvc.perform(get("/api/masraflar/filtreli")
                        .requestAttr("sirketId", 1L)
                        .param("kategori", "OFIS")
                        .param("baslangic", "2026-01-01")
                        .param("bitis", "2026-12-31")
                        .param("q", "kirtasiye")
                        .param("masrafMerkezi", "Merkez")
                        .param("projeId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].kategori").value("OFIS"));

        verify(masrafService).filtreli(eq(1L), eq("OFIS"),
                any(java.time.LocalDate.class), any(java.time.LocalDate.class), eq("kirtasiye"),
                eq("Merkez"), eq(7L), any(Pageable.class));
    }

    @Test
    void shouldGetMasrafMerkeziRaporu() throws Exception {
        when(masrafService.masrafMerkeziRaporu(eq(1L), any(java.time.LocalDate.class), any(java.time.LocalDate.class)))
                .thenReturn(java.util.Map.of(
                        "baslangic", LocalDate.of(2026, 1, 1),
                        "bitis", LocalDate.of(2026, 12, 31),
                        "satirlar", List.of(java.util.Map.of(
                                "masrafMerkezi", "Merkez",
                                "adet", 1L,
                                "tutar", new BigDecimal("150.00"))),
                        "toplamAdet", 1L,
                        "toplamTutar", new BigDecimal("150.00"),
                        "toplamMatrah", new BigDecimal("150.00"),
                        "toplamKdv", new BigDecimal("0.00")));

        mockMvc.perform(get("/api/masraflar/masraf-merkezi")
                        .requestAttr("sirketId", 1L)
                        .param("baslangic", "2026-01-01")
                        .param("bitis", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.satirlar[0].masrafMerkezi").value("Merkez"))
                .andExpect(jsonPath("$.toplamAdet").value(1))
                .andExpect(jsonPath("$.toplamTutar").value(150.00));

        verify(masrafService).masrafMerkeziRaporu(eq(1L),
                eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 12, 31)));
    }

    @Test
    void shouldGetOzet() throws Exception {
        when(masrafService.ozet(1L)).thenReturn(com.raspel.erp.dto.finans.MasrafOzetDTO.builder()
                .buAyToplam(new BigDecimal("1000")).buYilToplam(new BigDecimal("5000"))
                .buYilKdv(new BigDecimal("900")).toplamKayit(12L).build());

        mockMvc.perform(get("/api/masraflar/ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buAyToplam").value(1000))
                .andExpect(jsonPath("$.buYilToplam").value(5000))
                .andExpect(jsonPath("$.buYilKdv").value(900))
                .andExpect(jsonPath("$.toplamKayit").value(12));
    }

    @Test
    void shouldDelete() throws Exception {
        doNothing().when(masrafService).sil(1L);
        mockMvc.perform(delete("/api/masraflar/1"))
                .andExpect(status().isNoContent());
    }
}
