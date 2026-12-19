package com.raspel.erp.controller.sistem;

import com.raspel.erp.controller.TestSecurityMocks;
import com.raspel.erp.service.sistem.BackupService;
import com.raspel.erp.service.sistem.KullaniciService;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BackupController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityMocks.class)
class BackupControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private BackupService backupService;
    @MockitoBean private KullaniciService kullaniciService;

    @Test
    void shouldManualBackup() throws Exception {
        when(backupService.manualBackup("DAILY")).thenReturn("backup-daily.sql");
        mockMvc.perform(post("/api/backups/manual").param("type", "DAILY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("backup-daily.sql"));
    }

    @Test
    void shouldListBackups() throws Exception {
        when(backupService.listBackups()).thenReturn(List.of(Map.of("filename", "a.sql")));
        mockMvc.perform(get("/api/backups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value("a.sql"));
    }

    @Test
    void shouldDownloadBackup() throws Exception {
        when(backupService.downloadBackup("a.sql")).thenReturn(new byte[] { 1, 2, 3 });
        mockMvc.perform(get("/api/backups/download/a.sql"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDeleteBackup() throws Exception {
        doNothing().when(backupService).deleteBackup("a.sql");
        mockMvc.perform(delete("/api/backups/a.sql"))
                .andExpect(status().isNoContent());
        verify(backupService).deleteBackup("a.sql");
    }

    @Test
    void shouldGetSchedule() throws Exception {
        when(backupService.getSchedule()).thenReturn(Map.of("daily", true));
        mockMvc.perform(get("/api/backups/schedule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily").value(true));
        verify(kullaniciService).platformYoneticisiGerekir("yedekleme zamanlamasını görüntüleme");
    }

    @Test
    void shouldVerifyLastBackup() throws Exception {
        when(backupService.yedekDogrula()).thenReturn(Map.of("durum", "OK"));
        mockMvc.perform(get("/api/backups/dogrula"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("OK"));
        verify(kullaniciService).platformYoneticisiGerekir("yedek doğrulama");
    }

    @Test
    void shouldRestoreBackup() throws Exception {
        when(backupService.restoreBackup("a.sql.gz")).thenReturn("a.sql.gz");
        mockMvc.perform(post("/api/backups/restore/a.sql.gz")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sifre\":\"gizli\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.filename").value("a.sql.gz"));
        verify(kullaniciService).sifreDogrula(null, "gizli");
    }

    @Test
    void shouldRunRestoreDrill() throws Exception {
        when(backupService.restoreTatbikati(null)).thenReturn(Map.of(
                "durum", "BASARILI", "filename", "a.sql.gz", "dryRun", true));
        mockMvc.perform(post("/api/backups/tatbikat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("BASARILI"))
                .andExpect(jsonPath("$.dryRun").value(true));
        verify(kullaniciService).platformYoneticisiGerekir("yedek geri yükleme tatbikatı");
    }

    @Test
    void shouldGetCloudConfig() throws Exception {
        when(backupService.getCloudConfig()).thenReturn(Map.of("provider", "AWS_S3", "status", "AKTIF"));
        mockMvc.perform(get("/api/backups/cloud-config"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.provider").value("AWS_S3"));
        verify(kullaniciService).platformYoneticisiGerekir("bulut yedekleme yapılandırmasını görüntüleme");
    }

    @Test
    void shouldSyncToCloud() throws Exception {
        when(backupService.syncToCloud(any())).thenReturn(Map.of("provider", "AWS_S3", "message", "OK"));
        mockMvc.perform(post("/api/backups/cloud-sync"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.provider").value("AWS_S3"));
    }
}
