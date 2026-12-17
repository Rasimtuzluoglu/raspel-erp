package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.SiparisDTO;
import com.raspel.erp.service.ticaret.SiparisService;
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
import java.util.Map;

@Tag(name = "Siparişler", description = "Sipariş yönetimi API")
@RestController
@RequestMapping("/api/siparisler")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER')")
public class SiparisController {

    private final SiparisService siparisService;

    @GetMapping
    @Operation(summary = "Tüm siparişleri getir", description = "Tüm siparişleri listeler")
    public ResponseEntity<Page<SiparisDTO>> tumu(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(siparisService.tumunuGetir(sirketId, pageable, soforKullaniciId(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre sipariş getir", description = "Sipariş ID'sine göre detayları getirir")
    public ResponseEntity<SiparisDTO> getir(@PathVariable Long id, HttpServletRequest request) {
        return ResponseEntity.ok(siparisService.getir(id, soforKullaniciId(request)));
    }

    /**
     * Faz 0.4: Yalnızca DRIVER rolündeki (ve ADMIN/USER olmayan) kullanıcı için
     * sipariş görünürlüğünü kendine atananlarla sınırlamak üzere kullanıcı id'si döner.
     */
    private Long soforKullaniciId(HttpServletRequest request) {
        if (request.isUserInRole("DRIVER") && !request.isUserInRole("ADMIN") && !request.isUserInRole("USER")) {
            return (Long) request.getAttribute("kullaniciId");
        }
        return null;
    }

    @PostMapping
    @Operation(summary = "Yeni sipariş oluştur", description = "Yeni bir sipariş oluşturur")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SIPARIS_WRITE')")
    public ResponseEntity<SiparisDTO> olustur(HttpServletRequest request, @Valid @RequestBody SiparisDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        SiparisDTO olusan = com.raspel.erp.support.MukerrerKayitRetry.calistir(
                () -> siparisService.olustur(dto, sirketId),
                e -> com.raspel.erp.support.MukerrerKayitRetry.kisitMi(e, "uk_siparis_no_sirket"));
        return ResponseEntity.status(HttpStatus.CREATED).body(olusan);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sipariş güncelle", description = "Sipariş bilgilerini günceller")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SIPARIS_WRITE')")
    public ResponseEntity<SiparisDTO> guncelle(@PathVariable Long id, @Valid @RequestBody SiparisDTO dto) {
        return ResponseEntity.ok(siparisService.guncelle(id, dto));
    }

    @PutMapping("/{id}/durum")
    @Operation(summary = "Sipariş durum güncelle", description = "Sipariş durumunu günceller")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SIPARIS_WRITE')")
    public ResponseEntity<SiparisDTO> durumGuncelle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid com.raspel.erp.dto.sistem.DurumGuncelleRequest body) {
        return ResponseEntity.ok(siparisService.durumGuncelle(id, body.getDurum()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Sipariş sil", description = "Siparişi siler")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SIPARIS_DELETE')")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        siparisService.sil(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/sofor-ata")
    @Operation(summary = "Siparişe şoför ata", description = "Siparişe şoför atar ve Teslimatlar'a yansıtır")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SIPARIS_WRITE')")
    public ResponseEntity<SiparisDTO> soforAta(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> govde,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long driverId = govde != null && govde.get("driverId") != null
                ? Long.valueOf(govde.get("driverId").toString()) : null;
        return ResponseEntity.ok(siparisService.soforAta(id, driverId, sirketId));
    }

    @PostMapping("/{id}/is-emri")
    @Operation(summary = "Siparişten iş emri oluştur", description = "Siparişi bir personele atayarak iş emri oluşturur")
    public ResponseEntity<com.raspel.erp.entity.sistem.Gorev> isEmriOlustur(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> govde) {
        Long personelId = govde != null && govde.get("personelId") != null
                ? Long.valueOf(govde.get("personelId").toString()) : null;
        String aciklama = govde != null ? (String) govde.get("aciklama") : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(siparisService.isEmriOlustur(id, personelId, aciklama));
    }
}
