package com.raspel.erp.controller.sistem;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.sistem.AISorguSonucDTO;
import com.raspel.erp.dto.sistem.SohbetMesajDTO;
import com.raspel.erp.service.sistem.SohbetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SohbetController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class SohbetControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private SohbetService sohbetService;
    @MockitoBean private com.raspel.erp.service.sistem.AiService aiService;

    @Test
    void shouldAiDashboardOzet() throws Exception {
        when(sohbetService.veriBaglami(1L)).thenReturn("VERİ");
        when(aiService.sorgula(eq(1L), any(), eq("VERİ"))).thenReturn("Kısa özet");

        mockMvc.perform(get("/api/sohbet/ai-dashboard-ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ozet").value("Kısa özet"));
    }

    @Test
    void shouldGetSonMesajlar() throws Exception {
        var list = List.of(SohbetMesajDTO.builder().id(1L).mesaj("Test mesaj").build());
        when(sohbetService.sonMesajlar(eq(1L), isNull(), isNull())).thenReturn(list);

        mockMvc.perform(get("/api/sohbet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mesaj").value("Test mesaj"));
    }

    @Test
    void shouldGetGenelOkunmamis() throws Exception {
        when(sohbetService.genelOkunmamisSayisi(1L, 2L)).thenReturn(4L);

        mockMvc.perform(get("/api/sohbet/okunmamis")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.okunmamis").value(4));
    }

    @Test
    void shouldGenelOkunduIsaretle() throws Exception {
        mockMvc.perform(post("/api/sohbet/okundu")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("sonOkunanId", 9L))))
                .andExpect(status().isNoContent());
        verify(sohbetService).genelOkunduIsaretle(1L, 2L, 9L);
    }

    @Test
    void shouldMesajGonder() throws Exception {
        SohbetMesajDTO dto = SohbetMesajDTO.builder().mesaj("Merhaba").build();
        when(sohbetService.mesajGonder(any(), eq(1L), eq(2L), eq("Admin"))).thenReturn(dto);

        mockMvc.perform(post("/api/sohbet")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L)
                        .requestAttr("displayName", "Admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mesaj").value("Merhaba"));
    }

    @Test
    void shouldMesajSil() throws Exception {
        mockMvc.perform(delete("/api/sohbet/5").requestAttr("sirketId", 1L))
                .andExpect(status().isNoContent());
        verify(sohbetService).mesajSil(5L, 1L);
    }

    @Test
    void shouldAISorgu() throws Exception {
        AISorguSonucDTO res = AISorguSonucDTO.builder()
                .soru("En çok ciro yapan müşteri")
                .cevapMetni("Müşteri listelendi")
                .intent("CIRO_MUSTERI")
                .build();
        when(sohbetService.aiSorgula(eq("En çok ciro yapan müşteri"), eq(1L), isNull())).thenReturn(res);

        mockMvc.perform(post("/api/sohbet/ai-sorgu")
                        .requestAttr("sirketId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("soru", "En çok ciro yapan müşteri"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("CIRO_MUSTERI"));
    }
}
