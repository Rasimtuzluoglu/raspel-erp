package com.raspel.erp.controller.kalite;

import com.raspel.erp.service.kalite.KaliteService;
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

@Tag(name = "Kalite Yonetimi", description = "Kontrol planlari, kontrol kayitlari ve NCR takibi")
@RestController
@RequestMapping("/api/kalite")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_READ')")
public class KaliteController {

    private final KaliteService kaliteService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Kalite KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(kaliteService.ozet(sirket(r)));
    }

    @GetMapping("/planlar")
    @Operation(summary = "Filtreli ve sayfali kontrol planlari")
    public ResponseEntity<Page<Map<String, Object>>> planlar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(kaliteService.planlar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/planlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Yeni kontrol plani olustur")
    public ResponseEntity<Map<String, Object>> planOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.planOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/planlar/{id}")
    @Operation(summary = "Kontrol plani detayi ve noktalari")
    public ResponseEntity<Map<String, Object>> planDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(kaliteService.planDetay(sirket(r), id));
    }

    @PutMapping("/planlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Kontrol planini guncelle")
    public ResponseEntity<Map<String, Object>> planGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.planGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/planlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Kontrol plani sil")
    public ResponseEntity<Map<String, Object>> planSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(kaliteService.planSil(sirket(r), id));
    }

    @GetMapping("/kayitlar")
    @Operation(summary = "Filtreli ve sayfali kontrol kayitlari")
    public ResponseEntity<Page<Map<String, Object>>> kayitlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long planId,
            @RequestParam(required = false) String sonuc,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(kaliteService.kayitlar(sirket(r), planId, sonuc, sayfa, boyut));
    }

    @PostMapping("/kayitlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Kontrol kaydi olustur")
    public ResponseEntity<Map<String, Object>> kayitOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.kayitOlustur(sirket(r), kullanici(r), body));
    }

    @DeleteMapping("/kayitlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Kontrol kaydi sil")
    public ResponseEntity<Map<String, Object>> kayitSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(kaliteService.kayitSil(sirket(r), id));
    }

    @GetMapping("/ncr")
    @Operation(summary = "Filtreli ve sayfali NCR listesi")
    public ResponseEntity<Page<Map<String, Object>>> ncrListe(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(kaliteService.ncrListe(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/ncr")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "Yeni NCR olustur")
    public ResponseEntity<Map<String, Object>> ncrOlustur(HttpServletRequest r,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.ncrOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/ncr/{id}")
    @Operation(summary = "NCR detayi")
    public ResponseEntity<Map<String, Object>> ncrDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(kaliteService.ncrDetay(sirket(r), id));
    }

    @PutMapping("/ncr/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "NCR guncelle")
    public ResponseEntity<Map<String, Object>> ncrGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.ncrGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/ncr/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'KALITE_WRITE')")
    @Operation(summary = "NCR durum gecisi")
    public ResponseEntity<Map<String, Object>> ncrDurum(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(kaliteService.ncrDurumDegistir(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(kaliteService.kullanicilar(sirket(r)));
    }
}
