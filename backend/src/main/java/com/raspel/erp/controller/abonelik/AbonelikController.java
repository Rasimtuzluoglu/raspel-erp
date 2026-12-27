package com.raspel.erp.controller.abonelik;

import com.raspel.erp.service.abonelik.AbonelikService;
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

@Tag(name = "Abonelik Yonetimi", description = "Abonelik planlari, abonelikler ve periyodik fatura uretimi")
@RestController
@RequestMapping("/api/abonelikler")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_READ')")
public class AbonelikController {

    private final AbonelikService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/ozet")
    @Operation(summary = "Abonelik ozet KPI")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(service.ozet(sirket(r)));
    }

    @GetMapping("/planlar")
    @Operation(summary = "Abonelik planlari")
    public ResponseEntity<List<Map<String, Object>>> planlar(HttpServletRequest r) {
        return ResponseEntity.ok(service.planlar(sirket(r)));
    }

    @PostMapping("/planlar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Yeni plan olustur")
    public ResponseEntity<Map<String, Object>> planOlustur(HttpServletRequest r,
                                                            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.planOlustur(sirket(r), body));
    }

    @PutMapping("/planlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Plan guncelle")
    public ResponseEntity<Map<String, Object>> planGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.planGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/planlar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Plan sil")
    public ResponseEntity<Void> planSil(HttpServletRequest r, @PathVariable Long id) {
        service.planSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/abonelikler")
    @Operation(summary = "Filtreli ve sayfali abonelikler")
    public ResponseEntity<Page<Map<String, Object>>> abonelikler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long planId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.abonelikler(sirket(r), durum, q, planId, sayfa, boyut));
    }

    @PostMapping("/abonelikler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Yeni abonelik olustur")
    public ResponseEntity<Map<String, Object>> abonelikOlustur(HttpServletRequest r,
                                                                @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.abonelikOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/abonelikler/{id}")
    @Operation(summary = "Abonelik detayi, faturalar ve olaylar")
    public ResponseEntity<Map<String, Object>> abonelikDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.abonelikDetay(sirket(r), id));
    }

    @PatchMapping("/abonelikler/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Abonelik kismi guncelleme")
    public ResponseEntity<Map<String, Object>> abonelikGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.abonelikGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/abonelikler/{id}/duraklat")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Abonelik duraklat")
    public ResponseEntity<Map<String, Object>> duraklat(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.duraklat(sirket(r), kullanici(r), id));
    }

    @PostMapping("/abonelikler/{id}/devam")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Duraklatilan abonelik devam")
    public ResponseEntity<Map<String, Object>> devam(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.devam(sirket(r), kullanici(r), id));
    }

    @PostMapping("/abonelikler/{id}/iptal")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Abonelik iptal")
    public ResponseEntity<Map<String, Object>> iptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.iptal(sirket(r), kullanici(r), id));
    }

    @PostMapping("/abonelikler/{id}/fatura-uret")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_WRITE')")
    @Operation(summary = "Abonelik icin fatura uret")
    public ResponseEntity<Map<String, Object>> faturaUret(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.faturaUret(sirket(r), kullanici(r), id));
    }

    @GetMapping("/cariler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ABONELIK_READ') or @yetkiKontrol.kontrol(authentication, 'PAZARLAMA_READ')")
    @Operation(summary = "Abonelik/pazarlama icin aktif cari arama")
    public ResponseEntity<List<Map<String, Object>>> cariler(HttpServletRequest r,
                                                              @RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.cariler(sirket(r), q));
    }
}
