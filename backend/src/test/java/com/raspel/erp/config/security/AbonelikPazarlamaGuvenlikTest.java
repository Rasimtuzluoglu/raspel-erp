package com.raspel.erp.config.security;

import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.abonelik.AbonelikService;
import com.raspel.erp.service.pazarlama.PazarlamaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AbonelikPazarlamaGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private AbonelikService abonelikService;
    @MockitoBean private PazarlamaService pazarlamaService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(abonelikService.ozet(any())).willReturn(Map.of("aktif", 0));
        given(abonelikService.planlar(any())).willReturn(List.of());
        given(abonelikService.planOlustur(any(), any())).willReturn(Map.of("id", 1, "ad", "Test"));
        given(abonelikService.planGuncelle(any(), anyLong(), any())).willReturn(Map.of("id", 1, "ad", "Test"));
        given(abonelikService.abonelikler(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(abonelikService.abonelikOlustur(any(), any(), any())).willReturn(Map.of("id", 1, "durum", "AKTIF"));
        given(abonelikService.abonelikDetay(any(), anyLong()))
                .willReturn(Map.of("abonelik", Map.of(), "faturalar", List.of(), "olaylar", List.of()));
        given(abonelikService.abonelikGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(abonelikService.duraklat(any(), any(), anyLong())).willReturn(Map.of("id", 1, "durum", "DURAKLATILDI"));
        given(abonelikService.devam(any(), any(), anyLong())).willReturn(Map.of("id", 1, "durum", "AKTIF"));
        given(abonelikService.iptal(any(), any(), anyLong())).willReturn(Map.of("id", 1, "durum", "IPTAL"));
        given(abonelikService.faturaUret(any(), any(), anyLong()))
                .willReturn(Map.of("faturaId", 10, "faturaNumarasi", "FTR-1", "tutar", 100));
        given(abonelikService.cariler(any(), any())).willReturn(List.of());

        given(pazarlamaService.sablonlar(any(), any())).willReturn(List.of());
        given(pazarlamaService.sablonOlustur(any(), any())).willReturn(Map.of("id", 1, "ad", "Sablon"));
        given(pazarlamaService.sablonGuncelle(any(), anyLong(), any())).willReturn(Map.of("id", 1, "ad", "Sablon"));
        given(pazarlamaService.sablonSil(any(), anyLong())).willReturn(Map.of("durum", "OK"));
        given(pazarlamaService.segmentler(any())).willReturn(List.of());
        given(pazarlamaService.segmentOlustur(any(), any())).willReturn(Map.of("id", 1, "ad", "Segment"));
        given(pazarlamaService.segmentGuncelle(any(), anyLong(), any())).willReturn(Map.of("id", 1, "ad", "Segment"));
        given(pazarlamaService.segmentAlicilar(any(), anyLong(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(pazarlamaService.izinler(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(pazarlamaService.izinGuncelle(any(), anyLong(), any()))
                .willReturn(Map.of("cariId", 1, "onay", true, "iysOnayi", true, "aboneliktenCikti", false));
        given(pazarlamaService.kampanyalar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(pazarlamaService.kampanyaOlustur(any(), any(), any())).willReturn(Map.of("id", 1, "durum", "TASLAK"));
        given(pazarlamaService.kampanyaGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1, "durum", "TASLAK"));
        given(pazarlamaService.kampanyaIptal(any(), any(), anyLong())).willReturn(Map.of("id", 1, "durum", "IPTAL"));
        given(pazarlamaService.kampanyaGonder(any(), any(), anyLong())).willReturn(Map.of("id", 1, "durum", "TAMAMLANDI"));
        given(pazarlamaService.kampanyaDetay(any(), anyLong()))
                .willReturn(Map.of("kampanya", Map.of(), "alicilar", List.of()));
        given(pazarlamaService.otomasyonlar(any())).willReturn(List.of());
        given(pazarlamaService.otomasyonOlustur(any(), any())).willReturn(Map.of("id", 1, "ad", "Otomasyon"));
        given(pazarlamaService.otomasyonGuncelle(any(), anyLong(), any())).willReturn(Map.of("id", 1, "ad", "Otomasyon"));
        given(pazarlamaService.otomasyonCalistir(any(), any(), anyLong()))
                .willReturn(Map.of("tetiklendi", 0, "gonderildi", 0, "atlandi", 0, "hata", 0, "mesaj", "ok"));
        given(pazarlamaService.otomasyonGecmis(any(), anyLong(), anyInt(), anyInt())).willReturn(Page.empty());
        given(pazarlamaService.takipAcilma(anyString())).willReturn(new byte[]{1, 2, 3});
        given(pazarlamaService.takipTiklama(eq("t1"), eq("https://example.com")))
                .willReturn("https://example.com");
    }

    private MockHttpServletRequestBuilder kimlik(MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    // ---------------------------------------------------------------- public takip

    @Test
    void publicTakipUclariOturumGerektirmez() throws Exception {
        mockMvc.perform(get("/api/pazarlama/takip/acilma/t1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_GIF));

        mockMvc.perform(get("/api/pazarlama/takip/tiklama/t1").param("url", "https://example.com"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com"));

        mockMvc.perform(get("/api/pazarlama/takip/abonelikten-cik/t1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Abonelikten")));
    }

    @Test
    void publicTakipGecersizDegerler() throws Exception {
        given(pazarlamaService.takipTiklama("t1", "javascript:alert(1)"))
                .willThrow(new BusinessException("Gecersiz yonlendirme adresi"));
        mockMvc.perform(get("/api/pazarlama/takip/tiklama/t1").param("url", "javascript:alert(1)"))
                .andExpect(status().isBadRequest());

        given(pazarlamaService.takipTiklama("yok", "https://example.com"))
                .willThrow(new ResourceNotFoundException("Kampanya alicisi bulunamadi"));
        mockMvc.perform(get("/api/pazarlama/takip/tiklama/yok").param("url", "https://example.com"))
                .andExpect(status().isNotFound());

        willThrow(new ResourceNotFoundException("Kampanya alicisi bulunamadi"))
                .given(pazarlamaService).takipAboneliktenCik("yok");
        mockMvc.perform(get("/api/pazarlama/takip/abonelikten-cik/yok"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    // ---------------------------------------------------------------- kimlik dogrulama

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/abonelikler/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/abonelikler/planlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/abonelikler/planlar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/abonelikler/abonelikler")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/pazarlama/sablonlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/pazarlama/kampanyalar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- abonelik yetkileri

    @Test
    void abonelikOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("ABONELIK_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/abonelikler/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("ABONELIK_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/abonelikler/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/abonelikler/planlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/abonelikler/abonelikler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/abonelikler/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/abonelikler/abonelikler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("ABONELIK_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/abonelikler/planlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/abonelikler/abonelikler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/abonelikler/abonelikler/1/fatura-uret")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("ABONELIK_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/abonelikler/planlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/abonelikler/abonelikler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/abonelikler/abonelikler/1/fatura-uret")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faturaId").value(10));
    }

    // ---------------------------------------------------------------- pazarlama yetkileri

    @Test
    void pazarlamaOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PAZARLAMA_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/pazarlama/sablonlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PAZARLAMA_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/pazarlama/sablonlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/segmentler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/izinler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/kampanyalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/kampanyalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/otomasyonlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PAZARLAMA_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/pazarlama/sablonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/pazarlama/kampanyalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/pazarlama/kampanyalar/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/pazarlama/otomasyonlar/1/calistir")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PAZARLAMA_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/pazarlama/sablonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/pazarlama/kampanyalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/pazarlama/otomasyonlar/1/calistir")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void adminYetkiKontroluneTakilmadanGecer() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/abonelikler/ozet")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/pazarlama/sablonlar")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/abonelikler/planlar")).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/pazarlama/otomasyonlar/1/calistir")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
