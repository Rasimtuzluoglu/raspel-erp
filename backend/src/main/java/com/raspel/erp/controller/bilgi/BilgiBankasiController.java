package com.raspel.erp.controller.bilgi;

import com.raspel.erp.service.bilgi.BilgiBankasiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Bilgi Bankasi", description = "Wiki makaleleri, surum gecmisi ve arama")
@RestController
@RequestMapping("/api/bilgi")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BILGI_READ')")
public class BilgiBankasiController {

    private final BilgiBankasiService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/makaleler")
    @Operation(summary = "Filtreli ve sayfali makale listesi")
    public ResponseEntity<Page<Map<String, Object>>> makaleler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.makaleler(sirket(r), durum, kategori, q, sayfa, boyut));
    }

    @GetMapping("/makaleler/{id}")
    @Operation(summary = "Makale detayi ve revizyonlari")
    public ResponseEntity<Map<String, Object>> makale(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.makaleDetay(sirket(r), id));
    }

    @PostMapping("/makaleler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BILGI_WRITE')")
    @Operation(summary = "Yeni makale olustur")
    public ResponseEntity<Map<String, Object>> olustur(HttpServletRequest r,
                                                       @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.makaleOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/makaleler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BILGI_WRITE')")
    @Operation(summary = "Makaleyi guncelle ve yeni revizyon ekle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.makaleGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/makaleler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BILGI_WRITE')")
    @Operation(summary = "Makaleyi arsivle (soft delete)")
    public ResponseEntity<Map<String, Object>> sil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.makaleSil(sirket(r), id));
    }
}
