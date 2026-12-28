package com.raspel.erp.service.voip;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.voip.VoipAyar;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * VoIP/CTI saglayici adaptoru. Tikla-ara isteğini yapilandirilmis saglayiciya
 * (once sirket DB ayari, yoksa app.voip.url / app.voip.api-key) gonderir.
 */
@Component
@Slf4j
public class VoipAdapter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestTemplate restTemplate;
    private final EntegrasyonHazirlikService entegrasyonHazirlikService;
    private final String uygulamaApiKey;

    public VoipAdapter(RestTemplate restTemplate,
                       EntegrasyonHazirlikService entegrasyonHazirlikService,
                       @Value("${app.voip.api-key:}") String uygulamaApiKey) {
        this.restTemplate = restTemplate;
        this.entegrasyonHazirlikService = entegrasyonHazirlikService;
        this.uygulamaApiKey = uygulamaApiKey;
    }

    public boolean saglayiciTanimliMi(VoipAyar ayar) {
        boolean dbGecerli = ayar != null
                && Boolean.TRUE.equals(ayar.getAktif())
                && dolu(ayar.getApiUrl())
                && dolu(ayar.getSaglayici());
        return dbGecerli || dolu(entegrasyonHazirlikService.getVoipUrl());
    }

    public Map<String, Object> aramaBaslat(VoipAyar ayar, String telefon, String dahiliNo, String istekId) {
        String url;
        String apiKey;
        boolean dbGecerli = ayar != null
                && Boolean.TRUE.equals(ayar.getAktif())
                && dolu(ayar.getApiUrl())
                && dolu(ayar.getSaglayici());
        if (dbGecerli) {
            url = temizleUrl(ayar.getApiUrl()) + "/aramalar";
            apiKey = ayar.getApiAnahtar();
        } else if (dolu(entegrasyonHazirlikService.getVoipUrl())) {
            url = temizleUrl(entegrasyonHazirlikService.getVoipUrl()) + "/aramalar";
            apiKey = uygulamaApiKey;
        } else {
            throw new BusinessException("VoIP saglayicisi yapilandirilmamis (saglayici ve API URL gerekli)");
        }
        Map<String, Object> govde = new LinkedHashMap<>();
        govde.put("telefon", telefon);
        govde.put("dahiliNo", dahiliNo);
        govde.put("istekId", istekId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (dolu(apiKey)) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        String hamYanit;
        try {
            ResponseEntity<String> yanit = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(govde, headers), String.class);
            hamYanit = yanit.getBody();
        } catch (Exception e) {
            log.warn("VoIP arama baslatilamadi ({}): {}", url, e.getMessage());
            throw new BusinessException("Arama baslatilamadi: " + e.getMessage());
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("saglayiciCagriId", saglayiciCagriIdCoz(hamYanit));
        sonuc.put("hamYanit", hamYanit);
        return sonuc;
    }

    private String saglayiciCagriIdCoz(String hamYanit) {
        if (hamYanit == null || hamYanit.isBlank()) return null;
        try {
            JsonNode node = MAPPER.readTree(hamYanit);
            if (node == null || !node.isObject()) return null;
            for (String alan : new String[]{"saglayiciCagriId", "callId", "id"}) {
                JsonNode deger = node.get(alan);
                if (deger != null && !deger.isNull() && !deger.asText().isBlank()) {
                    return deger.asText();
                }
            }
        } catch (Exception e) {
            log.debug("VoIP yanit govdesi JSON olarak cozulemedi: {}", e.getMessage());
        }
        return null;
    }

    private static String temizleUrl(String url) {
        String t = url.trim();
        while (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        return t;
    }

    private static boolean dolu(String deger) {
        return deger != null && !deger.isBlank();
    }
}
