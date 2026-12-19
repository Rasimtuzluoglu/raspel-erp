package com.raspel.erp.controller.sube;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.sube.DepoDTO;
import com.raspel.erp.service.sube.DepoService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.raspel.erp.entity.sube.Depo;

@WebMvcTest(DepoController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class DepoControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private DepoService depoService;
    @MockitoBean private com.raspel.erp.service.sube.DepoExportService depoExportService;
    @MockitoBean private com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    private DepoDTO ornek() {
        return DepoDTO.builder().id(1L).ad("Ana Depo").subeId(1L).aktif(true).build();
    }

    @Test
    void shouldGetAll() throws Exception {
        when(depoService.tumunuGetir(eq(1L), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ornek())));
        mockMvc.perform(get("/api/depolar").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ad").value("Ana Depo"));
    }

    @Test
    void shouldGetDetayOzet() throws Exception {
        when(depoService.detayOzet(1L)).thenReturn(com.raspel.erp.dto.sube.DepoDetayOzetDTO.builder()
                .depoId(1L).kalemSayisi(4L).kritikStokSayisi(1L).dolulukYuzde(40).build());
        mockMvc.perform(get("/api/depolar/1/ozet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kalemSayisi").value(4))
                .andExpect(jsonPath("$.dolulukYuzde").value(40));
    }

    @Test
    void shouldGetById() throws Exception {
        when(depoService.getir(1L)).thenReturn(ornek());
        mockMvc.perform(get("/api/depolar/1"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldExportCsv() throws Exception {
        when(depoExportService.csv(anyString(), anyLong(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn("\uFEFF\"Depo\"\n\"Ana Depo\"".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mockMvc.perform(get("/api/depolar/export").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"depolar-liste.csv\""));
    }

    @Test
    void shouldGetStokSayfali() throws Exception {
        when(depoService.stokSayfali(eq(1L), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/api/depolar/1/stoklar/sayfali"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void shouldGetHareketler() throws Exception {
        when(depoService.hareketler(eq(1L), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/api/depolar/1/hareketler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
    @Test
    void shouldCreate() throws Exception {
        when(depoService.olustur(any(DepoDTO.class))).thenReturn(ornek());
        mockMvc.perform(post("/api/depolar")
                        .requestAttr("sirketId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ornek())))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldDelete() throws Exception {
        doNothing().when(depoService).sil(1L);
        mockMvc.perform(delete("/api/depolar/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldGetOzet() throws Exception {
        when(depoService.ozet(1L)).thenReturn(com.raspel.erp.dto.sube.DepoOzetDTO.builder()
                .toplamDepo(5).aktifDepo(4).pasifDepo(1)
                .stokKalemiSayisi(10).sifirStokluKalem(3).bekleyenTalep(2).build());
        mockMvc.perform(get("/api/depolar/ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplamDepo").value(5))
                .andExpect(jsonPath("$.stokKalemiSayisi").value(10))
                .andExpect(jsonPath("$.bekleyenTalep").value(2));
    }
}