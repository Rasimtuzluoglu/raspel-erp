package com.raspel.erp.controller.ticaret;

import com.raspel.erp.dto.ticaret.*;
import com.raspel.erp.service.ticaret.CrmAnalitikService;
import com.raspel.erp.service.ticaret.CrmMusteriOperasyonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "CRM Musteri Zekasi", description = "Musteri analitikleri, risk sinyalleri, segmentler, karlilik, temsilci performansi, teklif donusumu ve memnuniyet")
@RestController
@RequestMapping("/api/crm/zeka")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class CrmZekaController {

    private final CrmAnalitikService analitikService;
    private final CrmMusteriOperasyonService operasyonService;

    @GetMapping("/ozet")
    @Operation(summary = "CRM ozeti", description = "Musteri zekasi ozet kartlarini ve oncelikli listeleri getirir")
    public ResponseEntity<CrmOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.ozet(sirketId));
    }

    @PostMapping("/yenile")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Analizi yenile", description = "Metrikleri, risk sinyallerini, urun iliskilerini ve ozel gun gorevlerini yeniden hesaplar")
    public ResponseEntity<CrmOzetDTO> yenile(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.yenile(sirketId));
    }

    @GetMapping("/musteriler")
    @Operation(summary = "Musteri zekasi listesi", description = "Segment, risk ve temsilci filtresiyle musteri metriklerini listeler")
    public ResponseEntity<CrmMusteriListesiDTO> musteriler(
            HttpServletRequest request,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String segment,
            @RequestParam(required = false) String risk,
            @RequestParam(required = false) Long temsilciId,
            @RequestParam(required = false, defaultValue = "0") Integer sayfa,
            @RequestParam(required = false, defaultValue = "25") Integer boyut) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.musteriler(sirketId, q, segment, risk, temsilciId, sayfa, boyut));
    }

    @GetMapping("/musteriler/{cariId}")
    @Operation(summary = "Musteri 360 zekasi", description = "Musteri profilini, metriklerini, risk sinyalini, acik gorevlerini ve onerilerini getirir")
    public ResponseEntity<CrmMusteriZekasiDTO> musteri(HttpServletRequest request, @PathVariable Long cariId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.musteriZekasi(sirketId, cariId, operasyonService));
    }

    @GetMapping("/musteriler/{cariId}/oneriler")
    @Operation(summary = "Urun onerileri", description = "Musteriye ozel kisisel ve birlikte alinan urun onerilerini getirir")
    public ResponseEntity<List<CrmUrunOneriDTO>> oneriler(HttpServletRequest request, @PathVariable Long cariId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.oneriler(sirketId, cariId));
    }

    @GetMapping("/segmentler")
    @Operation(summary = "Segment ozetleri", description = "Segment bazinda musteri adedi, ciro, kar ve riskli sayi")
    public ResponseEntity<List<CrmSegmentOzetDTO>> segmentler(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.segmentOzetleri(sirketId));
    }

    @GetMapping("/karlilik")
    @Operation(summary = "Musteri karliligi", description = "Donem bazinda cari/ciro/maliyet/brut kar marji")
    public ResponseEntity<List<CrmKarlilikSatirDTO>> karlilik(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long temsilciId,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.karlilik(sirketId, baslangic, bitis, temsilciId, limit));
    }

    @GetMapping("/temsilciler")
    @Operation(summary = "Temsilci performansi", description = "Temsilci bazinda ciro, kar, risk gorevi, ziyaret, teklif, sikayet ve memnuniyet")
    public ResponseEntity<List<CrmTemsilciPerformansDTO>> temsilciler(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.temsilciler(sirketId, baslangic, bitis));
    }

    @GetMapping("/teklif-donusum")
    @Operation(summary = "Teklif donusumu", description = "Tekliflerin siparis/fatura donusum orani, tutar bazli oran ve ortalama donusum suresi")
    public ResponseEntity<CrmTeklifDonusumDTO> teklifDonusum(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long temsilciId) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.teklifDonusum(sirketId, baslangic, bitis, temsilciId));
    }

    @GetMapping("/risk-sinyalleri")
    @Operation(summary = "Risk sinyalleri", description = "Musteri kayip risk sinyallerini durum filtresiyle listeler")
    public ResponseEntity<List<CrmRiskSinyaliDTO>> riskSinyalleri(
            HttpServletRequest request,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.riskSinyalleri(sirketId, durum, limit));
    }

    @PostMapping("/risk-sinyalleri/{id}/yoksay")
    @Operation(summary = "Risk sinyalini yoksay", description = "Sinyali kapatir ve bagli acik gorevi iptal eder")
    public ResponseEntity<CrmRiskSinyaliDTO> riskYoksay(
            HttpServletRequest request, @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> govde) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        String neden = govde != null && govde.get("neden") != null ? String.valueOf(govde.get("neden")) : null;
        return ResponseEntity.ok(analitikService.riskYoksay(sirketId, id, neden, kullaniciId));
    }

    @GetMapping("/memnuniyet")
    @Operation(summary = "Memnuniyet ozeti", description = "NPS/CSAT ozeti ve son cevaplar")
    public ResponseEntity<CrmMemnuniyetOzetDTO> memnuniyet(
            HttpServletRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long temsilciId,
            @RequestParam(required = false) Long cariId,
            @RequestParam(required = false) Integer limit) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(analitikService.memnuniyet(sirketId, baslangic, bitis, temsilciId, cariId, limit));
    }
}
