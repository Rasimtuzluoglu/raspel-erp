package com.raspel.erp.controller.tedarik;

import com.raspel.erp.service.tedarik.CerceveAnlasmaService;
import com.raspel.erp.service.tedarik.EslesmeService;
import com.raspel.erp.service.tedarik.TedarikService;
import com.raspel.erp.service.tedarik.TedarikciPuanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Tedarik Merkezi", description = "RFQ, tedarikci teklifleri, cerceve anlasma, 3'lu eslesme ve tedarikci puanlari")
@RestController
@RequestMapping("/api/tedarik")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_READ')")
public class TedarikController {

    private final TedarikService tedarikService;
    private final CerceveAnlasmaService cerceveService;
    private final EslesmeService eslesmeService;
    private final TedarikciPuanService puanService;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---------------------------------------------------------------- cariler

    @GetMapping("/cariler")
    @Operation(summary = "Sirketin aktif carileri (tedarikci arama)")
    public ResponseEntity<List<Map<String, Object>>> cariler(HttpServletRequest r,
                                                             @RequestParam(required = false) String q) {
        return ResponseEntity.ok(tedarikService.cariler(sirket(r), q));
    }

    // ---------------------------------------------------------------- RFQ

    @GetMapping("/rfq/ozet")
    @Operation(summary = "RFQ KPI ozeti")
    public ResponseEntity<Map<String, Object>> rfqOzet(HttpServletRequest r) {
        return ResponseEntity.ok(tedarikService.rfqOzet(sirket(r)));
    }

    @GetMapping("/rfq")
    @Operation(summary = "Filtreli ve sayfali RFQ listesi")
    public ResponseEntity<Page<Map<String, Object>>> rfqListe(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(tedarikService.rfqListe(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/rfq")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Yeni RFQ olustur")
    public ResponseEntity<Map<String, Object>> rfqOlustur(HttpServletRequest r,
                                                          @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(tedarikService.rfqOlustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/rfq/{id}")
    @Operation(summary = "RFQ detayi, kalemleri, tedarikcileri ve teklifleri")
    public ResponseEntity<Map<String, Object>> rfqDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(tedarikService.rfqDetay(sirket(r), id));
    }

    @PutMapping("/rfq/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Taslak RFQ guncelle")
    public ResponseEntity<Map<String, Object>> rfqGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(tedarikService.rfqGuncelle(sirket(r), id, body));
    }

    @DeleteMapping("/rfq/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Taslak RFQ sil")
    public ResponseEntity<Map<String, Object>> rfqSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(tedarikService.rfqSil(sirket(r), id));
    }

    @PostMapping("/rfq/{id}/gonder")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "RFQ'yu tedarikcilere gonder")
    public ResponseEntity<Map<String, Object>> rfqGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(tedarikService.rfqGonder(sirket(r), kullanici(r), id));
    }

    @PostMapping("/rfq/{id}/iptal")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "RFQ iptal")
    public ResponseEntity<Map<String, Object>> rfqIptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(tedarikService.rfqIptal(sirket(r), id));
    }

    @PostMapping("/rfq/{id}/teklif-sec")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Kazanan teklifi sec")
    public ResponseEntity<Map<String, Object>> rfqTeklifSec(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(tedarikService.rfqTeklifSec(sirket(r), id, body));
    }

    @PostMapping("/rfq/{id}/siparise-donustur")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Kazanan teklifi satinalma siparisine donustur")
    public ResponseEntity<Map<String, Object>> rfqSipariseDonustur(HttpServletRequest r, @PathVariable Long id,
                                                                   @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(tedarikService.rfqSipariseDonustur(sirket(r), kullanici(r), id, body));
    }

    // ---------------------------------------------------------------- cerceve anlasma

    @GetMapping("/cerceve-anlasmalar")
    @Operation(summary = "Filtreli ve sayfali cerceve anlasmalar")
    public ResponseEntity<Page<Map<String, Object>>> cerceveListe(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(cerceveService.liste(sirket(r), durum, q, sayfa, boyut));
    }

    @PostMapping("/cerceve-anlasmalar")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Yeni cerceve anlasma olustur")
    public ResponseEntity<Map<String, Object>> cerceveOlustur(HttpServletRequest r,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(cerceveService.olustur(sirket(r), kullanici(r), body));
    }

    @GetMapping("/cerceve-anlasmalar/{id}")
    @Operation(summary = "Cerceve anlasma detayi")
    public ResponseEntity<Map<String, Object>> cerceveDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(cerceveService.detay(sirket(r), id));
    }

    @PutMapping("/cerceve-anlasmalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Cerceve anlasma guncelle")
    public ResponseEntity<Map<String, Object>> cerceveGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(cerceveService.guncelle(sirket(r), id, body));
    }

    @DeleteMapping("/cerceve-anlasmalar/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Cerceve anlasma iptal")
    public ResponseEntity<Map<String, Object>> cerceveSil(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(cerceveService.sil(sirket(r), id));
    }

    @PostMapping("/cerceve-anlasmalar/{id}/kalemler/{kalemId}/kullanim")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Cerceve anlasma kalem kullanimi ekle")
    public ResponseEntity<Map<String, Object>> cerceveKullanim(HttpServletRequest r, @PathVariable Long id,
                                                               @PathVariable Long kalemId,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(cerceveService.kullanimEkle(sirket(r), id, kalemId, body));
    }

    // ---------------------------------------------------------------- 3'lu eslesme

    @GetMapping("/eslesme/ozet")
    @Operation(summary = "3'lu eslesme KPI ozeti")
    public ResponseEntity<Map<String, Object>> eslesmeOzet(HttpServletRequest r) {
        return ResponseEntity.ok(eslesmeService.ozet(sirket(r)));
    }

    @GetMapping("/eslesme")
    @Operation(summary = "3'lu eslesme listesi")
    public ResponseEntity<Page<Map<String, Object>>> eslesme(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(eslesmeService.eslesme(sirket(r), durum, q, sayfa, boyut));
    }

    // ---------------------------------------------------------------- tedarikci puanlari

    @GetMapping("/tedarikciler")
    @Operation(summary = "Tedarikci ozet listesi ve performans puanlari")
    public ResponseEntity<List<Map<String, Object>>> tedarikciler(HttpServletRequest r,
                                                                  @RequestParam(required = false) String q) {
        return ResponseEntity.ok(puanService.tedarikciler(sirket(r), q));
    }

    @GetMapping("/tedarikci-puanlari")
    @Operation(summary = "Tedarikci puan kayitlari")
    public ResponseEntity<Page<Map<String, Object>>> puanlar(
            HttpServletRequest r,
            @RequestParam(required = false) Long cariId,
            @RequestParam(defaultValue = "0") int sayfa,
            @RequestParam(defaultValue = "20") int boyut) {
        return ResponseEntity.ok(puanService.puanlar(sirket(r), cariId, sayfa, boyut));
    }

    @PostMapping("/tedarikci-puanlari")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SATINALMA_WRITE')")
    @Operation(summary = "Tedarikci puani ekle")
    public ResponseEntity<Map<String, Object>> puanEkle(HttpServletRequest r,
                                                        @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(puanService.puanOlustur(sirket(r), kullanici(r), body));
    }
}
