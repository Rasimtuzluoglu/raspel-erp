package com.raspel.erp.controller.istisna;

import com.raspel.erp.service.istisna.IstisnaEskalasyonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Istisna Eskalasyon", description = "SLA eskalasyon politikasi ve seviye yonetimi")
@RestController
@RequestMapping("/api/istisna-eskalasyon-politikalari")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_ADMIN')")
public class IstisnaEskalasyonController {

    private final IstisnaEskalasyonService eskalasyonService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping
    @Operation(summary = "Eskalasyon politikalarini listele")
    public ResponseEntity<List<Map<String, Object>>> liste(HttpServletRequest r) {
        return ResponseEntity.ok(eskalasyonService.politikalar(sirket(r)));
    }

    @PostMapping
    @Operation(summary = "Eskalasyon politikasi olustur")
    public ResponseEntity<Map<String, Object>> olustur(HttpServletRequest r,
                                                       @RequestBody Map<String, Object> body) {
        Map<String, Object> kopya = body != null ? new LinkedHashMap<>(body) : new LinkedHashMap<>();
        kopya.remove("id");
        return ResponseEntity.ok(eskalasyonService.politikaKaydet(sirket(r), kullanici(r), kopya));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Eskalasyon politikasini guncelle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        Map<String, Object> kopya = body != null ? new LinkedHashMap<>(body) : new LinkedHashMap<>();
        kopya.put("id", id);
        return ResponseEntity.ok(eskalasyonService.politikaKaydet(sirket(r), kullanici(r), kopya));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eskalasyon politikasini sil")
    public ResponseEntity<Void> sil(HttpServletRequest r, @PathVariable Long id) {
        eskalasyonService.politikaSil(sirket(r), kullanici(r), id);
        return ResponseEntity.noContent().build();
    }
}
