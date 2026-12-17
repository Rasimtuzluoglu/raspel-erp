package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.NotDTO;
import com.raspel.erp.service.sistem.NotService;
import com.raspel.erp.entity.sistem.Kullanici;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.raspel.erp.entity.sistem.Not;

@Tag(name = "Notlar", description = "Not alma ve yönetme API")
@RestController
@RequestMapping("/api/notlar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER')")
public class NotController {

    private final NotService notService;

    @GetMapping
    @Operation(summary = "Kişisel notları getir",
            description = "Yalnızca oturum açan kullanıcının kişisel notlarını listeler (cari notları hariç).")
    public ResponseEntity<Page<NotDTO>> tumu(HttpServletRequest request,
                                             @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(notService.kullaniciNotlariSayfali(sirketId, kullaniciId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Not detayı", description = "ID'ye göre not detayını getirir")
    public ResponseEntity<NotDTO> idyeGore(@PathVariable Long id) {
        return ResponseEntity.ok(notService.idyeGoreGetir(id));
    }

    @GetMapping("/cari/{cariHesapId}")
    @Operation(summary = "Cari notları", description = "Belirli bir cari hesaba ait notları listeler")
    public ResponseEntity<java.util.List<NotDTO>> cariNotlari(@PathVariable Long cariHesapId) {
        return ResponseEntity.ok(notService.cariNotlari(cariHesapId));
    }

    @PostMapping
    @Operation(summary = "Yeni not oluştur", description = "Yeni bir not oluşturur")
    public ResponseEntity<NotDTO> olustur(@Valid @RequestBody NotDTO dto,
                                           HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notService.olustur(dto, sirketId, kullaniciId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Not güncelle", description = "Not bilgilerini günceller (sahibi veya ADMIN)")
    public ResponseEntity<NotDTO> guncelle(@PathVariable Long id,
                                            @Valid @RequestBody NotDTO dto,
                                            HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(notService.guncelle(id, dto, kullaniciId, request.isUserInRole("ADMIN")));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Not sil", description = "Notu siler (sahibi veya ADMIN)")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        notService.sil(id, kullaniciId, request.isUserInRole("ADMIN"));
        return ResponseEntity.noContent().build();
    }
}