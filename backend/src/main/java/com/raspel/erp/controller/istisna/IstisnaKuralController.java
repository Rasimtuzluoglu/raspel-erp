package com.raspel.erp.controller.istisna;

import com.raspel.erp.service.istisna.IstisnaKuralService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Istisna Kurallari", description = "Istisna tespit kurallari ve cozum adimi sablonlari")
@RestController
@RequestMapping("/api/istisna-kurallari")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_READ')")
public class IstisnaKuralController {

    private final IstisnaKuralService kuralService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping
    @Operation(summary = "Istisna kurallarini listele (kosul ve adim sablonlari dahil)")
    public ResponseEntity<List<Map<String, Object>>> liste(HttpServletRequest r) {
        return ResponseEntity.ok(kuralService.liste(sirket(r)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_ADMIN')")
    @Operation(summary = "Istisna kuralini guncelle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(kuralService.guncelle(sirket(r), kullanici(r), id, body));
    }
}
