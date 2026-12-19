package com.raspel.erp.controller.finans;

import com.raspel.erp.dto.finans.KasaDTO;
import com.raspel.erp.dto.finans.KasaHareketDTO;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.finans.KasaService;
import com.raspel.erp.service.sube.SubeErisimService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

@Tag(name = "Kasalar", description = "Kasa yönetimi API")
@RestController
@RequestMapping("/api/kasalar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class KasaController {

    private final KasaService kasaService;
    private final SubeErisimService subeErisimService;

    private SubeErisimService.Kapsam kapsam(HttpServletRequest request, Long sirketId) {
        if (subeErisimService == null) return SubeErisimService.Kapsam.tumu();
        SubeErisimService.Kapsam k = subeErisimService.kapsam(request, sirketId);
        return k != null ? k : SubeErisimService.Kapsam.tumu();
    }

    private void kasaErisimDogrula(HttpServletRequest request, Long sirketId, Long kasaId) {
        SubeErisimService.Kapsam k = kapsam(request, sirketId);
        if (k.tumSubeler()) return;
        KasaDTO mevcut = kasaService.kasaGetir(kasaId);
        if (!k.icerir(mevcut.getSubeId())) {
            throw new AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
    }

    @GetMapping
    @Operation(summary = "Tüm kasaları getir", description = "Şirkete ait tüm kasaları listeler")
    public ResponseEntity<Page<KasaDTO>> tumu(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null
                ? kasaService.tumKasalarGetir(sirketId, pageable)
                : kasaService.tumKasalarGetir(sirketId, subeId, pageable));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Kasa özeti", description = "Kasa ekranı KPI özetini (kasa/bakiye/bugünkü gelir-gider) döndürür")
    public ResponseEntity<com.raspel.erp.dto.finans.KasaOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null
                ? kasaService.ozet(sirketId)
                : kasaService.ozet(sirketId, subeId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre kasa getir", description = "Kasa ID'sine göre detayları getirir")
    public ResponseEntity<KasaDTO> getir(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        KasaDTO dto = kasaService.kasaGetir(id);
        if (!kapsam(request, sirketId).icerir(dto.getSubeId())) {
            throw new AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
        return ResponseEntity.ok(dto);
    }

    @PostMapping
    @Operation(summary = "Yeni kasa oluştur", description = "Yeni bir kasa oluşturur; kasa secili subeye baglanir")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<KasaDTO> olustur(@RequestBody @jakarta.validation.Valid KasaDTO dto, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long subeId = kapsam(request, sirketId).aktifSubeId();
        if (subeId == null) {
            throw new BusinessException("SUBE_ZORUNLU", "Sube secilmelidir");
        }
        dto.setSubeId(subeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(kasaService.kasaOlustur(dto, sirketId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kasa güncelle", description = "Kasa bilgilerini günceller")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<KasaDTO> guncelle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid KasaDTO dto,
                                            HttpServletRequest request) {
        kasaErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        dto.setSubeId(null);
        return ResponseEntity.ok(kasaService.kasaGuncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Kasa sil", description = "Kasayı siler (ADMIN veya FINANS_DELETE yetkisi)")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FINANS_DELETE')")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        kasaErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        kasaService.kasaSil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/hareketler")
    @Operation(summary = "Kasa hareketlerini getir", description = "Belirli bir kasaya ait hareketleri listeler")
    public ResponseEntity<List<KasaHareketDTO>> hareketler(@PathVariable Long id, HttpServletRequest request) {
        kasaErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        return ResponseEntity.ok(kasaService.kasaHareketleriGetir(id));
    }

    @GetMapping("/gun-sonu")
    @Operation(summary = "Kasa gün sonu (Z raporu)",
            description = "Seçilen tarih için kasa nakit akışı, ödeme yöntemi kırılımı ve günün satışları. "
                    + "kasaId verilmezse şirketin tüm kasaları döner.")
    public ResponseEntity<List<com.raspel.erp.dto.finans.KasaGunSonuDTO>> gunSonu(
            HttpServletRequest request,
            @RequestParam(required = false) Long kasaId,
            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate tarih) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        SubeErisimService.Kapsam k = kapsam(request, sirketId);
        if (kasaId != null) {
            kasaErisimDogrula(request, sirketId, kasaId);
        }
        Long subeId = k.aktifSubeId();
        return ResponseEntity.ok(subeId == null
                ? kasaService.gunSonu(sirketId, kasaId, tarih)
                : kasaService.gunSonu(sirketId, subeId, kasaId, tarih));
    }

    @PostMapping("/{id}/hareketler")
    @Operation(summary = "Kasa hareketi ekle", description = "Kasaya yeni bir hareket (giriş/çıkış) ekler")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE')")
    public ResponseEntity<KasaHareketDTO> hareketEkle(@PathVariable Long id, @RequestBody @jakarta.validation.Valid KasaHareketDTO dto,
                                                      HttpServletRequest request) {
        kasaErisimDogrula(request, (Long) request.getAttribute("sirketId"), id);
        dto.setKasaId(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(kasaService.hareketEkle(dto));
    }

    @PostMapping("/aktar")
    @Operation(summary = "Kasalar arası aktarım", description = "Bir kasadan diğer kasaya para aktarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Void> aktar(
            @RequestBody KasaAktarRequest request,
            HttpServletRequest httpRequest) {
        Long sirketId = (Long) httpRequest.getAttribute("sirketId");
        kasaErisimDogrula(httpRequest, sirketId, request.kaynakKasaId);
        kasaErisimDogrula(httpRequest, sirketId, request.hedefKasaId);
        kasaService.kasaAktar(request.kaynakKasaId, request.hedefKasaId, request.tutar, request.aciklama, sirketId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/bankaya-aktar")
    @Operation(summary = "Kasadan bankaya aktarım", description = "Kasadan banka hesabına para aktarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Void> bankayaAktar(
            @RequestBody KasaBankayaAktarRequest request,
            HttpServletRequest httpRequest) {
        Long sirketId = (Long) httpRequest.getAttribute("sirketId");
        kasaErisimDogrula(httpRequest, sirketId, request.kasaId);
        kasaService.kasaBankayaAktar(request.kasaId, request.bankaId, request.tutar, request.aciklama, sirketId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/bankadan-aktar")
    @Operation(summary = "Bankadan kasaya aktarım", description = "Banka hesabından kasaya para aktarır")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
    public ResponseEntity<Void> bankadanAktar(
            @RequestBody BankaKasayaAktarRequest request,
            HttpServletRequest httpRequest) {
        Long sirketId = (Long) httpRequest.getAttribute("sirketId");
        kasaErisimDogrula(httpRequest, sirketId, request.kasaId());
        kasaService.bankaKasayaAktar(request.bankaId(), request.kasaId(), request.tutar(), request.aciklama(), sirketId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/hareketler/{hareketId}")
    @Operation(summary = "Kasa hareketi sil", description = "Kasa hareketini siler (ADMIN veya FINANS_DELETE)")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FINANS_DELETE')")
    public ResponseEntity<Void> hareketSil(@PathVariable Long hareketId, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        SubeErisimService.Kapsam k = kapsam(request, sirketId);
        if (!k.tumSubeler()) {
            KasaDTO kasa = kasaService.hareketKasasi(hareketId);
            if (!k.icerir(kasa.getSubeId())) {
                throw new AccessDeniedException("Bu subeye erisim yetkiniz yok");
            }
        }
        kasaService.hareketSil(hareketId);
        return ResponseEntity.noContent().build();
    }

    record KasaAktarRequest(Long kaynakKasaId, Long hedefKasaId, java.math.BigDecimal tutar, String aciklama) {}
    record KasaBankayaAktarRequest(Long kasaId, Long bankaId, java.math.BigDecimal tutar, String aciklama) {}
    record BankaKasayaAktarRequest(Long bankaId, Long kasaId, java.math.BigDecimal tutar, String aciklama) {}
}
