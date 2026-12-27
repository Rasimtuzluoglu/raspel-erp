package com.raspel.erp.service;

import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class EntegrasyonHazirlikServiceTest {

    @Test
    void varsayilanBosUrlFalseDoner() {
        EntegrasyonHazirlikService servis = new EntegrasyonHazirlikService();
        assertFalse(servis.eImzaTanimli());
        assertFalse(servis.eBelgeTanimli());
        assertFalse(servis.voipTanimli());
    }

    @Test
    void urlTanimliysaIlgiliBayrakTrueDoner() {
        EntegrasyonHazirlikService servis = new EntegrasyonHazirlikService();
        ReflectionTestUtils.setField(servis, "eImzaUrl", "https://eimza.example.com");
        ReflectionTestUtils.setField(servis, "eBelgeUrl", "  ");
        ReflectionTestUtils.setField(servis, "voipUrl", "https://voip.example.com/api");

        assertTrue(servis.eImzaTanimli());
        assertFalse(servis.eBelgeTanimli());
        assertTrue(servis.voipTanimli());
    }
}
