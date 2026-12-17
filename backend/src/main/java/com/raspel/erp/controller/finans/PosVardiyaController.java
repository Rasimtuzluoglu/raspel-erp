package com.raspel.erp.controller.finans;

import com.raspel.erp.dto.finans.PosVardiyaAcilisRequest;
import com.raspel.erp.dto.finans.PosVardiyaDTO;
import com.raspel.erp.dto.finans.PosVardiyaKapatRequest;
import com.raspel.erp.dto.finans.PosVardiyaNakitRequest;
import com.raspel.erp.dto.finans.PosVardiyaRaporDTO;
import com.raspel.erp.service.finans.PosVardiyaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "POS Vardiyaları", description = "Kasiyer vardiyası / kasa oturumu, kasa sayımı, X/Z raporu API")
@RestController
@RequestMapping("/api/pos-vardiyalar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class PosVardiyaController {

    private final PosVardiyaService vardiyaService;

    @GetMapping
    @Operation(summary = "Vardiyaları listele", description = "Şirketin son vardiyalarını (isteğe bağlı kasa filtresiyle) listeler")
    public ResponseEntity<List<PosVardiyaDTO>> liste(
            HttpServletRequest request,
            @RequestParam(required = false) Long kasaId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(vardiyaService.liste(sirketId, kasaId));
    }

    @GetMapping("/aktif")
    @Operation(summary = "Açık vardiyalar", description = "Açık kasiyer vardiyalarını listeler")
    public ResponseEntity<List<PosVardiyaDTO>> aktifler(
            HttpServletRequest request,
            @RequestParam(required = false) Long kasaId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(vardiyaService.aktifler(sirketId, kasaId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Vardiya detayı")
    public ResponseEntity<PosVardiyaDTO> getir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(vardiyaService.getir(id, sirketId));
    }

    @PostMapping("/ac")
    @Operation(summary = "Vardiya aç", description = "Kasiyer vardiyasını / kasa oturumunu açar; açılış sayımı veya kupon listesi alınır")
    public ResponseEntity<PosVardiyaDTO> ac(
            HttpServletRequest request,
            @Valid @RequestBody PosVardiyaAcilisRequest istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED).body(vardiyaService.ac(sirketId, kullaniciId, istek));
    }

    @PostMapping("/{id}/kapat")
    @Operation(summary = "Vardiya kapat", description = "Vardiyayı kapatır, kapanış sayımı ve nakit farkını hesaplar")
    public ResponseEntity<PosVardiyaDTO> kapat(
            @PathVariable Long id,
            HttpServletRequest request,
            Authentication authentication,
            @Valid @RequestBody PosVardiyaKapatRequest istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(vardiyaService.kapat(id, sirketId, kullaniciId, yoneticiMi(authentication), istek));
    }

    @PostMapping("/{id}/nakit-hareket")
    @Operation(summary = "Vardiya nakit hareketi", description = "Açık vardiyada kasaya nakit girişi/çıkışı kaydeder")
    public ResponseEntity<PosVardiyaRaporDTO> nakitHareket(
            @PathVariable Long id,
            HttpServletRequest request,
            Authentication authentication,
            @Valid @RequestBody PosVardiyaNakitRequest istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vardiyaService.nakitHareket(id, sirketId, kullaniciId, yoneticiMi(authentication), istek));
    }

    @GetMapping("/{id}/x-raporu")
    @Operation(summary = "Vardiya X raporu", description = "Vardiyanın anlık nakit akışı ve satış özetini getirir")
    public ResponseEntity<PosVardiyaRaporDTO> xRaporu(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(vardiyaService.rapor(id, sirketId, false));
    }

    @GetMapping("/{id}/z-raporu")
    @Operation(summary = "Vardiya Z raporu", description = "Kapanmış vardiyanın nakit mutabakatı ve satış özetini getirir")
    public ResponseEntity<PosVardiyaRaporDTO> zRaporu(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(vardiyaService.rapor(id, sirketId, true));
    }

    private boolean yoneticiMi(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) return false;
        return authentication.getAuthorities().stream().anyMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_MUHASEBE".equals(a.getAuthority()));
    }
}
