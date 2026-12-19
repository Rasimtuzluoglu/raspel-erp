package com.raspel.erp.controller.sube;

import com.raspel.erp.dto.sube.SubeTransferDTO;
import com.raspel.erp.dto.sube.SubeTransferTransitDTO;
import com.raspel.erp.service.sube.SubeErisimService;
import com.raspel.erp.service.sube.SubeTransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Şube Transferleri", description = "Çok kalemli şube/depo transferi ve transit stok API")
@RestController
@RequestMapping("/api/sube-transferler")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class SubeTransferController {

    private final SubeTransferService subeTransferService;
    private final SubeErisimService subeErisimService;

    private SubeErisimService.Kapsam kapsam(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        SubeErisimService.Kapsam k = subeErisimService != null ? subeErisimService.kapsam(request, sirketId) : null;
        return k != null ? k : SubeErisimService.Kapsam.tumu();
    }

    @GetMapping
    @Operation(summary = "Şube transferlerini listele", description = "Durum filtresi ve şube kapsamıyla transferleri listeler")
    public ResponseEntity<List<SubeTransferDTO>> listele(@RequestParam(required = false) String durum,
                                                         HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(subeTransferService.listele(sirketId, durum, kapsam(request)));
    }

    @GetMapping("/transit")
    @Operation(summary = "Transit (yolda) stok", description = "Sevk edilip henüz kabul edilmeyen stok miktarlarını döndürür")
    public ResponseEntity<List<SubeTransferTransitDTO>> transit(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(subeTransferService.transitListesi(sirketId, kapsam(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Şube transferi detayı")
    public ResponseEntity<SubeTransferDTO> detay(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(subeTransferService.detay(id, sirketId, kapsam(request)));
    }

    @PostMapping
    @Operation(summary = "Şube transferi taslağı oluştur")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
    public ResponseEntity<SubeTransferDTO> olustur(@Valid @RequestBody SubeTransferDTO dto,
                                                   HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(subeTransferService.olustur(dto, sirketId, kullaniciId, kapsam(request)));
    }

    @PostMapping("/{id}/onayla")
    @Operation(summary = "Şube transferini onayla")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubeTransferDTO> onayla(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(subeTransferService.onayla(id, sirketId, kullaniciId, kapsam(request)));
    }

    @PostMapping("/{id}/reddet")
    @Operation(summary = "Şube transferini reddet")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubeTransferDTO> reddet(@PathVariable Long id,
                                                  @RequestBody(required = false) SubeTransferDTO.RedIstek istek,
                                                  HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(subeTransferService.reddet(id, istek != null ? istek.sebep() : null,
                sirketId, kullaniciId, kapsam(request)));
    }

    @PostMapping("/{id}/iptal")
    @Operation(summary = "Şube transferini iptal et")
    public ResponseEntity<SubeTransferDTO> iptal(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(subeTransferService.iptal(id, sirketId, kullaniciId, kapsam(request)));
    }

    @PostMapping("/{id}/sevk")
    @Operation(summary = "Transferi sevk et", description = "Kaynak depodan stok düşer; kabul edilene kadar transit sayılır")
    public ResponseEntity<SubeTransferDTO> sevk(@PathVariable Long id,
                                                @RequestBody(required = false) SubeTransferDTO istek,
                                                HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(subeTransferService.sevkEt(id, istek, sirketId, kullaniciId, kapsam(request)));
    }

    @PostMapping("/{id}/kabul")
    @Operation(summary = "Transferi teslim al", description = "Kalem bazında teslim/fire miktarlarıyla hedef depoya ekler")
    public ResponseEntity<SubeTransferDTO> kabul(@PathVariable Long id,
                                                 @RequestBody(required = false) SubeTransferDTO istek,
                                                 HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(subeTransferService.kabulEt(id, istek, sirketId, kullaniciId, kapsam(request)));
    }
}
