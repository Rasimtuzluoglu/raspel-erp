package com.raspel.erp.controller.finans;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.finans.AvansMahsupDTO;
import com.raspel.erp.dto.finans.AvansMahsupIstek;
import com.raspel.erp.service.finans.AvansService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AvansController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class AvansControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AvansService avansService;

    @MockitoBean
    private YetkiKontrol yetkiKontrol;

    private AvansMahsupDTO ornekDto() {
        return AvansMahsupDTO.builder()
                .id(7L)
                .avansHareketId(11L)
                .faturaId(22L)
                .faturaNo("SAT-2026-001")
                .faturaTuru("SATIS")
                .cariId(3L)
                .cariAd("Müşteri A")
                .tutar(new BigDecimal("400.00"))
                .tarih(LocalDate.of(2026, 12, 30))
                .aciklama("avans mahsubu")
                .olusturanId(9L)
                .olusturmaTarihi(LocalDateTime.of(2026, 12, 30, 10, 0))
                .build();
    }

    @Test
    void ozet_doner() throws Exception {
        when(avansService.avansOzeti(5L, 3L, "müş")).thenReturn(Map.of(
                "avanslar", List.of(),
                "toplamAdet", 2,
                "toplamKalan", new BigDecimal("600.00"),
                "musteriAvansi", new BigDecimal("400.00"),
                "tedarikciAvansi", new BigDecimal("200.00")));

        mockMvc.perform(get("/api/avanslar")
                        .requestAttr("sirketId", 5L)
                        .param("cariId", "3")
                        .param("q", "müş"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplamAdet").value(2))
                .andExpect(jsonPath("$.toplamKalan").value(600.00))
                .andExpect(jsonPath("$.musteriAvansi").value(400.00))
                .andExpect(jsonPath("$.tedarikciAvansi").value(200.00))
                .andExpect(jsonPath("$.avanslar").isArray());

        verify(avansService).avansOzeti(5L, 3L, "müş");
    }

    @Test
    void mahsuplar_doner() throws Exception {
        when(avansService.mahsuplar(5L, 3L)).thenReturn(List.of(ornekDto()));

        mockMvc.perform(get("/api/avanslar/mahsuplar")
                        .requestAttr("sirketId", 5L)
                        .param("cariId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].faturaNo").value("SAT-2026-001"))
                .andExpect(jsonPath("$[0].tutar").value(400.00));

        verify(avansService).mahsuplar(5L, 3L);
    }

    @Test
    void mahsupEt_201Doner() throws Exception {
        when(avansService.mahsupEt(any(AvansMahsupIstek.class), eq(5L), eq(9L)))
                .thenReturn(ornekDto());

        mockMvc.perform(post("/api/avanslar/mahsup")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"avansHareketId\":11,\"faturaId\":22,\"tutar\":400.00,\"aciklama\":\"avans mahsubu\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.avansHareketId").value(11))
                .andExpect(jsonPath("$.faturaId").value(22))
                .andExpect(jsonPath("$.cariId").value(3))
                .andExpect(jsonPath("$.tutar").value(400.00));

        verify(avansService).mahsupEt(any(AvansMahsupIstek.class), eq(5L), eq(9L));
    }

    @Test
    void mahsupEt_eksikAlan400Doner() throws Exception {
        mockMvc.perform(post("/api/avanslar/mahsup")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"avansHareketId\":11,\"tutar\":400}"))
                .andExpect(status().isBadRequest());

        verify(avansService, never()).mahsupEt(any(), any(), any());
    }

    @Test
    void mahsupEt_negatifTutar400Doner() throws Exception {
        mockMvc.perform(post("/api/avanslar/mahsup")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"avansHareketId\":11,\"faturaId\":22,\"tutar\":-10}"))
                .andExpect(status().isBadRequest());

        verify(avansService, never()).mahsupEt(any(), any(), any());
    }

    @Test
    void mahsupEt_ucOndalikTutar400Doner() throws Exception {
        mockMvc.perform(post("/api/avanslar/mahsup")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L)
                        .contentType("application/json")
                        .content("{\"avansHareketId\":11,\"faturaId\":22,\"tutar\":10.123}"))
                .andExpect(status().isBadRequest());

        verify(avansService, never()).mahsupEt(any(), any(), any());
    }

    @Test
    void mahsupIptal_204Doner() throws Exception {
        mockMvc.perform(delete("/api/avanslar/mahsup/7")
                        .requestAttr("sirketId", 5L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isNoContent());

        verify(avansService).mahsupIptal(7L, 5L, 9L);
    }
}
