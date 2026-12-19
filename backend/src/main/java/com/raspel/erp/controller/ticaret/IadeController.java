package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.IadeDTO;
import com.raspel.erp.service.ticaret.IadeService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

@Tag(name = "İadeler", description = "İade yönetimi API")
@RestController
@RequestMapping("/api/iadeler")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER')")
public class IadeController {

    private final IadeService iadeService;
    private final com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    private com.raspel.erp.service.sube.SubeErisimService.Kapsam kapsam(HttpServletRequest request, Long sirketId) {
        if (subeErisimService == null) return com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = subeErisimService.kapsam(request, sirketId);
        return k != null ? k : com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
    }

    private void iadeErisimDogrula(HttpServletRequest request, Long sirketId, Long iadeId) {
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = kapsam(request, sirketId);
        if (k.tumSubeler()) return;
        IadeDTO mevcut = iadeService.getir(iadeId);
        if (!k.icerir(mevcut.getSubeId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
    }

    @GetMapping
    @Operation(summary = "Tüm iadeleri getir", description = "Tüm iade kayıtlarını listeler")
    public ResponseEntity<Page<IadeDTO>> tumu(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null
                ? iadeService.tumunuGetir(sirketId, pageable)
                : iadeService.tumunuGetir(sirketId, subeId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre iade getir", description = "İade ID'sine göre detayları getirir")
    public ResponseEntity<IadeDTO> getir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        IadeDTO dto = iadeService.getir(id);
        if (!kapsam(request, sirketId).icerir(dto.getSubeId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
        return ResponseEntity.ok(dto);
    }

    @PostMapping
    @Operation(summary = "Yeni iade oluştur", description = "Yeni bir iade kaydı oluşturur")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FATURA_WRITE')")
    public ResponseEntity<IadeDTO> olustur(@Valid @RequestBody IadeDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        dto.setSubeId(kapsam(request, sirketId).aktifSubeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(iadeService.olustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "İade güncelle", description = "İade bilgilerini günceller")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FATURA_WRITE')")
    public ResponseEntity<IadeDTO> guncelle(@PathVariable Long id, @Valid @RequestBody IadeDTO dto,
                                            HttpServletRequest request) {
        iadeErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        dto.setSubeId(null);
        return ResponseEntity.ok(iadeService.guncelle(id, dto));
    }

    @PutMapping("/{id}/durum")
    @Operation(summary = "İade durum güncelle", description = "İade durumunu günceller (TASLAK/TAMAMLANDI/IPTAL)")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FATURA_WRITE')")
    public ResponseEntity<IadeDTO> durumGuncelle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid com.raspel.erp.dto.sistem.DurumGuncelleRequest body,
                                                 HttpServletRequest request) {
        iadeErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        return ResponseEntity.ok(iadeService.durumGuncelle(id, body.getDurum(), body.getYoneticiOnayToken()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "İade sil", description = "İade kaydını siler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FATURA_DELETE')")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        iadeErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        iadeService.sil(id);
        return ResponseEntity.noContent().build();
    }
}
