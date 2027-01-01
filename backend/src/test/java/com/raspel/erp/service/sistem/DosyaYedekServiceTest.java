package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.DosyaYedekAyar;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.DosyaYedekAyarRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.yedek.RcloneClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DosyaYedekServiceTest {

    @Mock private DosyaYedekAyarRepository repo;
    @Mock private RcloneClient rclone;
    @Mock private AuditLogService auditLogService;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private BildirimService bildirimService;

    private DosyaYedekAyar ayar;
    private DosyaYedekService servis;

    @BeforeEach
    void kur() {
        ayar = DosyaYedekAyar.builder()
                .id(1L).aktif(true).rcloneRemote("gdrive:").hedefKlasor("RasPel/Yedek")
                .gunlukSaat("00:00").sonDurum("HIC").build();
        lenient().when(repo.findById(1L)).thenReturn(Optional.of(ayar));
        lenient().when(repo.save(any(DosyaYedekAyar.class))).thenAnswer(i -> i.getArgument(0));
        lenient().when(kullaniciRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        TaskExecutor dogrudan = Runnable::run;
        servis = new DosyaYedekService(repo, rclone, dogrudan, auditLogService, kullaniciRepository, bildirimService);
        org.springframework.test.util.ReflectionTestUtils.setField(servis, "platformAdminlar", "admin");
    }

    @Test
    void getConfig_statusVeRemoteListesiniDoner() {
        when(rclone.remoteListesi()).thenReturn(List.of("gdrive:", "b2-crypt:"));
        when(rclone.surum()).thenReturn("rclone v1.70.0");
        Map<String, Object> cfg = servis.getConfig();
        assertEquals(true, cfg.get("aktif"));
        assertEquals(List.of("gdrive:", "b2-crypt:"), cfg.get("remotes"));
        assertEquals("rclone v1.70.0", cfg.get("rcloneSurum"));
        assertNull(cfg.get("rcloneHata"));
    }

    @Test
    void saveConfig_aktifIcinRemoteZorunlu() {
        assertThrows(BusinessException.class, () -> servis.saveConfig(1L,
                Map.of("aktif", true, "remote", "", "hedefKlasor", "RasPel/Yedek", "gunlukSaat", "03:10")));
        verify(repo, never()).save(any());
    }

    @Test
    void saveConfig_gecersizSaatReddedilir() {
        assertThrows(BusinessException.class, () -> servis.saveConfig(1L,
                Map.of("aktif", true, "remote", "gdrive:", "hedefKlasor", "RasPel/Yedek", "gunlukSaat", "25:99")));
    }

    @Test
    void saveConfig_gecerliAyariKaydederVeDenetler() {
        servis.saveConfig(7L, Map.of("aktif", true, "remote", "gdrive:",
                "hedefKlasor", "RasPel/Yedek", "gunlukSaat", "03:15"));
        assertEquals("gdrive:", ayar.getRcloneRemote());
        assertEquals("03:15", ayar.getGunlukSaat());
        verify(repo).save(ayar);
        verify(auditLogService).logBasit(eq(7L), isNull(), eq("DOSYA_YEDEK_AYAR"), anyString(), eq(1L),
                anyString(), anyString(), isNull(), isNull(), isNull(), eq("Yedekleme"), eq(60));
    }

    @Test
    void testConnection_rcloneTestiniCagirir() {
        doNothing().when(rclone).baglantiTest(anyString(), anyString());
        Map<String, Object> sonuc = servis.testConnection(1L, Map.of("remote", "gdrive:", "hedefKlasor", "RasPel"));
        assertEquals(true, sonuc.get("basarili"));
        verify(rclone).baglantiTest("gdrive:", "RasPel");
    }

    @Test
    void manualRun_arkaPlandaTamamlarVeDurumuGunceller() {
        when(rclone.senkronize("gdrive:", "RasPel/Yedek"))
                .thenReturn(new RcloneClient.YedekSonucu(12L, 3456L, "tamam"));
        Map<String, Object> sonuc = servis.manualRun(3L);
        assertEquals(true, sonuc.get("baslatildi"));
        assertEquals("BASARILI", ayar.getSonDurum());
        assertEquals(12L, ayar.getSonNesneSayisi());
        assertEquals(3456L, ayar.getSonBoyut());
        assertNotNull(ayar.getSonBasari());
        verify(auditLogService).logBasit(eq(3L), isNull(), eq("DOSYA_YEDEK"), anyString(), eq(1L),
                anyString(), anyString(), isNull(), isNull(), isNull(), eq("Yedekleme"), eq(30));
    }

    @Test
    void manualRun_rcloneHatasindaDurumBasarisizOlur() {
        Kullanici admin = Kullanici.builder().id(1L).username("admin").sirketId(9L).build();
        when(kullaniciRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(rclone.senkronize("gdrive:", "RasPel/Yedek"))
                .thenThrow(new BusinessException("token expired"));
        servis.manualRun(3L);
        assertEquals("BASARISIZ", ayar.getSonDurum());
        assertTrue(ayar.getSonHata().contains("token expired"));
        assertNull(ayar.getSonBasari());
        verify(auditLogService).logBasit(eq(3L), isNull(), eq("DOSYA_YEDEK_HATA"), anyString(), eq(1L),
                anyString(), anyString(), isNull(), isNull(), isNull(), eq("Yedekleme"), eq(70));
        verify(bildirimService).bildirimGonder(eq(9L), eq("DOSYA_YEDEK_HATA"), anyString(), anyString(),
                eq("admin"), eq(1L));
    }

    @Test
    void zamanliCalistir_gundeBirKezCalisir() {
        when(rclone.senkronize("gdrive:", "RasPel/Yedek"))
                .thenReturn(new RcloneClient.YedekSonucu(1L, 10L, "tamam"));
        assertTrue(servis.zamanliCalistir());
        assertEquals(LocalDate.now(), ayar.getSonOtomatikTarih());
        assertFalse(servis.zamanliCalistir());
        verify(rclone, times(1)).senkronize("gdrive:", "RasPel/Yedek");
    }

    @Test
    void zamanliCalistir_pasifAyariCalistirmaz() {
        ayar.setAktif(false);
        assertFalse(servis.zamanliCalistir());
        verifyNoInteractions(rclone);
    }
}
