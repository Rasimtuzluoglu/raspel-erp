package com.raspel.erp.controller.finans;

import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.service.finans.MasrafService;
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
import com.raspel.erp.entity.finans.Masraf;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

@Tag(name = "Masraflar", description = "Masraf yönetimi API")
@RestController
@RequestMapping("/api/masraflar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class MasrafController {

    private final MasrafService masrafService;

    @GetMapping
    @Operation(summary = "Tüm masrafları getir", description = "Tüm masraf kayıtlarını listeler")
    public ResponseEntity<Page<MasrafDTO>> tumu(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(masrafService.tumunuGetir(sirketId, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Masraf KPI özeti",
            description = "Bu ay/bu yıl toplam masraf, bu yıl KDV toplamı ve toplam kayıt sayısı")
    public ResponseEntity<com.raspel.erp.dto.finans.MasrafOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(masrafService.ozet(sirketId));
    }

    @GetMapping("/filtreli")
    @Operation(summary = "Masraf ara/filtrele (sayfalı)",
            description = "Kategori, tarih aralığı, masraf merkezi, proje ve kategori/açıklama/belge no araması")
    public ResponseEntity<Page<MasrafDTO>> filtreli(
            HttpServletRequest request,
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate baslangic,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate bitis,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String masrafMerkezi,
            @RequestParam(required = false) Long projeId,
            @PageableDefault(size = 50, sort = "tarih", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(masrafService.filtreli(sirketId, kategori, baslangic, bitis, q,
                masrafMerkezi, projeId, pageable));
    }

    @GetMapping("/masraf-merkezi")
    @Operation(summary = "Masraf merkezi raporu",
            description = "Tarih aralığında masraf merkezi kırılımlı adet/tutar/matrah/KDV toplamları")
    public ResponseEntity<Map<String, Object>> masrafMerkeziRaporu(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(masrafService.masrafMerkeziRaporu(sirketId, baslangic, bitis));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre masraf getir", description = "Masraf ID'sine göre detayları getirir")
    public ResponseEntity<MasrafDTO> getir(@PathVariable Long id) {
        return ResponseEntity.ok(masrafService.getir(id));
    }

    @PostMapping
    @Operation(summary = "Yeni masraf oluştur", description = "Yeni bir masraf kaydı oluşturur")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<MasrafDTO> olustur(@Valid @RequestBody MasrafDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(masrafService.olustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Masraf güncelle", description = "Masraf bilgilerini günceller")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<MasrafDTO> guncelle(@PathVariable Long id, @Valid @RequestBody MasrafDTO dto) {
        return ResponseEntity.ok(masrafService.guncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Masraf sil", description = "Masraf kaydını siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        masrafService.sil(id);
        return ResponseEntity.noContent().build();
    }
}