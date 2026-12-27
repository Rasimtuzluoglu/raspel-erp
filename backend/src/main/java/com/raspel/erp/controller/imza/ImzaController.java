package com.raspel.erp.controller.imza;

import com.raspel.erp.service.imza.ImzaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Dijital İmza", description = "Dijital imza zarfları: oluşturma, gönderim, iptal ve durum takibi")
@RestController
@RequestMapping("/api/imzalar")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_READ')")
public class ImzaController {

    private final ImzaService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Dijital imza KPI özeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(service.ozet(sirket(r)));
    }

    @GetMapping("/zarflar")
    @Operation(summary = "Filtreli ve sayfalı imza zarfları")
    public ResponseEntity<Map<String, Object>> zarflar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.zarflar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/zarflar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_WRITE')")
    @Operation(summary = "İmza zarfı oluştur")
    public ResponseEntity<Map<String, Object>> zarfOlustur(HttpServletRequest r,
                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.zarfOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/zarflar/{id}")
    @Operation(summary = "İmza zarfı detayı")
    public ResponseEntity<Map<String, Object>> zarfDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.zarfDetay(sirket(r), kullanici(r), id));
    }

    @PutMapping("/zarflar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_WRITE')")
    @Operation(summary = "Taslak imza zarfını güncelle")
    public ResponseEntity<Map<String, Object>> zarfGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.zarfGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/zarflar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_WRITE')")
    @Operation(summary = "Taslak imza zarfını sil")
    public ResponseEntity<Map<String, Object>> zarfSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.zarfSil(sirket(r), kullanici(r), id));
    }

    @PostMapping("/zarflar/{id}/gonder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_WRITE')")
    @Operation(summary = "İmza zarfını gönder")
    public ResponseEntity<Map<String, Object>> zarfGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.zarfGonder(sirket(r), kullanici(r), id));
    }

    @PostMapping("/zarflar/{id}/iptal")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'IMZA_WRITE')")
    @Operation(summary = "İmza zarfını iptal et")
    public ResponseEntity<Map<String, Object>> zarfIptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.zarfIptal(sirket(r), kullanici(r), id));
    }
}
