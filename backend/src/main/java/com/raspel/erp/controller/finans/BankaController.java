package com.raspel.erp.controller.finans;

import com.raspel.erp.dto.finans.BankaDTO;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaManuelHareketIstek;
import com.raspel.erp.service.finans.BankaMutabakatService;
import com.raspel.erp.service.finans.BankaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.raspel.erp.entity.finans.Banka;

import java.util.List;

@Tag(name = "Bankalar", description = "Banka yönetimi API")
@RestController
@RequestMapping("/api/bankalar")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class BankaController {

    private final BankaService bankaService;
    private final BankaMutabakatService bankaMutabakatService;
    private final com.raspel.erp.config.security.YetkiKontrol yetkiKontrol;

    @GetMapping
    @Operation(summary = "Tüm bankaları getir", description = "Şirkete ait tüm banka hesaplarını listeler")
    public ResponseEntity<Page<BankaDTO>> tumBankalariGetir(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(bankaService.tumBankalariGetir(sirketId, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Banka özeti", description = "Bankalar ekranı KPI özetini (hesap/bakiye/eşleşmemiş hareket) döndürür")
    public ResponseEntity<com.raspel.erp.dto.finans.BankaOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(bankaService.ozet(sirketId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre banka getir", description = "Banka ID'sine göre detayları getirir")
    public ResponseEntity<BankaDTO> bankaGetir(@PathVariable Long id) {
        return ResponseEntity.ok(bankaService.bankaGetir(id));
    }

    @PostMapping
    @Operation(summary = "Yeni banka oluştur", description = "Yeni bir banka hesabı oluşturur")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<BankaDTO> bankaOlustur(@RequestBody @jakarta.validation.Valid BankaDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(bankaService.bankaOlustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Banka güncelle", description = "Banka bilgilerini günceller")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<BankaDTO> bankaGuncelle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid BankaDTO dto) {
        return ResponseEntity.ok(bankaService.bankaGuncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Banka sil", description = "Bankayı siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> bankaSil(@PathVariable Long id) {
        bankaService.bankaSil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/hareketler")
    @Operation(summary = "Banka hareketlerini getir", description = "Belirli bir banka hesabına ait hareketleri ve mutabakat satırlarını listeler")
    public ResponseEntity<List<BankaHareketiDTO>> hareketler(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(bankaMutabakatService.listele(id, sirketId));
    }

    @PostMapping("/{id}/hareketler")
    @Operation(summary = "Manuel banka hareketi ekle", description = "Banka hesabına manuel borç/alacak hareketi ekler (ADMIN/MUHASEBE veya FINANS_WRITE)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<BankaHareketiDTO> hareketEkle(@PathVariable Long id,
                                                        @Valid @RequestBody BankaManuelHareketIstek istek,
                                                        HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bankaService.hareketEkle(id, istek, sirketId, kullaniciId));
    }

    @DeleteMapping("/{id}/hareketler/{hareketId}")
    @Operation(summary = "Manuel banka hareketi sil", description = "Manuel olarak eklenmiş banka hareketini siler (ADMIN/MUHASEBE veya FINANS_WRITE)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<Void> hareketSil(@PathVariable Long id, @PathVariable Long hareketId,
                                           HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        bankaService.hareketSilManuel(id, hareketId, sirketId, kullaniciId);
        return ResponseEntity.noContent().build();
    }
}