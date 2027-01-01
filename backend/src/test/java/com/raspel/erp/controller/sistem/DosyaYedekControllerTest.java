package com.raspel.erp.controller.sistem;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.service.sistem.DosyaYedekService;
import com.raspel.erp.service.sistem.KullaniciService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DosyaYedekController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class DosyaYedekControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private DosyaYedekService dosyaYedekService;
    @MockitoBean private KullaniciService kullaniciService;

    @Test
    void ayarlariGetirir() throws Exception {
        when(dosyaYedekService.getConfig()).thenReturn(Map.of("aktif", true, "remote", "gdrive:"));
        mockMvc.perform(get("/api/backups/dosya-yedek"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remote").value("gdrive:"));
        verify(kullaniciService).platformYoneticisiGerekir("bulut dosya yedegi ayarlarini goruntuleme");
    }

    @Test
    void ayarlariKaydeder() throws Exception {
        when(dosyaYedekService.saveConfig(any(), any())).thenReturn(Map.of("aktif", true));
        mockMvc.perform(post("/api/backups/dosya-yedek")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"aktif\":true,\"remote\":\"gdrive:\",\"hedefKlasor\":\"RasPel/Yedek\",\"gunlukSaat\":\"03:10\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aktif").value(true));
        verify(kullaniciService).platformYoneticisiGerekir("bulut dosya yedegi ayarlarini kaydetme");
    }

    @Test
    void baglantiTestiYapar() throws Exception {
        when(dosyaYedekService.testConnection(any(), any())).thenReturn(Map.of("basarili", true));
        mockMvc.perform(post("/api/backups/dosya-yedek/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remote\":\"gdrive:\",\"hedefKlasor\":\"RasPel\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basarili").value(true));
        verify(kullaniciService).platformYoneticisiGerekir("bulut dosya yedegi baglanti testi");
    }

    @Test
    void manuelYedekBaslatir() throws Exception {
        when(dosyaYedekService.manualRun(any())).thenReturn(Map.of("baslatildi", true));
        mockMvc.perform(post("/api/backups/dosya-yedek/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baslatildi").value(true));
        verify(kullaniciService).platformYoneticisiGerekir("bulut dosya yedegi baslatma");
    }
}
