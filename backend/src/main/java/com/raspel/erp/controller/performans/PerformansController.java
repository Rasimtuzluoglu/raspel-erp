package com.raspel.erp.controller.performans;

import com.raspel.erp.service.performans.PerformansService;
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

@Tag(name = "Performans Degerlendirme", description = "Sablonlar, donemler, degerlendirmeler ve hedefler")
@RestController
@RequestMapping("/api/performans")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_READ')")
public class PerformansController {

    private final PerformansService performansService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Performans KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(performansService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- sablonlar

    @GetMapping("/sablonlar")
    @Operation(summary = "Filtreli ve sayfali sablon listesi")
    public ResponseEntity<Page<Map<String, Object>>> sablonlar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(performansService.sablonlar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/sablonlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Yeni sablon olustur")
    public ResponseEntity<Map<String, Object>> sablonOlustur(HttpServletRequest r,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.sablonOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/sablonlar/{id}")
    @Operation(summary = "Sablon detayi ve kriterleri")
    public ResponseEntity<Map<String, Object>> sablonDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.sablonDetay(sirket(r), id));
    }

    @PutMapping("/sablonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Sablon guncelle")
    public ResponseEntity<Map<String, Object>> sablonGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.sablonGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/sablonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Sablon sil")
    public ResponseEntity<Map<String, Object>> sablonSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.sablonSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- donemler

    @GetMapping("/donemler")
    @Operation(summary = "Filtreli ve sayfali donem listesi")
    public ResponseEntity<Page<Map<String, Object>>> donemler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(performansService.donemler(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/donemler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Yeni donem olustur")
    public ResponseEntity<Map<String, Object>> donemOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.donemOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/donemler/{id}")
    @Operation(summary = "Donem detayi ve degerlendirmeleri")
    public ResponseEntity<Map<String, Object>> donemDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.donemDetay(sirket(r), id));
    }

    @PutMapping("/donemler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Donem guncelle")
    public ResponseEntity<Map<String, Object>> donemGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.donemGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/donemler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Donem durum gecisi")
    public ResponseEntity<Map<String, Object>> donemDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.donemDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/donemler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Donem sil")
    public ResponseEntity<Map<String, Object>> donemSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.donemSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- degerlendirmeler

    @PostMapping("/donemler/{id}/degerlendirmeler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Degerlendirme olustur")
    public ResponseEntity<Map<String, Object>> degerlendirmeOlustur(HttpServletRequest r, @PathVariable Long id,
                                                                    @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.degerlendirmeOlustur(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/degerlendirmeler/{id}")
    @Operation(summary = "Degerlendirme detayi ve kriter puanlari")
    public ResponseEntity<Map<String, Object>> degerlendirmeDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.degerlendirmeDetay(sirket(r), id));
    }

    @PutMapping("/degerlendirmeler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Degerlendirme guncelle")
    public ResponseEntity<Map<String, Object>> degerlendirmeGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                     @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.degerlendirmeGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/degerlendirmeler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Degerlendirme durum gecisi")
    public ResponseEntity<Map<String, Object>> degerlendirmeDurum(HttpServletRequest r, @PathVariable Long id,
                                                                  @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.degerlendirmeDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/degerlendirmeler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Degerlendirme sil")
    public ResponseEntity<Map<String, Object>> degerlendirmeSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.degerlendirmeSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- hedefler

    @GetMapping("/hedefler")
    @Operation(summary = "Filtreli ve sayfali hedef listesi")
    public ResponseEntity<Page<Map<String, Object>>> hedefler(
            HttpServletRequest r,
            @RequestParam(required = false) Long personelId,
            @RequestParam(required = false) Long donemId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(performansService.hedefler(sirket(r), personelId, donemId, durum, q, sayfa, boyut));
    }

    @PostMapping("/hedefler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Yeni hedef olustur")
    public ResponseEntity<Map<String, Object>> hedefOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.hedefOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/hedefler/{id}")
    @Operation(summary = "Hedef detayi")
    public ResponseEntity<Map<String, Object>> hedefDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.hedefDetay(sirket(r), id));
    }

    @PutMapping("/hedefler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Hedef guncelle")
    public ResponseEntity<Map<String, Object>> hedefGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.hedefGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/hedefler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Hedef durum gecisi")
    public ResponseEntity<Map<String, Object>> hedefDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(performansService.hedefDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/hedefler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PERFORMANS_WRITE')")
    @Operation(summary = "Hedef sil")
    public ResponseEntity<Map<String, Object>> hedefSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(performansService.hedefSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- secim listeleri

    @GetMapping("/personeller")
    @Operation(summary = "Personel secimi icin aktif personel listesi")
    public ResponseEntity<List<Map<String, Object>>> personeller(HttpServletRequest r,
                                                                 @RequestParam(required = false) String q) {
        return ResponseEntity.ok(performansService.personeller(sirket(r), q));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Degerlendiren secimi icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(performansService.kullanicilar(sirket(r)));
    }
}
