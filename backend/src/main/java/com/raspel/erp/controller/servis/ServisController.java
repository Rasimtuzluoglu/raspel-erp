package com.raspel.erp.controller.servis;

import com.raspel.erp.service.servis.ServisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Teknik Servis", description = "Teknik servis is emirleri, SLA takibi, kalemler ve olay gecmisi")
@RestController
@RequestMapping("/api/servis")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_READ')")
public class ServisController {

    private final ServisService servisService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Servis KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(servisService.ozet(sirket(r)));
    }

    @GetMapping("/is-emirleri")
    @Operation(summary = "Filtreli ve sayfali is emirleri")
    public ResponseEntity<Page<Map<String, Object>>> isEmirleri(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String oncelik,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long atananId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(servisService.isEmirleri(sirket(r), durum, oncelik, q, atananId, sayfa, boyut));
    }

    @PostMapping("/is-emirleri")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_WRITE')")
    @Operation(summary = "Yeni is emri olustur")
    public ResponseEntity<Map<String, Object>> olustur(HttpServletRequest r,
                                                       @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(servisService.olustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/is-emirleri/{id}")
    @Operation(summary = "Is emri detayi, kalemleri ve olaylari")
    public ResponseEntity<Map<String, Object>> detay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(servisService.detay(sirket(r), id));
    }

    @PutMapping("/is-emirleri/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_WRITE')")
    @Operation(summary = "Is emrini guncelle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(servisService.guncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/is-emirleri/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_WRITE')")
    @Operation(summary = "Is emri durum gecisi")
    public ResponseEntity<Map<String, Object>> durum(HttpServletRequest r, @PathVariable Long id,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(servisService.durumDegistir(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/is-emirleri/{id}/kalemler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_WRITE')")
    @Operation(summary = "Is emrine kalem ekle")
    public ResponseEntity<Map<String, Object>> kalemEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(servisService.kalemEkle(sirket(r), id, body));
    }

    @DeleteMapping("/is-emirleri/{id}/kalemler/{kalemId}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SERVIS_WRITE')")
    @Operation(summary = "Is emrinden kalem sil")
    public ResponseEntity<Map<String, Object>> kalemSil(HttpServletRequest r, @PathVariable Long id,
                                                        @PathVariable Long kalemId) {
        return ResponseEntity.ok(servisService.kalemSil(sirket(r), id, kalemId));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(servisService.kullanicilar(sirket(r)));
    }
}
