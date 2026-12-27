package com.raspel.erp.controller.destek;

import com.raspel.erp.service.destek.CanliDestekService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Canli Destek", description = "Canli destek oturumlari, mesajlasma ve widget ayarlari")
@RestController
@RequestMapping("/api/canli-destek")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CANLI_DESTEK_READ')")
public class CanliDestekController {

    private final CanliDestekService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping("/oturumlar")
    @Operation(summary = "Filtreli ve sayfali canli destek oturumlari")
    public ResponseEntity<Page<Map<String, Object>>> oturumlar(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(service.oturumlar(sirket(r), durum, sayfa, boyut));
    }

    @GetMapping("/oturumlar/{id}")
    @Operation(summary = "Canli destek oturumu detayi (ziyaretci mesajlarini okundu isaretler)")
    public ResponseEntity<Map<String, Object>> oturum(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.oturumDetay(sirket(r), id));
    }

    @PostMapping("/oturumlar/{id}/mesaj")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CANLI_DESTEK_WRITE')")
    @Operation(summary = "Oturuma ajan mesaji gonder")
    public ResponseEntity<Map<String, Object>> mesaj(HttpServletRequest r, @PathVariable Long id,
                                                     @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.mesajGonder(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/oturumlar/{id}/kapat")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CANLI_DESTEK_WRITE')")
    @Operation(summary = "Canli destek oturumunu kapat")
    public ResponseEntity<Map<String, Object>> kapat(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.kapat(sirket(r), id));
    }

    @GetMapping("/ayar")
    @Operation(summary = "Widget ayarlarini getir (yoksa varsayilanla olustur)")
    public ResponseEntity<Map<String, Object>> ayar(HttpServletRequest r) {
        return ResponseEntity.ok(service.ayar(sirket(r)));
    }

    @PutMapping("/ayar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CANLI_DESTEK_WRITE')")
    @Operation(summary = "Widget ayarlarini guncelle")
    public ResponseEntity<Map<String, Object>> ayarGuncelle(HttpServletRequest r,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.ayarGuncelle(sirket(r), body));
    }

    @PostMapping("/ayar/anahtar-yenile")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CANLI_DESTEK_WRITE')")
    @Operation(summary = "Widget anahtarini yenile")
    public ResponseEntity<Map<String, Object>> anahtarYenile(HttpServletRequest r) {
        return ResponseEntity.ok(service.ayarAnahtarYenile(sirket(r)));
    }
}
