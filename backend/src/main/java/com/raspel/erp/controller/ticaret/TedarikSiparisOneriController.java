package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.SatinalmaSiparisDTO;
import com.raspel.erp.dto.ticaret.TedarikSiparisOneriDTO;
import com.raspel.erp.service.ticaret.TedarikSiparisOneriService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Tedarik Sipariş Önerisi", description = "Tedarikçi bazlı otomatik sipariş önerisi ve taslak satınalma siparişi")
@RestController
@RequestMapping("/api/tedarik-siparis-onerileri")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class TedarikSiparisOneriController {

    private final TedarikSiparisOneriService tedarikSiparisOneriService;

    @GetMapping
    @Operation(summary = "Sipariş önerilerini getir",
            description = "Son N gün tüketim hızı, min stok, tedarik süresi, emniyet günü ve açık siparişlere göre tedarikçi bazlı önerir")
    public ResponseEntity<TedarikSiparisOneriDTO> oneriler(
            @RequestParam(required = false) Integer gun,
            @RequestParam(required = false) Integer tedarikSuresiGun,
            @RequestParam(required = false) Integer guvenlikGun,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(tedarikSiparisOneriService.onerileriGetir(
                sirketId, gun, tedarikSuresiGun, guvenlikGun));
    }

    @PostMapping("/taslak")
    @Operation(summary = "Öneriden taslak satınalma siparişi oluştur",
            description = "Seçilen tedarikçi ve kalemlerden TASLAK durumda satınalma siparişi üretir")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    public ResponseEntity<SatinalmaSiparisDTO> taslakOlustur(
            @RequestBody TedarikSiparisOneriDTO.TaslakIstek istek,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tedarikSiparisOneriService.taslakOlustur(istek, sirketId));
    }
}
