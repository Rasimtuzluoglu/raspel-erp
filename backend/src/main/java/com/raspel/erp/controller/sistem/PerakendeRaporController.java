package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.PerakendeRaporDTO.*;
import com.raspel.erp.service.sistem.PerakendeRaporService;
import com.raspel.erp.service.sube.SubeErisimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * İP7 perakende rapor paketi. Şube kısıtlı kullanıcılar dahil tüm roller erişebilir;
 * tüm uçlar şube kapsamını servis içinde uygular.
 */
@Tag(name = "Perakende Raporları", description = "Z raporu, şube performansı, stok devir, kampanya-sadakat ROI, kasiyer performansı")
@RestController
@RequestMapping("/api/raporlar/perakende")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class PerakendeRaporController {

    private final PerakendeRaporService perakendeRaporService;
    private final SubeErisimService subeErisimService;

    private SubeErisimService.Kapsam kapsam(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        SubeErisimService.Kapsam k = subeErisimService != null ? subeErisimService.kapsam(request, sirketId) : null;
        return k != null ? k : SubeErisimService.Kapsam.tumu();
    }

    @GetMapping("/z-raporu")
    @Operation(summary = "Gün sonu / Z raporu", description = "Seçili dönemde vardiya, nakit/kart/veresiye, iade, iptal ve kasa farkı özeti")
    public ResponseEntity<ZRaporuDTO> zRaporu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(perakendeRaporService.zRaporu(sirketId, baslangic, bitis, subeId, kapsam(request)));
    }

    @GetMapping("/sube-performansi")
    @Operation(summary = "Şube performansı", description = "Şube bazında ciro, sepet, maliyet, brüt kâr, marj, iade ve iptal karşılaştırması")
    public ResponseEntity<List<SubePerformansDTO>> subePerformansi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(perakendeRaporService.subePerformansi(sirketId, baslangic, bitis, subeId, kapsam(request)));
    }

    @GetMapping("/stok-devir")
    @Operation(summary = "Stok devir hızı ve kayıp", description = "Dönem çıkışı, günlük tüketim, devir günü, hasarlı miktar ve hasar oranı")
    public ResponseEntity<List<StokDevirDTO>> stokDevir(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Integer gun,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(perakendeRaporService.stokDevir(sirketId, baslangic, bitis, gun));
    }

    @GetMapping("/kampanya-sadakat")
    @Operation(summary = "Kampanya ve sadakat ROI", description = "Kampanya indirimi, hediye çeki, puan ve değişim kredisi etkisi")
    public ResponseEntity<KampanyaSadakatDTO> kampanyaSadakat(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(perakendeRaporService.kampanyaSadakat(sirketId, baslangic, bitis, subeId, kapsam(request)));
    }

    @GetMapping("/kasiyer-performansi")
    @Operation(summary = "Kasiyer performansı", description = "Kasiyer bazında vardiya, ciro, sepet, kasa farkı ve iptal sayısı")
    public ResponseEntity<List<KasiyerPerformansDTO>> kasiyerPerformansi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long subeId,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(perakendeRaporService.kasiyerPerformans(sirketId, baslangic, bitis, subeId, kapsam(request)));
    }
}
