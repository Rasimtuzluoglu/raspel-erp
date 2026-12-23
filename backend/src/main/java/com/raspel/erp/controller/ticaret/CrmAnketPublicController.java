package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.CrmAnketPublicDTO;
import com.raspel.erp.service.ticaret.CrmAnketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Musteriye gonderilen tek kullanimlik public anket baglantisi.
 * Oturum gerektirmez; token SHA-256 hash olarak saklanir ve tek cevap kabul eder.
 */
@Tag(name = "CRM Public Anket", description = "Tokenli memnuniyet anketi goruntuleme ve cevaplama")
@RestController
@RequestMapping("/api/crm/anket/public")
@RequiredArgsConstructor
public class CrmAnketPublicController {

    private final CrmAnketService anketService;

    @GetMapping("/{token}")
    @Operation(summary = "Anket bilgisi", description = "Tokenli anketin baslik, tur ve durum bilgisini dondurur")
    public ResponseEntity<CrmAnketPublicDTO> anket(@PathVariable String token) {
        return ResponseEntity.ok(anketService.publicAnket(token));
    }

    @PostMapping("/{token}")
    @Operation(summary = "Anketi cevapla", description = "NPS 0-10 veya CSAT 1-5 puani ve opsiyonel yorumu kaydeder")
    public ResponseEntity<Map<String, Object>> cevapla(
            @PathVariable String token, @RequestBody Map<String, Object> govde) {
        Integer puan = govde != null && govde.get("puan") instanceof Number n ? n.intValue() : null;
        String yorum = govde != null && govde.get("yorum") != null ? String.valueOf(govde.get("yorum")) : null;
        return ResponseEntity.ok(anketService.publicCevapla(token, puan, yorum));
    }
}
