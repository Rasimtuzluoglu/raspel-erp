package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.*;
import com.raspel.erp.service.ticaret.CrmAnketService;
import com.raspel.erp.service.ticaret.CrmMusteriOperasyonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "CRM Operasyon", description = "Musteri profili/ozel gun, fiyat gecmisi, ziyaret, sikayet ve memnuniyet anketleri")
@RestController
@RequestMapping("/api/crm")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class CrmOperasyonController {

    private final CrmMusteriOperasyonService operasyonService;
    private final CrmAnketService anketService;

    // ---------------- Profil / ozel gun / fiyat gecmisi ----------------

    @GetMapping("/musteriler/{cariId}/profil")
    @Operation(summary = "Musteri profili", description = "Dogum gunu/ayi ve ozel gun listesini getirir")
    public ResponseEntity<CrmMusteriProfilDTO> profil(HttpServletRequest request, @PathVariable Long cariId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.profil(sirketId, cariId));
    }

    @PutMapping("/musteriler/{cariId}/profil")
    @Operation(summary = "Musteri profilini kaydet", description = "Dogum gunu/ayi (yil yok) ve iletisim izni")
    public ResponseEntity<CrmMusteriProfilDTO> profilKaydet(
            HttpServletRequest request, @PathVariable Long cariId,
            @RequestBody CrmMusteriProfilDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.profilKaydet(sirketId, cariId, dto));
    }

    @PostMapping("/musteriler/{cariId}/ozel-gunler")
    @Operation(summary = "Ozel gun ekle", description = "Musteriye ait yillik ozel gun ekler")
    public ResponseEntity<CrmOzelGunDTO> ozelGunEkle(
            HttpServletRequest request, @PathVariable Long cariId,
            @RequestBody CrmOzelGunDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.status(HttpStatus.CREATED).body(operasyonService.ozelGunEkle(sirketId, cariId, dto));
    }

    @DeleteMapping("/ozel-gunler/{id}")
    @Operation(summary = "Ozel gun sil", description = "Ozel gunu siler")
    public ResponseEntity<Void> ozelGunSil(HttpServletRequest request, @PathVariable Long id) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        operasyonService.ozelGunSil(sirketId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/musteriler/{cariId}/fiyat-gecmisi")
    @Operation(summary = "Cari fiyat gecmisi", description = "Cariye ozel fiyat degisikliklerini listeler")
    public ResponseEntity<List<CrmFiyatGecmisDTO>> fiyatGecmisi(
            HttpServletRequest request, @PathVariable Long cariId,
            @RequestParam(required = false) Long stokId,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.fiyatGecmisi(sirketId, cariId, stokId, limit));
    }

    // ---------------- Ziyaret ----------------

    @GetMapping("/ziyaretler")
    @Operation(summary = "Ziyaretler", description = "Planlanan/gerceklesen musteri ziyaretlerini listeler")
    public ResponseEntity<List<CrmZiyaretDTO>> ziyaretler(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long temsilciId,
            @RequestParam(required = false) Long cariId,
            @RequestParam(required = false) String durum) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.ziyaretler(sirketId, baslangic, bitis, temsilciId, cariId, durum));
    }

    @PostMapping("/ziyaretler")
    @Operation(summary = "Ziyaret planla", description = "Yeni musteri ziyareti planlar")
    public ResponseEntity<CrmZiyaretDTO> ziyaretOlustur(
            HttpServletRequest request, @RequestBody CrmZiyaretDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED).body(operasyonService.ziyaretOlustur(sirketId, dto, kullaniciId));
    }

    @PutMapping("/ziyaretler/{id}")
    @Operation(summary = "Ziyaret guncelle", description = "Ziyaret bilgilerini gunceller")
    public ResponseEntity<CrmZiyaretDTO> ziyaretGuncelle(
            HttpServletRequest request, @PathVariable Long id, @RequestBody CrmZiyaretDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.ziyaretGuncelle(sirketId, id, dto));
    }

    @PatchMapping("/ziyaretler/{id}/durum")
    @Operation(summary = "Ziyaret durumu", description = "Ziyareti tamamlandi/iptal isaretler")
    public ResponseEntity<CrmZiyaretDTO> ziyaretDurum(
            HttpServletRequest request, @PathVariable Long id,
            @RequestBody Map<String, Object> govde) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        String durum = govde != null && govde.get("durum") != null ? String.valueOf(govde.get("durum")) : null;
        String notlar = govde != null && govde.get("notlar") != null ? String.valueOf(govde.get("notlar")) : null;
        return ResponseEntity.ok(operasyonService.ziyaretDurum(sirketId, id, durum, notlar));
    }

    @DeleteMapping("/ziyaretler/{id}")
    @Operation(summary = "Ziyaret sil", description = "Ziyareti siler")
    public ResponseEntity<Void> ziyaretSil(HttpServletRequest request, @PathVariable Long id) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        operasyonService.ziyaretSil(sirketId, id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- Sikayet ----------------

    @GetMapping("/sikayetler")
    @Operation(summary = "Sikayetler", description = "Musteri sikayetlerini durum/atanan/arama filtresiyle listeler")
    public ResponseEntity<List<CrmSikayetDTO>> sikayetler(
            HttpServletRequest request,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) Long cariId,
            @RequestParam(required = false) Long atananKullaniciId,
            @RequestParam(required = false) String q) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.sikayetler(sirketId, durum, cariId, atananKullaniciId, q));
    }

    @PostMapping("/sikayetler")
    @Operation(summary = "Sikayet olustur", description = "Musteri sikayeti kaydi olusturur")
    public ResponseEntity<CrmSikayetDTO> sikayetOlustur(
            HttpServletRequest request, @RequestBody CrmSikayetDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED).body(operasyonService.sikayetOlustur(sirketId, dto, kullaniciId));
    }

    @PutMapping("/sikayetler/{id}")
    @Operation(summary = "Sikayet guncelle", description = "Sikayet bilgilerini gunceller")
    public ResponseEntity<CrmSikayetDTO> sikayetGuncelle(
            HttpServletRequest request, @PathVariable Long id, @RequestBody CrmSikayetDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(operasyonService.sikayetGuncelle(sirketId, id, dto));
    }

    @PatchMapping("/sikayetler/{id}/durum")
    @Operation(summary = "Sikayet durumu", description = "Sikayeti cozuldu/kapandi isaretler; cozum notu zorunludur")
    public ResponseEntity<CrmSikayetDTO> sikayetDurum(
            HttpServletRequest request, @PathVariable Long id,
            @RequestBody Map<String, Object> govde) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        String durum = govde != null && govde.get("durum") != null ? String.valueOf(govde.get("durum")) : null;
        String cozumNotu = govde != null && govde.get("cozumNotu") != null ? String.valueOf(govde.get("cozumNotu")) : null;
        return ResponseEntity.ok(operasyonService.sikayetDurum(sirketId, id, durum, cozumNotu));
    }

    @DeleteMapping("/sikayetler/{id}")
    @Operation(summary = "Sikayet sil", description = "Sikayeti siler")
    public ResponseEntity<Void> sikayetSil(HttpServletRequest request, @PathVariable Long id) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        operasyonService.sikayetSil(sirketId, id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- Anket ----------------

    @GetMapping("/anketler")
    @Operation(summary = "Anketler", description = "Memnuniyet anketi sablonlarini listeler")
    public ResponseEntity<List<CrmAnketDTO>> anketler(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anketService.anketler(sirketId));
    }

    @PostMapping("/anketler")
    @Operation(summary = "Anket olustur", description = "Yeni NPS/CSAT anket sablonu olusturur")
    public ResponseEntity<CrmAnketDTO> anketOlustur(
            HttpServletRequest request, @RequestBody CrmAnketDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED).body(anketService.anketOlustur(sirketId, dto, kullaniciId));
    }

    @PutMapping("/anketler/{id}")
    @Operation(summary = "Anket guncelle", description = "Anket sablonunu gunceller")
    public ResponseEntity<CrmAnketDTO> anketGuncelle(
            HttpServletRequest request, @PathVariable Long id, @RequestBody CrmAnketDTO dto) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anketService.anketGuncelle(sirketId, id, dto));
    }

    @DeleteMapping("/anketler/{id}")
    @Operation(summary = "Anket sil", description = "Cevabi olmayan anketi siler")
    public ResponseEntity<Void> anketSil(HttpServletRequest request, @PathVariable Long id) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        anketService.anketSil(sirketId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/anketler/{id}/davet")
    @Operation(summary = "Anket daveti olustur", description = "Musteri icin tek kullanimlik public anket linki uretir")
    public ResponseEntity<CrmAnketDavetiDTO> davetOlustur(
            HttpServletRequest request, @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> govde) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        Long cariId = govde != null && govde.get("cariHesapId") instanceof Number n
                ? n.longValue() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(anketService.davetOlustur(sirketId, id, cariId, kullaniciId));
    }

    @GetMapping("/anketler/cevaplar")
    @Operation(summary = "Anket cevaplari", description = "Musteri bazinda veya tum anket cevaplarini listeler")
    public ResponseEntity<List<CrmAnketCevapDTO>> cevaplar(
            HttpServletRequest request,
            @RequestParam(required = false) Long cariId,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anketService.cevaplar(sirketId, cariId, limit));
    }
}
