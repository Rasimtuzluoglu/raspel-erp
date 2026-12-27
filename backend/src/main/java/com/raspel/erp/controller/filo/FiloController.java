package com.raspel.erp.controller.filo;

import com.raspel.erp.service.filo.FiloService;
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

@Tag(name = "Filo Yonetimi", description = "Araclar, suruculer, bakim, yakit, masraf, sigorta ve raporlar")
@RestController
@RequestMapping("/api/filo")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_READ')")
public class FiloController {

    private final FiloService filoService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Filo KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(filoService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- araclar

    @GetMapping("/araclar")
    @Operation(summary = "Filtreli ve sayfali arac listesi")
    public ResponseEntity<Page<Map<String, Object>>> araclar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(filoService.araclar(sirket(r), durum, tur, q, sayfa, boyut));
    }

    @PostMapping("/araclar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Yeni arac olustur")
    public ResponseEntity<Map<String, Object>> aracOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.aracOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/araclar/{id}")
    @Operation(summary = "Arac detayi, bagli kayitlari ve ozeti")
    public ResponseEntity<Map<String, Object>> aracDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.aracDetay(sirket(r), id));
    }

    @PutMapping("/araclar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Arac guncelle")
    public ResponseEntity<Map<String, Object>> aracGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.aracGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/araclar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Arac durum gecisi")
    public ResponseEntity<Map<String, Object>> aracDurum(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.aracDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/araclar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Arac sil")
    public ResponseEntity<Map<String, Object>> aracSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.aracSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- suruculer

    @GetMapping("/suruculer")
    @Operation(summary = "Surucu listesi")
    public ResponseEntity<List<Map<String, Object>>> suruculer(
            HttpServletRequest r,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean aktif) {
        return ResponseEntity.ok(filoService.suruculer(sirket(r), q, aktif));
    }

    @PostMapping("/suruculer")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Yeni surucu olustur")
    public ResponseEntity<Map<String, Object>> surucuOlustur(HttpServletRequest r,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.surucuOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/suruculer/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Surucu guncelle")
    public ResponseEntity<Map<String, Object>> surucuGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.surucuGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/suruculer/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Surucu sil")
    public ResponseEntity<Map<String, Object>> surucuSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.surucuSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- bakimlar

    @GetMapping("/bakimlar")
    @Operation(summary = "Filtreli ve sayfali bakim listesi")
    public ResponseEntity<Page<Map<String, Object>>> bakimlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long aracId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(filoService.bakimlar(sirket(r), aracId, sayfa, boyut));
    }

    @PostMapping("/bakimlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Bakim kaydi olustur")
    public ResponseEntity<Map<String, Object>> bakimOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.bakimOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/bakimlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Bakim kaydi guncelle")
    public ResponseEntity<Map<String, Object>> bakimGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.bakimGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/bakimlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Bakim kaydi sil")
    public ResponseEntity<Map<String, Object>> bakimSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.bakimSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- yakitlar

    @GetMapping("/yakitlar")
    @Operation(summary = "Filtreli ve sayfali yakit listesi")
    public ResponseEntity<Page<Map<String, Object>>> yakitlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long aracId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(filoService.yakitlar(sirket(r), aracId, sayfa, boyut));
    }

    @PostMapping("/yakitlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Yakit kaydi olustur")
    public ResponseEntity<Map<String, Object>> yakitOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.yakitOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/yakitlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Yakit kaydi guncelle")
    public ResponseEntity<Map<String, Object>> yakitGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.yakitGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/yakitlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Yakit kaydi sil")
    public ResponseEntity<Map<String, Object>> yakitSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.yakitSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- masraflar

    @GetMapping("/masraflar")
    @Operation(summary = "Filtreli ve sayfali masraf listesi")
    public ResponseEntity<Page<Map<String, Object>>> masraflar(
            HttpServletRequest r,
            @RequestParam(required = false) Long aracId,
            @RequestParam(required = false) String tur,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(filoService.masraflar(sirket(r), aracId, tur, sayfa, boyut));
    }

    @PostMapping("/masraflar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Masraf kaydi olustur")
    public ResponseEntity<Map<String, Object>> masrafOlustur(HttpServletRequest r,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.masrafOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/masraflar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Masraf kaydi guncelle")
    public ResponseEntity<Map<String, Object>> masrafGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.masrafGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/masraflar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Masraf kaydi sil")
    public ResponseEntity<Map<String, Object>> masrafSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.masrafSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- sigortalar

    @GetMapping("/sigortalar")
    @Operation(summary = "Filtreli ve sayfali sigorta listesi")
    public ResponseEntity<Page<Map<String, Object>>> sigortalar(
            HttpServletRequest r,
            @RequestParam(required = false) Long aracId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(filoService.sigortalar(sirket(r), aracId, sayfa, boyut));
    }

    @PostMapping("/sigortalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Sigorta kaydi olustur")
    public ResponseEntity<Map<String, Object>> sigortaOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.sigortaOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/sigortalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Sigorta kaydi guncelle")
    public ResponseEntity<Map<String, Object>> sigortaGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(filoService.sigortaGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/sigortalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FILO_WRITE')")
    @Operation(summary = "Sigorta kaydi sil")
    public ResponseEntity<Map<String, Object>> sigortaSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(filoService.sigortaSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- raporlar

    @GetMapping("/raporlar")
    @Operation(summary = "Filo gider, yakit tuketim ve aylik raporu")
    public ResponseEntity<Map<String, Object>> raporlar(
            HttpServletRequest r,
            @RequestParam(required = false) String baslangic,
            @RequestParam(required = false) String bitis) {
        return ResponseEntity.ok(filoService.raporlar(sirket(r), baslangic, bitis));
    }

    @GetMapping("/personeller")
    @Operation(summary = "Surucu/sorumlu secimi icin aktif personel listesi")
    public ResponseEntity<List<Map<String, Object>>> personeller(HttpServletRequest r,
                                                                 @RequestParam(required = false) String q) {
        return ResponseEntity.ok(filoService.personeller(sirket(r), q));
    }
}
