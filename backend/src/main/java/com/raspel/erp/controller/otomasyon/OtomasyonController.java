package com.raspel.erp.controller.otomasyon;

import com.raspel.erp.service.otomasyon.OtomasyonService;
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

@Tag(name = "Otomasyon", description = "Kural motoru, olay kuyrugu, dry-run ve calisma gecmisi")
@RestController
@RequestMapping("/api/otomasyon")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_READ')")
public class OtomasyonController {

    private final OtomasyonService otomasyonService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Otomasyon KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(otomasyonService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- kurallar

    @GetMapping("/kurallar")
    @Operation(summary = "Filtreli ve sayfali kural listesi")
    public ResponseEntity<Page<Map<String, Object>>> kurallar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String varlikTuru,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(otomasyonService.kurallar(sirket(r), durum, varlikTuru, q, sayfa, boyut));
    }

    @PostMapping("/kurallar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Yeni kural olustur")
    public ResponseEntity<Map<String, Object>> kuralOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.kuralOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/kurallar/{id}")
    @Operation(summary = "Kural detayi")
    public ResponseEntity<Map<String, Object>> kuralDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(otomasyonService.kuralDetay(sirket(r), id));
    }

    @PutMapping("/kurallar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Kural guncelle")
    public ResponseEntity<Map<String, Object>> kuralGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.kuralGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/kurallar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Kural durum gecisi")
    public ResponseEntity<Map<String, Object>> kuralDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.kuralDurum(sirket(r), id, body));
    }

    @DeleteMapping("/kurallar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Kural sil")
    public ResponseEntity<Map<String, Object>> kuralSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(otomasyonService.kuralSil(sirket(r), id));
    }

    @PostMapping("/kurallar/{id}/dene")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Kural dry-run denemesi")
    public ResponseEntity<Map<String, Object>> dene(HttpServletRequest r, @PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.dene(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- olaylar

    @PostMapping("/olaylar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Olay yayinla (outbox)")
    public ResponseEntity<Map<String, Object>> olayYayinla(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.olayYayinla(sirket(r), body));
    }

    @GetMapping("/olaylar")
    @Operation(summary = "Filtreli ve sayfali olay listesi")
    public ResponseEntity<Page<Map<String, Object>>> olaylar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String varlikTuru,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(otomasyonService.olaylar(sirket(r), durum, varlikTuru, q, sayfa, boyut));
    }

    @PostMapping("/olaylar/isle")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OTOMASYON_WRITE')")
    @Operation(summary = "Bekleyen olaylari isle")
    public ResponseEntity<Map<String, Object>> olaylariIsle(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(otomasyonService.olaylariIsle(sirket(r), kullanici(r), body));
    }

    @GetMapping("/olaylar/{id}")
    @Operation(summary = "Olay detayi ve calismalari")
    public ResponseEntity<Map<String, Object>> olayDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(otomasyonService.olayDetay(sirket(r), id));
    }

    // ---------------------------------------------------------------- calismalar

    @GetMapping("/calismalar")
    @Operation(summary = "Filtreli ve sayfali calisma gecmisi")
    public ResponseEntity<Page<Map<String, Object>>> calismalar(
            HttpServletRequest r,
            @RequestParam(required = false) Long kuralId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String mod,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(otomasyonService.calismalar(sirket(r), kuralId, durum, mod, sayfa, boyut));
    }

    @GetMapping("/calismalar/{id}")
    @Operation(summary = "Calisma detayi ve loglari")
    public ResponseEntity<Map<String, Object>> calismaDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(otomasyonService.calismaDetay(sirket(r), id));
    }

    // ---------------------------------------------------------------- kullanicilar

    @GetMapping("/kullanicilar")
    @Operation(summary = "Bildirim/gorev atamasi icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(otomasyonService.kullanicilar(sirket(r)));
    }
}
