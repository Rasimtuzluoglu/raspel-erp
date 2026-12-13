package com.raspel.erp.controller.ik;

import com.raspel.erp.dto.ik.PersonelIzinDTO;
import com.raspel.erp.service.ik.PersonelIzinService;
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
import java.util.List;
import java.util.Map;
import com.raspel.erp.entity.ik.Personel;

@Tag(name = "Personel İzin", description = "Personel izin yönetimi API")
@RestController
@RequestMapping("/api/personel-izin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'DRIVER')")
public class PersonelIzinController {

    private final PersonelIzinService personelIzinService;

    @GetMapping
    @Operation(summary = "Tüm izinleri getir", description = "Şirkete ait tüm personel izinlerini listeler")
    public ResponseEntity<Page<PersonelIzinDTO>> tumu(HttpServletRequest request,
                                                       @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(personelIzinService.tumunuGetir(sirketId, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "İzin KPI özeti",
            description = "Bekleyen/onaylanan/reddedilen izin sayıları ve bugün izinli personel sayısı")
    public ResponseEntity<com.raspel.erp.dto.ik.IzinOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(personelIzinService.ozet(sirketId));
    }

    @GetMapping("/filtreli")
    @Operation(summary = "İzin ara/filtrele (sayfalı)",
            description = "Durum, personel, tarih aralığı ve personel adı/izin türü/açıklama araması")
    public ResponseEntity<Page<PersonelIzinDTO>> filtreli(
            HttpServletRequest request,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) Long personelId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate baslangic,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate bitis,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 50, sort = "baslangic", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(personelIzinService.filtreli(sirketId, durum, personelId, baslangic, bitis, q, pageable));
    }

    @GetMapping("/personel/{personelId}")
    @Operation(summary = "Personele göre izinleri getir", description = "Belirli bir personele ait izinleri listeler")
    public ResponseEntity<List<PersonelIzinDTO>> personelIzinleri(@PathVariable Long personelId) {
        return ResponseEntity.ok(personelIzinService.personelIzınleri(personelId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre izin getir", description = "İzin ID'sine göre detayları getirir")
    public ResponseEntity<PersonelIzinDTO> getir(@PathVariable Long id) {
        return ResponseEntity.ok(personelIzinService.getir(id));
    }

    @PostMapping
    @Operation(summary = "Yeni izin oluştur", description = "Yeni bir personel izni oluşturur")
    public ResponseEntity<PersonelIzinDTO> olustur(@Valid @RequestBody PersonelIzinDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(personelIzinService.olustur(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "İzin güncelle", description = "İzin bilgilerini günceller")
    public ResponseEntity<PersonelIzinDTO> guncelle(@PathVariable Long id, @Valid @RequestBody PersonelIzinDTO dto) {
        return ResponseEntity.ok(personelIzinService.guncelle(id, dto));
    }

    @PutMapping("/{id}/durum")
    @Operation(summary = "İzin durum güncelle", description = "İzin durumunu günceller (onayla/reddet)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<PersonelIzinDTO> durumGuncelle(
            @PathVariable Long id,
            @RequestBody @jakarta.validation.Valid com.raspel.erp.dto.sistem.DurumGuncelleRequest body,
            HttpServletRequest request) {
        // Faz 0.7: onaylayan bilgisi istemciden ALINMAZ (sahte onay imzası
        // üretilememesi için) JWT sahibinden (displayName/username) türetilir.
        String onaylayan = (String) request.getAttribute("displayName");
        if (onaylayan == null || onaylayan.isBlank()) {
            onaylayan = (String) request.getAttribute("username");
        }
        return ResponseEntity.ok(personelIzinService.durumGuncelle(id, body.getDurum(), onaylayan));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "İzin sil", description = "İzin kaydını siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        personelIzinService.sil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/hak/{personelId}")
    @Operation(summary = "Yıllık izin bakiyesi",
            description = "Hak ediş + devir - onaylanan; yıl verilmezse içinde bulunulan yıl")
    public ResponseEntity<com.raspel.erp.dto.ik.IzinHakkiDTO> hakOzet(
            @PathVariable Long personelId,
            @RequestParam(required = false) Integer yil) {
        return ResponseEntity.ok(personelIzinService.hakOzet(personelId, yil));
    }

    @PutMapping("/hak/{personelId}")
    @Operation(summary = "Yıllık izin hakkı güncelle",
            description = "Yıl bazında hak ediş/devir override'ı (upsert)")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<com.raspel.erp.dto.ik.IzinHakkiDTO> hakGuncelle(
            @PathVariable Long personelId,
            @RequestBody com.raspel.erp.dto.ik.IzinHakkiDTO dto) {
        return ResponseEntity.ok(personelIzinService.hakGuncelle(personelId, dto));
    }
}