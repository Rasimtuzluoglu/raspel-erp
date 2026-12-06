package com.raspel.erp.controller.sistem;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.service.sistem.AnomaliTespitEngine;
import com.raspel.erp.service.sistem.IpWhitelistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnomaliController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class AnomaliControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private AnomaliTespitEngine anomaliTespitEngine;
    @MockitoBean private IpWhitelistService ipWhitelistService;
    @MockitoBean private com.raspel.erp.service.sistem.AnomaliDurumService anomaliDurumService;
    @MockitoBean private com.raspel.erp.service.sistem.AnomaliAtamaService anomaliAtamaService;
    @MockitoBean private com.raspel.erp.service.sistem.AnomaliGelenKutusuService anomaliGelenKutusuService;
    @MockitoBean private com.raspel.erp.service.sistem.AnomaliKuralAyarService anomaliKuralAyarService;

    @Test
    void shouldGetAnomaliler() throws Exception {
        var list = List.of(AnomaliDTO.builder().id("1").tur("MUKERRER_FATURA").baslik("Mükerrer").build());
        when(anomaliGelenKutusuService.tumAnomaliler(1L)).thenReturn(list);

        mockMvc.perform(get("/api/anomaliler").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tur").value("MUKERRER_FATURA"));
    }

    @Test
    void shouldGetAnomaliSayfasi() throws Exception {
        var sayfa = com.raspel.erp.dto.sistem.AnomaliSayfaDTO.builder()
                .content(List.of(AnomaliDTO.builder().id("1").build()))
                .totalElements(1)
                .page(0)
                .size(20)
                .totalPages(1)
                .ozet(com.raspel.erp.dto.sistem.AnomaliOzetDTO.builder().toplam(1).acik(1).build())
                .build();
        when(anomaliGelenKutusuService.sayfa(1L, "AKTIF", null, null, null, null, 0, 20))
                .thenReturn(sayfa);

        mockMvc.perform(get("/api/anomaliler/sayfa")
                        .param("durum", "AKTIF")
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.ozet.acik").value(1));
    }

    @Test
    void shouldGetAnomaliVakasi() throws Exception {
        var vaka = com.raspel.erp.dto.sistem.AnomaliVakaDTO.builder()
                .tur("MUKERRER_FATURA")
                .cariId(7L)
                .cariAd("Acme")
                .adet(2)
                .toplamTutar(java.math.BigDecimal.valueOf(900))
                .acik(1)
                .incelendi(1)
                .uyeler(List.of(
                        AnomaliDTO.builder().id("v1").baslik("Birinci").build(),
                        AnomaliDTO.builder().id("v2").baslik("Ikinci").build()))
                .build();
        when(anomaliGelenKutusuService.vaka(1L, "MUKERRER_FATURA", 7L)).thenReturn(vaka);

        mockMvc.perform(get("/api/anomaliler/vaka")
                        .param("tur", "MUKERRER_FATURA")
                        .param("cariId", "7")
                        .requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adet").value(2))
                .andExpect(jsonPath("$.cariAd").value("Acme"))
                .andExpect(jsonPath("$.uyeler[0].id").value("v1"));
    }

    @Test
    void shouldGetAnomaliOzet() throws Exception {
        when(anomaliGelenKutusuService.ozet(1L))
                .thenReturn(com.raspel.erp.dto.sistem.AnomaliOzetDTO.builder().toplam(3).acik(2).build());

        mockMvc.perform(get("/api/anomaliler/ozet").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplam").value(3));
    }

    @Test
    void shouldGetKuralAyarlari() throws Exception {
        when(anomaliKuralAyarService.ayar(1L))
                .thenReturn(Map.of("yuksekTutarEsik", java.math.BigDecimal.valueOf(500000)));

        mockMvc.perform(get("/api/anomaliler/kural-ayarlari").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.yuksekTutarEsik").value(500000));
    }

    @Test
    void shouldDryRunKuralAyari() throws Exception {
        when(anomaliTespitEngine.anomalileriTara(1L, java.math.BigDecimal.valueOf(400000)))
                .thenReturn(List.of(AnomaliDTO.builder().id("a1").tur("YUKSEK_TUTAR")
                        .baslik("Yüksek").tutar(java.math.BigDecimal.valueOf(450000)).build()));
        when(anomaliKuralAyarService.yuksekTutarEsik(1L))
                .thenReturn(java.math.BigDecimal.valueOf(500000));

        mockMvc.perform(post("/api/anomaliler/kural-ayarlari/dry-run")
                        .requestAttr("sirketId", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"yuksekTutarEsik\":400000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.yuksekTutarAdet").value(1));
    }

    @Test
    void shouldGetIpWhitelist() throws Exception {
        Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", "1");
        map.put("ipAdresi", "192.168.1.1");
        map.put("aciklama", "Ofis");
        when(ipWhitelistService.listele(1L)).thenReturn(List.of(map));

        mockMvc.perform(get("/api/anomaliler/ip-whitelist").requestAttr("sirketId", 1L)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ipAdresi").value("192.168.1.1"));
    }

    @Test
    void shouldAddIpWhitelist() throws Exception {
        Map<String, Object> entry = new java.util.HashMap<>();
        entry.put("ipAdresi", "10.0.0.1");
        entry.put("aciklama", "VPN");
        when(ipWhitelistService.ekle(eq(1L), any())).thenReturn(List.of(entry));

        mockMvc.perform(post("/api/anomaliler/ip-whitelist")
                        .requestAttr("sirketId", 1L)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(entry)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ipAdresi").value("10.0.0.1"));
    }

    @Test
    void shouldDeleteIpWhitelist() throws Exception {
        when(ipWhitelistService.sil(eq(1L), eq(1L))).thenReturn(List.of());

        mockMvc.perform(delete("/api/anomaliler/ip-whitelist/1").requestAttr("sirketId", 1L)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldUpdateAnomaliDurum() throws Exception {
        mockMvc.perform(put("/api/anomaliler/a1/durum")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"durum\":\"INCELENDI\"}"))
                .andExpect(status().isNoContent());

        org.mockito.Mockito.verify(anomaliDurumService).isaretle(1L, "a1", "INCELENDI", null, 2L);
    }

    @Test
    void shouldListSorumlular() throws Exception {
        when(anomaliAtamaService.sorumlular(1L))
                .thenReturn(List.of(Map.of("id", 5L, "ad", "Ali")));

        mockMvc.perform(get("/api/anomaliler/sorumlular").requestAttr("sirketId", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ad").value("Ali"));
    }

    @Test
    void shouldBulkUpdateDurum() throws Exception {
        mockMvc.perform(put("/api/anomaliler/toplu-durum")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"anahtarlar\":[\"a1\"],\"durum\":\"INCELENDI\"}"))
                .andExpect(status().isNoContent());

        org.mockito.Mockito.verify(anomaliDurumService)
                .topluIsaretle(eq(1L), eq(List.of("a1")), eq("INCELENDI"), eq(null), eq(2L));
    }

    @Test
    void shouldSnoozeAnomali() throws Exception {
        mockMvc.perform(put("/api/anomaliler/a1/ertele")
                        .requestAttr("sirketId", 1L)
                        .requestAttr("kullaniciId", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gun\":3}"))
                .andExpect(status().isNoContent());

        org.mockito.Mockito.verify(anomaliDurumService).ertele(1L, "a1", 3, 2L);
    }
}
