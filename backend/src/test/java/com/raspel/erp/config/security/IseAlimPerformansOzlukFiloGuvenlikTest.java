package com.raspel.erp.config.security;

import com.raspel.erp.service.filo.FiloService;
import com.raspel.erp.service.isealim.IseAlimService;
import com.raspel.erp.service.ozluk.OzlukService;
import com.raspel.erp.service.performans.PerformansService;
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
class IseAlimPerformansOzlukFiloGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private IseAlimService iseAlimService;
    @MockitoBean private PerformansService performansService;
    @MockitoBean private OzlukService ozlukService;
    @MockitoBean private FiloService filoService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(iseAlimService.ozet(any())).willReturn(Map.of("ilanSayisi", 0));
        given(iseAlimService.ilanlar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(iseAlimService.ilanOlustur(any(), any(), any())).willReturn(Map.of("ilan", Map.of("id", 1)));
        given(iseAlimService.ilanDetay(any(), anyLong())).willReturn(Map.of("ilan", Map.of("id", 1)));
        given(iseAlimService.ilanGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("ilan", Map.of("id", 1)));
        given(iseAlimService.ilanDurum(any(), any(), anyLong(), any())).willReturn(Map.of("ilan", Map.of("id", 1)));
        given(iseAlimService.ilanSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(iseAlimService.basvurular(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(iseAlimService.basvuruOlustur(any(), any(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.basvuruDetay(any(), anyLong())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.basvuruGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.basvuruDurum(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.basvuruSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(iseAlimService.mulakatEkle(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.mulakatGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.mulakatSil(any(), anyLong())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.teklifOlustur(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.teklifGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.teklifDurum(any(), any(), anyLong(), any())).willReturn(Map.of("basvuru", Map.of("id", 1)));
        given(iseAlimService.iseAl(any(), any(), anyLong(), any())).willReturn(Map.of("durum", "ISE_ALINDI"));
        given(iseAlimService.kullanicilar(any())).willReturn(List.of());

        given(performansService.ozet(any())).willReturn(Map.of("sablonSayisi", 0));
        given(performansService.sablonlar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(performansService.sablonOlustur(any(), any(), any())).willReturn(Map.of("sablon", Map.of("id", 1)));
        given(performansService.sablonDetay(any(), anyLong())).willReturn(Map.of("sablon", Map.of("id", 1)));
        given(performansService.sablonGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("sablon", Map.of("id", 1)));
        given(performansService.sablonSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(performansService.donemler(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(performansService.donemOlustur(any(), any(), any())).willReturn(Map.of("donem", Map.of("id", 1)));
        given(performansService.donemDetay(any(), anyLong())).willReturn(Map.of("donem", Map.of("id", 1)));
        given(performansService.donemGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("donem", Map.of("id", 1)));
        given(performansService.donemDurum(any(), any(), anyLong(), any())).willReturn(Map.of("donem", Map.of("id", 1)));
        given(performansService.donemSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(performansService.degerlendirmeOlustur(any(), any(), anyLong(), any()))
                .willReturn(Map.of("degerlendirme", Map.of("id", 1)));
        given(performansService.degerlendirmeDetay(any(), anyLong()))
                .willReturn(Map.of("degerlendirme", Map.of("id", 1)));
        given(performansService.degerlendirmeGuncelle(any(), any(), anyLong(), any()))
                .willReturn(Map.of("degerlendirme", Map.of("id", 1)));
        given(performansService.degerlendirmeDurum(any(), any(), anyLong(), any()))
                .willReturn(Map.of("degerlendirme", Map.of("id", 1)));
        given(performansService.degerlendirmeSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(performansService.hedefler(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .willReturn(Page.empty());
        given(performansService.hedefOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(performansService.hedefDetay(any(), anyLong())).willReturn(Map.of("id", 1));
        given(performansService.hedefGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(performansService.hedefDurum(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(performansService.hedefSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(performansService.personeller(any(), any())).willReturn(List.of());
        given(performansService.kullanicilar(any())).willReturn(List.of());

        given(ozlukService.ozet(any())).willReturn(Map.of("dosyaSayisi", 0));
        given(ozlukService.dosyalar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(ozlukService.dosyaOlustur(any(), any(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.dosyaDetay(any(), anyLong())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.dosyaGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.belgeEkle(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.belgeGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.belgeSil(any(), any(), anyLong())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.gorevEkle(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.gorevDurum(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.gorevSil(any(), anyLong())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.ayrilik(any(), any(), anyLong(), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        given(ozlukService.hatirlatmalar(any())).willReturn(Map.of("yaklasan", List.of()));
        given(ozlukService.personeller(any(), any())).willReturn(List.of());
        given(ozlukService.kullanicilar(any())).willReturn(List.of());

        given(filoService.ozet(any())).willReturn(Map.of("aracSayisi", 0));
        given(filoService.araclar(any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(filoService.aracOlustur(any(), any(), any())).willReturn(Map.of("arac", Map.of("id", 1)));
        given(filoService.aracDetay(any(), anyLong())).willReturn(Map.of("arac", Map.of("id", 1)));
        given(filoService.aracGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("arac", Map.of("id", 1)));
        given(filoService.aracDurum(any(), any(), anyLong(), any())).willReturn(Map.of("arac", Map.of("id", 1)));
        given(filoService.aracSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.suruculer(any(), any(), any())).willReturn(List.of());
        given(filoService.surucuOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(filoService.surucuGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(filoService.surucuSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.bakimlar(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(filoService.bakimOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(filoService.bakimGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(filoService.bakimSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.yakitlar(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(filoService.yakitOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(filoService.yakitGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(filoService.yakitSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.masraflar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(filoService.masrafOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(filoService.masrafGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(filoService.masrafSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.sigortalar(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(filoService.sigortaOlustur(any(), any(), any())).willReturn(Map.of("id", 1));
        given(filoService.sigortaGuncelle(any(), any(), anyLong(), any())).willReturn(Map.of("id", 1));
        given(filoService.sigortaSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(filoService.raporlar(any(), any(), any())).willReturn(Map.of("ozet", Map.of("aracSayisi", 0)));
        given(filoService.personeller(any(), any())).willReturn(List.of());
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
        mockMvc.perform(get("/api/ise-alim/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ise-alim/ilanlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ise-alim/ilanlar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ise-alim/basvurular")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ise-alim/basvurular/1/ise-al")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/performans/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/performans/sablonlar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/performans/donemler").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/performans/hedefler")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/ozluk/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ozluk/dosyalar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/ozluk/dosyalar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/ozluk/hatirlatmalar")).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/filo/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/filo/araclar")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/filo/araclar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/filo/raporlar")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- ATS yetkileri

    @Test
    void iseAlimOkumaVeYazmaYetkileri() throws Exception {
        izin("ISEALIM_READ", false);
        mockMvc.perform(kimlik(get("/api/ise-alim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ise-alim/ilanlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ise-alim/basvurular")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ise-alim/basvurular/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ise-alim/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        // Baska modul yetkisi erisim vermez
        izin("PERFORMANS_READ", true);
        izin("OZLUK_READ", true);
        izin("FILO_READ", true);
        mockMvc.perform(kimlik(get("/api/ise-alim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("ISEALIM_READ", true);
        mockMvc.perform(kimlik(get("/api/ise-alim/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ilanSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/ise-alim/ilanlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ise-alim/basvurular")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ise-alim/basvurular/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ise-alim/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("ISEALIM_WRITE", false);
        mockMvc.perform(kimlik(post("/api/ise-alim/ilanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/ise-alim/ilanlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ise-alim/basvurular/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/ise-alim/basvurular/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ise-alim/basvurular/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/mulakatlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/ise-alim/mulakatlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ise-alim/mulakatlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/teklif")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ise-alim/teklifler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/ise-alim/teklifler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/ise-al")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        izin("ISEALIM_WRITE", true);
        mockMvc.perform(kimlik(post("/api/ise-alim/ilanlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/ise-alim/ilanlar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ise-alim/ilanlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ise-alim/basvurular/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/ise-alim/basvurular/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ise-alim/basvurular/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/mulakatlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/ise-alim/mulakatlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ise-alim/mulakatlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/teklif")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ise-alim/teklifler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/ise-alim/teklifler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ise-alim/basvurular/1/ise-al")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        // ADMIN bypass
        izin("ISEALIM_READ", false);
        izin("ISEALIM_WRITE", false);
        mockMvc.perform(kimlik(get("/api/ise-alim/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ise-alim/ilanlar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- Performans yetkileri

    @Test
    void performansOkumaVeYazmaYetkileri() throws Exception {
        izin("PERFORMANS_READ", false);
        mockMvc.perform(kimlik(get("/api/performans/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/sablonlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/sablonlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/donemler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/hedefler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/hedefler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/performans/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("ISEALIM_READ", true);
        izin("OZLUK_READ", true);
        izin("FILO_READ", true);
        mockMvc.perform(kimlik(get("/api/performans/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("PERFORMANS_READ", true);
        mockMvc.perform(kimlik(get("/api/performans/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sablonSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/performans/sablonlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/sablonlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/donemler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/donemler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/hedefler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/hedefler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/performans/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("PERFORMANS_WRITE", false);
        mockMvc.perform(kimlik(post("/api/performans/sablonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/performans/sablonlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/performans/sablonlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/performans/donemler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/performans/donemler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/performans/donemler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/performans/donemler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/performans/donemler/1/degerlendirmeler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/performans/degerlendirmeler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/performans/hedefler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/performans/hedefler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/performans/hedefler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/performans/hedefler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("PERFORMANS_WRITE", true);
        mockMvc.perform(kimlik(post("/api/performans/sablonlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/performans/sablonlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/performans/sablonlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/performans/donemler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/performans/donemler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/performans/donemler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/performans/donemler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/performans/donemler/1/degerlendirmeler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/performans/degerlendirmeler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/performans/degerlendirmeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/performans/hedefler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/performans/hedefler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/performans/hedefler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/performans/hedefler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("PERFORMANS_READ", false);
        izin("PERFORMANS_WRITE", false);
        mockMvc.perform(kimlik(get("/api/performans/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/performans/hedefler")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- Ozluk yetkileri

    @Test
    void ozlukOkumaVeYazmaYetkileri() throws Exception {
        izin("OZLUK_READ", false);
        mockMvc.perform(kimlik(get("/api/ozluk/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozluk/dosyalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozluk/dosyalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozluk/hatirlatmalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozluk/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/ozluk/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("ISEALIM_READ", true);
        izin("PERFORMANS_READ", true);
        izin("FILO_READ", true);
        mockMvc.perform(kimlik(get("/api/ozluk/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("OZLUK_READ", true);
        mockMvc.perform(kimlik(get("/api/ozluk/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dosyaSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/ozluk/dosyalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozluk/dosyalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozluk/hatirlatmalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozluk/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/ozluk/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("OZLUK_WRITE", false);
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ozluk/dosyalar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/belgeler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/ozluk/belgeler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ozluk/belgeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/gorevler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/ozluk/gorevler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/ozluk/gorevler/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/ayrilik")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        izin("OZLUK_WRITE", true);
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ozluk/dosyalar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/belgeler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/ozluk/belgeler/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ozluk/belgeler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/gorevler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/ozluk/gorevler/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/ozluk/gorevler/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/ayrilik")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        izin("OZLUK_READ", false);
        izin("OZLUK_WRITE", false);
        mockMvc.perform(kimlik(get("/api/ozluk/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/ozluk/dosyalar/1/ayrilik")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- Filo yetkileri

    @Test
    void filoOkumaVeYazmaYetkileri() throws Exception {
        izin("FILO_READ", false);
        mockMvc.perform(kimlik(get("/api/filo/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/araclar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/araclar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/suruculer")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/bakimlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/yakitlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/masraflar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/sigortalar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/raporlar")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/filo/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("ISEALIM_READ", true);
        izin("PERFORMANS_READ", true);
        izin("OZLUK_READ", true);
        mockMvc.perform(kimlik(get("/api/filo/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("FILO_READ", true);
        mockMvc.perform(kimlik(get("/api/filo/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.aracSayisi").value(0));
        mockMvc.perform(kimlik(get("/api/filo/araclar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/araclar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/suruculer")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/bakimlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/yakitlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/masraflar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/sigortalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/raporlar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/filo/personeller")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("FILO_WRITE", false);
        mockMvc.perform(kimlik(post("/api/filo/araclar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/araclar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/filo/araclar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/araclar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/filo/suruculer")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/suruculer/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/suruculer/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/filo/bakimlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/bakimlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/bakimlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/filo/yakitlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/yakitlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/yakitlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/filo/masraflar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/masraflar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/masraflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/filo/sigortalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(put("/api/filo/sigortalar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/filo/sigortalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        izin("FILO_WRITE", true);
        mockMvc.perform(kimlik(post("/api/filo/araclar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/araclar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/filo/araclar/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/araclar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.durum").value("SILINDI"));
        mockMvc.perform(kimlik(post("/api/filo/suruculer")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/suruculer/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/suruculer/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/filo/bakimlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/bakimlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/bakimlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/filo/yakitlar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/yakitlar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/yakitlar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/filo/masraflar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/masraflar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/masraflar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/filo/sigortalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/filo/sigortalar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/filo/sigortalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        izin("FILO_READ", false);
        izin("FILO_WRITE", false);
        mockMvc.perform(kimlik(get("/api/filo/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/filo/araclar")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- tenant baglami

    @Test
    void tenantVeKullaniciBaglamiServislereIletilir() throws Exception {
        izin("ISEALIM_READ", true);
        izin("ISEALIM_WRITE", true);
        izin("PERFORMANS_READ", true);
        izin("PERFORMANS_WRITE", true);
        izin("OZLUK_READ", true);
        izin("OZLUK_WRITE", true);
        izin("FILO_READ", true);
        izin("FILO_WRITE", true);

        given(iseAlimService.ilanOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("ilan", Map.of("id", 1)));
        mockMvc.perform(post("/api/ise-alim/ilanlar")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        verify(iseAlimService).ilanOlustur(eq(7L), eq(2L), any());

        given(performansService.sablonOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("sablon", Map.of("id", 1)));
        mockMvc.perform(post("/api/performans/sablonlar")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(performansService).sablonOlustur(eq(7L), eq(2L), any());

        given(ozlukService.dosyaOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("dosya", Map.of("id", 1)));
        mockMvc.perform(post("/api/ozluk/dosyalar")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(ozlukService).dosyaOlustur(eq(7L), eq(2L), any());

        given(filoService.aracOlustur(eq(7L), eq(2L), any())).willReturn(Map.of("arac", Map.of("id", 1)));
        mockMvc.perform(post("/api/filo/araclar")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        verify(filoService).aracOlustur(eq(7L), eq(2L), any());

        // Okuma uclari sirket baglamini iletir
        given(iseAlimService.ilanDetay(7L, 1L)).willReturn(Map.of("ilan", Map.of("id", 1)));
        mockMvc.perform(kimlik(get("/api/ise-alim/ilanlar/1")).requestAttr("sirketId", 7L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(iseAlimService).ilanDetay(7L, 1L);

        given(performansService.donemDetay(7L, 1L)).willReturn(Map.of("donem", Map.of("id", 1)));
        mockMvc.perform(kimlik(get("/api/performans/donemler/1")).requestAttr("sirketId", 7L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(performansService).donemDetay(7L, 1L);

        given(ozlukService.dosyaDetay(7L, 1L)).willReturn(Map.of("dosya", Map.of("id", 1)));
        mockMvc.perform(kimlik(get("/api/ozluk/dosyalar/1")).requestAttr("sirketId", 7L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(ozlukService).dosyaDetay(7L, 1L);

        given(filoService.aracDetay(7L, 1L)).willReturn(Map.of("arac", Map.of("id", 1)));
        mockMvc.perform(kimlik(get("/api/filo/araclar/1")).requestAttr("sirketId", 7L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(filoService).aracDetay(7L, 1L);
    }
}
