package com.raspel.erp.controller.plm;

import com.raspel.erp.service.plm.PlmService;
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

@Tag(name = "PLM", description = "Urun revizyonlari, BOM, degisiklik talepleri (ECR/ECO) ve teknik dokumanlar")
@RestController
@RequestMapping("/api/plm")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_READ')")
public class PlmController {

    private final PlmService plmService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "PLM KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(plmService.ozet(sirket(r)));
    }

    @GetMapping("/urunler")
    @Operation(summary = "Urun arama (stok kartlari)")
    public ResponseEntity<List<Map<String, Object>>> urunler(HttpServletRequest r,
                                                             @RequestParam(required = false) String q) {
        return ResponseEntity.ok(plmService.urunler(sirket(r), q));
    }

    // ---------------------------------------------------------------- revizyonlar

    @GetMapping("/revizyonlar")
    @Operation(summary = "Filtreli ve sayfali urun revizyonlari")
    public ResponseEntity<Page<Map<String, Object>>> revizyonlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long urunId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(plmService.revizyonlar(sirket(r), urunId, durum, q, sayfa, boyut));
    }

    @PostMapping("/revizyonlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Yeni urun revizyonu olustur")
    public ResponseEntity<Map<String, Object>> revizyonOlustur(HttpServletRequest r,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.revizyonOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/revizyonlar/{id}")
    @Operation(summary = "Revizyon detayi ve BOM kalemleri")
    public ResponseEntity<Map<String, Object>> revizyonDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(plmService.revizyonDetay(sirket(r), id));
    }

    @PutMapping("/revizyonlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Revizyon guncelle (taslak/onayda)")
    public ResponseEntity<Map<String, Object>> revizyonGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.revizyonGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/revizyonlar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Revizyon durum gecisi")
    public ResponseEntity<Map<String, Object>> revizyonDurum(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.revizyonDurum(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- degisiklik talepleri

    @GetMapping("/talepler")
    @Operation(summary = "Filtreli ve sayfali degisiklik talepleri")
    public ResponseEntity<Page<Map<String, Object>>> talepler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(plmService.talepler(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/talepler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Yeni degisiklik talebi (ECR) olustur")
    public ResponseEntity<Map<String, Object>> talepOlustur(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.talepOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/talepler/{id}")
    @Operation(summary = "Degisiklik talebi detayi")
    public ResponseEntity<Map<String, Object>> talepDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(plmService.talepDetay(sirket(r), id));
    }

    @PutMapping("/talepler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Degisiklik talebi guncelle")
    public ResponseEntity<Map<String, Object>> talepGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.talepGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/talepler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Degisiklik talebi durum gecisi")
    public ResponseEntity<Map<String, Object>> talepDurum(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.talepDurum(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- teknik dokumanlar

    @GetMapping("/dokumanlar")
    @Operation(summary = "Filtreli ve sayfali teknik dokumanlar")
    public ResponseEntity<Page<Map<String, Object>>> dokumanlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long urunId,
            @RequestParam(required = false) String tip,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(plmService.dokumanlar(sirket(r), urunId, tip, durum, q, sayfa, boyut));
    }

    @PostMapping("/dokumanlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Yeni teknik dokuman olustur")
    public ResponseEntity<Map<String, Object>> dokumanOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.dokumanOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/dokumanlar/{id}")
    @Operation(summary = "Teknik dokuman detayi")
    public ResponseEntity<Map<String, Object>> dokumanDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(plmService.dokumanDetay(sirket(r), id));
    }

    @PutMapping("/dokumanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Teknik dokuman guncelle")
    public ResponseEntity<Map<String, Object>> dokumanGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.dokumanGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/dokumanlar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Teknik dokuman durum gecisi")
    public ResponseEntity<Map<String, Object>> dokumanDurum(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.dokumanDurum(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/dokumanlar/{id}/yeni-versiyon")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Dokumanin yeni versiyonunu olustur")
    public ResponseEntity<Map<String, Object>> dokumanYeniVersiyon(HttpServletRequest r, @PathVariable Long id,
                                                                   @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(plmService.dokumanYeniVersiyon(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/dokumanlar/{id}/gecmis")
    @Operation(summary = "Dokuman versiyon gecmisi")
    public ResponseEntity<List<Map<String, Object>>> dokumanGecmis(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(plmService.dokumanGecmis(sirket(r), id));
    }

    @DeleteMapping("/dokumanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'PLM_WRITE')")
    @Operation(summary = "Taslak dokumani sil")
    public ResponseEntity<Map<String, Object>> dokumanSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(plmService.dokumanSil(sirket(r), id));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(plmService.kullanicilar(sirket(r)));
    }
}
