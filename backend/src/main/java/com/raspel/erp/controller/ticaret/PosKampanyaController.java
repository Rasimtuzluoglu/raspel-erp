package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.HediyeCekiDTO;
import com.raspel.erp.dto.ticaret.PosAyarDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaHesaplamaIstek;
import com.raspel.erp.dto.ticaret.YoneticiOnayDTO;
import com.raspel.erp.dto.ticaret.YoneticiOnayIstek;
import com.raspel.erp.service.ticaret.HediyeCekiService;
import com.raspel.erp.service.ticaret.PosKampanyaMotoruService;
import com.raspel.erp.service.ticaret.PosKampanyaService;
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

@Tag(name = "POS Kampanyaları", description = "POS kampanya/indirim motoru, kupon, hediye çeki ve yönetici onayı API")
@RestController
@RequestMapping("/api/pos-kampanyalar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class PosKampanyaController {

    private final PosKampanyaService kampanyaService;
    private final PosKampanyaMotoruService motorService;
    private final HediyeCekiService hediyeCekiService;

    // ---------------- Kampanyalar ----------------

    @GetMapping
    @Operation(summary = "Kampanyaları listele", description = "Şirketin POS kampanyalarını öncelik sırasına göre listeler")
    public ResponseEntity<List<PosKampanyaDTO>> liste(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(kampanyaService.liste(sirketId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Kampanya detayı")
    public ResponseEntity<PosKampanyaDTO> getir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(kampanyaService.getir(id, sirketId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Kampanya oluştur")
    public ResponseEntity<PosKampanyaDTO> olustur(@Valid @RequestBody PosKampanyaDTO dto,
                                                  HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        if (sirketId != null) dto.setSirketId(sirketId);
        return ResponseEntity.status(HttpStatus.CREATED).body(kampanyaService.olustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Kampanya güncelle")
    public ResponseEntity<PosKampanyaDTO> guncelle(@PathVariable Long id,
                                                   @Valid @RequestBody PosKampanyaDTO dto,
                                                   HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        if (sirketId != null) dto.setSirketId(sirketId);
        return ResponseEntity.ok(kampanyaService.guncelle(id, dto, sirketId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Kampanya sil")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        kampanyaService.sil(id, sirketId);
        return ResponseEntity.noContent().build();
    }

    // ---------------- Hesaplama / onay ----------------

    @PostMapping("/hesapla")
    @Operation(summary = "Sepet kampanya hesabı (önizleme)", description = "Sepet, kupon, hediye çeki ve manuel indirim için uygulanacak kampanyaları ve toplamları hesaplar")
    public ResponseEntity<PosKampanyaHesaplamaDTO> hesapla(
            @Valid @RequestBody PosKampanyaHesaplamaIstek istek,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(motorService.hesapla(sirketId, istek));
    }

    @PostMapping("/yonetici-onay")
    @Operation(summary = "Yönetici onayı al", description = "Manuel indirim onay eşiği aşıldığında yönetici bilgileriyle 5 dakikalık onay token'ı üretir")
    public ResponseEntity<YoneticiOnayDTO> yoneticiOnay(
            @Valid @RequestBody YoneticiOnayIstek istek,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(motorService.yoneticiOnayla(sirketId, istek));
    }

    // ---------------- Ayarlar ----------------

    @GetMapping("/ayarlar")
    @Operation(summary = "POS ayarları", description = "Yönetici onay eşiklerini döndürür")
    public ResponseEntity<PosAyarDTO> ayarGetir(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(kampanyaService.ayarGetir(sirketId));
    }

    @PutMapping("/ayarlar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "POS ayarlarını güncelle", description = "Manuel indirim için yönetici onay eşiklerini kaydeder")
    public ResponseEntity<PosAyarDTO> ayarGuncelle(@RequestBody PosAyarDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(kampanyaService.ayarGuncelle(dto, sirketId));
    }

    // ---------------- Hediye çekleri ----------------

    @GetMapping("/hediye-cekleri")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Hediye çeklerini listele")
    public ResponseEntity<List<HediyeCekiDTO>> hediyeCekleri(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(hediyeCekiService.liste(sirketId));
    }

    @PostMapping("/hediye-cekleri")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Hediye çeki oluştur")
    public ResponseEntity<HediyeCekiDTO> hediyeCekiOlustur(@Valid @RequestBody HediyeCekiDTO dto,
                                                           HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(hediyeCekiService.olustur(dto, sirketId));
    }

    @PutMapping("/hediye-cekleri/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    @Operation(summary = "Hediye çeki güncelle", description = "Aktiflik, açıklama ve geçerlilik tarihlerini günceller; tutar/bakiye değiştirilemez")
    public ResponseEntity<HediyeCekiDTO> hediyeCekiGuncelle(@PathVariable Long id,
                                                            @RequestBody HediyeCekiDTO dto,
                                                            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(hediyeCekiService.guncelle(id, dto, sirketId));
    }

    @GetMapping("/hediye-cekleri/kod/{kod}")
    @Operation(summary = "Hediye çeki sorgula", description = "Kodun bakiyesini ve geçerliliğini sorgular (kasiyer/POS)")
    public ResponseEntity<HediyeCekiDTO> hediyeCekiKod(@PathVariable String kod, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(hediyeCekiService.getirKod(kod, sirketId));
    }
}
