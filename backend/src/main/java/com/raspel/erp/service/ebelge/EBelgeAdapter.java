package com.raspel.erp.service.ebelge;

import com.raspel.erp.entity.ebelge.EBelgeAyar;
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

import java.util.Map;

/**
 * e-Belge entegrator adaptoru (e-Defter / e-SMM). Once sirket bazli DB ayari
 * (aktif + entegrator adi + API URL) kullanilir; yoksa uygulama seviyesi
 * app.ebelge.url / app.ebelge.api-key fallback'i devreye girer. Ikisi de yoksa
 * acik hata firlatilir (sahte basari uretilmez).
 */
@Component
@Slf4j
public class EBelgeAdapter {

    private final RestTemplate restTemplate;
    private final EntegrasyonHazirlikService entegrasyonHazirlikService;
    private final String uygulamaApiKey;

    public EBelgeAdapter(RestTemplate restTemplate,
                         EntegrasyonHazirlikService entegrasyonHazirlikService,
                         @Value("${app.ebelge.api-key:}") String uygulamaApiKey) {
        this.restTemplate = restTemplate;
        this.entegrasyonHazirlikService = entegrasyonHazirlikService;
        this.uygulamaApiKey = uygulamaApiKey;
    }

    public boolean saglayiciTanimliMi(EBelgeAyar ayar) {
        boolean dbGecerli = ayar != null
                && Boolean.TRUE.equals(ayar.getAktif())
                && dolu(ayar.getApiUrl())
                && dolu(ayar.getEntegratorAdi());
        return dbGecerli || dolu(entegrasyonHazirlikService.getEBelgeUrl());
    }

    public String gonderEdefter(EBelgeAyar ayar, Map<String, Object> payload) {
        return gonder(ayar, payload, "/edefter", "e-Defter");
    }

    public String gonderEsmm(EBelgeAyar ayar, Map<String, Object> payload) {
        return gonder(ayar, payload, "/esmm", "e-SMM");
    }

    private String gonder(EBelgeAyar ayar, Map<String, Object> payload, String yol, String etiket) {
        String url;
        String apiKey;
        boolean dbGecerli = ayar != null
                && Boolean.TRUE.equals(ayar.getAktif())
                && dolu(ayar.getApiUrl())
                && dolu(ayar.getEntegratorAdi());
        if (dbGecerli) {
            url = temizleUrl(ayar.getApiUrl()) + yol;
            apiKey = ayar.getApiAnahtar();
        } else if (dolu(entegrasyonHazirlikService.getEBelgeUrl())) {
            url = temizleUrl(entegrasyonHazirlikService.getEBelgeUrl()) + yol;
            apiKey = uygulamaApiKey;
        } else {
            throw new BusinessException("e-Belge entegratoru yapilandirilmamis (entegrator adi ve API URL gerekli)");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (dolu(apiKey)) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        try {
            ResponseEntity<String> yanit = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(payload, headers), String.class);
            String govde = yanit.getBody();
            if (govde == null) return null;
            return govde.length() <= 8000 ? govde : govde.substring(0, 8000);
        } catch (Exception e) {
            log.warn("{} gonderilemedi ({}): {}", etiket, url, e.getMessage());
            throw new BusinessException(etiket + " gonderilemedi: " + e.getMessage());
        }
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
