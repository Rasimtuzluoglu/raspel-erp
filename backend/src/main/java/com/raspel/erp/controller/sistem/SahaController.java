package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.SahaCanliKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumIstek;
import com.raspel.erp.dto.sistem.SahaOzetDTO;
import com.raspel.erp.service.sistem.SahaKonumService;
import com.raspel.erp.service.sistem.SahaOzetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Saha portalı uçları. Tüm veriler oturum kullanıcısına göre daraltılır.
 */
@Tag(name = "Saha Portalı", description = "Saha personelinin günlük özet ve işlem API'si")
@RestController
@RequestMapping("/api/saha")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SAHA')")
public class SahaController {

    private final SahaOzetService sahaOzetService;
    private final SahaKonumService sahaKonumService;

    @GetMapping("/ozet")
    @Operation(summary = "Saha günlük özeti",
            description = "Oturum kullanıcısının bugünkü teslimat, ziyaret ve talep sayılarını döndürür")
    public ResponseEntity<SahaOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(sahaOzetService.ozet(sirketId, kullaniciId));
    }

    @PostMapping("/konum")
    @Operation(summary = "Saha konumu kaydet",
            description = "Oturum kullanıcısına bağlı aktif personelin anlık konumunu kaydeder")
    public ResponseEntity<SahaKonumDTO> konumKaydet(@RequestBody SahaKonumIstek istek,
                                                     HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(sahaKonumService.konumKaydet(istek, sirketId, kullaniciId));
    }

    @GetMapping("/konumlar")
    @Operation(summary = "Canlı saha konumları",
            description = "Ofis için personel bazında son konum ve aktif teslimat özeti; saha kullanıcısı için yalnızca kendi kaydı")
    public ResponseEntity<List<SahaCanliKonumDTO>> konumlar(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(sahaKonumService.konumlar(sirketId, kullaniciId));
    }

    @GetMapping("/konum-gecmis")
    @Operation(summary = "Personel konum geçmişi",
            description = "Seçilen personelin tarih aralığındaki konum kayıtlarını döndürür")
    public ResponseEntity<List<SahaKonumDTO>> konumGecmis(
            @RequestParam Long personelId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(sahaKonumService.konumGecmis(sirketId, kullaniciId, personelId, baslangic, bitis));
    }
}
