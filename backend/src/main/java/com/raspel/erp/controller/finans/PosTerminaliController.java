package com.raspel.erp.controller.finans;

import com.raspel.erp.dto.finans.PosOzetDTO;
import com.raspel.erp.dto.finans.PosTerminaliDTO;
import com.raspel.erp.entity.finans.PosGunSonu;
import com.raspel.erp.service.finans.PosGunSonuService;
import com.raspel.erp.service.finans.PosTerminaliService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "POS Terminalleri", description = "POS terminali ve komisyon/valör takibi API")
@RestController
@RequestMapping("/api/pos-terminalleri")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class PosTerminaliController {

    private final PosTerminaliService posService;
    private final PosGunSonuService gunSonuService;
    private final com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    private com.raspel.erp.service.sube.SubeErisimService.Kapsam kapsam(HttpServletRequest request, Long sirketId) {
        if (subeErisimService == null) return com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = subeErisimService.kapsam(request, sirketId);
        return k != null ? k : com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
    }

    private void posErisimDogrula(HttpServletRequest request, Long sirketId, Long id) {
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = kapsam(request, sirketId);
        if (k.tumSubeler()) return;
        PosTerminaliDTO mevcut = posService.getir(id);
        if (!k.icerir(mevcut.getSubeId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
    }

    @GetMapping
    @Operation(summary = "POS terminallerini listele")
    public ResponseEntity<List<PosTerminaliDTO>> liste(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null ? posService.liste(sirketId) : posService.liste(sirketId, subeId));
    }

    @GetMapping("/aktif")
    @Operation(summary = "Aktif POS terminallerini listele")
    public ResponseEntity<List<PosTerminaliDTO>> aktif(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null ? posService.aktif(sirketId) : posService.aktif(sirketId, subeId));
    }

    @GetMapping("/ozet")
    @Operation(summary = "POS bazlı özet", description = "Her POS'tan günlük/toplam çekilen tutar ve komisyon özeti")
    public ResponseEntity<List<PosOzetDTO>> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null ? posService.ozet(sirketId) : posService.ozet(sirketId, subeId));
    }

    @GetMapping("/{id}/musteriler")
    @Operation(summary = "POS müşteri detayı", description = "Bir POS terminalinden hangi cariden ne kadar çekildiğini getirir")
    public ResponseEntity<List<java.util.Map<String, Object>>> musteriler(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        posErisimDogrula(request, sirketId, id);
        return ResponseEntity.ok(posService.musteriDetay(sirketId, id));
    }

    @PostMapping("/gun-sonu")
    @Operation(summary = "POS gün sonu", description = "Gün içinde POS'tan çekilen tutarları ilgili banka hesabına aktarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<List<java.util.Map<String, Object>>> gunSonu(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(gunSonuService.gunSonuIsle(sirketId));
    }

    @GetMapping("/gun-sonu/rapor")
    @Operation(summary = "POS gün sonu raporu", description = "POS gün sonu aktarım geçmişini getirir")
    public ResponseEntity<List<PosGunSonu>> gunSonuRapor(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(gunSonuService.rapor(sirketId));
    }

    @PostMapping
    @Operation(summary = "POS terminali oluştur")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<PosTerminaliDTO> olustur(@jakarta.validation.Valid @RequestBody PosTerminaliDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        if (subeId == null) {
            throw new com.raspel.erp.exception.BusinessException("SUBE_ZORUNLU", "Sube secilmelidir");
        }
        dto.setSubeId(subeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(posService.olustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "POS terminalini güncelle")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<PosTerminaliDTO> guncelle(@PathVariable Long id, @jakarta.validation.Valid @RequestBody PosTerminaliDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        posErisimDogrula(request, sirketId, id);
        dto.setSubeId(null);
        return ResponseEntity.ok(posService.guncelle(id, dto, sirketId));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "POS terminalini sil")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        posErisimDogrula(request, sirketId, id);
        posService.sil(id, sirketId);
        return ResponseEntity.noContent().build();
    }
}
