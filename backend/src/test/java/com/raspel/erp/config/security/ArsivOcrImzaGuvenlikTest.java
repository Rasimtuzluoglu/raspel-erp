package com.raspel.erp.config.security;

import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.arsiv.ArsivOcrService;
import com.raspel.erp.service.arsiv.ArsivService;
import com.raspel.erp.service.imza.ImzaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ArsivOcrImzaGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private ArsivService arsivService;
    @MockitoBean private ArsivOcrService arsivOcrService;
    @MockitoBean private ImzaService imzaService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);
        given(imzaService.ozet(any())).willReturn(Map.of("toplam", 0));
        given(imzaService.zarflar(any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Map.of("content", List.of(), "totalElements", 0));
        given(imzaService.zarfOlustur(any(), any(), any())).willReturn(Map.of("zarf", Map.of("id", 1)));
        given(imzaService.zarfDetay(any(), any(), any())).willReturn(Map.of("zarf", Map.of("id", 1)));
        given(imzaService.zarfGuncelle(any(), any(), any(), any())).willReturn(Map.of("zarf", Map.of("id", 1)));
        given(imzaService.zarfSil(any(), any(), any())).willReturn(Map.of("durum", "SILINDI"));
        given(imzaService.zarfGonder(any(), any(), any())).willReturn(Map.of("zarf", Map.of("id", 1)));
        given(imzaService.zarfIptal(any(), any(), any())).willReturn(Map.of("zarf", Map.of("id", 1)));
        given(imzaService.publicDetay(anyString())).willReturn(Map.of(
                "zarf", Map.of("baslik", "Test"), "imzalanabilir", true));
        given(imzaService.publicBelge(anyString()))
                .willReturn(new ImzaService.BelgeDosyasi("PDF".getBytes(StandardCharsets.UTF_8),
                        "application/pdf", "sozlesme.pdf"));
        given(imzaService.publicImzala(anyString(), any(), any())).willReturn(Map.of("tamamlandi", false));
        given(imzaService.publicReddet(anyString(), any(), any())).willReturn(Map.of("reddedildi", true));
        given(arsivService.epostaEkiYukle(any(), any(), any(), any(), any(), any()))
                .willReturn(Map.of("id", 42, "kaynak", "EPOSTA"));
        given(arsivOcrService.ocr(any(), any(), any()))
                .willReturn(Map.of("durum", "OK"));
        given(arsivOcrService.taslak(any(), any(), any(), any()))
                .willReturn(Map.of("tur", "MASRAF", "id", 7));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder kimlik(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    // ---------------------------------------------------------------- public imza uclari

    @Test
    void publicImzaUclari_oturumGerektirmez() throws Exception {
        mockMvc.perform(get("/api/imzalar/public/tok-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imzalanabilir").value(true));

        mockMvc.perform(get("/api/imzalar/public/tok-1/belge"))
                .andExpect(status().isOk());
        // Host uygulamada guvenlik basliklari/nosniff
        mockMvc.perform(post("/api/imzalar/public/tok-1/imzala")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kvkkOnay\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tamamlandi").value(false));

        mockMvc.perform(post("/api/imzalar/public/tok-1/reddet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"neden\":\"Uygun degil\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reddedildi").value(true));
    }

    @Test
    void publicImza_gecersizToken404Doner401Degil() throws Exception {
        given(imzaService.publicDetay("yok"))
                .willThrow(new ResourceNotFoundException("İmza bağlantısı bulunamadı"));
        mockMvc.perform(get("/api/imzalar/public/yok"))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- kimlik dogrulama

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/imzalar/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/imzalar/zarflar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/imzalar/zarflar")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/arsiv/belgeler/1/ocr")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/arsiv/belgeler/1")).andExpect(status().isUnauthorized());
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ek.txt", "text/plain", "x".getBytes());
        mockMvc.perform(multipart("/api/arsiv/eposta-eki").file(dosya))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- IMZA yetki kodlari

    @Test
    void imzaOkumaYetkisiYoksa403() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("IMZA_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/imzalar/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/imzalar/zarflar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/imzalar/zarflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void imzaOkumaYetkisiVarsaListeDoner() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("IMZA_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/imzalar/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/imzalar/zarflar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/imzalar/zarflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void imzaYazmaYetkisiYoksa403VarsaGecer() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("IMZA_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("IMZA_WRITE"))).willReturn(false);

        mockMvc.perform(kimlik(post("/api/imzalar/zarflar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/imzalar/zarflar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/imzalar/zarflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar/1/iptal")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("IMZA_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/imzalar/zarflar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/imzalar/zarflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar/1/iptal")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void adminYetkiKontroluneTakilmadanGecer() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/imzalar/ozet")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/imzalar/zarflar")).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- Arsiv OCR / e-posta yetkileri

    @Test
    void arsivOcrVeEpostaUclariKimlikVeRolIster() throws Exception {
        mockMvc.perform(kimlik(post("/api/arsiv/belgeler/1/ocr")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/arsiv/belgeler/1/ocr/taslak"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tur\":\"MASRAF\"}"))
                .andExpect(status().isOk());
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ek.txt", "text/plain", "ek".getBytes());
        mockMvc.perform(kimlik(multipart("/api/arsiv/eposta-eki").file(dosya)
                        .param("gonderen", "a@b.com").param("konu", "Ek"))
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // Arşiv uçları yalnızca tanımlı rollerle açılır
        mockMvc.perform(kimlik(post("/api/arsiv/belgeler/1/ocr")).with(user("x").roles("MISAFIR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(multipart("/api/arsiv/eposta-eki").file(dosya)).with(user("x").roles("MISAFIR")))
                .andExpect(status().isForbidden());
    }
}
