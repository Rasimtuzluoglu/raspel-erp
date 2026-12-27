package com.raspel.erp.controller.pazarlama;

import com.raspel.erp.service.pazarlama.PazarlamaService;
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

@Tag(name = "Pazarlama", description = "E-posta/SMS kampanya studyosu, segmentler, izinler ve otomasyonlar")
@RestController
@RequestMapping("/api/pazarlama")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_READ')")
public class PazarlamaController {

    private final PazarlamaService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---------------------------------------------------------------- sablonlar

    @GetMapping("/sablonlar")
    @Operation(summary = "Sablonlari listele")
    public ResponseEntity<List<Map<String, Object>>> sablonlar(HttpServletRequest r,
                                                                @RequestParam(required = false) String tur) {
        return ResponseEntity.ok(service.sablonlar(sirket(r), tur));
    }

    @PostMapping("/sablonlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Sablon olustur")
    public ResponseEntity<Map<String, Object>> sablonOlustur(HttpServletRequest r,
                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.sablonOlustur(sirket(r), body));
    }

    @PutMapping("/sablonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Sablon guncelle")
    public ResponseEntity<Map<String, Object>> sablonGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.sablonGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/sablonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Sablon sil (kullaniliyorsa pasiflestir)")
    public ResponseEntity<Map<String, Object>> sablonSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.sablonSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- segmentler

    @GetMapping("/segmentler")
    @Operation(summary = "Segmentleri listele")
    public ResponseEntity<List<Map<String, Object>>> segmentler(HttpServletRequest r) {
        return ResponseEntity.ok(service.segmentler(sirket(r)));
    }

    @PostMapping("/segmentler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Segment olustur")
    public ResponseEntity<Map<String, Object>> segmentOlustur(HttpServletRequest r,
                                                               @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.segmentOlustur(sirket(r), body));
    }

    @PutMapping("/segmentler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Segment guncelle")
    public ResponseEntity<Map<String, Object>> segmentGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.segmentGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/segmentler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Segment sil")
    public ResponseEntity<Void> segmentSil(HttpServletRequest r, @PathVariable Long id) {
        service.segmentSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/segmentler/{id}/alicilar")
    @Operation(summary = "Segment alicilari (sayfali)")
    public ResponseEntity<Page<Map<String, Object>>> segmentAlicilar(
            HttpServletRequest r, @PathVariable Long id,
            @RequestParam(required = false) String tur,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.segmentAlicilar(sirket(r), id, tur, sayfa, boyut));
    }

    // ---------------------------------------------------------------- izinler

    @GetMapping("/izinler")
    @Operation(summary = "Iletisim izinleri (sayfali)")
    public ResponseEntity<Page<Map<String, Object>>> izinler(
            HttpServletRequest r,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.izinler(sirket(r), q, sayfa, boyut));
    }

    @PutMapping("/izinler/{cariId}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Iletisim iznini guncelle")
    public ResponseEntity<Map<String, Object>> izinGuncelle(HttpServletRequest r, @PathVariable Long cariId,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.izinGuncelle(sirket(r), cariId, body));
    }

    // ---------------------------------------------------------------- kampanyalar

    @GetMapping("/kampanyalar")
    @Operation(summary = "Kampanyalari listele")
    public ResponseEntity<Page<Map<String, Object>>> kampanyalar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String tur,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.kampanyalar(sirket(r), durum, tur, sayfa, boyut));
    }

    @PostMapping("/kampanyalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Kampanya olustur")
    public ResponseEntity<Map<String, Object>> kampanyaOlustur(HttpServletRequest r,
                                                                @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.kampanyaOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/kampanyalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Kampanya guncelle")
    public ResponseEntity<Map<String, Object>> kampanyaGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.kampanyaGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/kampanyalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Kampanya sil")
    public ResponseEntity<Void> kampanyaSil(HttpServletRequest r, @PathVariable Long id) {
        service.kampanyaSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/kampanyalar/{id}")
    @Operation(summary = "Kampanya detayi ve alicilari")
    public ResponseEntity<Map<String, Object>> kampanyaDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.kampanyaDetay(sirket(r), id));
    }

    @PostMapping("/kampanyalar/{id}/iptal")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Kampanyayi iptal et")
    public ResponseEntity<Map<String, Object>> kampanyaIptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.kampanyaIptal(sirket(r), kullanici(r), id));
    }

    @PostMapping("/kampanyalar/{id}/gonder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Kampanyayi simdi gonder")
    public ResponseEntity<Map<String, Object>> kampanyaGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.kampanyaGonder(sirket(r), kullanici(r), id));
    }

    // ---------------------------------------------------------------- otomasyonlar

    @GetMapping("/otomasyonlar")
    @Operation(summary = "Otomasyonlari listele")
    public ResponseEntity<List<Map<String, Object>>> otomasyonlar(HttpServletRequest r) {
        return ResponseEntity.ok(service.otomasyonlar(sirket(r)));
    }

    @PostMapping("/otomasyonlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Otomasyon olustur")
    public ResponseEntity<Map<String, Object>> otomasyonOlustur(HttpServletRequest r,
                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.otomasyonOlustur(sirket(r), body));
    }

    @PutMapping("/otomasyonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Otomasyon guncelle")
    public ResponseEntity<Map<String, Object>> otomasyonGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                  @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.otomasyonGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/otomasyonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Otomasyon sil")
    public ResponseEntity<Void> otomasyonSil(HttpServletRequest r, @PathVariable Long id) {
        service.otomasyonSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/otomasyonlar/{id}/calistir")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_WRITE')")
    @Operation(summary = "Otomasyonu simdi calistir")
    public ResponseEntity<Map<String, Object>> otomasyonCalistir(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.otomasyonCalistir(sirket(r), kullanici(r), id));
    }

    @GetMapping("/otomasyonlar/{id}/gecmis")
    @Operation(summary = "Otomasyon calisma gecmisi")
    public ResponseEntity<Page<Map<String, Object>>> otomasyonGecmis(
            HttpServletRequest r, @PathVariable Long id,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.otomasyonGecmis(sirket(r), id, sayfa, boyut));
    }
}
