package com.raspel.erp.service.sistem;

import com.raspel.erp.exception.BusinessException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;

class BackupServiceTest {

    @TempDir
    Path tempDir;

    private BackupService backupService;

    @BeforeEach
    void setUp() {
        DataSource dataSource = mock(DataSource.class);
        DosyaDepolamaService dosyaDepolama = mock(DosyaDepolamaService.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        backupService = new BackupService(dataSource, dosyaDepolama, jdbcTemplate);
        ReflectionTestUtils.setField(backupService, "backupDir", tempDir.toString());
        ReflectionTestUtils.setField(backupService, "dbHost", "localhost");
        ReflectionTestUtils.setField(backupService, "dbPort", "5432");
        ReflectionTestUtils.setField(backupService, "dbName", "raspelerp");
        ReflectionTestUtils.setField(backupService, "dbPasswordProperty", "");
        ReflectionTestUtils.setField(backupService, "retentionDays", 30);
        ReflectionTestUtils.setField(backupService, "autoCron", "0 0 3 * * ?");
        backupService.init();
    }

    @Test
    void listBackups_bosDizindeBosListeDoner() {
        List<Map<String, Object>> sonuc = backupService.listBackups();
        assertTrue(sonuc.isEmpty());
    }

    @Test
    void parseType_dogruTurleriCozumler() {
        String daily = "raspelerp_DAILY_20260816_030000.sql.gz";
        String weekly = "raspelerp_WEEKLY_20260816_030000.sql.gz";
        String legacy = "raspelerp-DAILY-20260816-030000.sql.gz";
        assertEquals("DAILY", ReflectionTestUtils.invokeMethod(backupService, "parseType", daily));
        assertEquals("WEEKLY", ReflectionTestUtils.invokeMethod(backupService, "parseType", weekly));
        assertEquals("DAILY", ReflectionTestUtils.invokeMethod(backupService, "parseType", legacy));
        assertEquals("DAILY", ReflectionTestUtils.invokeMethod(backupService, "parseType", "bilinmeyen.sql.gz"));
    }

    @Test
    void downloadBackup_olmayanDosyaIcinHataFirlatir() {
        assertThrows(RuntimeException.class, () -> backupService.downloadBackup("raspelerp_DAILY_yok.sql.gz"));
    }

    @Test
    void downloadBackup_pathTraversalReddedilir() {
        assertThrows(RuntimeException.class, () -> backupService.downloadBackup("../etc/passwd"));
    }

    @Test
    void restoreBackup_pathTraversalReddedilir() {
        assertThrows(RuntimeException.class, () -> backupService.restoreBackup("../etc/passwd"));
    }

    @Test
    void restoreBackup_olmayanDosyaIcinHataFirlatir() {
        assertThrows(RuntimeException.class, () -> backupService.restoreBackup("raspelerp_DAILY_yok.sql.gz"));
    }

    @Test
    void deleteBackup_olmayanDosyaIcinHataFirlatir() {
        assertThrows(RuntimeException.class, () -> backupService.deleteBackup("raspelerp_DAILY_yok.sql.gz"));
    }

    @Test
    void deleteBackup_mevcutDosyayiSiler() throws Exception {
        Path dosya = tempDir.resolve("raspelerp_DAILY_20260816_030000.sql.gz");
        Files.writeString(dosya, "test");

        backupService.deleteBackup("raspelerp_DAILY_20260816_030000.sql.gz");

        assertFalse(Files.exists(dosya));
    }

    @Test
    void syncToCloud_bulutAktifDegilkenHataFirlatir() {
        ReflectionTestUtils.setField(backupService, "cloudEnabled", false);
        assertThrows(BusinessException.class, () -> backupService.syncToCloud("raspelerp_DAILY_x.sql.gz"));
    }

    @Test
    void getSchedule_varsayilanRetentionDoner() {
        Map<String, Object> schedule = backupService.getSchedule();
        assertNotNull(schedule.get("retention"));
        @SuppressWarnings("unchecked")
        Map<String, Integer> retention = (Map<String, Integer>) schedule.get("retention");
        assertEquals(30, retention.get("DAILY"));
        assertEquals(180, retention.get("WEEKLY"));
        assertEquals(365, retention.get("MONTHLY"));
        assertEquals(-1, retention.get("YEARLY"));
        assertEquals(0, schedule.get("totalBackups"));
    }

    @Test
    void getCloudConfig_devreDisiBaslar() {
        Map<String, Object> config = backupService.getCloudConfig();
        assertEquals("DEVRE_DISI", config.get("status"));
        assertEquals(false, config.get("enabled"));
    }

    // Cron yedekleme sessizce basarisiz oldugunda (pg_dump yok, disk dolu, izin
    // hatasi) kimse fark etmesin diye metrik uretilmelidir.
    // Gauge: 0=OK, 1=UYARI, 2=KRITIK. Alarmlar bu degerleri okur.
    @Test
    void yedekDogrula_yedekYokkenKritikDurumMetrigiUretir() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        Map<String, Object> sonuc = backupService.yedekDogrula();

        assertEquals("KRITIK", sonuc.get("durum"));
        assertEquals(2.0, registry.get("raspel.yedek.durum").gauge().value());
        assertEquals(0.0, registry.get("raspel.yedek.son").gauge().value(),
                "Basarili yedek yokken son yedek zamani 0 olmali (BackupFileMissing alarmi)");
    }

    @Test
    void yedekDogrula_butunlukHatasiKritikDurumUretir() throws Exception {
        // Bozuk (gzip olmayan) bir yedek dosyasi yazilir.
        Files.write(tempDir.resolve("raspelerp_DAILY_20260101_030000.sql.gz"), "bozuk veri".getBytes());
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        Map<String, Object> sonuc = backupService.yedekDogrula();

        assertEquals("KRITIK", sonuc.get("durum"));
        assertEquals(false, sonuc.get("butunluk"));
        assertEquals(2.0, registry.get("raspel.yedek.durum").gauge().value());
        assertTrue(registry.get("raspel.yedek.son").gauge().value() > 0,
                "Dosya var diye son yedek zamani guncellenmeli");
    }

    // MeterRegistry bean'i yoksa (test ortami) servis cokmemeli.
    @Test
    void yedekDogrula_registryYoksaCokmez() {
        assertNull(ReflectionTestUtils.getField(backupService, "meterRegistry"));
        Map<String, Object> sonuc = backupService.yedekDogrula();
        assertEquals("KRITIK", sonuc.get("durum"));
    }

    // Gauge'lar tembel kaydedilirse metrik, ilk yedekDogrulama() calismasina
    // (gunluk cron) kadar Prometheus'ta gorunmez ve "hic yedek alinmadi"
    // alarmi sessizce calismaz. Bu yuzden init() icinde kaydedilirler.
    @Test
    void init_gauge_larBaslangictaKaydedilir() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        ReflectionTestUtils.invokeMethod(backupService, "init");

        assertNotNull(registry.find("raspel.yedek.durum").gauge());
        assertEquals(0.0, registry.get("raspel.yedek.son").gauge().value());
        // "hic yedek yok" durumu raspel_yedek_son == 0 ile bildirilir; durum
        // gauge'i yalnizca var olan yedegi anlattigi icin 0 (OK) baslar.
        assertEquals(0.0, registry.get("raspel.yedek.durum").gauge().value());
    }

    // Ayni registry icinde iki kez cagrildiginda "gauge already registered"
    // hatasi vermemeli.
    @Test
    void durumGuncelle_ayniRegistryIleCokluCagriGuvenli() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        backupService.yedekDogrula();
        backupService.yedekDogrula();

        assertEquals(2.0, registry.get("raspel.yedek.durum").gauge().value());
    }

    @Test
    void manualBackup_hataDurumundaHataSayaciArtar() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);
        // dbName gecersiz: pg_dump basarisiz olur ve hata yoluna duser.
        ReflectionTestUtils.setField(backupService, "dbHost", "127.0.0.1");
        ReflectionTestUtils.setField(backupService, "dbPort", "1");

        assertThrows(RuntimeException.class, () -> backupService.manualBackup("DAILY"));

        assertEquals(1.0, registry.counter("raspel.yedek.islem", "tur", "DAILY", "sonuc", "hata").count());
    }

    @Test
    void manualBackup_hataDurumundaYarimDosyaBirakmaz() throws Exception {
        // Yarim dosyayi gzip yaratir; gzip yoksa (or. Windows) bu regresyon
        // testi anlamsiz olur, bu yuzden sartli calistirilir.
        assumeTrue(komutCalisiyor("gzip"), "gzip bulunamadi, test atlandi");
        ReflectionTestUtils.setField(backupService, "dbHost", "127.0.0.1");
        ReflectionTestUtils.setField(backupService, "dbPort", "1");

        assertThrows(RuntimeException.class, () -> backupService.manualBackup("DAILY"));

        List<String> kalan;
        try (var akis = Files.list(tempDir)) {
            kalan = akis.map(p -> p.getFileName().toString()).toList();
        }
        assertTrue(kalan.isEmpty(), "Basarisiz yedekten 0 baytlik sahte dosya kalmamali: " + kalan);
    }

    private static boolean komutCalisiyor(String komut) {
        try {
            Process p = new ProcessBuilder(komut, "--version").redirectErrorStream(true).start();
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void aciklanabilirBoyut_bosGzipSifirDoner() throws Exception {
        Path gz = tempDir.resolve("bos.sql.gz");
        try (var out = new GZIPOutputStream(Files.newOutputStream(gz))) {
            out.flush();
        }

        long acik = ReflectionTestUtils.invokeMethod(backupService, "aciklanabilirBoyut", gz);

        assertEquals(0L, acik);
    }

    @Test
    void aciklanabilirBoyut_doluGzipAcilmisBoyutuDoner() throws Exception {
        String sql = "CREATE TABLE test (id int);\n";
        Path gz = tempDir.resolve("dolu.sql.gz");
        try (var out = new GZIPOutputStream(Files.newOutputStream(gz))) {
            out.write(sql.getBytes(StandardCharsets.UTF_8));
        }

        long acik = ReflectionTestUtils.invokeMethod(backupService, "aciklanabilirBoyut", gz);

        assertEquals(sql.getBytes(StandardCharsets.UTF_8).length, acik);
        assertTrue(acik < Files.size(gz) + 64, "Gzip basligi eklenmis olmali");
    }

    @Test
    void restoreTatbikatiGecerliGzipSqlDokumunuDogrular() throws Exception {
        String dosya = "raspelerp_DAILY_20261219_030000.sql.gz";
        String sql = "-- PostgreSQL database dump\nCREATE SCHEMA sistem;\nCREATE TABLE test (id int);\nCOPY test FROM stdin;\n";
        try (var out = new GZIPOutputStream(Files.newOutputStream(tempDir.resolve(dosya)))) {
            out.write(sql.getBytes(StandardCharsets.UTF_8));
        }
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        Map<String, Object> sonuc = backupService.restoreTatbikati(null);

        assertEquals("BASARILI", sonuc.get("durum"));
        assertEquals(dosya, sonuc.get("filename"));
        assertEquals(true, sonuc.get("dryRun"));
        assertEquals(2L, sonuc.get("tabloIfadesi"));
        assertTrue(((Number) sonuc.get("acikBoyut")).longValue() > 0);
        assertEquals(1.0, registry.counter("raspel.yedek.islem", "tur", "TATBIKAT", "sonuc", "basarili").count());
        assertTrue(registry.get("raspel.yedek.tatbikat.son").gauge().value() > 0);
    }

    @Test
    void restoreTatbikatiBozukYedekteBasarisizDoner() throws Exception {
        Files.write(tempDir.resolve("raspelerp_DAILY_20261219_030001.sql.gz"), "bozuk".getBytes());
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ReflectionTestUtils.setField(backupService, "meterRegistry", registry);

        Map<String, Object> sonuc = backupService.restoreTatbikati("raspelerp_DAILY_20261219_030001.sql.gz");

        assertEquals("BASARISIZ", sonuc.get("durum"));
        assertNotNull(sonuc.get("hata"));
        assertEquals(1.0, registry.counter("raspel.yedek.islem", "tur", "TATBIKAT", "sonuc", "hata").count());
    }

    @Test
    void restoreTatbikatiYedekYoksaBasarisizDoner() {
        Map<String, Object> sonuc = backupService.restoreTatbikati(null);
        assertEquals("BASARISIZ", sonuc.get("durum"));
        assertTrue(String.valueOf(sonuc.get("hata")).contains("bulunamadı"));
    }
}