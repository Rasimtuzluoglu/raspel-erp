package com.raspel.erp.controller.voip;

import com.raspel.erp.service.voip.VoipService;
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

@Tag(name = "VoIP/CTI", description = "Saglayici ayari, tikla-ara, gelen arama webhook'u ve cagri kayitlari")
@RestController
@RequestMapping("/api/voip")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'VOIP_READ')")
public class VoipController {

    private final VoipService voipService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---------------------------------------------------------------- ayar / ozet

    @GetMapping("/ayar")
    @Operation(summary = "VoIP saglayici ayari")
    public ResponseEntity<Map<String, Object>> ayar(HttpServletRequest r) {
        return ResponseEntity.ok(voipService.ayarGet(sirket(r)));
    }

    @PutMapping("/ayar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'VOIP_WRITE')")
    @Operation(summary = "VoIP saglayici ayarini kaydet")
    public ResponseEntity<Map<String, Object>> ayarKaydet(HttpServletRequest r,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(voipService.ayarKaydet(sirket(r), kullanici(r), body));
    }

    @GetMapping("/ozet")
    @Operation(summary = "VoIP cagri KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(voipService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- tikla-ara / cagrilar

    @PostMapping("/aramalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'VOIP_WRITE')")
    @Operation(summary = "Tikla-ara ile arama baslat")
    public ResponseEntity<Map<String, Object>> aramaBaslat(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(voipService.aramaBaslat(sirket(r), kullanici(r), body));
    }

    @GetMapping("/gelen-bekleyen")
    @Operation(summary = "Bekleyen gelen aramalar")
    public ResponseEntity<List<Map<String, Object>>> gelenBekleyen(HttpServletRequest r) {
        return ResponseEntity.ok(voipService.gelenBekleyen(sirket(r)));
    }

    @GetMapping("/aramalar")
    @Operation(summary = "Filtreli ve sayfali cagri kayitlari")
    public ResponseEntity<Page<Map<String, Object>>> aramalar(
            HttpServletRequest r,
            @RequestParam(required = false) String yon,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tarihBaslangic,
            @RequestParam(required = false) String tarihBitis,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(voipService.aramalar(sirket(r), yon, durum, q,
                tarihBaslangic, tarihBitis, sayfa, boyut));
    }

    @GetMapping("/aramalar/{id}")
    @Operation(summary = "Cagri detayi ve olaylari")
    public ResponseEntity<Map<String, Object>> aramaDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(voipService.aramaDetay(sirket(r), id));
    }

    @PatchMapping("/aramalar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'VOIP_WRITE')")
    @Operation(summary = "Cagri durum gecisi")
    public ResponseEntity<Map<String, Object>> aramaDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(voipService.aramaDurum(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/aramalar/{id}/not")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'VOIP_WRITE')")
    @Operation(summary = "Cagri notu / kayit URL guncelle")
    public ResponseEntity<Map<String, Object>> aramaNot(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(voipService.aramaNot(sirket(r), id, body));
    }

    // ---------------------------------------------------------------- webhook (public)

    @PostMapping("/webhook/{anahtar}")
    @PreAuthorize("permitAll()")
    @Operation(summary = "VoIP saglayici gelen arama webhook'u")
    public ResponseEntity<Map<String, Object>> webhook(@PathVariable String anahtar,
                                                       @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(voipService.webhook(anahtar, body));
    }

    // ---------------------------------------------------------------- kullanicilar / cariler

    @GetMapping("/kullanicilar")
    @Operation(summary = "Cagri atamasi icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(voipService.kullanicilar(sirket(r)));
    }

    @GetMapping("/cariler")
    @Operation(summary = "Cagri eslestirme icin cari arama")
    public ResponseEntity<List<Map<String, Object>>> cariler(
            HttpServletRequest r, @RequestParam(required = false) String q) {
        return ResponseEntity.ok(voipService.cariler(sirket(r), q));
    }
}
