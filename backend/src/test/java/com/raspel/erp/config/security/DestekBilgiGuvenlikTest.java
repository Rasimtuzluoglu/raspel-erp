package com.raspel.erp.config.security;

import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.service.bilgi.BilgiBankasiService;
import com.raspel.erp.service.destek.CanliDestekService;
import com.raspel.erp.service.destek.DestekSlaService;
import com.raspel.erp.service.destek.DestekTalepService;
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

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DestekBilgiGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private DestekTalepService destekTalepService;
    @MockitoBean private DestekSlaService destekSlaService;
    @MockitoBean private CanliDestekService canliDestekService;
    @MockitoBean private BilgiBankasiService bilgiBankasiService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);
        given(destekTalepService.kullanicilar(any())).willReturn(List.of());
        given(destekSlaService.slaListe(any())).willReturn(List.of());
        given(destekSlaService.slaGuncelle(any(), any())).willReturn(List.of());
        given(destekTalepService.talepler(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Page.empty());
        given(destekTalepService.ozet(any(), any())).willReturn(Map.of("toplam", 0));
        given(destekTalepService.olustur(any(), any(), any())).willReturn(Map.of("talep", Map.of(), "mesajlar", List.of()));
        given(bilgiBankasiService.makaleler(any(), any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Page.empty());
        given(bilgiBankasiService.makaleOlustur(any(), any(), any()))
                .willReturn(Map.of("id", 1, "baslik", "Test"));
        given(canliDestekService.oturumlar(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(canliDestekService.ayar(any())).willReturn(Map.of("id", 1, "widgetAnahtari", "w"));
        given(canliDestekService.ayarAnahtarYenile(any())).willReturn(Map.of("id", 1, "widgetAnahtari", "w2"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder kimlik(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    // ---------------------------------------------------------------- public erisim

    @Test
    void publicDestekPortali_oturumGerektirmez() throws Exception {
        given(destekTalepService.publicTalep("token-1")).willReturn(Map.of(
                "talep", Map.of("talepNo", "DST-2026-000001", "konu", "Test"),
                "mesajlar", List.of()));

        mockMvc.perform(get("/api/destek/public/talep/token-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.talep.talepNo").value("DST-2026-000001"));
    }

    @Test
    void publicDestekPortali_gecersizToken404Doner401Degil() throws Exception {
        given(destekTalepService.publicTalep("yok")).willThrow(new ResourceNotFoundException("Destek talebi bulunamadi"));

        mockMvc.perform(get("/api/destek/public/talep/yok"))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicDestekPortali_musteriMesajiOturumsuzCalisir() throws Exception {
        given(destekTalepService.publicMesaj(eq("token-1"), any())).willReturn(Map.of(
                "talep", Map.of("talepNo", "DST-2026-000001", "durum", "ACIK"),
                "mesajlar", List.of()));

        mockMvc.perform(post("/api/destek/public/talep/token-1/mesaj")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"icerik\":\"Merhaba\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void publicCanliDestek_oturumsuzCalisir() throws Exception {
        given(canliDestekService.publicOturumOlustur(any())).willReturn(Map.of("token", "t-1", "durum", "BEKLIYOR"));
        given(canliDestekService.publicOturum("t-1")).willReturn(Map.of("durum", "BEKLIYOR", "mesajlar", List.of()));

        mockMvc.perform(post("/api/canli-destek/public/oturum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"widgetKey\":\"w\",\"kvkkOnay\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("t-1"));
        mockMvc.perform(get("/api/canli-destek/public/oturum/t-1"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- kimlik dogrulama

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/destek/talepler")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/bilgi/makaleler")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/canli-destek/oturumlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/destek/talepler")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- yetki kodlari

    @Test
    void destekOkumaYetkisiYoksa403() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("DESTEK_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/destek/talepler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void destekOkumaYetkisiVarsaListeDoner() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("DESTEK_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/destek/talepler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/destek/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/destek/sla")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void destekYazmaYetkisiYoksa403VarsaGecer() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("DESTEK_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("DESTEK_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/destek/talepler"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"konu\":\"Test\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/destek/talepler/1/mesaj"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"icerik\":\"x\",\"yon\":\"AJAN\"}"))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("DESTEK_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/destek/talepler"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"konu\":\"Test\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void bilgiBankasiOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BILGI_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/bilgi/makaleler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BILGI_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/bilgi/makaleler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BILGI_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/bilgi/makaleler"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"Test\"}"))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BILGI_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/bilgi/makaleler"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"Test\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void canliDestekOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("CANLI_DESTEK_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/canli-destek/oturumlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("CANLI_DESTEK_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/canli-destek/oturumlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/canli-destek/ayar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("CANLI_DESTEK_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/canli-destek/ayar/anahtar-yenile")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("CANLI_DESTEK_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/canli-destek/ayar/anahtar-yenile")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void adminYetkiKontroluneTakilmadanGecer() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/destek/talepler")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bilgi/makaleler")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/canli-destek/oturumlar")).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
