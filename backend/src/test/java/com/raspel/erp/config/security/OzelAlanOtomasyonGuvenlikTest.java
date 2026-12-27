package com.raspel.erp.config.security;

import com.raspel.erp.service.otomasyon.OtomasyonService;
import com.raspel.erp.service.ozelalan.OzelAlanService;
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
class OzelAlanOtomasyonGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private OzelAlanService ozelAlanService;
    @MockitoBean private OtomasyonService otomasyonService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(ozelAlanService.varlikTurleri()).willReturn(List.of(Map.of("kod", "CARI", "ad", "Cari Hesap")));
        given(ozelAlanService.ozet(any())).willReturn(Map.of("alanSayisi", 0));
        given(ozelAlanService.alanlar(any(), any(), any(), any())).willReturn(List.of());
        given(ozelAlanService.alanOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(ozelAlanService.alanDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(ozelAlanService.alanGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(ozelAlanService.alanSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(ozelAlanService.degerlerGet(any(), any(), any())).willReturn(Map.of("varlikTuru", "CARI", "kayitId", "1"));
        given(ozelAlanService.degerlerKaydet(any(), any(), any())).willReturn(Map.of("varlikTuru", "CARI", "kayitId", "1"));
        given(ozelAlanService.formDuzeniGet(any(), any())).willReturn(Map.of("varlikTuru", "CARI", "varsayilan", true));
        given(ozelAlanService.formDuzeniKaydet(any(), any(), any())).willReturn(Map.of("varlikTuru", "CARI", "varsayilan", false));
        given(ozelAlanService.formDuzeniSil(any(), any())).willReturn(Map.of("varlikTuru", "CARI", "varsayilan", true));

        given(otomasyonService.ozet(any())).willReturn(Map.of("toplamKural", 0));
        given(otomasyonService.kurallar(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(otomasyonService.kuralOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(otomasyonService.kuralDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(otomasyonService.kuralGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(otomasyonService.kuralDurum(any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(otomasyonService.kuralSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(otomasyonService.dene(any(), any(), anyLong(), any())).willReturn(Map.of("calismaId", 1));
        given(otomasyonService.olayYayinla(any(), any())).willReturn(Map.of("olayId", 1));
        given(otomasyonService.olaylar(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(otomasyonService.olaylariIsle(any(), any(), any())).willReturn(Map.of("islenen", 0));
        given(otomasyonService.olayDetay(any(), anyLong())).willReturn(Map.of("olay", Map.of("id", 1)));
        given(otomasyonService.calismalar(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(otomasyonService.calismaDetay(any(), anyLong())).willReturn(Map.of("calisma", Map.of("id", 1)));
        given(otomasyonService.kullanicilar(any())).willReturn(List.of());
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
        mockMvc.perform(get("/api/ozel-alanlar/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ozel-alanlar/alanlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ozel-alanlar/alanlar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ozel-alanlar/degerler")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/ozel-alanlar/degerler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ozel-alanlar/form-duzeni")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/otomasyon/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/otomasyon/kurallar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/otomasyon/kurallar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/otomasyon/olaylar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/otomasyon/olaylar/isle").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/otomasyon/calismalar")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- ozel alan yetkileri

    @Test
    void ozelAlanOkumaVeYazmaYetkileri() throws Exception {
        izin("OZEL_ALAN_READ", false);
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/varlik-turleri")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/alanlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/degerler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul okuma yetkisi erisim vermez
        izin("OTOMASYON_READ", true);
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("OZEL_ALAN_READ", true);
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/varlik-turleri")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.alanSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/alanlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/degerler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(ozelAlanService).ozet(1L);

        izin("OZEL_ALAN_WRITE", false);
        mockMvc.perform(kimlik(post("/api/ozel-alanlar/alanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/degerler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("OZEL_ALAN_WRITE", true);
        mockMvc.perform(kimlik(post("/api/ozel-alanlar/alanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ozel-alanlar/alanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/degerler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ozel-alanlar/form-duzeni")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // ADMIN bypass
        izin("OZEL_ALAN_READ", false);
        izin("OZEL_ALAN_WRITE", false);
        mockMvc.perform(kimlik(get("/api/ozel-alanlar/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ozel-alanlar/alanlar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- otomasyon yetkileri

    @Test
    void otomasyonOkumaVeYazmaYetkileri() throws Exception {
        izin("OTOMASYON_READ", false);
        mockMvc.perform(kimlik(get("/api/otomasyon/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/kurallar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/kurallar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/olaylar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/olaylar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/calismalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/calismalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/otomasyon/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul okuma yetkisi erisim vermez
        izin("OZEL_ALAN_READ", true);
        mockMvc.perform(kimlik(get("/api/otomasyon/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("OTOMASYON_READ", true);
        mockMvc.perform(kimlik(get("/api/otomasyon/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.toplamKural").value(0));
        mockMvc.perform(kimlik(get("/api/otomasyon/kurallar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/kurallar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/olaylar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/olaylar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/calismalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/calismalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/otomasyon/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(otomasyonService).ozet(1L);

        izin("OTOMASYON_WRITE", false);
        mockMvc.perform(kimlik(post("/api/otomasyon/kurallar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/otomasyon/kurallar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/otomasyon/kurallar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/otomasyon/kurallar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/otomasyon/kurallar/1/dene")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar/isle")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        izin("OTOMASYON_WRITE", true);
        mockMvc.perform(kimlik(post("/api/otomasyon/kurallar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        mockMvc.perform(kimlik(put("/api/otomasyon/kurallar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/otomasyon/kurallar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/otomasyon/kurallar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(post("/api/otomasyon/kurallar/1/dene")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.calismaId").value(1));
        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.olayId").value(1));
        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar/isle")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.islenen").value(0));

        // ADMIN bypass
        izin("OTOMASYON_READ", false);
        izin("OTOMASYON_WRITE", false);
        mockMvc.perform(kimlik(get("/api/otomasyon/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar/isle")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void tenantVeKullaniciAttributeleriServiseIletilir() throws Exception {
        izin("OZEL_ALAN_READ", true);
        izin("OZEL_ALAN_WRITE", true);
        izin("OTOMASYON_READ", true);
        izin("OTOMASYON_WRITE", true);

        mockMvc.perform(kimlik(put("/api/ozel-alanlar/degerler"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(ozelAlanService).degerlerKaydet(eq(42L), eq(7L), any());

        mockMvc.perform(kimlik(post("/api/otomasyon/olaylar/isle"))
                        .requestAttr("sirketId", 42L).requestAttr("kullaniciId", 7L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(otomasyonService).olaylariIsle(eq(42L), eq(7L), any());
    }
}
