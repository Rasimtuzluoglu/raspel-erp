package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.AiKullanimOzetDTO;
import com.raspel.erp.dto.sistem.NakitAkisiSenaryoIstek;
import com.raspel.erp.dto.sistem.NakitAkisiSenaryoSonucDTO;
import com.raspel.erp.service.sistem.AiMaliyetKontrolService;
import com.raspel.erp.service.sistem.NakitAkisiSenaryoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "AI Rapor", description = "AI maliyet/kontrol ve nakit akışı senaryoları API")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class AiRaporController {

    private final AiMaliyetKontrolService aiMaliyetKontrolService;
    private final NakitAkisiSenaryoService nakitAkisiSenaryoService;

    @GetMapping("/kullanim")
    @Operation(summary = "AI kullanım ve bütçe özeti", description = "Günlük sorgu kullanımı ve aylık tahmini maliyet bütçesini döndürür")
    public ResponseEntity<AiKullanimOzetDTO> kullanim(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(aiMaliyetKontrolService.ozet(sirketId));
    }

    @PostMapping("/nakit-akisi-senaryosu")
    @Operation(summary = "AI nakit akışı senaryosu",
            description = "Satış, tahsilat vadesi, ödeme ertelemesi, ek gider ve yatırım varsayımlarıyla deterministik nakit akışı senaryosu hesaplar; isteğe bağlı AI yorumu ekler")
    public ResponseEntity<NakitAkisiSenaryoSonucDTO> nakitAkisiSenaryosu(
            HttpServletRequest request,
            @Valid @RequestBody NakitAkisiSenaryoIstek istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(nakitAkisiSenaryoService.hesapla(sirketId, kullaniciId, istek));
    }
}
