package com.raspel.erp.controller.ebelge;

import com.raspel.erp.service.ebelge.EBelgeService;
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

@Tag(name = "e-Belge", description = "e-Defter, e-SMM ve entegrator ayarlari")
@RestController
@RequestMapping("/api/e-belge")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_READ')")
public class EBelgeController {

    private final EBelgeService eBelgeService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---------------------------------------------------------------- ayar / ozet

    @GetMapping("/ayar")
    @Operation(summary = "e-Belge entegrator ayari")
    public ResponseEntity<Map<String, Object>> ayar(HttpServletRequest r) {
        return ResponseEntity.ok(eBelgeService.ayarGet(sirket(r)));
    }

    @PutMapping("/ayar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-Belge entegrator ayarini kaydet")
    public ResponseEntity<Map<String, Object>> ayarKaydet(HttpServletRequest r,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.ayarKaydet(sirket(r), kullanici(r), body));
    }

    @GetMapping("/ozet")
    @Operation(summary = "e-Belge KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(eBelgeService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- e-defter

    @GetMapping("/edefterler")
    @Operation(summary = "Filtreli ve sayfali e-Defter listesi")
    public ResponseEntity<Page<Map<String, Object>>> edefterler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) Integer donemYil,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(eBelgeService.edefterler(sirket(r), durum, donemYil, q, sayfa, boyut));
    }

    @PostMapping("/edefterler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "Yeni e-Defter olustur")
    public ResponseEntity<Map<String, Object>> edefterOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.edefterOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/edefterler/{id}")
    @Operation(summary = "e-Defter detayi")
    public ResponseEntity<Map<String, Object>> edefterDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.edefterDetay(sirket(r), id));
    }

    @PutMapping("/edefterler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-Defter guncelle")
    public ResponseEntity<Map<String, Object>> edefterGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.edefterGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/edefterler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-Defter sil")
    public ResponseEntity<Map<String, Object>> edefterSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.edefterSil(sirket(r), id));
    }

    @PostMapping("/edefterler/{id}/gonder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-Defteri entegratora gonder")
    public ResponseEntity<Map<String, Object>> edefterGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.edefterGonder(sirket(r), kullanici(r), id));
    }

    // ---------------------------------------------------------------- e-SMM

    @GetMapping("/esmmler")
    @Operation(summary = "Filtreli ve sayfali e-SMM listesi")
    public ResponseEntity<Page<Map<String, Object>>> esmmler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(eBelgeService.esmmler(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/esmmler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "Yeni e-SMM olustur")
    public ResponseEntity<Map<String, Object>> esmmOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.esmmOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/esmmler/{id}")
    @Operation(summary = "e-SMM detayi")
    public ResponseEntity<Map<String, Object>> esmmDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.esmmDetay(sirket(r), id));
    }

    @PutMapping("/esmmler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-SMM guncelle")
    public ResponseEntity<Map<String, Object>> esmmGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.esmmGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/esmmler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-SMM sil")
    public ResponseEntity<Map<String, Object>> esmmSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.esmmSil(sirket(r), id));
    }

    @PatchMapping("/esmmler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-SMM durum gecisi (TASLAK -> IPTAL)")
    public ResponseEntity<Map<String, Object>> esmmDurum(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(eBelgeService.esmmDurum(sirket(r), id, body));
    }

    @PostMapping("/esmmler/{id}/gonder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'EBELGE_WRITE')")
    @Operation(summary = "e-SMM'yi entegratora gonder")
    public ResponseEntity<Map<String, Object>> esmmGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(eBelgeService.esmmGonder(sirket(r), kullanici(r), id));
    }

    // ---------------------------------------------------------------- gonderimler / cariler

    @GetMapping("/gonderimler")
    @Operation(summary = "Gonderim kayitlari")
    public ResponseEntity<Page<Map<String, Object>>> gonderimler(
            HttpServletRequest r,
            @RequestParam(required = false) String belgeTuru,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(eBelgeService.gonderimler(sirket(r), belgeTuru, sayfa, boyut));
    }

    @GetMapping("/cariler")
    @Operation(summary = "e-SMM icin cari arama")
    public ResponseEntity<List<Map<String, Object>>> cariler(
            HttpServletRequest r, @RequestParam(required = false) String q) {
        return ResponseEntity.ok(eBelgeService.cariler(sirket(r), q));
    }
}
