package com.raspel.erp.controller.envanter;

import com.raspel.erp.dto.envanter.*;
import com.raspel.erp.dto.sube.DepoLokasyonDTO;
import com.raspel.erp.dto.ticaret.SiparisToplamaDTO;
import com.raspel.erp.service.envanter.StokZekasiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Stok Zekası", description = "Uyumluluk, alternatif, rulo, lokasyon, toplama/rezervasyon, sayım oturumu ve stok analitiği")
@RestController
@RequestMapping("/api/stok-zekasi")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class StokZekasiController {

    private final StokZekasiService service;

    @GetMapping("/ozet")
    @Operation(summary = "Stok zekası özeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest request) {
        return ResponseEntity.ok(service.stokZekasiOzeti(sirketId(request)));
    }

    // --- Uyumluluk / alternatif ---
    @GetMapping("/iliskiler")
    public ResponseEntity<List<StokIliskisiDTO>> iliskiler(
            HttpServletRequest request,
            @RequestParam(required = false) Long stokId,
            @RequestParam(required = false) String tur) {
        return ResponseEntity.ok(service.iliskiler(sirketId(request), stokId, tur));
    }

    @PostMapping("/iliskiler")
    public ResponseEntity<StokIliskisiDTO> iliskiKaydet(HttpServletRequest request, @RequestBody StokIliskisiDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.iliskiKaydet(sirketId(request), dto));
    }

    @DeleteMapping("/iliskiler/{id}")
    public ResponseEntity<Void> iliskiSil(HttpServletRequest request, @PathVariable Long id) {
        service.iliskiSil(sirketId(request), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stoklar/{stokId}/uyumlu")
    public ResponseEntity<List<StokIliskisiDTO>> uyumlu(HttpServletRequest request, @PathVariable Long stokId) {
        return ResponseEntity.ok(service.uyumluUrunler(sirketId(request), stokId));
    }

    @GetMapping("/stoklar/{stokId}/alternatifler")
    public ResponseEntity<List<StokIliskisiDTO>> alternatifler(HttpServletRequest request, @PathVariable Long stokId) {
        return ResponseEntity.ok(service.alternatifler(sirketId(request), stokId));
    }

    // --- Rulo ---
    @GetMapping("/rulolar")
    public ResponseEntity<List<StokSeriDTO>> rulolar(HttpServletRequest request,
                                                      @RequestParam(required = false) Long depoId,
                                                      @RequestParam(required = false) Long stokId) {
        return ResponseEntity.ok(service.rulolar(sirketId(request), depoId, stokId));
    }

    @PostMapping("/rulo-giris")
    public ResponseEntity<StokSeriDTO> ruloGiris(HttpServletRequest request, @RequestBody RuloGirisDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.ruloGiris(sirketId(request), dto, kullaniciId(request)));
    }

    @PostMapping("/rulo-cikis")
    public ResponseEntity<Map<String, Object>> ruloCikis(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long stokId = longVal(body, "stokId");
        Long depoId = longVal(body, "depoId");
        BigDecimal miktar = decVal(body, "miktar");
        String aciklama = body.get("aciklama") != null ? String.valueOf(body.get("aciklama")) : null;
        return ResponseEntity.ok(service.ruloCikis(sirketId(request), stokId, depoId, miktar, kullaniciId(request), aciklama));
    }

    // --- Lokasyon ---
    @GetMapping("/lokasyonlar")
    public ResponseEntity<List<DepoLokasyonDTO>> lokasyonlar(HttpServletRequest request,
                                                              @RequestParam(required = false) Long depoId) {
        return ResponseEntity.ok(service.lokasyonlar(sirketId(request), depoId));
    }

    @PostMapping("/lokasyonlar")
    public ResponseEntity<DepoLokasyonDTO> lokasyonKaydet(HttpServletRequest request, @RequestBody DepoLokasyonDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.lokasyonKaydet(sirketId(request), dto));
    }

    @DeleteMapping("/lokasyonlar/{id}")
    public ResponseEntity<Void> lokasyonSil(HttpServletRequest request, @PathVariable Long id) {
        service.lokasyonSil(sirketId(request), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/lokasyonlar/{id}/stok")
    public ResponseEntity<DepoLokasyonDTO.LokasyonStokDTO> lokasyonStok(
            HttpServletRequest request, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.lokasyonStokAyarla(sirketId(request), id,
                longVal(body, "stokId"), decVal(body, "miktar")));
    }

    // --- Analitik ---
    @GetMapping("/yaslandirma")
    public ResponseEntity<Map<String, Object>> yaslandirma(HttpServletRequest request) {
        return ResponseEntity.ok(service.yaslandirma(sirketId(request)));
    }

    @GetMapping("/stoklar/{stokId}/hareket-gecmisi")
    public ResponseEntity<List<Map<String, Object>>> hareketGecmisi(
            HttpServletRequest request, @PathVariable Long stokId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis) {
        return ResponseEntity.ok(service.hareketGecmisi(sirketId(request), stokId, baslangic, bitis));
    }

    // --- Toplama / rezervasyon ---
    @GetMapping("/toplamalar")
    public ResponseEntity<List<SiparisToplamaDTO>> toplamalar(HttpServletRequest request,
                                                               @RequestParam(required = false) String durum,
                                                               @RequestParam(required = false) Long siparisId) {
        return ResponseEntity.ok(service.toplamalar(sirketId(request), durum, siparisId));
    }

    @PostMapping("/toplamalar")
    public ResponseEntity<SiparisToplamaDTO> toplamaOlustur(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long siparisId = longVal(body, "siparisId");
        if (siparisId == null) throw new com.raspel.erp.exception.BusinessException("Sipariş seçilmelidir");
        return ResponseEntity.status(HttpStatus.CREATED).body(service.toplamaOlustur(
                sirketId(request), siparisId, longVal(body, "depoId"), kullaniciId(request)));
    }

    @GetMapping("/toplamalar/{id}")
    public ResponseEntity<SiparisToplamaDTO> toplamaGetir(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.toplamaGetir(sirketId(request), id));
    }

    @PostMapping("/toplamalar/{id}/tara")
    public ResponseEntity<Map<String, Object>> toplamaTara(HttpServletRequest request, @PathVariable Long id,
                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.toplamaTara(sirketId(request), id,
                body.get("barkod") != null ? String.valueOf(body.get("barkod")) : null));
    }

    @PostMapping("/toplamalar/{id}/kalem/{kalemId}/topla")
    public ResponseEntity<SiparisToplamaDTO.KalemDTO> kalemTopla(
            HttpServletRequest request, @PathVariable Long id, @PathVariable Long kalemId,
            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.kalemTopla(sirketId(request), id, kalemId, decVal(body, "miktar"),
                longVal(body, "seriId"), longVal(body, "lokasyonId"),
                body.get("notlar") != null ? String.valueOf(body.get("notlar")) : null));
    }

    @PutMapping("/toplamalar/{id}/kalem/{kalemId}/fark-nedeni")
    public ResponseEntity<SiparisToplamaDTO> kalemFarkNedeni(HttpServletRequest request, @PathVariable Long id,
                                                              @PathVariable Long kalemId, @RequestBody Map<String, Object> body) {
        String neden = body.get("neden") != null ? String.valueOf(body.get("neden"))
                : (body.get("farkNedeni") != null ? String.valueOf(body.get("farkNedeni")) : null);
        return ResponseEntity.ok(service.kalemFarkNedeni(sirketId(request), id, kalemId, neden));
    }

    @PostMapping("/toplamalar/{id}/tamamla")
    public ResponseEntity<SiparisToplamaDTO> toplamaTamamla(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.toplamaTamamla(sirketId(request), id));
    }

    @PostMapping("/toplamalar/{id}/iptal")
    public ResponseEntity<SiparisToplamaDTO> toplamaIptal(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.toplamaIptal(sirketId(request), id));
    }

    // --- Sayım oturumu ---
    @GetMapping("/sayim-oturumlari")
    public ResponseEntity<List<StokSayimOturumDTO>> sayimOturumlari(HttpServletRequest request) {
        return ResponseEntity.ok(service.sayimOturumlari(sirketId(request)));
    }

    @PostMapping("/sayim-oturumlari")
    public ResponseEntity<StokSayimOturumDTO> sayimOturumuOlustur(HttpServletRequest request,
                                                                  @RequestBody(required = false) Map<String, Object> body) {
        Long depoId = body != null ? longVal(body, "depoId") : null;
        String baslik = body != null && body.get("baslik") != null ? String.valueOf(body.get("baslik")) : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(service.sayimOturumuOlustur(
                sirketId(request), depoId, baslik, kullaniciId(request)));
    }

    @GetMapping("/sayim-oturumlari/{id}")
    public ResponseEntity<StokSayimOturumDTO> sayimOturumuGetir(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.sayimOturumuGetir(sirketId(request), id));
    }

    @PostMapping("/sayim-oturumlari/{id}/tara")
    public ResponseEntity<StokSayimDTO> sayimTara(HttpServletRequest request, @PathVariable Long id,
                                                  @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.sayimOturumuTara(sirketId(request), id,
                body.get("barkod") != null ? String.valueOf(body.get("barkod")) : null, decVal(body, "adet")));
    }

    @PutMapping("/sayim-oturumlari/{id}/satir/{satirId}")
    public ResponseEntity<StokSayimDTO> sayimSatir(HttpServletRequest request, @PathVariable Long id,
                                                    @PathVariable Long satirId, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.sayimSatirGuncelle(sirketId(request), id, satirId, decVal(body, "sayilanMiktar") != null ? decVal(body, "sayilanMiktar") : decVal(body, "sayilan")));
    }

    @PostMapping("/sayim-oturumlari/{id}/tamamla")
    public ResponseEntity<StokSayimOturumDTO> sayimTamamla(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.sayimOturumuTamamla(sirketId(request), id));
    }

    @PostMapping("/sayim-oturumlari/{id}/iptal")
    public ResponseEntity<StokSayimOturumDTO> sayimIptal(HttpServletRequest request, @PathVariable Long id) {
        return ResponseEntity.ok(service.sayimOturumuIptal(sirketId(request), id));
    }

    private Long sirketId(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullaniciId(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    private static Long longVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null || String.valueOf(body.get(key)).isBlank()) return null;
        Object v = body.get(key);
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static BigDecimal decVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null || String.valueOf(body.get(key)).isBlank()) return null;
        Object v = body.get(key);
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try { return new BigDecimal(String.valueOf(v).trim().replace(',', '.')); } catch (Exception e) { return null; }
    }
}
