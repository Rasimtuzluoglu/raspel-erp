package com.raspel.erp.controller.finans;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.dto.finans.AvansMahsupDTO;
import com.raspel.erp.dto.finans.AvansMahsupIstek;
import com.raspel.erp.service.finans.AvansService;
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
import java.util.Map;

@Tag(name = "Avans", description = "Cari avans raporu ve manuel avans mahsubu API")
@RestController
@RequestMapping("/api/avanslar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class AvansController {

    private final AvansService avansService;
    private final YetkiKontrol yetkiKontrol;

    @GetMapping
    @Operation(summary = "Cari avans özeti", description = "Faturasız avans/fazla ödeme hareketlerini kullanılan ve kalan tutarlarıyla listeler")
    public ResponseEntity<Map<String, Object>> avansOzeti(
            HttpServletRequest request,
            @RequestParam(required = false) Long cariId,
            @RequestParam(required = false) String q) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(avansService.avansOzeti(sirketId, cariId, q));
    }

    @GetMapping("/mahsuplar")
    @Operation(summary = "Avans mahsup geçmişi", description = "Yapılmış manuel avans mahsuplarını cari filtresiyle getirir")
    public ResponseEntity<List<AvansMahsupDTO>> mahsuplar(
            HttpServletRequest request,
            @RequestParam(required = false) Long cariId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(avansService.mahsuplar(sirketId, cariId));
    }

    @PostMapping("/mahsup")
    @Operation(summary = "Avans mahsup et", description = "Faturasız avansı açık bir faturaya mahsup eder; tutar boşsa min(kalan avans, fatura açık) uygulanır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<AvansMahsupDTO> mahsupEt(
            Authentication authentication,
            HttpServletRequest request,
            @Valid @RequestBody AvansMahsupIstek istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(avansService.mahsupEt(istek, sirketId, kullaniciId));
    }

    @DeleteMapping("/mahsup/{id}")
    @Operation(summary = "Avans mahsubunu iptal et", description = "Mahsubu geri alır, faturanın ödenen/kalan tutarını düzeltir ve avans bakiyesini serbest bırakır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<Void> mahsupIptal(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable Long id) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        avansService.mahsupIptal(id, sirketId, kullaniciId);
        return ResponseEntity.noContent().build();
    }
}
