package com.raspel.erp.controller.sistem;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
import com.raspel.erp.service.sistem.PazaryeriService;
import com.raspel.erp.service.sistem.SmsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntegrasyonControllerTest {

    @Mock private SmsService smsService;
    @Mock private PazaryeriService pazaryeriService;
    @Mock private EmailService emailService;
    @Mock private EntegrasyonHazirlikService entegrasyonHazirlikService;
    @Mock private StokRepository stokRepository;
    @Mock private TenantChecker tenantChecker;
    @Mock private com.raspel.erp.service.sistem.HataMerkeziService hataMerkeziService;
    @Mock private com.raspel.erp.service.istisna.IstisnaOlayYayinlayici istisnaOlayYayinlayici;
    @InjectMocks private EntegrasyonController controller;

    @Test
    void durum_entegrasyonBayraklariniDondurur() {
        when(smsService.saglayiciTanimliMi()).thenReturn(true);
        when(pazaryeriService.saglayiciTanimliMi()).thenReturn(false);
        when(emailService.smtpYapilandirilmis()).thenReturn(true);
        when(entegrasyonHazirlikService.eImzaTanimli()).thenReturn(false);
        when(entegrasyonHazirlikService.eBelgeTanimli()).thenReturn(true);
        when(entegrasyonHazirlikService.voipTanimli()).thenReturn(false);

        ResponseEntity<Map<String, Object>> yanit = controller.durum();
        Map<String, Object> govde = yanit.getBody();
        assertNotNull(govde);
        assertEquals(Boolean.TRUE, govde.get("smsTanimli"));
        assertEquals(Boolean.FALSE, govde.get("pazaryeriTanimli"));
        assertEquals(Boolean.TRUE, govde.get("epostaTanimli"));
        assertEquals(Boolean.FALSE, govde.get("eImzaTanimli"));
        assertEquals(Boolean.TRUE, govde.get("eBelgeTanimli"));
        assertEquals(Boolean.FALSE, govde.get("voipTanimli"));
    }
}
