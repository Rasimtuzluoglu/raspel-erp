package com.raspel.erp.controller.arsiv;

import com.raspel.erp.service.arsiv.ArsivOcrService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Belge Arşivi OCR", description = "Belge OCR okuma ve OCR sonucundan masraf/fatura taslağı oluşturma")
@RestController
@RequestMapping("/api/arsiv")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SAHA')")
public class ArsivOcrController {

    private final ArsivOcrService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @PostMapping("/belgeler/{id}/ocr")
    @Operation(summary = "Belgeyi OCR ile oku")
    public ResponseEntity<Map<String, Object>> ocr(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.ocr(sirket(r), kullanici(r), id));
    }

    @PostMapping("/belgeler/{id}/ocr/taslak")
    @Operation(summary = "OCR sonucundan masraf/fatura taslağı oluştur")
    public ResponseEntity<Map<String, Object>> taslak(HttpServletRequest r, @PathVariable Long id,
                                                       @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.taslak(sirket(r), kullanici(r), id, body));
    }
}
