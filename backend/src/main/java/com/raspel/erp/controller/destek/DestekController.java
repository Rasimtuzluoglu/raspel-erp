package com.raspel.erp.controller.destek;

import com.raspel.erp.service.destek.DestekSlaService;
import com.raspel.erp.service.destek.DestekTalepService;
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

@Tag(name = "Yardim Masasi", description = "Destek talepleri, SLA politikasi, hazir yanitlar ve public portal")
@RestController
@RequestMapping("/api/destek")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_READ')")
public class DestekController {

    private final DestekTalepService talepService;
    private final DestekSlaService slaService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Destek KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(talepService.ozet(sirket(r), kullanici(r)));
    }

    @GetMapping("/talepler")
    @Operation(summary = "Filtreli ve sayfali destek talepleri")
    public ResponseEntity<Page<Map<String, Object>>> talepler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String oncelik,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long atananId,
            @RequestParam(required = false) Boolean gecikmis,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(talepService.talepler(sirket(r), durum, oncelik, q, atananId, gecikmis, sayfa, boyut));
    }

    @PostMapping("/talepler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "Yeni destek talebi olustur")
    public ResponseEntity<Map<String, Object>> olustur(HttpServletRequest r,
                                                       @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(talepService.olustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/talepler/{id}")
    @Operation(summary = "Destek talebi detayi ve mesajlari")
    public ResponseEntity<Map<String, Object>> detay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(talepService.detay(sirket(r), id));
    }

    @PatchMapping("/talepler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "Destek talebini kismen guncelle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(talepService.guncelle(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/talepler/{id}/mesaj")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "Talebe ajan mesaji veya ic not ekle")
    public ResponseEntity<Map<String, Object>> mesajEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(talepService.mesajEkle(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(talepService.kullanicilar(sirket(r)));
    }

    @GetMapping("/sla")
    @Operation(summary = "SLA politikalari")
    public ResponseEntity<List<Map<String, Object>>> sla(HttpServletRequest r) {
        return ResponseEntity.ok(slaService.slaListe(sirket(r)));
    }

    @PutMapping("/sla")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "SLA politikalarini guncelle")
    public ResponseEntity<List<Map<String, Object>>> slaGuncelle(HttpServletRequest r,
                                                                 @RequestBody List<Map<String, Object>> body) {
        return ResponseEntity.ok(slaService.slaGuncelle(sirket(r), body));
    }

    @GetMapping("/hazir-yanitlar")
    @Operation(summary = "Hazir yanitlar")
    public ResponseEntity<List<Map<String, Object>>> hazirYanitlar(HttpServletRequest r) {
        return ResponseEntity.ok(talepService.hazirYanitlar(sirket(r)));
    }

    @PostMapping("/hazir-yanitlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "Hazir yanit ekle")
    public ResponseEntity<Map<String, Object>> hazirYanitEkle(HttpServletRequest r,
                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(talepService.hazirYanitEkle(sirket(r), body));
    }

    @DeleteMapping("/hazir-yanitlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'DESTEK_WRITE')")
    @Operation(summary = "Hazir yanit sil")
    public ResponseEntity<Void> hazirYanitSil(HttpServletRequest r, @PathVariable Long id) {
        talepService.hazirYanitSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }
}
