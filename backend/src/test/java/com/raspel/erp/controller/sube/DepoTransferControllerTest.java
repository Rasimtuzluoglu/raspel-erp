package com.raspel.erp.controller.sube;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.sube.DepoTransferDTO;
import com.raspel.erp.service.sube.DepoTransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DepoTransferController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class DepoTransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepoTransferService depoTransferService;

    @Test
    void listele_donar() throws Exception {
        when(depoTransferService.listele(any())).thenReturn(List.of(
                DepoTransferDTO.builder().id(1L).durum("BEKLEMEDE").build()));

        mockMvc.perform(get("/api/depo-transferler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].durum").value("BEKLEMEDE"));
    }

    @Test
    void bekleyenler_donar() throws Exception {
        when(depoTransferService.bekleyenler(any())).thenReturn(List.of(
                DepoTransferDTO.builder().id(1L).durum("BEKLEMEDE").build()));

        mockMvc.perform(get("/api/depo-transferler/bekleyenler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void onayla_donar() throws Exception {
        when(depoTransferService.onayla(eq(1L), isNull()))
                .thenReturn(DepoTransferDTO.builder().id(1L).durum("ONAYLANDI").build());

        mockMvc.perform(post("/api/depo-transferler/1/onayla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("ONAYLANDI"));
    }

    @Test
    void sayfali_donar() throws Exception {
        when(depoTransferService.sayfali(eq(1L), isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(
                        DepoTransferDTO.builder().id(2L).durum("BEKLIYOR").build())));

        mockMvc.perform(get("/api/depo-transferler/sayfali").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].durum").value("BEKLIYOR"));
    }

    @Test
    void reddet_gerekceIleDonar() throws Exception {
        when(depoTransferService.reddet(eq(1L), isNull(), eq("stok yok")))
                .thenReturn(DepoTransferDTO.builder().id(1L).durum("REDDEDILDI").redSebebi("stok yok").build());

        mockMvc.perform(post("/api/depo-transferler/1/reddet")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"sebep\":\"stok yok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redSebebi").value("stok yok"));
    }
}
