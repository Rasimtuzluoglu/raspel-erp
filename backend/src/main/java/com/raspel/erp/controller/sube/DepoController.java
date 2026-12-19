package com.raspel.erp.controller.sube;

import com.raspel.erp.dto.sube.DepoDTO;
import com.raspel.erp.dto.sube.DepoStokDTO;
import com.raspel.erp.dto.sube.DepoDetayOzetDTO;
import com.raspel.erp.service.sube.DepoService;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.envanter.Stok;

@Tag(name = "Depolar", description = "Depo yönetimi API")
@RestController
@RequestMapping("/api/depolar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class DepoController {

    private final DepoService depoService;
    private final com.raspel.erp.service.sube.DepoExportService depoExportService;
    private final com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    private com.raspel.erp.service.sube.SubeErisimService.Kapsam kapsam(HttpServletRequest req, Long sirketId) {
        if (subeErisimService == null) return com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = subeErisimService.kapsam(req, sirketId);
        return k != null ? k : com.raspel.erp.service.sube.SubeErisimService.Kapsam.tumu();
    }

    private void depoErisimDogrula(HttpServletRequest req, Long depoId) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        com.raspel.erp.service.sube.SubeErisimService.Kapsam k = kapsam(req, sirketId);
        if (k.tumSubeler()) return;
        DepoDTO depo = depoService.getir(depoId);
        if (!k.icerir(depo.getSubeId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
    }

    @GetMapping
    @Operation(summary = "Tüm depoları getir", description = "Filtreli ve sayfalı depo listesi")
    public ResponseEntity<Page<DepoDTO>> tumu(
            HttpServletRequest req,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long subeId,
            @RequestParam(required = false) Boolean aktif,
            @RequestParam(required = false) Boolean kritik,
            @PageableDefault(size = 20) Pageable pageable) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        Long etkinSubeId = kapsam(req, sirketId).aktifSubeId();
        if (etkinSubeId == null) etkinSubeId = subeId;
        return ResponseEntity.ok(depoService.tumunuGetir(sirketId, q, etkinSubeId, aktif, kritik, pageable));
    }

    @GetMapping("/export")
    @Operation(summary = "Depolar CSV dışa aktarma", description = "tur=liste|stok|transfer")
    public ResponseEntity<byte[]> export(
            @RequestParam(defaultValue = "liste") String tur,
            @RequestParam(required = false) Long depoId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long subeId,
            @RequestParam(required = false) Boolean aktif,
            @RequestParam(required = false) Boolean kritik,
            @RequestParam(required = false) Boolean sifir,
            @RequestParam(required = false) String durum,
            HttpServletRequest req) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        Long etkinSubeId = kapsam(req, sirketId).aktifSubeId();
        if (etkinSubeId == null) etkinSubeId = subeId;
        byte[] veri = depoExportService.csv(tur, sirketId, depoId, q, etkinSubeId, aktif, kritik, sifir, durum);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"depolar-" + tur + ".csv\"")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(veri);
    }

    @GetMapping("/{id}/ozet")
    @Operation(summary = "Depo operasyon özeti", description = "Tek depo için KPI ve son hareketler")
    public ResponseEntity<DepoDetayOzetDTO> detayOzet(@PathVariable Long id, HttpServletRequest req) {
        depoErisimDogrula(req, id);
        return ResponseEntity.ok(depoService.detayOzet(id));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Depo özeti", description = "Depolar ekranı KPI özetini (depo/stok/talep sayıları) döndürür")
    public ResponseEntity<com.raspel.erp.dto.sube.DepoOzetDTO> ozet(HttpServletRequest req) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        return ResponseEntity.ok(depoService.ozet(sirketId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre depo getir", description = "Depo ID'sine göre detayları getirir")
    public ResponseEntity<DepoDTO> getir(@PathVariable Long id, HttpServletRequest req) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        DepoDTO dto = depoService.getir(id);
        if (!kapsam(req, sirketId).icerir(dto.getSubeId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bu subeye erisim yetkiniz yok");
        }
        return ResponseEntity.ok(dto);
    }

    @PostMapping
    @Operation(summary = "Yeni depo oluştur", description = "Yeni bir depo oluşturur (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepoDTO> olustur(@Valid @RequestBody DepoDTO dto, HttpServletRequest req) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        dto.setSirketId(sirketId);
        return ResponseEntity.status(HttpStatus.CREATED).body(depoService.olustur(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Depo güncelle", description = "Depo bilgilerini günceller (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepoDTO> guncelle(@PathVariable Long id, @Valid @RequestBody DepoDTO dto) {
        return ResponseEntity.ok(depoService.guncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Depo sil", description = "Depoyu siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        depoService.sil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stok-dagilimi")
    @Operation(summary = "Stok depo dağılımı", description = "Şirketteki tüm stokların depo bazlı kırılımını getirir")
    public ResponseEntity<List<DepoStokDTO>> stokDagilimi(HttpServletRequest req) {
        Long sirketId = (Long) req.getAttribute("sirketId");
        Long subeId = kapsam(req, sirketId).aktifSubeId();
        return ResponseEntity.ok(subeId == null
                ? depoService.stokDagilimi(sirketId)
                : depoService.stokDagilimi(sirketId, subeId));
    }

    @GetMapping("/{id}/stoklar")
    @Operation(summary = "Depo stoklarını getir", description = "Belirli bir depodaki stokları listeler")
    public ResponseEntity<List<DepoStokDTO>> depoStoklari(@PathVariable Long id, HttpServletRequest req) {
        depoErisimDogrula(req, id);
        return ResponseEntity.ok(depoService.depoStoklari(id));
    }

    @GetMapping("/{id}/stoklar/sayfali")
    @Operation(summary = "Depo stokları (sayfalı)", description = "Arama, kritik/sıfır filtresi ve sayfalama")
    public ResponseEntity<Page<DepoStokDTO>> stokSayfali(
            @PathVariable Long id,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean kritik,
            @RequestParam(required = false) Boolean sifir,
            @PageableDefault(size = 20) Pageable pageable,
            HttpServletRequest req) {
        depoErisimDogrula(req, id);
        return ResponseEntity.ok(depoService.stokSayfali(id, q, kritik, sifir, pageable));
    }

    @GetMapping("/{id}/hareketler")
    @Operation(summary = "Depo hareket geçmişi", description = "Tip filtresi ve sayfalama ile stok hareketleri")
    public ResponseEntity<Page<com.raspel.erp.dto.sube.DepoHareketDTO>> hareketler(
            @PathVariable Long id,
            @RequestParam(required = false) String tip,
            @PageableDefault(size = 20) Pageable pageable,
            HttpServletRequest req) {
        depoErisimDogrula(req, id);
        return ResponseEntity.ok(depoService.hareketler(id, tip, pageable));
    }

    @PostMapping("/{id}/stok-ekle")
    @Operation(summary = "Depoya stok ekle", description = "Depoya stok girişi yapar")
    public ResponseEntity<DepoStokDTO> stokEkle(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                                HttpServletRequest req) {
        depoErisimDogrula(req, id);
        Long stokId = Long.valueOf(body.get("stokId").toString());
        BigDecimal miktar = new BigDecimal(body.get("miktar").toString());
        Long kullaniciId = (Long) req.getAttribute("kullaniciId");
        return ResponseEntity.ok(depoService.stokEkle(id, stokId, miktar, kullaniciId));
    }

    @PostMapping("/{id}/stok-cikar")
    @Operation(summary = "Depodan stok çıkar", description = "Depodan stok çıkışı yapar")
    public ResponseEntity<DepoStokDTO> stokCikar(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                                 HttpServletRequest req) {
        depoErisimDogrula(req, id);
        Long stokId = Long.valueOf(body.get("stokId").toString());
        BigDecimal miktar = new BigDecimal(body.get("miktar").toString());
        Long kullaniciId = (Long) req.getAttribute("kullaniciId");
        return ResponseEntity.ok(depoService.stokCikar(id, stokId, miktar, kullaniciId));
    }

    @PostMapping("/transfer")
    @Operation(summary = "Depolar arası stok transferi",
            description = "İki depo arasında anında (onaysız) stok transferi yapar. Onay akışını " +
                    "atladığı için yalnızca ADMIN kullanabilir.")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> stokTransfer(@RequestBody Map<String, Object> body) {
        Long kaynakDepoId = Long.valueOf(body.get("kaynakDepoId").toString());
        Long hedefDepoId = Long.valueOf(body.get("hedefDepoId").toString());
        Long stokId = Long.valueOf(body.get("stokId").toString());
        BigDecimal miktar = new BigDecimal(body.get("miktar").toString());
        depoService.stokTransfer(kaynakDepoId, hedefDepoId, stokId, miktar);
        return ResponseEntity.ok().build();
    }
}