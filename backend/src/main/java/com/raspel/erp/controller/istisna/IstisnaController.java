package com.raspel.erp.controller.istisna;

import com.raspel.erp.service.istisna.IstisnaFiltre;
import com.raspel.erp.service.istisna.IstisnaOlayYayinlayici;
import com.raspel.erp.service.istisna.IstisnaTespitServisi;
import com.raspel.erp.service.istisna.IstisnaVakaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Istisna Yonetim Merkezi", description = "Istisna vakalari, cozum adimlari, SLA ve eskalasyon islemleri")
@RestController
@RequestMapping("/api/istisnalar")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_READ')")
public class IstisnaController {

    private final IstisnaVakaService vakaService;
    private final IstisnaTespitServisi tespitServisi;
    private final IstisnaOlayYayinlayici olayYayinlayici;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    @GetMapping
    @Operation(summary = "Filtreli ve sayfali istisna listesi")
    public ResponseEntity<Page<Map<String, Object>>> liste(
            HttpServletRequest r,
            @RequestParam(required = false) String kapsam,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String onem,
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) String kuralKodu,
            @RequestParam(required = false) String kaynak,
            @RequestParam(required = false) Long sorumluKullaniciId,
            @RequestParam(required = false) String sorumluRol,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Boolean gecikmis,
            @RequestParam(required = false) Boolean yaklasan,
            @RequestParam(required = false) Boolean eskalasyonda,
            @RequestParam(required = false) String siralama,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        IstisnaFiltre filtre = IstisnaFiltre.builder()
                .kullaniciId(kullanici(r)).kapsam(kapsam).durum(durum).onem(onem)
                .kategori(kategori).kuralKodu(kuralKodu).kaynak(kaynak)
                .sorumluKullaniciId(sorumluKullaniciId).sorumluRol(sorumluRol).q(q)
                .baslangic(baslangic).bitis(bitis).gecikmis(gecikmis).yaklasan(yaklasan)
                .eskalasyonda(eskalasyonda).siralama(siralama).build();
        return ResponseEntity.ok(vakaService.liste(sirket(r), filtre, page, size));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Istisna KPI ozeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(vakaService.ozet(sirket(r), kullanici(r)));
    }

    @GetMapping("/benim")
    @Operation(summary = "Bana atanan ve rol kuyrugumdaki aktif istisnalar")
    public ResponseEntity<Page<Map<String, Object>>> benim(HttpServletRequest r,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(vakaService.benim(sirket(r), kullanici(r), page, size));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Atama icin aktif kullanicilar")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(vakaService.kullanicilar(sirket(r)));
    }

    @GetMapping("/roller")
    @Operation(summary = "Atama ve eskalasyon icin roller")
    public ResponseEntity<List<String>> roller(HttpServletRequest r) {
        return ResponseEntity.ok(vakaService.roller(sirket(r)));
    }

    @GetMapping("/kaynak/{kaynakTuru}/{kaynakId}")
    @Operation(summary = "Belirli kayda bagli acik istisnalar")
    public ResponseEntity<List<Map<String, Object>>> kaynakIstisnalari(HttpServletRequest r,
                                                                       @PathVariable String kaynakTuru,
                                                                       @PathVariable Long kaynakId) {
        return ResponseEntity.ok(vakaService.kaynakIstisnalari(sirket(r), kaynakTuru, kaynakId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Istisna detayi (adimlar, zaman cizelgesi, kanit)")
    public ResponseEntity<Map<String, Object>> detay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(vakaService.detay(sirket(r), id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Manuel istisna olustur")
    public ResponseEntity<Map<String, Object>> olustur(HttpServletRequest r,
                                                       @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.manuelOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Istisna baslik/aciklama/kategori guncelle")
    public ResponseEntity<Map<String, Object>> guncelle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.guncelle(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/{id}/ata")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Istisnayi kullanici veya role ata")
    public ResponseEntity<Map<String, Object>> ata(HttpServletRequest r, @PathVariable Long id,
                                                   @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.ata(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/{id}/ustlen")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Rol kuyrugundaki istisnayi ustlen")
    public ResponseEntity<Map<String, Object>> ustlen(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(vakaService.ustlen(sirket(r), kullanici(r), id));
    }

    @PostMapping("/{id}/durum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Istisna durumunu degistir")
    public ResponseEntity<Map<String, Object>> durum(HttpServletRequest r, @PathVariable Long id,
                                                     @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.durumGuncelle(sirket(r), kullanici(r), id, body, isAdmin(r)));
    }

    @PostMapping("/{id}/yeniden-ac")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Kapanmis istisnayi gerekceyle yeniden ac")
    public ResponseEntity<Map<String, Object>> yenidenAc(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.yenidenAc(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/{id}/son-tarih")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_ADMIN')")
    @Operation(summary = "SLA son tarihini gerekceyle uzat")
    public ResponseEntity<Map<String, Object>> sonTarih(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.sonTarihUzat(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/{id}/adim")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Vakaya cozum adimi ekle")
    public ResponseEntity<Map<String, Object>> adimEkle(HttpServletRequest r, @PathVariable Long id,
                                                        @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.adimEkle(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/{id}/adim/{adimId}")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Cozum adimini tamamla veya geri al")
    public ResponseEntity<Map<String, Object>> adimTamamla(HttpServletRequest r, @PathVariable Long id,
                                                           @PathVariable Long adimId,
                                                           @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.adimTamamla(sirket(r), kullanici(r), id, adimId, body));
    }

    @PostMapping("/{id}/yorum")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_WRITE')")
    @Operation(summary = "Vakaya yorum ekle")
    public ResponseEntity<Map<String, Object>> yorum(HttpServletRequest r, @PathVariable Long id,
                                                     @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(vakaService.yorumEkle(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/tara")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_ADMIN')")
    @Operation(summary = "Tum istisna kurallarini simdi tara")
    public ResponseEntity<Map<String, Object>> tara(HttpServletRequest r) {
        return ResponseEntity.ok(tespitServisi.tara(sirket(r), kullanici(r)));
    }

    /** Senkronizasyon basari bildirimi icin ileride kullanilabilecek ic uc (su an frontend kullanmaz). */
    @PostMapping("/senkron-basarili")
    @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'ISTISNA_ADMIN')")
    @Operation(summary = "Entegrasyon basarisi bildir (acik senkron istisnasini kapatir)")
    public ResponseEntity<Map<String, Object>> senkronBasarili(HttpServletRequest r,
                                                                @RequestBody Map<String, Object> body) {
        String ent = body != null && body.get("entegrasyon") != null ? String.valueOf(body.get("entegrasyon")) : null;
        if (ent != null) olayYayinlayici.senkronizasyonBasarili(sirket(r), ent);
        return ResponseEntity.ok(Map.of("islem", "TAMAM"));
    }

    private boolean isAdmin(HttpServletRequest r) {
        Object role = r.getAttribute("role");
        if (role != null) return "ADMIN".equalsIgnoreCase(String.valueOf(role));
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
