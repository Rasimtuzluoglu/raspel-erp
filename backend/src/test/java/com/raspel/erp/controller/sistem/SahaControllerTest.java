package com.raspel.erp.controller.sistem;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.sistem.SahaCanliKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumIstek;
import com.raspel.erp.dto.sistem.SahaOzetDTO;
import com.raspel.erp.service.sistem.SahaKonumService;
import com.raspel.erp.service.sistem.SahaOzetService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SahaController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class SahaControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private SahaOzetService sahaOzetService;
    @MockitoBean private SahaKonumService sahaKonumService;

    @Test
    void ozet_donar() throws Exception {
        when(sahaOzetService.ozet(eq(1L), eq(9L))).thenReturn(SahaOzetDTO.builder()
                .teslimat(SahaOzetDTO.Teslimat.builder()
                        .bekleyen(3).yolda(1).bugunTeslimEdilen(2).geciken(1).build())
                .ziyaret(SahaOzetDTO.Ziyaret.builder().bugun(2).build())
                .talepler(SahaOzetDTO.Talepler.builder().bekleyenIzin(1).bekleyenMasraf(2).build())
                .build());

        mockMvc.perform(get("/api/saha/ozet")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teslimat.bekleyen").value(3))
                .andExpect(jsonPath("$.teslimat.geciken").value(1))
                .andExpect(jsonPath("$.ziyaret.bugun").value(2))
                .andExpect(jsonPath("$.talepler.bekleyenMasraf").value(2));
    }

    @Test
    void ozet_kullaniciBaglaminiGecirir() throws Exception {
        when(sahaOzetService.ozet(eq(2L), eq(7L))).thenReturn(SahaOzetDTO.builder().build());

        mockMvc.perform(get("/api/saha/ozet")
                        .requestAttr("sirketId", 2L)
                        .requestAttr("kullaniciId", 7L))
                .andExpect(status().isOk());
    }

    @Test
    void konumKaydet_istegiServiseGecirir() throws Exception {
        when(sahaKonumService.konumKaydet(any(), eq(1L), eq(9L)))
                .thenReturn(SahaKonumDTO.builder().id(12L).personelId(5L).enlem(41.0).boylam(29.0)
                        .kaynak("PERIYODIK").olusturmaTarihi(LocalDateTime.now()).build());

        mockMvc.perform(post("/api/saha/konum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enlem\":41.0,\"boylam\":29.0,\"kaynak\":\"PERIYODIK\"}")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.personelId").value(5));

        ArgumentCaptor<SahaKonumIstek> captor = ArgumentCaptor.forClass(SahaKonumIstek.class);
        verify(sahaKonumService).konumKaydet(captor.capture(), eq(1L), eq(9L));
        assertEquals(41.0, captor.getValue().getEnlem());
        assertEquals("PERIYODIK", captor.getValue().getKaynak());
    }

    @Test
    void konumlar_donar() throws Exception {
        when(sahaKonumService.konumlar(1L, 9L)).thenReturn(List.of(SahaCanliKonumDTO.builder()
                .personelId(5L).adSoyad("Ali Veli").rol("SOFOR").aracPlaka("34 ABC 123").build()));

        mockMvc.perform(get("/api/saha/konumlar")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].personelId").value(5))
                .andExpect(jsonPath("$[0].aracPlaka").value("34 ABC 123"));
    }

    @Test
    void konumGecmis_donar() throws Exception {
        when(sahaKonumService.konumGecmis(1L, 9L, 5L, null, null))
                .thenReturn(List.of(SahaKonumDTO.builder().id(1L).personelId(5L).enlem(41.0).boylam(29.0).build()));

        mockMvc.perform(get("/api/saha/konum-gecmis")
                        .param("personelId", "5")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 9L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].personelId").value(5));
    }
}
