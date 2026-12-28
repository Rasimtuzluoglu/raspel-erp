package com.raspel.erp.service;

import com.raspel.erp.entity.ebelge.EBelgeAyar;
import com.raspel.erp.entity.voip.VoipAyar;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.ebelge.EBelgeAdapter;
import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
import com.raspel.erp.service.voip.VoipAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class EBelgeVoipAdapterTest {

    private RestTemplate restTemplate;
    private MockRestServiceServer server;
    private EntegrasyonHazirlikService hazirlik;
    private EBelgeAdapter eBelgeAdapter;
    private VoipAdapter voipAdapter;

    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        hazirlik = mock(EntegrasyonHazirlikService.class);
        when(hazirlik.getEBelgeUrl()).thenReturn("");
        when(hazirlik.getVoipUrl()).thenReturn("");
        eBelgeAdapter = new EBelgeAdapter(restTemplate, hazirlik, "app-ebelge-key");
        voipAdapter = new VoipAdapter(restTemplate, hazirlik, "app-voip-key");
    }

    private EBelgeAyar eBelgeAyar(String url, String anahtar, String entegrator, boolean aktif) {
        return EBelgeAyar.builder()
                .sirketId(1L)
                .entegratorAdi(entegrator)
                .apiUrl(url)
                .apiAnahtar(anahtar)
                .ortam("TEST")
                .aktif(aktif)
                .build();
    }

    private VoipAyar voipAyar(String url, String anahtar, String saglayici, boolean aktif) {
        return VoipAyar.builder()
                .sirketId(1L)
                .saglayici(saglayici)
                .apiUrl(url)
                .apiAnahtar(anahtar)
                .aramaYetkisi(true)
                .gelenWebhookAnahtari("wh-key")
                .aktif(aktif)
                .build();
    }

    private Map<String, Object> payload() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("defterNo", "EDF-2026-000001");
        p.put("donemYil", 2026);
        return p;
    }

    // ---------------------------------------------------------------- e-Belge

    @Test
    void eBelge_yapilandirilmamisAciHataVerir() {
        assertFalse(eBelgeAdapter.saglayiciTanimliMi(null));
        assertFalse(eBelgeAdapter.saglayiciTanimliMi(eBelgeAyar("", null, "", true)));
        BusinessException hata1 = assertThrows(BusinessException.class,
                () -> eBelgeAdapter.gonderEdefter(null, payload()));
        assertEquals("e-Belge entegratoru yapilandirilmamis (entegrator adi ve API URL gerekli)", hata1.getMessage());
        BusinessException hata2 = assertThrows(BusinessException.class,
                () -> eBelgeAdapter.gonderEsmm(null, payload()));
        assertEquals("e-Belge entegratoru yapilandirilmamis (entegrator adi ve API URL gerekli)", hata2.getMessage());
    }

    @Test
    void eBelge_dbAyariIleEdefterGonderir() {
        EBelgeAyar ayar = eBelgeAyar("https://db.example.com/", "db-key", "Entegrator A", true);
        assertTrue(eBelgeAdapter.saglayiciTanimliMi(ayar));
        server.expect(requestTo("https://db.example.com/edefter"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer db-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.defterNo").value("EDF-2026-000001"))
                .andRespond(withSuccess("{\"ok\":true}", MediaType.APPLICATION_JSON));
        String yanit = eBelgeAdapter.gonderEdefter(ayar, payload());
        assertEquals("{\"ok\":true}", yanit);
        server.verify();
    }

    @Test
    void eBelge_uygulamaUrlFallbackIleEsmmGonderir() {
        when(hazirlik.getEBelgeUrl()).thenReturn("https://app.example.com/");
        assertTrue(eBelgeAdapter.saglayiciTanimliMi(null));
        assertTrue(eBelgeAdapter.saglayiciTanimliMi(eBelgeAyar("https://db.example.com", "k", "E", false)));
        server.expect(requestTo("https://app.example.com/esmm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer app-ebelge-key"))
                .andExpect(jsonPath("$.smmNo").value("ESM-2026-000001"))
                .andRespond(withSuccess("OK", MediaType.TEXT_PLAIN));
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("smmNo", "ESM-2026-000001");
        assertEquals("OK", eBelgeAdapter.gonderEsmm(null, p));
        server.verify();
    }

    @Test
    void eBelge_apiAnahtariYoksaAuthorizationBasligiGonderilmez() {
        EBelgeAyar ayar = eBelgeAyar("https://db.example.com", null, "Entegrator A", true);
        server.expect(requestTo("https://db.example.com/edefter"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(withSuccess());
        eBelgeAdapter.gonderEdefter(ayar, payload());
        server.verify();
    }

    @Test
    void eBelge_httpHatasiBusinessExceptionDonusturulur() {
        EBelgeAyar ayar = eBelgeAyar("https://db.example.com", "db-key", "Entegrator A", true);
        server.expect(requestTo("https://db.example.com/edefter")).andRespond(withStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR));
        BusinessException hata = assertThrows(BusinessException.class,
                () -> eBelgeAdapter.gonderEdefter(ayar, payload()));
        assertTrue(hata.getMessage().startsWith("e-Defter gonderilemedi:"));
        server.verify();

        server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://db.example.com/esmm")).andRespond(withStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR));
        BusinessException hata2 = assertThrows(BusinessException.class,
                () -> eBelgeAdapter.gonderEsmm(ayar, payload()));
        assertTrue(hata2.getMessage().startsWith("e-SMM gonderilemedi:"));
        server.verify();
    }

    // ---------------------------------------------------------------- VoIP

    @Test
    void voip_yapilandirilmamisAciHataVerir() {
        assertFalse(voipAdapter.saglayiciTanimliMi(null));
        assertFalse(voipAdapter.saglayiciTanimliMi(voipAyar("", null, "OZEL", true)));
        BusinessException hata = assertThrows(BusinessException.class,
                () -> voipAdapter.aramaBaslat(null, "05551112233", "101", "istek-1"));
        assertEquals("VoIP saglayicisi yapilandirilmamis (saglayici ve API URL gerekli)", hata.getMessage());
    }

    @Test
    void voip_dbAyariIleAramaBaslatirVeCagriIdCozer() {
        VoipAyar ayar = voipAyar("https://voip.example.com/", "voip-key", "TWILIO", true);
        assertTrue(voipAdapter.saglayiciTanimliMi(ayar));
        server.expect(requestTo("https://voip.example.com/aramalar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer voip-key"))
                .andExpect(jsonPath("$.telefon").value("05551112233"))
                .andExpect(jsonPath("$.dahiliNo").value("101"))
                .andExpect(jsonPath("$.istekId").value("istek-1"))
                .andRespond(withSuccess("{\"saglayiciCagriId\":\"SC-1\"}", MediaType.APPLICATION_JSON));
        Map<String, Object> sonuc = voipAdapter.aramaBaslat(ayar, "05551112233", "101", "istek-1");
        assertEquals("SC-1", sonuc.get("saglayiciCagriId"));
        assertTrue(String.valueOf(sonuc.get("hamYanit")).contains("SC-1"));
        server.verify();
    }

    @Test
    void voip_callIdVeIdAlanlariVeGecersizJsonDesteklenir() {
        VoipAyar ayar = voipAyar("https://voip.example.com", null, "NETGSM", true);
        server.expect(requestTo("https://voip.example.com/aramalar"))
                .andExpect(headerDoesNotExist("Authorization"))
                .andRespond(withSuccess("{\"callId\":\"C-2\"}", MediaType.APPLICATION_JSON));
        assertEquals("C-2", voipAdapter.aramaBaslat(ayar, "05551112233", null, "i2").get("saglayiciCagriId"));
        server.verify();

        server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://voip.example.com/aramalar"))
                .andRespond(withSuccess("{\"id\":12345}", MediaType.APPLICATION_JSON));
        assertEquals("12345", voipAdapter.aramaBaslat(ayar, "05551112233", null, "i3").get("saglayiciCagriId"));
        server.verify();

        server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://voip.example.com/aramalar"))
                .andRespond(withSuccess("duz-metin", MediaType.TEXT_PLAIN));
        Map<String, Object> sonuc = voipAdapter.aramaBaslat(ayar, "05551112233", null, "i4");
        assertNull(sonuc.get("saglayiciCagriId"));
        assertEquals("duz-metin", sonuc.get("hamYanit"));
        server.verify();
    }

    @Test
    void voip_uygulamaUrlFallbackIleGonderir() {
        when(hazirlik.getVoipUrl()).thenReturn("https://voipapp.example.com/");
        assertTrue(voipAdapter.saglayiciTanimliMi(null));
        assertTrue(voipAdapter.saglayiciTanimliMi(voipAyar("https://x.example.com", "k", "OZEL", false)));
        server.expect(requestTo("https://voipapp.example.com/aramalar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer app-voip-key"))
                .andRespond(withSuccess("{\"saglayiciCagriId\":\"APP-1\"}", MediaType.APPLICATION_JSON));
        Map<String, Object> sonuc = voipAdapter.aramaBaslat(null, "05551112233", "102", "i5");
        assertEquals("APP-1", sonuc.get("saglayiciCagriId"));
        server.verify();
    }

    @Test
    void voip_httpHatasiBusinessExceptionDonusturulur() {
        VoipAyar ayar = voipAyar("https://voip.example.com", "k", "TWILIO", true);
        server.expect(requestTo("https://voip.example.com/aramalar"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.BAD_GATEWAY));
        BusinessException hata = assertThrows(BusinessException.class,
                () -> voipAdapter.aramaBaslat(ayar, "05551112233", "101", "i6"));
        assertTrue(hata.getMessage().startsWith("Arama baslatilamadi:"));
        server.verify();
    }
}
