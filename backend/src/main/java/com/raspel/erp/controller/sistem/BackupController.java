package com.raspel.erp.controller.sistem;

import com.raspel.erp.service.sistem.BackupService;
import com.raspel.erp.service.sistem.KullaniciService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;

@Tag(name = "Yedekler", description = "Veritabanı yedekleme API (yalnızca ADMIN)")
@RestController
@RequestMapping("/api/backups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    // REDTEAM H-1: Bu controller'daki TÜM uçlar veritabanının tamamını etkiler.
    // Yedek = tek DB dump'u olduğu için İÇİNDE TÜM ŞİRKETLERİN VERİSİ vardır.
    // Sınıf seviyesindeki @PreAuthorize("hasRole('ADMIN')") yalnızca ŞİRKET BAŞINA
    // ADMIN rolünü kontrol ediyordu. Testte kanıtlandı: "ZZTEST Sirket B"nin
    // ADMIN'i, "RasPel Test" dahil TÜM şirketlerin yedeklerini listeleyip
    // indirebiliyordu. Guard her uçta tekrar çağrılır (klasör düzeyinde değil).
    private final BackupService backupService;
    private final KullaniciService kullaniciService;

    @PostMapping("/manual")
    @Operation(summary = "Manuel yedek al", description = "Veritabanının manuel yedeğini alır")
    public ResponseEntity<Map<String, Object>> manualBackup(@RequestParam(defaultValue = "DAILY") String type) {
        kullaniciService.platformYoneticisiGerekir("manuel yedek alma");
        String filename = backupService.manualBackup(type);
        return ResponseEntity.ok(Map.of(
                "message", "Yedekleme başarıyla tamamlandı",
                "filename", filename,
                "type", type
        ));
    }

    @GetMapping
    @Operation(summary = "Yedek listesini getir", description = "Mevcut tüm yedek dosyalarını listeler")
    public ResponseEntity<List<Map<String, Object>>> listBackups() {
        kullaniciService.platformYoneticisiGerekir("yedek listeleme");
        return ResponseEntity.ok(backupService.listBackups());
    }

    @GetMapping("/download/{filename:.+}")
    @Operation(summary = "Yedek dosyasını indir", description = "Belirtilen yedek dosyasını indirir")
    public ResponseEntity<byte[]> downloadBackup(@PathVariable String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek indirme");
        byte[] data = backupService.downloadBackup(filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }

    @DeleteMapping("/{filename:.+}")
    @Operation(summary = "Yedek dosyasını sil", description = "Belirtilen yedek dosyasını siler")
    public ResponseEntity<Void> deleteBackup(@PathVariable String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek silme");
        backupService.deleteBackup(filename);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/restore/{filename:.+}")
    @Operation(summary = "Yedekten geri yükle", description = "Belirtilen yedek dosyasını geri yükler (dikkat: mevcut verilerin üzerine yazar). Şifre ile yeniden kimlik doğrulaması zorunludur.")
    public ResponseEntity<Map<String, Object>> restoreBackup(@PathVariable String filename,
                                                             @RequestBody Map<String, String> body,
                                                             HttpServletRequest request) {
        kullaniciService.platformYoneticisiGerekir("yedekten geri yukleme");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        kullaniciService.sifreDogrula(kullaniciId, body == null ? null : body.get("sifre"));
        backupService.restoreBackup(filename);
        return ResponseEntity.ok(Map.of(
                "message", "Geri yükleme tamamlandı",
                "filename", filename
        ));
    }

    @GetMapping("/schedule")
    @Operation(summary = "Yedekleme zamanlamasını getir", description = "Otomatik yedekleme zamanlamasını döndürür")
    public ResponseEntity<Map<String, Object>> getSchedule() {
        kullaniciService.platformYoneticisiGerekir("yedekleme zamanlamasını görüntüleme");
        return ResponseEntity.ok(backupService.getSchedule());
    }

    @PostMapping("/tatbikat")
    @Operation(summary = "Yedek geri yükleme tatbikatı (dry-run)", description = "Son veya belirtilen yedeği açar, gzip bütünlüğünü ve SQL dökümü içeriğini canlı veritabanına dokunmadan doğrular")
    public ResponseEntity<Map<String, Object>> restoreTatbikati(
            @RequestParam(required = false) String filename) {
        kullaniciService.platformYoneticisiGerekir("yedek geri yükleme tatbikatı");
        return ResponseEntity.ok(backupService.restoreTatbikati(filename));
    }

    @GetMapping("/dogrula")
    @Operation(summary = "Yedek doğrula", description = "Son yedeğin varlığını, bütünlüğünü ve güncelliğini kontrol eder")
    public ResponseEntity<Map<String, Object>> dogrula() {
        kullaniciService.platformYoneticisiGerekir("yedek doğrulama");
        return ResponseEntity.ok(backupService.yedekDogrula());
    }

    @GetMapping("/cloud-config")
    @Operation(summary = "Bulut yedekleme yapılandırması", description = "Bulut sağlayıcı (AWS S3, Google Drive, Dropbox) yapılandırma ve durumunu getirir")
    public ResponseEntity<Map<String, Object>> getCloudConfig() {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme yapılandırmasını görüntüleme");
        return ResponseEntity.ok(backupService.getCloudConfig());
    }

    @PostMapping("/cloud-config")
    @Operation(summary = "Bulut yedekleme yapılandırmasını kaydet", description = "Bulut sağlayıcı ayarlarını günceller")
    public ResponseEntity<Map<String, Object>> saveCloudConfig(@RequestBody Map<String, Object> config) {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme yapilandirmasi");
        return ResponseEntity.ok(backupService.saveCloudConfig(config));
    }

    @PostMapping("/cloud-sync")
    @Operation(summary = "Bulut senkronizasyonunu başlat", description = "Yedekleri şifrelenmiş olarak bulut deposuna aktarır")
    public ResponseEntity<Map<String, Object>> syncToCloud(@RequestParam(required = false) String filename) {
        kullaniciService.platformYoneticisiGerekir("bulut yedekleme");
        return ResponseEntity.ok(backupService.syncToCloud(filename));
    }
}
