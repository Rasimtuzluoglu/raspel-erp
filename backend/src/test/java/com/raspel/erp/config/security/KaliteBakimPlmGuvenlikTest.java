package com.raspel.erp.config.security;

import com.raspel.erp.service.bakim.BakimService;
import com.raspel.erp.service.kalite.KaliteService;
import com.raspel.erp.service.plm.PlmService;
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
class KaliteBakimPlmGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private KaliteService kaliteService;
    @MockitoBean private BakimService bakimService;
    @MockitoBean private PlmService plmService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(kaliteService.ozet(any())).willReturn(Map.of("planSayisi", 0));
        given(kaliteService.planlar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(kaliteService.planOlustur(any(), any(), any())).willReturn(Map.of("plan", Map.of("id", 1)));
        given(kaliteService.planDetay(any(), anyLong())).willReturn(Map.of("plan", Map.of("id", 1)));
        given(kaliteService.planGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("plan", Map.of("id", 1)));
        given(kaliteService.planSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(kaliteService.kayitlar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(kaliteService.kayitOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(kaliteService.kayitSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(kaliteService.ncrListe(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(kaliteService.ncrOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(kaliteService.ncrDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(kaliteService.ncrGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(kaliteService.ncrDurumDegistir(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(kaliteService.kullanicilar(any())).willReturn(List.of());

        given(bakimService.ozet(any())).willReturn(Map.of("ekipmanSayisi", 0));
        given(bakimService.ekipmanlar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(bakimService.ekipmanOlustur(any(), any(), any())).willReturn(Map.of("ekipman", Map.of("id", 1)));
        given(bakimService.ekipmanDetay(any(), anyLong())).willReturn(Map.of("ekipman", Map.of("id", 1)));
        given(bakimService.ekipmanGuncelle(any(), any(), anyLong(), any()))
                .willReturn(Map.of("ekipman", Map.of("id", 1)));
        given(bakimService.ekipmanSil(any(), anyLong())).willReturn(Map.of("durum", "HURDA"));
        given(bakimService.emirler(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(bakimService.emirOlustur(any(), any(), any())).willReturn(Map.of("emir", Map.of("id", 1)));
        given(bakimService.emirDetay(any(), anyLong())).willReturn(Map.of("emir", Map.of("id", 1)));
        given(bakimService.emirDurum(any(), any(), anyLong(), any())).willReturn(Map.of("emir", Map.of("id", 1)));
        given(bakimService.kalemEkle(any(), anyLong(), any())).willReturn(Map.of("emir", Map.of("id", 1)));
        given(bakimService.kalemSil(any(), anyLong(), anyLong())).willReturn(Map.of("emir", Map.of("id", 1)));
        given(bakimService.arizalar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(bakimService.arizaOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(bakimService.arizaDetay(any(), anyLong())).willReturn(Map.of("ariza", Map.of("id", 1)));
        given(bakimService.arizaDurum(any(), any(), anyLong(), any())).willReturn(Map.of("ariza", Map.of("id", 1)));
        given(bakimService.arizaBakimEmri(any(), any(), anyLong()))
                .willReturn(Map.of("emirId", 1, "emirNo", "BKM-1"));
        given(bakimService.kullanicilar(any())).willReturn(List.of());

        given(plmService.ozet(any())).willReturn(Map.of("revizyonSayisi", 0));
        given(plmService.urunler(any(), any())).willReturn(List.of());
        given(plmService.revizyonlar(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(plmService.revizyonOlustur(any(), any(), any())).willReturn(Map.of("revizyon", Map.of("id", 1)));
        given(plmService.revizyonDetay(any(), anyLong())).willReturn(Map.of("revizyon", Map.of("id", 1)));
        given(plmService.revizyonGuncelle(any(), any(), anyLong(), any()))
                .willReturn(Map.of("revizyon", Map.of("id", 1)));
        given(plmService.revizyonDurum(any(), any(), anyLong(), any()))
                .willReturn(Map.of("revizyon", Map.of("id", 1)));
        given(plmService.talepler(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(plmService.talepOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(plmService.talepDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(plmService.talepGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(plmService.talepDurum(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(plmService.dokumanlar(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Page.empty());
        given(plmService.dokumanOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(plmService.dokumanDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(plmService.dokumanGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(plmService.dokumanDurum(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(plmService.dokumanYeniVersiyon(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(plmService.dokumanGecmis(any(), anyLong())).willReturn(List.of());
        given(plmService.dokumanSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(plmService.kullanicilar(any())).willReturn(List.of());
    }

    private MockHttpServletRequestBuilder kimlik(MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    // ---------------------------------------------------------------- 401

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/kalite/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/kalite/planlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/kalite/planlar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/kalite/ncr")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/kalite/ncr/1/durum").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/bakim/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/bakim/ekipmanlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/bakim/emirler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/bakim/arizalar")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/plm/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/plm/revizyonlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/plm/talepler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/plm/dokumanlar")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- kalite yetkileri

    @Test
    void kaliteOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/kalite/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/planlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/planlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/kayitlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/ncr")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/ncr/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/kalite/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul yetkisi kaliteye erisim vermez
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/kalite/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/kalite/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/kalite/planlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/kalite/planlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/kalite/kayitlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/kalite/ncr")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/kalite/ncr/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/kalite/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // KALITE_READ var, KALITE_WRITE yok -> yazma 403
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/kalite/planlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/kalite/planlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/kalite/planlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/kalite/kayitlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/kalite/kayitlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/kalite/ncr")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/kalite/ncr/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/kalite/ncr/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"durum\":\"INCELEME\"}"))
                .andExpect(status().isForbidden());

        // KALITE_WRITE var -> yazma 200
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/kalite/planlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/kalite/planlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/kalite/planlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/kalite/kayitlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/kalite/kayitlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/kalite/ncr")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/kalite/ncr/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/kalite/ncr/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"durum\":\"INCELEME\"}"))
                .andExpect(status().isOk());

        // ADMIN rolü yetki kontrolu olmadan erisir
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/kalite/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/kalite/planlar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- bakim yetkileri

    @Test
    void bakimOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/bakim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/bakim/ekipmanlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/bakim/emirler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/bakim/arizalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/bakim/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul yetkisi bakima erisim vermez
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/bakim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/bakim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ekipmanSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/bakim/ekipmanlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/ekipmanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/emirler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/emirler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/arizalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/arizalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/bakim/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/bakim/ekipmanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/bakim/ekipmanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/bakim/ekipmanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/bakim/emirler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/bakim/emirler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/bakim/emirler/1/kalemler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/bakim/emirler/1/kalemler/2")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/bakim/arizalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/bakim/arizalar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/bakim/arizalar/1/bakim-emri")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/bakim/ekipmanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/bakim/ekipmanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/bakim/ekipmanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("HURDA"));
        mockMvc.perform(kimlik(post("/api/bakim/emirler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/bakim/emirler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/bakim/emirler/1/kalemler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/bakim/emirler/1/kalemler/2")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/bakim/arizalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/bakim/arizalar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/bakim/arizalar/1/bakim-emri")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emirNo").value("BKM-1"));

        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/bakim/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/bakim/arizalar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- plm yetkileri

    @Test
    void plmOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/plm/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/plm/urunler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/plm/revizyonlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/plm/talepler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/plm/dokumanlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/plm/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/plm/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/plm/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revizyonSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/plm/urunler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/revizyonlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/revizyonlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/talepler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/talepler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/dokumanlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/dokumanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/dokumanlar/1/gecmis")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/plm/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/plm/revizyonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/plm/revizyonlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/plm/revizyonlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/plm/talepler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/plm/talepler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/plm/talepler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/plm/dokumanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/plm/dokumanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/plm/dokumanlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/plm/dokumanlar/1/yeni-versiyon")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/plm/dokumanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/plm/revizyonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/plm/revizyonlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/plm/revizyonlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/plm/talepler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/plm/talepler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/plm/talepler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/plm/dokumanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/plm/dokumanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/plm/dokumanlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/plm/dokumanlar/1/yeni-versiyon")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/plm/dokumanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("SILINDI"));

        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/plm/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/plm/revizyonlar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- tenant baglami

    @Test
    void tenantVeKullaniciBaglamiServislereIletilir() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("KALITE_WRITE"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("BAKIM_WRITE"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("PLM_WRITE"))).willReturn(true);

        given(kaliteService.planOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("plan", Map.of("id", 1)));
        mockMvc.perform(post("/api/kalite/planlar")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ad\":\"X\"}"))
                .andExpect(status().isOk());
        verify(kaliteService).planOlustur(eq(7L), eq(2L), any());

        given(bakimService.emirOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("emir", Map.of("id", 1)));
        mockMvc.perform(post("/api/bakim/emirler")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(bakimService).emirOlustur(eq(7L), eq(2L), any());

        given(plmService.talepOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("id", 1));
        mockMvc.perform(post("/api/plm/talepler")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(plmService).talepOlustur(eq(7L), eq(2L), any());

        given(bakimService.ekipmanDetay(7L, 1L)).willReturn(Map.of("ekipman", Map.of("id", 1)));
        mockMvc.perform(get("/api/bakim/ekipmanlar/1")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(bakimService).ekipmanDetay(7L, 1L);

        given(plmService.dokumanDetay(7L, 1L)).willReturn(Map.of("id", 1));
        mockMvc.perform(get("/api/plm/dokumanlar/1")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(plmService).dokumanDetay(7L, 1L);
    }
}
