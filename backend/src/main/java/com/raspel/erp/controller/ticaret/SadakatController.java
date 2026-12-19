package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.SadakatEkstreDTO;
import com.raspel.erp.service.ticaret.SadakatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Tag(name = "Sadakat", description = "Sadakat puanı ekstresi API")
@RestController
@RequestMapping("/api/sadakat")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class SadakatController {

    private final SadakatService sadakatService;

    @GetMapping("/ekstre/{cariHesapId}")
    @Operation(summary = "Sadakat puan ekstresi",
            description = "Cari hesabın puan hareketlerini (kazanım/kullanım/iade/açılış) ve özet bakiyesini döndürür")
    public ResponseEntity<SadakatEkstreDTO> ekstre(
            @PathVariable Long cariHesapId,
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bas,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bit,
            @PageableDefault(size = 20) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(sadakatService.ekstre(cariHesapId, sirketId, bas, bit, pageable));
    }
}
