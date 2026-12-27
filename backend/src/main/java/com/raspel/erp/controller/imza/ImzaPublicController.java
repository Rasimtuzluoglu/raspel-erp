package com.raspel.erp.controller.imza;

import com.raspel.erp.service.imza.ImzaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Tokenli public imza uclari (oturum gerektirmez; tenant token'dan cozulur). */
@Tag(name = "Dijital İmza Public", description = "Tokenli belge görüntüleme, imzalama ve reddetme")
@RestController
@RequestMapping("/api/imzalar/public")
@RequiredArgsConstructor
public class ImzaPublicController {

    private final ImzaService service;

    @GetMapping("/{token}")
    @Operation(summary = "Token ile imza zarfı durumu")
    public ResponseEntity<Map<String, Object>> detay(@PathVariable String token) {
        return ResponseEntity.ok(service.publicDetay(token));
    }

    @GetMapping("/{token}/belge")
    @Operation(summary = "Token ile imzalanacak belgeyi görüntüle")
    public ResponseEntity<byte[]> belge(@PathVariable String token) {
        ImzaService.BelgeDosyasi dosya = service.publicBelge(token);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(dosya.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition cd = ContentDisposition.inline()
                .filename(dosya.dosyaAdi() != null ? dosya.dosyaAdi() : "belge", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store")
                .body(dosya.icerik());
    }

    @PostMapping("/{token}/imzala")
    @Operation(summary = "Token ile belgeyi imzala")
    public ResponseEntity<Map<String, Object>> imzala(@PathVariable String token,
                                                      @RequestBody(required = false) Map<String, Object> body,
                                                      HttpServletRequest request) {
        return ResponseEntity.ok(service.publicImzala(token, body, ip(request)));
    }

    @PostMapping("/{token}/reddet")
    @Operation(summary = "Token ile belgeyi reddet")
    public ResponseEntity<Map<String, Object>> reddet(@PathVariable String token,
                                                      @RequestBody(required = false) Map<String, Object> body,
                                                      HttpServletRequest request) {
        return ResponseEntity.ok(service.publicReddet(token, body, ip(request)));
    }

    private String ip(HttpServletRequest r) {
        String xff = r.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            String ilk = xff.split(",")[0].trim();
            if (!ilk.isEmpty()) return ilk;
        }
        return r.getRemoteAddr();
    }
}
