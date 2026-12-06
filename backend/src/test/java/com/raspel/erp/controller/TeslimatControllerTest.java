package com.raspel.erp.controller;

import com.raspel.erp.controller.ticaret.TeslimatController;
import com.raspel.erp.dto.ticaret.TeslimatDTO;
import com.raspel.erp.service.ticaret.TeslimatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TeslimatController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class TeslimatControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TeslimatService teslimatService;

    @Test
    void shouldListSuruculer() throws Exception {
        when(teslimatService.suruculer(1L, 2L)).thenReturn(List.of());

        mockMvc.perform(get("/api/drivers")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk());
    }

    @Test
    void shouldListTeslimatlar() throws Exception {
        var dto = TeslimatDTO.builder().id(1L).build();
        when(teslimatService.teslimatlar(1L, 7L, 2L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/deliveries")
                        .param("driverId", "7")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldListAtanabilirFaturalar() throws Exception {
        when(teslimatService.atanabilirFaturalar(1L, "f", 20))
                .thenReturn(List.of(com.raspel.erp.dto.ticaret.AtanabilirFaturaDTO.builder()
                        .id(3L).faturaNumarasi("F-3").build()));

        mockMvc.perform(get("/api/deliveries/atanabilir-faturalar")
                        .param("q", "f")
                        .param("limit", "20")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].faturaNumarasi").value("F-3"));
    }

    @Test
    void shouldGetTeslimatById() throws Exception {
        when(teslimatService.getir(5L, 1L, 2L)).thenReturn(TeslimatDTO.builder().id(5L).build());

        mockMvc.perform(get("/api/deliveries/5")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void shouldGetOzet() throws Exception {
        when(teslimatService.ozet(1L)).thenReturn(com.raspel.erp.dto.ticaret.TeslimatOzetDTO.builder()
                .toplam(20).bekleyen(5).yolda(4).teslimEdildi(9).iptal(2).geciken(3).build());

        mockMvc.perform(get("/api/deliveries/ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplam").value(20))
                .andExpect(jsonPath("$.geciken").value(3));
    }

    @Test
    void shouldGetBoard() throws Exception {
        when(teslimatService.board(1L, 7L, "acme", 2L))
                .thenReturn(List.of(TeslimatDTO.builder().id(11L).musteriAdi("Acme").build()));

        mockMvc.perform(get("/api/deliveries/board")
                        .param("driverId", "7")
                        .param("q", "acme")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].musteriAdi").value("Acme"));
    }
}
