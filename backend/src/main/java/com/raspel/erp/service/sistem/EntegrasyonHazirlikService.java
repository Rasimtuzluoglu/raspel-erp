package com.raspel.erp.service.sistem;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Entegrasyon hazirlik durumu: saglayici URL'leri tanimli mi?
 * Henuz adaptor yok; URL yapilandirildiginda ilgili yetenek "tanimli" sayilir.
 */
@Service
public class EntegrasyonHazirlikService {

    @Value("${app.eimza.url:}")
    private String eImzaUrl = "";

    @Value("${app.ebelge.url:}")
    private String eBelgeUrl = "";

    @Value("${app.voip.url:}")
    private String voipUrl = "";

    public boolean eImzaTanimli() {
        return dolu(eImzaUrl);
    }

    public boolean eBelgeTanimli() {
        return dolu(eBelgeUrl);
    }

    public boolean voipTanimli() {
        return dolu(voipUrl);
    }

    /** e-Belge uygulama seviyesi URL (adaptor fallback). */
    public String getEBelgeUrl() {
        return eBelgeUrl != null ? eBelgeUrl : "";
    }

    /** VoIP uygulama seviyesi URL (adaptor fallback). */
    public String getVoipUrl() {
        return voipUrl != null ? voipUrl : "";
    }

    private static boolean dolu(String deger) {
        return deger != null && !deger.isBlank();
    }
}
