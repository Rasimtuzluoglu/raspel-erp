package com.raspel.erp.config.security;

import com.raspel.erp.service.servis.ServisService;
import com.raspel.erp.service.tedarik.CerceveAnlasmaService;
import com.raspel.erp.service.tedarik.EslesmeService;
import com.raspel.erp.service.tedarik.TedarikService;
import com.raspel.erp.service.tedarik.TedarikciPuanService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServisTedarikGuvenlikTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private YetkiKontrol yetkiKontrol;
    @MockitoBean private ServisService servisService;
    @MockitoBean private TedarikService tedarikService;
    @MockitoBean private CerceveAnlasmaService cerceveAnlasmaService;
    @MockitoBean private EslesmeService eslesmeService;
    @MockitoBean private TedarikciPuanService tedarikciPuanService;

    @BeforeEach
    void varsayilanlar() {
        given(yetkiKontrol.kontrol(any(), anyString())).willReturn(false);

        given(servisService.ozet(any())).willReturn(Map.of("toplam", 0));
        given(servisService.isEmirleri(any(), any(), any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(servisService.olustur(any(), any(), any())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.detay(any(), anyLong())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.guncelle(any(), any(), anyLong(), any())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.durumDegistir(any(), any(), anyLong(), any())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.kalemEkle(any(), anyLong(), any())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.kalemSil(any(), anyLong(), anyLong())).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(servisService.kullanicilar(any())).willReturn(List.of());

        given(tedarikService.cariler(any(), any())).willReturn(List.of());
        given(tedarikService.rfqOzet(any())).willReturn(Map.of("toplam", 0));
        given(tedarikService.rfqListe(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(tedarikService.rfqOlustur(any(), any(), any())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqDetay(any(), anyLong())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqGuncelle(any(), anyLong(), any())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqSil(any(), anyLong())).willReturn(Map.of("durum", "SILINDI"));
        given(tedarikService.rfqGonder(any(), any(), anyLong())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqIptal(any(), anyLong())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqTeklifSec(any(), anyLong(), any())).willReturn(Map.of("rfq", Map.of("id", 1)));
        given(tedarikService.rfqSipariseDonustur(any(), any(), anyLong(), any()))
                .willReturn(Map.of("siparisId", 5, "siparisNo", "SAS-1"));
        given(tedarikService.publicTeklif(anyString())).willReturn(Map.of("teklifVerilebilir", true));
        given(tedarikService.publicTeklifVer(anyString(), any()))
                .willReturn(Map.of("teklifId", 9, "genelToplam", 100, "durum", "VERILDI"));

        given(cerceveAnlasmaService.liste(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(cerceveAnlasmaService.olustur(any(), any(), any())).willReturn(Map.of("anlasma", Map.of("id", 1)));
        given(cerceveAnlasmaService.detay(any(), anyLong())).willReturn(Map.of("anlasma", Map.of("id", 1)));
        given(cerceveAnlasmaService.guncelle(any(), anyLong(), any())).willReturn(Map.of("anlasma", Map.of("id", 1)));
        given(cerceveAnlasmaService.sil(any(), anyLong())).willReturn(Map.of("anlasma", Map.of("id", 1)));
        given(cerceveAnlasmaService.kullanimEkle(any(), anyLong(), anyLong(), any()))
                .willReturn(Map.of("anlasma", Map.of("id", 1)));

        given(eslesmeService.ozet(any())).willReturn(Map.of("toplam", 0));
        given(eslesmeService.eslesme(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());

        given(tedarikciPuanService.tedarikciler(any(), any())).willReturn(List.of());
        given(tedarikciPuanService.puanlar(any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(tedarikciPuanService.puanOlustur(any(), any(), any())).willReturn(Map.of("id", 1, "puan", 5));
    }

    private MockHttpServletRequestBuilder kimlik(MockHttpServletRequestBuilder builder) {
        return builder.requestAttr("sirketId", 1L).requestAttr("kullaniciId", 2L);
    }

    // ---------------------------------------------------------------- public

    @Test
    void publicTeklifUclariOturumGerektirmez() throws Exception {
        mockMvc.perform(get("/api/tedarik/public/teklif/t1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teklifVerilebilir").value(true));
        mockMvc.perform(post("/api/tedarik/public/teklif/t1")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("VERILDI"));
    }

    // ---------------------------------------------------------------- kimlik dogrulama

    @Test
    void oturumsuzIstekler401Doner() throws Exception {
        mockMvc.perform(get("/api/servis/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/servis/is-emirleri")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/servis/is-emirleri").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tedarik/rfq/ozet")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tedarik/rfq")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/tedarik/rfq").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tedarik/cerceve-anlasmalar")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tedarik/eslesme")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tedarik/tedarikciler")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/tedarik/tedarikci-puanlari")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- servis yetkileri

    @Test
    void servisOkumaVeYazmaYetkileri() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_READ"))).willReturn(false);
        mockMvc.perform(kimlik(get("/api/servis/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/servis/is-emirleri")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/servis/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/servis/is-emirleri")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/servis/is-emirleri/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/servis/kullanicilar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // SERVIS_READ var, SERVIS_WRITE yok -> yazma 403
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/servis/is-emirleri")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(patch("/api/servis/is-emirleri/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"durum\":\"PLANLANDI\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(delete("/api/servis/is-emirleri/1/kalemler/2")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/servis/is-emirleri")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/servis/is-emirleri/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(patch("/api/servis/is-emirleri/1/durum")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"durum\":\"PLANLANDI\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/servis/is-emirleri/1/kalemler")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tur\":\"HIZMET\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/servis/is-emirleri/1/kalemler/2")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // ADMIN rolü yetki kontrolu olmadan erisir
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/servis/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/servis/is-emirleri")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- tedarik yetkileri

    @Test
    void tedarikOkumaVeYazmaYetkileri() throws Exception {
        // SATINALMA_READ yok -> 403; SERVIS_READ olsa bile tedarik erisilemez
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SATINALMA_READ"))).willReturn(false);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/tedarik/rfq/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(get("/api/tedarik/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SATINALMA_READ"))).willReturn(true);
        mockMvc.perform(kimlik(get("/api/tedarik/rfq/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/rfq")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/rfq/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/cariler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/cerceve-anlasmalar")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/eslesme")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/eslesme/ozet")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/tedarikciler")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(get("/api/tedarik/tedarikci-puanlari")).with(user("u").roles("USER")))
                .andExpect(status().isOk());

        // SATINALMA_WRITE yok -> yazma 403
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SATINALMA_WRITE"))).willReturn(false);
        mockMvc.perform(kimlik(post("/api/tedarik/rfq")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/siparise-donustur")).with(user("u").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/tedarik/cerceve-anlasmalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/tedarik/cerceve-anlasmalar/1/kalemler/2/kullanim"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"miktar\":1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(kimlik(post("/api/tedarik/tedarikci-puanlari")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SATINALMA_WRITE"))).willReturn(true);
        mockMvc.perform(kimlik(post("/api/tedarik/rfq")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/tedarik/rfq/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/tedarik/rfq/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/gonder")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/iptal")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/teklif-sec")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"teklifId\":3}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq/1/siparise-donustur")).with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siparisNo").value("SAS-1"));
        mockMvc.perform(kimlik(post("/api/tedarik/cerceve-anlasmalar")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(put("/api/tedarik/cerceve-anlasmalar/1")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(delete("/api/tedarik/cerceve-anlasmalar/1")).with(user("u").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/cerceve-anlasmalar/1/kalemler/2/kullanim"))
                        .with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"miktar\":1}"))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/tedarikci-puanlari")).with(user("u").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puan\":5}"))
                .andExpect(status().isOk());

        // ADMIN rolü yetki kontrolu olmadan erisir
        given(yetkiKontrol.kontrol(any(Authentication.class), anyString())).willReturn(false);
        mockMvc.perform(kimlik(get("/api/tedarik/rfq/ozet")).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(kimlik(post("/api/tedarik/rfq")).with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"baslik\":\"X\"}"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- tenant

    @Test
    void tenantBaglamiServislereIletilir() throws Exception {
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SERVIS_READ"))).willReturn(true);
        given(yetkiKontrol.kontrol(any(Authentication.class), eq("SATINALMA_READ"))).willReturn(true);
        given(servisService.detay(7L, 1L)).willReturn(Map.of("isEmri", Map.of("id", 1)));
        given(tedarikService.rfqDetay(7L, 1L)).willReturn(Map.of("rfq", Map.of("id", 1)));

        mockMvc.perform(get("/api/servis/is-emirleri/1")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(servisService).detay(7L, 1L);

        mockMvc.perform(get("/api/tedarik/rfq/1")
                        .requestAttr("sirketId", 7L).requestAttr("kullaniciId", 2L)
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk());
        verify(tedarikService).rfqDetay(7L, 1L);

        // Sirket baglami olmadan (null) servis cagrilir; servis katmani reddeder.
        mockMvc.perform(get("/api/servis/ozet").with(user("u").roles("USER")))
                .andExpect(status().isOk());
    }
}
