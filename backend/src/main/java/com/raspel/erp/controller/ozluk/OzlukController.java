package com.raspel.erp.controller.ozluk;

import com.raspel.erp.service.ozluk.OzlukService;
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

@Tag(name = "Calisan Ozluk Dosyasi", description = "Ozluk dosyalari, belgeler, gorevler ve ayrilik")
@RestController
@RequestMapping("/api/ozluk")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_READ')")
public class OzlukController {

    private final OzlukService ozlukService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Ozluk KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(ozlukService.ozet(sirket(r)));
    }

    @GetMapping("/dosyalar")
    @Operation(summary = "Filtreli ve sayfali ozluk dosyalari")
    public ResponseEntity<Page<Map<String, Object>>> dosyalar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(ozlukService.dosyalar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/dosyalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Yeni ozluk dosyasi olustur")
    public ResponseEntity<Map<String, Object>> dosyaOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.dosyaOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/dosyalar/{id}")
    @Operation(summary = "Ozluk dosyasi detayi")
    public ResponseEntity<Map<String, Object>> dosyaDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(ozlukService.dosyaDetay(sirket(r), id));
    }

    @PutMapping("/dosyalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Ozluk dosyasi guncelle")
    public ResponseEntity<Map<String, Object>> dosyaGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.dosyaGuncelle(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- belgeler

    @PostMapping("/dosyalar/{id}/belgeler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Dosyaya belge ekle")
    public ResponseEntity<Map<String, Object>> belgeEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.belgeEkle(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/belgeler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Belge guncelle")
    public ResponseEntity<Map<String, Object>> belgeGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.belgeGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/belgeler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Belge sil")
    public ResponseEntity<Map<String, Object>> belgeSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(ozlukService.belgeSil(sirket(r), kullanici(r), id));
    }

    // ---------------------------------------------------------------- gorevler

    @PostMapping("/dosyalar/{id}/gorevler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Dosyaya gorev ekle")
    public ResponseEntity<Map<String, Object>> gorevEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.gorevEkle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/gorevler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Gorev durum gecisi")
    public ResponseEntity<Map<String, Object>> gorevDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.gorevDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/gorevler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Gorev sil")
    public ResponseEntity<Map<String, Object>> gorevSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(ozlukService.gorevSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- ayrilik

    @PostMapping("/dosyalar/{id}/ayrilik")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'OZLUK_WRITE')")
    @Operation(summary = "Ayrilik islemi (offboarding)")
    public ResponseEntity<Map<String, Object>> ayrilik(HttpServletRequest r, @PathVariable Long id,
                                                       @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(ozlukService.ayrilik(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- hatirlatmalar ve secimler

    @GetMapping("/hatirlatmalar")
    @Operation(summary = "Suresi yaklasan ve dolan belgeler")
    public ResponseEntity<Map<String, Object>> hatirlatmalar(HttpServletRequest r) {
        return ResponseEntity.ok(ozlukService.hatirlatmalar(sirket(r)));
    }

    @GetMapping("/personeller")
    @Operation(summary = "Personel secimi icin aktif personel listesi")
    public ResponseEntity<List<Map<String, Object>>> personeller(HttpServletRequest r,
                                                                 @RequestParam(required = false) String q) {
        return ResponseEntity.ok(ozlukService.personeller(sirket(r), q));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Gorev atamasi icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(ozlukService.kullanicilar(sirket(r)));
    }
}
