package com.raspel.erp.controller.muhasebe;

import com.raspel.erp.dto.muhasebe.DemirbasAmortismanDTO;
import com.raspel.erp.dto.muhasebe.DemirbasCikisIstek;
import com.raspel.erp.dto.muhasebe.DemirbasDTO;
import com.raspel.erp.dto.muhasebe.DemirbasIslemSonucDTO;
import com.raspel.erp.dto.muhasebe.DemirbasOzetDTO;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.service.muhasebe.DemirbasService;
import com.raspel.erp.service.sube.SubeErisimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Demirbaslar", description = "Demirbas ve amortisman yonetimi API")
@RestController
@RequestMapping("/api/demirbaslar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
public class DemirbasController {

    private final DemirbasService demirbasService;
    private final SubeErisimService subeErisimService;

    private Long sirketId(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        if (sirketId == null) throw new BusinessException("Sirket bilgisi bulunamadi");
        return sirketId;
    }

    private SubeErisimService.Kapsam kapsam(HttpServletRequest request, Long sirketId) {
        SubeErisimService.Kapsam k = subeErisimService != null ? subeErisimService.kapsam(request, sirketId) : null;
        return k != null ? k : SubeErisimService.Kapsam.tumu();
    }

    @GetMapping
    @Operation(summary = "Demirbas listesi", description = "Arama, kategori ve durum filtresiyle sayfali demirbas listesi")
    public ResponseEntity<Page<DemirbasDTO>> listele(
            HttpServletRequest request,
            @RequestParam(required = false) String arama,
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) String durum,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long sirketId = sirketId(request);
        int boyut = Math.max(1, Math.min(size, 200));
        PageRequest pageable = PageRequest.of(Math.max(0, page), boyut);
        return ResponseEntity.ok(demirbasService.listele(sirketId, arama, kategori, durum, pageable,
                kapsam(request, sirketId)));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Demirbas ozeti", description = "Toplam/aktif varlik, maliyet, birikmis amortisman ve net defter degeri")
    public ResponseEntity<DemirbasOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = sirketId(request);
        return ResponseEntity.ok(demirbasService.ozet(sirketId, kapsam(request, sirketId)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Demirbas detayi", description = "Demirbas karti ve islenmis amortisman kayitlari")
    public ResponseEntity<DemirbasDTO> detay(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = sirketId(request);
        return ResponseEntity.ok(demirbasService.getir(id, sirketId, kapsam(request, sirketId)));
    }

    @GetMapping("/{id}/plan")
    @Operation(summary = "Amortisman plani onizleme", description = "Faydali omur boyunca aylik amortisman plani (kaydetmeden)")
    public ResponseEntity<List<DemirbasAmortismanDTO>> plan(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = sirketId(request);
        return ResponseEntity.ok(demirbasService.planOnizleme(id, sirketId, kapsam(request, sirketId)));
    }

    @PostMapping
    @Operation(summary = "Demirbas olustur", description = "Yeni demirbas karti olusturur ve alis yevmiye fisi uretir")
    public ResponseEntity<DemirbasDTO> olustur(@Valid @RequestBody DemirbasDTO dto, HttpServletRequest request) {
        Long sirketId = sirketId(request);
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(demirbasService.olustur(dto, sirketId, kullaniciId, kapsam(request, sirketId)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Demirbas guncelle", description = "Demirbas kartini gunceller; amortisman kaydi varsa finansal alanlar kilitlidir")
    public ResponseEntity<DemirbasDTO> guncelle(@PathVariable Long id,
                                                @RequestBody DemirbasDTO dto,
                                                HttpServletRequest request) {
        Long sirketId = sirketId(request);
        return ResponseEntity.ok(demirbasService.guncelle(id, dto, sirketId, kapsam(request, sirketId)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Demirbas sil", description = "Amortisman kaydi olmayan demirbasi siler ve alis fisi iptal eder")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        Long sirketId = sirketId(request);
        demirbasService.sil(id, sirketId, kapsam(request, sirketId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cikis")
    @Operation(summary = "Satis / iskarta", description = "Demirbasi satis veya iskarta olarak kapatir; cikis yevmiye fisi uretir")
    public ResponseEntity<DemirbasDTO> cikis(@PathVariable Long id,
                                             @RequestBody(required = false) DemirbasCikisIstek istek,
                                             HttpServletRequest request) {
        Long sirketId = sirketId(request);
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(demirbasService.satisYap(id, istek, sirketId, kullaniciId,
                kapsam(request, sirketId)));
    }

    @PostMapping("/donem-isle")
    @Operation(summary = "Donem amortismani isle", description = "Belirtilen yil/ay icin amortismanlari idempotent sekilde isler")
    public ResponseEntity<DemirbasIslemSonucDTO> donemIsle(
            HttpServletRequest request,
            @RequestParam int yil,
            @RequestParam int ay) {
        Long sirketId = sirketId(request);
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(demirbasService.donemIsle(sirketId, yil, ay, kullaniciId,
                kapsam(request, sirketId)));
    }

    @GetMapping("/excel")
    @Operation(summary = "Demirbas listesi Excel", description = "Demirbas listesini XLSX olarak disa aktarir")
    public ResponseEntity<byte[]> excel(HttpServletRequest request) {
        Long sirketId = sirketId(request);
        byte[] xlsx = demirbasService.excel(sirketId, kapsam(request, sirketId));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("demirbaslar.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(xlsx);
    }
}
