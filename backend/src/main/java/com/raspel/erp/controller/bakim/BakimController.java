package com.raspel.erp.controller.bakim;

import com.raspel.erp.service.bakim.BakimService;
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

@Tag(name = "Bakim Yonetimi", description = "Ekipman, bakim emirleri, kalemler ve arizalar")
@RestController
@RequestMapping("/api/bakim")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_READ')")
public class BakimController {

    private final BakimService bakimService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Bakim KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(bakimService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- ekipman

    @GetMapping("/ekipmanlar")
    @Operation(summary = "Filtreli ve sayfali ekipman listesi")
    public ResponseEntity<Page<Map<String, Object>>> ekipmanlar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(bakimService.ekipmanlar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/ekipmanlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Yeni ekipman olustur")
    public ResponseEntity<Map<String, Object>> ekipmanOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.ekipmanOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/ekipmanlar/{id}")
    @Operation(summary = "Ekipman detayi, emirleri ve arizalari")
    public ResponseEntity<Map<String, Object>> ekipmanDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(bakimService.ekipmanDetay(sirket(r), id));
    }

    @PutMapping("/ekipmanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Ekipman guncelle")
    public ResponseEntity<Map<String, Object>> ekipmanGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.ekipmanGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/ekipmanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Ekipmani hurdaya ayir")
    public ResponseEntity<Map<String, Object>> ekipmanSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(bakimService.ekipmanSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- bakim emirleri

    @GetMapping("/emirler")
    @Operation(summary = "Filtreli ve sayfali bakim emirleri")
    public ResponseEntity<Page<Map<String, Object>>> emirler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(bakimService.emirler(sirket(r), durum, tur, q, sayfa, boyut));
    }

    @PostMapping("/emirler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Yeni bakim emri olustur")
    public ResponseEntity<Map<String, Object>> emirOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.emirOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/emirler/{id}")
    @Operation(summary = "Bakim emri detayi ve kalemleri")
    public ResponseEntity<Map<String, Object>> emirDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(bakimService.emirDetay(sirket(r), id));
    }

    @PatchMapping("/emirler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Bakim emri durum gecisi")
    public ResponseEntity<Map<String, Object>> emirDurum(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.emirDurum(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/emirler/{id}/kalemler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Bakim emrine kalem ekle")
    public ResponseEntity<Map<String, Object>> kalemEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.kalemEkle(sirket(r), id, body));
    }

    @DeleteMapping("/emirler/{id}/kalemler/{kalemId}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Bakim emrinden kalem sil")
    public ResponseEntity<Map<String, Object>> kalemSil(HttpServletRequest r, @PathVariable Long id,
                                                        @PathVariable Long kalemId) {
        return ResponseEntity.ok(bakimService.kalemSil(sirket(r), id, kalemId));
    }

    // ---------------------------------------------------------------- arizalar

    @GetMapping("/arizalar")
    @Operation(summary = "Filtreli ve sayfali arizalar")
    public ResponseEntity<Page<Map<String, Object>>> arizalar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(bakimService.arizalar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/arizalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Yeni ariza kaydi olustur")
    public ResponseEntity<Map<String, Object>> arizaOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.arizaOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/arizalar/{id}")
    @Operation(summary = "Ariza detayi, ekipmani ve bagli bakim emri")
    public ResponseEntity<Map<String, Object>> arizaDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(bakimService.arizaDetay(sirket(r), id));
    }

    @PatchMapping("/arizalar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Ariza durum gecisi")
    public ResponseEntity<Map<String, Object>> arizaDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(bakimService.arizaDurum(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/arizalar/{id}/bakim-emri")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'BAKIM_WRITE')")
    @Operation(summary = "Ariza icin bakim emri olustur")
    public ResponseEntity<Map<String, Object>> arizaBakimEmri(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(bakimService.arizaBakimEmri(sirket(r), kullanici(r), id));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(bakimService.kullanicilar(sirket(r)));
    }
}
