package com.raspel.erp.service.sistem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LlmClientServiceTest {

    private final LlmClientService service = new LlmClientService();

    @Test
    void sendQuery_providerNullIseHataFirlatir() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sendQuery(null, "gpt-4", "key", "sys", "user"));
    }

    @Test
    void googleModelEskiSurumlerGuncelVarsayilanaEslenir() {
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel(null));
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel("  "));
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel("gemini-2.5-flash"));
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel("models/gemini-1.5-pro"));
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel("gemini-2.0-flash"));
        assertEquals("gemini-3.5-flash-lite", LlmClientService.normalizeGoogleModel("gemini-2.5-pro"));
        assertEquals("gemini-3.1-flash-lite", LlmClientService.normalizeGoogleModel("gemini-3.1-flash-lite"));
        assertEquals("gemini-3-flash-preview", LlmClientService.normalizeGoogleModel("models/gemini-3-flash-preview"));
    }

    @Test
    void sendQuery_desteklenmeyenProviderHataFirlatir() {
        // sendQuery, desteklenmeyen saglayiciyi kontrollu RuntimeException'a sarar.
        RuntimeException hata = assertThrows(RuntimeException.class,
                () -> service.sendQuery("BILINMEYEN", "model", "key", "sys", "user"));
        assertTrue(hata.getMessage().contains("BILINMEYEN") || hata.getCause() instanceof IllegalArgumentException);
    }
}
