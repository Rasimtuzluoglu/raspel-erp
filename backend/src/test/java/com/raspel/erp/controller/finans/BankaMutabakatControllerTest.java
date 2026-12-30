package com.raspel.erp.controller.finans;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaHareketiIslemIstek;
import com.raspel.erp.service.finans.BankaMutabakatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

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

@WebMvcTest(BankaMutabakatController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class BankaMutabakatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BankaMutabakatService bankaMutabakatService;

    @MockitoBean
    private YetkiKontrol yetkiKontrol;

    @Test
    void listele_donar() throws Exception {
        when(bankaMutabakatService.listele(eq(1L), any())).thenReturn(List.of(
                BankaHareketiDTO.builder().id(1L).aciklama("Hareket").build()));

        mockMvc.perform(get("/api/bankalar/1/mutabakat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].aciklama").value("Hareket"));
    }

    @Test
    void listele_sayfali_donar() throws Exception {
        when(bankaMutabakatService.listele(eq(1L), any(), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(BankaHareketiDTO.builder().id(1L).aciklama("Hareket").build())));

        mockMvc.perform(get("/api/bankalar/1/mutabakat").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].aciklama").value("Hareket"));
    }

    @Test
    void otomatikEslestir_donar() throws Exception {
        when(bankaMutabakatService.otomatikEslestir(any(), any())).thenReturn(List.of(
                BankaHareketiDTO.builder().id(1L).eslestirildi(true).build()));

        mockMvc.perform(post("/api/bankalar/1/mutabakat/otomatik-eslestir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eslestirildi").value(true));
    }

    @Test
    void sil_temizler() throws Exception {
        mockMvc.perform(delete("/api/bankalar/1/mutabakat"))
                .andExpect(status().isNoContent());
    }

    @Test
    void isle_donar() throws Exception {
        when(bankaMutabakatService.isle(eq(1L), eq(2L), any(BankaHareketiIslemIstek.class), eq(7L), eq(3L)))
                .thenReturn(BankaHareketiDTO.builder()
                        .id(2L).kaynak("DEFTER").kaynakTip("BANKA_GELIRI").eslestirildi(true).build());

        mockMvc.perform(post("/api/bankalar/1/mutabakat/2/isle")
                        .requestAttr("sirketId", 7L)
                        .requestAttr("kullaniciId", 3L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"islemTipi\":\"BANKA_GELIRI\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kaynak").value("DEFTER"))
                .andExpect(jsonPath("$.kaynakTip").value("BANKA_GELIRI"))
                .andExpect(jsonPath("$.eslestirildi").value(true));
    }

    @Test
    void isle_islemTipiBos400Doner() throws Exception {
        mockMvc.perform(post("/api/bankalar/1/mutabakat/2/isle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(bankaMutabakatService, never()).isle(any(), any(), any(), any(), any());
    }

    @Test
    void islemGeriAl_donar() throws Exception {
        when(bankaMutabakatService.islemGeriAl(eq(1L), eq(2L), eq(7L), eq(3L)))
                .thenReturn(BankaHareketiDTO.builder()
                        .id(2L).kaynak("EKSTRE").kaynakTip("EKSTRE_IMPORT").eslestirildi(false).build());

        mockMvc.perform(post("/api/bankalar/1/mutabakat/2/islem-geri-al")
                        .requestAttr("sirketId", 7L)
                        .requestAttr("kullaniciId", 3L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kaynak").value("EKSTRE"))
                .andExpect(jsonPath("$.eslestirildi").value(false));
    }
}
