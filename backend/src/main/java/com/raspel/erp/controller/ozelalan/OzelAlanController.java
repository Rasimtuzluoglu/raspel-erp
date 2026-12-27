package com.raspel.erp.controller.ozelalan;

import com.raspel.erp.service.ozelalan.OzelAlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Ozel Alanlar", description = "Ozel alan tanimlari, kayit degerleri ve form duzeni")
@RestController
@RequestMapping("/api/ozel-alanlar")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_READ')")
public class OzelAlanController {

    private final OzelAlanService ozelAlanService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/varlik-turleri")
    @Operation(summary = "Desteklenen varlik turleri")
    public ResponseEntity<List<Map<String, Object>>> varlikTurleri() {
        return ResponseEntity.ok(ozelAlanService.varlikTurleri());
    }

    @GetMapping("/ozet")
    @Operation(summary = "Ozel alan KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(ozelAlanService.ozet(sirket(r)));
    }

    @GetMapping("/alanlar")
    @Operation(summary = "Alan tanimlari listesi")
    public ResponseEntity<List<Map<String, Object>>> alanlar(
            HttpServletRequest r,
            @RequestParam(required = false) String varlikTuru,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean aktif) {
        return ResponseEntity.ok(ozelAlanService.alanlar(sirket(r), varlikTuru, q, aktif));
    }

    @PostMapping("/alanlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Yeni alan tanimi olustur")
    public ResponseEntity<Map<String, Object>> alanOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozelAlanService.alanOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/alanlar/{id}")
    @Operation(summary = "Alan tanimi detayi")
    public ResponseEntity<Map<String, Object>> alanDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(ozelAlanService.alanDetay(sirket(r), id));
    }

    @PutMapping("/alanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Alan tanimi guncelle")
    public ResponseEntity<Map<String, Object>> alanGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozelAlanService.alanGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/alanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Alan tanimi sil")
    public ResponseEntity<Map<String, Object>> alanSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(ozelAlanService.alanSil(sirket(r), id));
    }

    @GetMapping("/degerler")
    @Operation(summary = "Kayit ozel alan degerleri")
    public ResponseEntity<Map<String, Object>> degerlerGet(
            HttpServletRequest r,
            @RequestParam(required = false) String varlikTuru,
            @RequestParam(required = false) String kayitId) {
        return ResponseEntity.ok(ozelAlanService.degerlerGet(sirket(r), varlikTuru, kayitId));
    }

    @PutMapping("/degerler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Kayit ozel alan degerlerini kaydet")
    public ResponseEntity<Map<String, Object>> degerlerKaydet(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozelAlanService.degerlerKaydet(sirket(r), kullanici(r), body));
    }

    @GetMapping("/form-duzeni")
    @Operation(summary = "Varlik turu form duzeni")
    public ResponseEntity<Map<String, Object>> formDuzeniGet(HttpServletRequest r,
                                                             @RequestParam(required = false) String varlikTuru) {
        return ResponseEntity.ok(ozelAlanService.formDuzeniGet(sirket(r), varlikTuru));
    }

    @PutMapping("/form-duzeni")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Varlik turu form duzenini kaydet")
    public ResponseEntity<Map<String, Object>> formDuzeniKaydet(HttpServletRequest r,
                                                                @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozelAlanService.formDuzeniKaydet(sirket(r), kullanici(r), body));
    }

    @DeleteMapping("/form-duzeni")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZEL_ALAN_WRITE')")
    @Operation(summary = "Varlik turu form duzenini sil")
    public ResponseEntity<Map<String, Object>> formDuzeniSil(HttpServletRequest r,
                                                             @RequestParam(required = false) String varlikTuru) {
        return ResponseEntity.ok(ozelAlanService.formDuzeniSil(sirket(r), varlikTuru));
    }
}
