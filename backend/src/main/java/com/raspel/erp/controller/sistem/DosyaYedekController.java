package com.raspel.erp.controller.sistem;

import com.raspel.erp.service.sistem.DosyaYedekService;
import com.raspel.erp.service.sistem.KullaniciService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * rclone tabanli bulut dosya yedegi yonetimi.
 *
 * <p>Dosya deposu tum sirketler icin ortak oldugundan bu islem platform
 * yoneticisi olan ADMIN kullanicilarina aciktir. Arayuzu gizlemek yeterli
 * degildir; her uc hem rol hem platform yoneticisi kontrolu yapar.
 */
@Tag(name = "Dosya Yedegi", description = "Bulut dosya yedegi yapilandirma ve calistirma (yalnizca ADMIN)")
@RestController
@RequestMapping("/api/backups/dosya-yedek")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DosyaYedekController {

    private final DosyaYedekService dosyaYedekService;
    private final KullaniciService kullaniciService;

    @GetMapping
    @Operation(summary = "Dosya yedegi ayarlarini ve son durumu getir")
    public ResponseEntity<Map<String, Object>> ayarlar() {
        kullaniciService.platformYoneticisiGerekir("bulut dosya yedegi ayarlarini goruntuleme");
        return ResponseEntity.ok(dosyaYedekService.getConfig());
    }

    @PostMapping
    @Operation(summary = "Dosya yedegi ayarlarini kaydet")
    public ResponseEntity<Map<String, Object>> kaydet(HttpServletRequest request,
                                                      @RequestBody Map<String, Object> body) {
        kullaniciService.platformYoneticisiGerekir("bulut dosya yedegi ayarlarini kaydetme");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(dosyaYedekService.saveConfig(kullaniciId, body));
    }

    @PostMapping("/test")
    @Operation(summary = "Bulut baglantisini ve yazma iznini test et")
    public ResponseEntity<Map<String, Object>> test(HttpServletRequest request,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        kullaniciService.platformYoneticisiGerekir("bulut dosya yedegi baglanti testi");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(dosyaYedekService.testConnection(kullaniciId, body));
    }

    @PostMapping("/run")
    @Operation(summary = "Bulut dosya yedegini arka planda baslat")
    public ResponseEntity<Map<String, Object>> calistir(HttpServletRequest request) {
        kullaniciService.platformYoneticisiGerekir("bulut dosya yedegi baslatma");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(dosyaYedekService.manualRun(kullaniciId));
    }
}
