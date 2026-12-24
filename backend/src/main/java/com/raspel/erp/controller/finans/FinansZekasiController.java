package com.raspel.erp.controller.finans;

import com.raspel.erp.service.finans.FinansZekasiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Finans Zekâsı", description = "Nakit pozisyon, projeksiyon, risk, transfer, POS, bütçe ve kredi limiti API")
@RestController
@RequestMapping("/api/finans-zekasi")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class FinansZekasiController {

    private final FinansZekasiService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---- Nakit pozisyon & projeksiyon ----

    @GetMapping("/pozisyon")
    @Operation(summary = "Günlük nakit pozisyonu")
    public ResponseEntity<Map<String, Object>> pozisyon(HttpServletRequest r,
                                                        @RequestParam(required = false) Integer gun) {
        return ResponseEntity.ok(service.gunlukPozisyon(sirket(r), gun));
    }

    @GetMapping("/projeksiyon")
    @Operation(summary = "7/30/90 günlük nakit akışı projeksiyonu")
    public ResponseEntity<Map<String, Object>> projeksiyon(HttpServletRequest r,
                                                           @RequestParam(required = false) Integer gun,
                                                           @RequestParam(required = false) String senaryo) {
        return ResponseEntity.ok(service.projeksiyon(sirket(r), gun, senaryo));
    }

    // ---- Tahsilat skoru / risk ----

    @GetMapping("/tahsilat-skorlari")
    @Operation(summary = "Müşteri tahsilat skorları")
    public ResponseEntity<List<Map<String, Object>>> tahsilatSkorlari(HttpServletRequest r) {
        return ResponseEntity.ok(service.tahsilatSkorlari(sirket(r)));
    }

    @GetMapping("/risk-ozeti")
    @Operation(summary = "Yaşlandırma ve risk özeti")
    public ResponseEntity<Map<String, Object>> riskOzeti(HttpServletRequest r) {
        return ResponseEntity.ok(service.riskOzeti(sirket(r)));
    }

    @GetMapping("/musteri-performansi/{cariId}")
    @Operation(summary = "Müşteri tahsilat performansı ve DSO")
    public ResponseEntity<Map<String, Object>> musteriPerformansi(HttpServletRequest r, @PathVariable Long cariId) {
        return ResponseEntity.ok(service.musteriPerformansi(sirket(r), cariId));
    }

    // ---- Banka transferleri ----

    @GetMapping("/transferler")
    @Operation(summary = "Banka transferlerini listele")
    public ResponseEntity<List<Map<String, Object>>> transferler(HttpServletRequest r,
                                                                  @RequestParam(required = false) String durum) {
        return ResponseEntity.ok(service.transferListesi(sirket(r), durum));
    }

    @PostMapping("/transferler")
    @Operation(summary = "Banka transferi talebi oluştur")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Map<String, Object>> transferOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        Long kaynak = longVal(body.get("kaynakBankaId"));
        Long hedef = longVal(body.get("hedefBankaId"));
        java.math.BigDecimal tutar = decVal(body.get("tutar"));
        java.time.LocalDate tarih = dateVal(body.get("transferTarihi"));
        java.time.LocalDate valor = dateVal(body.get("valorTarihi"));
        String aciklama = body.get("aciklama") != null ? String.valueOf(body.get("aciklama")) : null;
        return ResponseEntity.ok(service.transferOlustur(sirket(r), kaynak, hedef, tutar, tarih, valor, aciklama, kullanici(r)));
    }

    @PostMapping("/transferler/{id}/karar")
    @Operation(summary = "Banka transferini onayla/reddet")
    public ResponseEntity<Map<String, Object>> transferKarar(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody Map<String, Object> body) {
        boolean onay = Boolean.parseBoolean(String.valueOf(body.get("onay")));
        String gerekce = body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null;
        return ResponseEntity.ok(service.transferKarar(sirket(r), id, onay, gerekce, kullanici(r)));
    }

    @PostMapping("/transferler/{id}/iptal")
    @Operation(summary = "Banka transferini iptal et")
    public ResponseEntity<Map<String, Object>> transferIptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.transferIptal(sirket(r), id));
    }

    // ---- POS komisyon kurallari ----

    @GetMapping("/pos-kurallari")
    @Operation(summary = "POS komisyon kurallarını listele")
    public ResponseEntity<List<Map<String, Object>>> posKurallari(HttpServletRequest r) {
        return ResponseEntity.ok(service.posKurallari(sirket(r)));
    }

    @PostMapping("/pos-kurallari")
    @Operation(summary = "POS komisyon kuralı kaydet")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Map<String, Object>> posKuralKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.posKuralKaydet(sirket(r), body));
    }

    @DeleteMapping("/pos-kurallari/{id}")
    @Operation(summary = "POS komisyon kuralını sil")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Void> posKuralSil(HttpServletRequest r, @PathVariable Long id) {
        service.posKuralSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/pos-komisyon-hesapla")
    @Operation(summary = "POS komisyon ve net banka alacağı hesapla")
    public ResponseEntity<Map<String, Object>> komisyonHesapla(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.komisyonHesapla(sirket(r), body));
    }

    // ---- Nakit plan kalemleri ----

    @GetMapping("/plan-kalemleri")
    @Operation(summary = "Manuel nakit plan kalemlerini listele")
    public ResponseEntity<List<Map<String, Object>>> planKalemleri(HttpServletRequest r) {
        return ResponseEntity.ok(service.planKalemleri(sirket(r)));
    }

    @PostMapping("/plan-kalemleri")
    @Operation(summary = "Nakit plan kalemi kaydet")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Map<String, Object>> planKalemiKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.planKalemiKaydet(sirket(r), body, kullanici(r)));
    }

    @DeleteMapping("/plan-kalemleri/{id}")
    @Operation(summary = "Nakit plan kalemini sil")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Void> planKalemiSil(HttpServletRequest r, @PathVariable Long id) {
        service.planKalemiSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Butce ----

    @GetMapping("/butce-karsilastirma")
    @Operation(summary = "Bütçe - nakit gerçekleşen karşılaştırması")
    public ResponseEntity<Map<String, Object>> butceKarsilastirma(HttpServletRequest r,
                                                                  @RequestParam(required = false) Integer yil,
                                                                  @RequestParam(required = false) Integer ay) {
        return ResponseEntity.ok(service.butceKarsilastirma(sirket(r), yil, ay));
    }

    // ---- Kredi limiti ----

    @GetMapping("/kredi-durumu/{cariId}")
    @Operation(summary = "Müşteri kredi limiti durumu")
    public ResponseEntity<Map<String, Object>> krediDurumu(HttpServletRequest r, @PathVariable Long cariId) {
        return ResponseEntity.ok(service.krediDurumu(sirket(r), cariId));
    }

    @GetMapping("/kredi-istekleri")
    @Operation(summary = "Kredi limiti aşımı taleplerini listele")
    public ResponseEntity<List<Map<String, Object>>> krediIstekleri(HttpServletRequest r,
                                                                    @RequestParam(required = false) String durum) {
        return ResponseEntity.ok(service.krediIstekleri(sirket(r), durum));
    }

    @PostMapping("/kredi-istekleri")
    @Operation(summary = "Kredi limiti aşımı onay talebi oluştur")
    public ResponseEntity<Map<String, Object>> krediIstekOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.krediIstekOlustur(sirket(r), body, kullanici(r)));
    }

    @PostMapping("/kredi-istekleri/{id}/karar")
    @Operation(summary = "Kredi limiti aşımı talebini onayla/reddet")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Map<String, Object>> krediIstekKarar(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody Map<String, Object> body) {
        boolean onay = Boolean.parseBoolean(String.valueOf(body.get("onay")));
        String gerekce = body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null;
        return ResponseEntity.ok(service.krediIstekKarar(sirket(r), id, onay, gerekce, kullanici(r)));
    }

    // ---- Mutabakat ozeti ----

    @GetMapping("/mutabakat-ozeti")
    @Operation(summary = "Banka ekstre mutabakat özeti")
    public ResponseEntity<Map<String, Object>> mutabakatOzeti(HttpServletRequest r, @RequestParam Long bankaId) {
        return ResponseEntity.ok(service.mutabakatOzeti(sirket(r), bankaId));
    }

    // ---- Helpers ----

    private static Long longVal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static java.math.BigDecimal decVal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        try { return new java.math.BigDecimal(String.valueOf(v).trim().replace(',', '.')); } catch (Exception e) { return null; }
    }

    private static java.time.LocalDate dateVal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        try { return java.time.LocalDate.parse(String.valueOf(v).trim().substring(0, 10)); } catch (Exception e) { return null; }
    }
}
