package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.DegisimKrediDTO;
import com.raspel.erp.service.ticaret.DegisimKrediService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Değişim Kredileri", description = "Değişim iadelerinden doğan POS mahsup kredileri")
@RestController
@RequestMapping("/api/degisim-kredileri")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class DegisimKrediController {

    private final DegisimKrediService degisimKrediService;

    @GetMapping("/acik")
    @Operation(summary = "Açık değişim kredileri", description = "Müşterinin POS'ta kullanılabilecek açık değişim kredilerini listeler")
    public ResponseEntity<List<DegisimKrediDTO>> acik(HttpServletRequest request,
                                                       @RequestParam(required = false) Long cariHesapId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(degisimKrediService.acikKrediler(sirketId, cariHesapId));
    }

    @GetMapping
    @Operation(summary = "Değişim kredisi geçmişi", description = "İsteğe bağlı cari filtresiyle değişim kredilerini listeler")
    public ResponseEntity<List<DegisimKrediDTO>> liste(HttpServletRequest request,
                                                       @RequestParam(required = false) Long cariHesapId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(degisimKrediService.krediler(sirketId, cariHesapId));
    }

    @GetMapping("/iade/{iadeId}")
    @Operation(summary = "İadeye bağlı değişim kredisi", description = "İade kaydından oluşan değişim kredisinin durumunu döndürür")
    public ResponseEntity<DegisimKrediDTO> iadeIle(HttpServletRequest request, @PathVariable Long iadeId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        DegisimKrediDTO dto = degisimKrediService.iadeIleGetir(iadeId, sirketId);
        return dto == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(dto);
    }
}
