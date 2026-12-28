package com.raspel.erp.config.security;

import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.ebelge.EBelgeService;
import com.raspel.erp.service.voip.VoipService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class EBelgeVoipGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private EBelgeService eBelgeService;
    @MockitoBean private VoipService voipService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(eBelgeService.ayarGet(any())).willReturn(Map.of("ortam", "TEST"));
        given(eBelgeService.ayarKaydet(any(), any(), any())).willReturn(Map.of("ortam", "TEST"));
        given(eBelgeService.ozet(any())).willReturn(Map.of("edefterSayisi", 0));
        given(eBelgeService.edefterler(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(eBelgeService.edefterOlustur(any(), any(), any())).willReturn(Map.of("edefter", Map.of("id", 1)));
        given(eBelgeService.edefterDetay(any(), anyLong())).willReturn(Map.of("edefter", Map.of("id", 1)));
        given(eBelgeService.edefterGuncelle(any(), anyLong(), any())).willReturn(Map.of("edefter", Map.of("id", 1)));
        given(eBelgeService.edefterSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(eBelgeService.edefterGonder(any(), any(), anyLong())).willReturn(Map.of("edefter", Map.of("id", 1)));
        given(eBelgeService.esmmler(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(eBelgeService.esmmOlustur(any(), any(), any())).willReturn(Map.of("esmm", Map.of("id", 1)));
        given(eBelgeService.esmmDetay(any(), anyLong())).willReturn(Map.of("esmm", Map.of("id", 1)));
        given(eBelgeService.esmmGuncelle(any(), anyLong(), any())).willReturn(Map.of("esmm", Map.of("id", 1)));
        given(eBelgeService.esmmSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(eBelgeService.esmmDurum(any(), anyLong(), any())).willReturn(Map.of("esmm", Map.of("id", 1)));
        given(eBelgeService.esmmGonder(any(), any(), anyLong())).willReturn(Map.of("esmm", Map.of("id", 1)));
        given(eBelgeService.gonderimler(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(eBelgeService.cariler(any(), any())).willReturn(List.of());

        given(voipService.ayarGet(any())).willReturn(Map.of("saglayici", "OZEL"));
        given(voipService.ayarKaydet(any(), any(), any())).willReturn(Map.of("saglayici", "OZEL"));
        given(voipService.ozet(any())).willReturn(Map.of("toplamCagri", 0));
        given(voipService.aramaBaslat(any(), any(), any())).willReturn(Map.of("cagriId", 1));
        given(voipService.gelenBekleyen(any())).willReturn(List.of());
        given(voipService.aramalar(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Page.empty());
        given(voipService.aramaDetay(any(), anyLong())).willReturn(Map.of("cagri", Map.of("id", 1)));
        given(voipService.aramaDurum(any(), any(), anyLong(), any())).willReturn(Map.of("cagri", Map.of("id", 1)));
        given(voipService.aramaNot(any(), anyLong(), any())).willReturn(Map.of("cagri", Map.of("id", 1)));
        given(voipService.webhook(anyString(), any()))
                .willThrow(new ResourceNotFoundException("Gecersiz webhook anahtari"));
        given(voipService.kullanicilar(any())).willReturn(List.of());
        given(voipService.cariler(any(), any())).willReturn(List.of());
    }

    private MockHttpServletRequestBuilder kimlik(MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    private void izin(String kod, boolean deger) {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq(kod))).willReturn(deger);
    }

    // ---------------------------------------------------------------- 401

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/e-belge/ayar")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/e-belge/ayar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/e-belge/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/e-belge/edefterler")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/e-belge/edefterler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/e-belge/edefterler/1/gonder")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/e-belge/esmmler")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/e-belge/esmmler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/e-belge/gonderimler")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/e-belge/cariler")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/voip/ayar")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/voip/ayar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/voip/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/voip/aramalar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/voip/gelen-bekleyen")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/voip/aramalar")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/voip/aramalar/1/durum").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/voip/aramalar/1/not").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/voip/kullanicilar")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/voip/cariler")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- e-Belge yetkileri

    @Test
    void eBelgeOkumaVeYazmaYetkileri() throws Exception {
        izin("EBELGE_READ", false);
        mockMvc.perform(kimlik(get("/api/e-belge/ayar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/edefterler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/edefterler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/esmmler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/esmmler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/gonderimler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/e-belge/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul okuma yetkisi erisim vermez
        izin("VOIP_READ", true);
        mockMvc.perform(kimlik(get("/api/e-belge/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("EBELGE_READ", true);
        mockMvc.perform(kimlik(get("/api/e-belge/ayar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.edefterSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/e-belge/edefterler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/edefterler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/esmmler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/esmmler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/gonderimler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/e-belge/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(eBelgeService).ozet(1L);

        izin("EBELGE_WRITE", false);
        mockMvc.perform(kimlik(put("/api/e-belge/ayar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/e-belge/edefterler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/e-belge/edefterler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/e-belge/edefterler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/e-belge/edefterler/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/e-belge/esmmler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/e-belge/esmmler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/e-belge/esmmler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/e-belge/esmmler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/e-belge/esmmler/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("EBELGE_WRITE", true);
        mockMvc.perform(kimlik(put("/api/e-belge/ayar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/e-belge/edefterler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/e-belge/edefterler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/e-belge/edefterler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(post("/api/e-belge/edefterler/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/e-belge/esmmler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/e-belge/esmmler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/e-belge/esmmler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(patch("/api/e-belge/esmmler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/e-belge/esmmler/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // ADMIN bypass
        izin("EBELGE_READ", false);
        izin("EBELGE_WRITE", false);
        mockMvc.perform(kimlik(get("/api/e-belge/ayar")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/e-belge/edefterler")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- VoIP yetkileri

    @Test
    void voipOkumaVeYazmaYetkileri() throws Exception {
        izin("VOIP_READ", false);
        mockMvc.perform(kimlik(get("/api/voip/ayar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/gelen-bekleyen")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/aramalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/aramalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/voip/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("EBELGE_READ", true);
        mockMvc.perform(kimlik(get("/api/voip/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("VOIP_READ", true);
        mockMvc.perform(kimlik(get("/api/voip/ayar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/voip/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.toplamCagri").value(0));
        mockMvc.perform(kimlik(get("/api/voip/gelen-bekleyen")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/voip/aramalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/voip/aramalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/voip/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/voip/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(voipService).ozet(1L);

        izin("VOIP_WRITE", false);
        mockMvc.perform(kimlik(put("/api/voip/ayar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/voip/aramalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/voip/aramalar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/voip/aramalar/1/not")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        izin("VOIP_WRITE", true);
        mockMvc.perform(kimlik(put("/api/voip/ayar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/voip/aramalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cagriId").value(1));
        mockMvc.perform(kimlik(patch("/api/voip/aramalar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/voip/aramalar/1/not")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        // ADMIN bypass
        izin("VOIP_READ", false);
        izin("VOIP_WRITE", false);
        mockMvc.perform(kimlik(get("/api/voip/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/voip/aramalar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- public webhook

    @Test
    void webhookOturumsuzErisilebilirYanlisAnahtar404Doner() throws Exception {
        mockMvc.perform(post("/api/voip/webhook/gecersiz-anahtar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"olay\":\"GELEN_ARAMA\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Gecersiz webhook anahtari"));

        given(voipService.webhook(eq("gecerli-anahtar"), any()))
                .willReturn(Map.of("olay", "GELEN_ARAMA", "mevcutMu", false));
        mockMvc.perform(post("/api/voip/webhook/gecerli-anahtar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"olay\":\"GELEN_ARAMA\",\"saglayiciCagriId\":\"x\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.olay").value("GELEN_ARAMA"))
                .andExpect(jsonPath("$.mevcutMu").value(false));
    }

    // ---------------------------------------------------------------- tenant attr

    @Test
    void tenantVeKullaniciAttributeleriServiseIletilir() throws Exception {
        izin("EBELGE_READ", true);
        izin("EBELGE_WRITE", true);
        izin("VOIP_READ", true);
        izin("VOIP_WRITE", true);

        mockMvc.perform(kimlik(put("/api/e-belge/ayar"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(eBelgeService).ayarKaydet(eq(42L), eq(7L), any());

        mockMvc.perform(kimlik(post("/api/e-belge/edefterler/5/gonder"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(eBelgeService).edefterGonder(eq(42L), eq(7L), eq(5L));

        mockMvc.perform(kimlik(post("/api/voip/aramalar"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(voipService).aramaBaslat(eq(42L), eq(7L), any());

        mockMvc.perform(kimlik(patch("/api/voip/aramalar/3/durum"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(voipService).aramaDurum(eq(42L), eq(7L), eq(3L), any());

        given(voipService.webhook(eq("attr-anahtar"), any()))
                .willReturn(Map.of("olay", "CEVAPLANDI", "mevcutMu", false));
        mockMvc.perform(post("/api/voip/webhook/attr-anahtar")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(voipService).webhook(eq("attr-anahtar"), any());
    }
}
