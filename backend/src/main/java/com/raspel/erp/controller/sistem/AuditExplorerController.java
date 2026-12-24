package com.raspel.erp.controller.sistem;

import com.raspel.erp.service.sistem.AuditExplorerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Audit Explorer", description = "Gelişmiş denetim izi, işlem izi, veri değişiklik karşılaştırma ve hash zinciri doğrulama")
@RestController
@RequestMapping("/api/sistem/audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SISTEM_AUDIT_READ')")
public class AuditExplorerController {

    private final AuditExplorerService explorerService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }

    @GetMapping
    @Operation(summary = "Denetim olaylarını ara")
    public ResponseEntity<Page<Map<String, Object>>> ara(
            HttpServletRequest request,
            @RequestParam(required = false) Long kullaniciId,
            @RequestParam(required = false) String islem,
            @RequestParam(required = false) String entityAdi,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) String correlationId,
            @RequestParam(required = false) String modul,
            @RequestParam(required = false) String kaynak,
            @RequestParam(required = false) Boolean basarili,
            @RequestParam(required = false) Boolean riskli,
            @RequestParam(required = false) Integer minRisk,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(200, size)),
                Sort.by(Sort.Order.desc("tarih"), Sort.Order.desc("id")));
        AuditExplorerService.Filtre f = new AuditExplorerService.Filtre(kullaniciId, islem, entityAdi, entityId,
                correlationId, modul, kaynak, basarili, riskli, q, baslangic, bitis, minRisk);
        return ResponseEntity.ok(explorerService.ara(sirket(request), f, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Denetim olayı detayı ve aynı izdeki değişiklikler")
    public ResponseEntity<?> olay(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> m = explorerService.olay(sirket(request), id);
        if (m == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(m);
    }

    @GetMapping("/iz/{correlationId}")
    @Operation(summary = "İşlem izi (correlation) — olaylar, veri değişiklikleri, erişimler ve hatalar")
    public ResponseEntity<Map<String, Object>> iz(HttpServletRequest request, @PathVariable String correlationId) {
        return ResponseEntity.ok(explorerService.iz(sirket(request), correlationId));
    }

    @GetMapping("/kayit/{varlikTuru}/{varlikId}")
    @Operation(summary = "Kayıt geçmişi (örn. CariHesap/42): eski/yeni değerler ve olaylar")
    public ResponseEntity<Map<String, Object>> kayitGecmisi(HttpServletRequest request,
                                                              @PathVariable String varlikTuru,
                                                              @PathVariable String varlikId) {
        return ResponseEntity.ok(explorerService.kayitGecmisi(sirket(request), varlikTuru, varlikId));
    }

    @GetMapping("/degisiklikler")
    @Operation(summary = "Veri değişikliklerini ara (alan bazlı eski/yeni değer)")
    public ResponseEntity<List<Map<String, Object>>> degisiklikler(
            HttpServletRequest request,
            @RequestParam(required = false) String varlikTuru,
            @RequestParam(required = false) String varlikId,
            @RequestParam(required = false) String correlationId,
            @RequestParam(required = false) Long kullaniciId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(explorerService.degisiklikler(sirket(request), varlikTuru, varlikId,
                correlationId, kullaniciId, q, baslangic, bitis, limit));
    }

    @GetMapping("/zincir-dogrula")
    @Operation(summary = "Denetim kayıtları hash zincirini doğrula")
    public ResponseEntity<Map<String, Object>> zincirDogrula(HttpServletRequest request) {
        return ResponseEntity.ok(explorerService.zincirDogrula(sirket(request)));
    }
}
