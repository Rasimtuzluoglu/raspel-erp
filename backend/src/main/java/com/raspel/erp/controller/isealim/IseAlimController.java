package com.raspel.erp.controller.isealim;

import com.raspel.erp.service.isealim.IseAlimService;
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

@Tag(name = "Ise Alim (ATS)", description = "Ilanlar, basvurular, mulakatlar, teklifler ve ise alim")
@RestController
@RequestMapping("/api/ise-alim")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_READ')")
public class IseAlimController {

    private final IseAlimService iseAlimService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Ise alim KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(iseAlimService.ozet(sirket(r)));
    }

    // ---------------------------------------------------------------- ilanlar

    @GetMapping("/ilanlar")
    @Operation(summary = "Filtreli ve sayfali ilan listesi")
    public ResponseEntity<Page<Map<String, Object>>> ilanlar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(iseAlimService.ilanlar(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/ilanlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Yeni ilan olustur")
    public ResponseEntity<Map<String, Object>> ilanOlustur(HttpServletRequest r,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.ilanOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/ilanlar/{id}")
    @Operation(summary = "Ilan detayi, basvurulari ve istatistikleri")
    public ResponseEntity<Map<String, Object>> ilanDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(iseAlimService.ilanDetay(sirket(r), id));
    }

    @PutMapping("/ilanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Ilan guncelle")
    public ResponseEntity<Map<String, Object>> ilanGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.ilanGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/ilanlar/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Ilan durum gecisi")
    public ResponseEntity<Map<String, Object>> ilanDurum(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.ilanDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/ilanlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Ilan sil")
    public ResponseEntity<Map<String, Object>> ilanSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(iseAlimService.ilanSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- basvurular

    @GetMapping("/basvurular")
    @Operation(summary = "Filtreli ve sayfali basvuru listesi")
    public ResponseEntity<Page<Map<String, Object>>> basvurular(
            HttpServletRequest r,
            @RequestParam(required = false) Long ilanId,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(iseAlimService.basvurular(sirket(r), ilanId, durum, q, sayfa, boyut));
    }

    @PostMapping("/basvurular")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Yeni basvuru olustur")
    public ResponseEntity<Map<String, Object>> basvuruOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.basvuruOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/basvurular/{id}")
    @Operation(summary = "Basvuru detayi, mulakatlari ve teklifi")
    public ResponseEntity<Map<String, Object>> basvuruDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(iseAlimService.basvuruDetay(sirket(r), id));
    }

    @PutMapping("/basvurular/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Basvuru guncelle")
    public ResponseEntity<Map<String, Object>> basvuruGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.basvuruGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/basvurular/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Basvuru durum gecisi")
    public ResponseEntity<Map<String, Object>> basvuruDurum(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.basvuruDurum(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/basvurular/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Basvuru sil")
    public ResponseEntity<Map<String, Object>> basvuruSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(iseAlimService.basvuruSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- mulakatlar

    @PostMapping("/basvurular/{id}/mulakatlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Mulakat ekle")
    public ResponseEntity<Map<String, Object>> mulakatEkle(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.mulakatEkle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/mulakatlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Mulakat guncelle")
    public ResponseEntity<Map<String, Object>> mulakatGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.mulakatGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/mulakatlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Mulakat sil")
    public ResponseEntity<Map<String, Object>> mulakatSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(iseAlimService.mulakatSil(sirket(r), id));
    }

    // ---------------------------------------------------------------- teklifler

    @PostMapping("/basvurular/{id}/teklif")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Teklif olustur")
    public ResponseEntity<Map<String, Object>> teklifOlustur(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.teklifOlustur(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/teklifler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Teklif guncelle")
    public ResponseEntity<Map<String, Object>> teklifGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.teklifGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PatchMapping("/teklifler/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Teklif durum gecisi")
    public ResponseEntity<Map<String, Object>> teklifDurum(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.teklifDurum(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- ise al

    @PostMapping("/basvurular/{id}/ise-al")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISEALIM_WRITE')")
    @Operation(summary = "Basvuruyu ise al (personel olustur)")
    public ResponseEntity<Map<String, Object>> iseAl(HttpServletRequest r, @PathVariable Long id,
                                                     @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(iseAlimService.iseAl(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Mulakatci secimi icin sirket kullanicilari")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(iseAlimService.kullanicilar(sirket(r)));
    }
}
