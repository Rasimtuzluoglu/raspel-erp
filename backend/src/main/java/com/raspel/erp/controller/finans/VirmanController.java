package com.raspel.erp.controller.finans;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.dto.finans.VirmanDTO;
import com.raspel.erp.dto.finans.VirmanIptalIstek;
import com.raspel.erp.dto.finans.VirmanOlusturIstek;
import com.raspel.erp.service.finans.VirmanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@Tag(name = "Virman", description = "Virman merkezi ve cari-cari mahsup API")
@RestController
@RequestMapping("/api/virman")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class VirmanController {

    private final VirmanService virmanService;
    private final YetkiKontrol yetkiKontrol;

    @GetMapping
    @Operation(summary = "Virman listesi", description = "Virmanları arama, tür, durum ve tarih aralığı filtreleriyle sayfalı getirir")
    public ResponseEntity<Page<VirmanDTO>> listele(
            HttpServletRequest request,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @PageableDefault(size = 25, sort = "tarih", direction = Sort.Direction.DESC) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(virmanService.listele(sirketId, q, tur, durum, baslangic, bitis, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Virman özeti", description = "Toplam, bugünkü, onay bekleyen ve iptal edilen virman sayı/tutarları ile tür dağılımını getirir")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(virmanService.ozet(sirketId));
    }

    @PostMapping
    @Operation(summary = "Virman oluştur", description = "CARI/BANKA/KASA hesapları arasında aktarım veya cari-cari mahsup oluşturur")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<VirmanDTO> olustur(
            Authentication authentication,
            HttpServletRequest request,
            @Valid @RequestBody VirmanOlusturIstek istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(virmanService.olustur(istek, sirketId, kullaniciId));
    }

    @PostMapping("/{id}/iptal")
    @Operation(summary = "Virman iptal et", description = "Virmanı gerekçeli olarak geri alır; banka transferi onaylanmışsa reddedilir")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<VirmanDTO> iptal(
            Authentication authentication,
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody VirmanIptalIstek istek) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(virmanService.iptal(id, istek.getGerekce(), kullaniciId, sirketId));
    }
}
