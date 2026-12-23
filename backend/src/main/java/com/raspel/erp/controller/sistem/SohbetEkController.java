package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.SohbetAramaSonucDTO;
import com.raspel.erp.dto.sistem.SohbetBaglantilariDTO;
import com.raspel.erp.dto.sistem.SohbetDosyaDTO;
import com.raspel.erp.dto.sistem.SohbetGorevDTO;
import com.raspel.erp.dto.sistem.SohbetGorevIstekDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiDTO;
import com.raspel.erp.dto.sistem.SohbetHatirlaticiIstekDTO;
import com.raspel.erp.dto.sistem.SohbetOdaDTO;
import com.raspel.erp.dto.sistem.SohbetOkuyanDTO;
import com.raspel.erp.dto.sistem.SohbetOkuyanSayilariIstekDTO;
import com.raspel.erp.dto.sistem.SohbetSabitlemeDTO;
import com.raspel.erp.service.sistem.SohbetBaglamService;
import com.raspel.erp.service.sistem.SohbetDosyaService;
import com.raspel.erp.service.sistem.SohbetEtkilesimService;
import com.raspel.erp.service.sistem.SohbetEylemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Sohbet Ek Özellikleri", description = "Konu bağlamı, sabitleme, okundu bilgisi, arama, görev/hatırlatıcı, dosya merkezi")
@RestController
@RequestMapping("/api/sohbet/ek")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER')")
public class SohbetEkController {

    private final SohbetBaglamService baglamService;
    private final SohbetEtkilesimService etkilesimService;
    private final SohbetEylemService eylemService;
    private final SohbetDosyaService dosyaService;

    @PostMapping("/baglam/{tur}/{id}")
    @Operation(summary = "Konuya bağlı sohbet odasını bul veya oluştur")
    public ResponseEntity<SohbetOdaDTO> baglamOdasi(@PathVariable String tur, @PathVariable Long id,
                                                    HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(baglamService.konuOdasiOlusturVeyaBul(tur, id, sirketId, kullaniciId));
    }

    @GetMapping("/odalar/{odaId}/sabitler")
    @Operation(summary = "Odadaki sabit mesajları listele")
    public ResponseEntity<List<SohbetSabitlemeDTO>> sabitler(@PathVariable Long odaId, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(etkilesimService.sabitler(odaId, sirketId, kullaniciId));
    }

    @PostMapping("/odalar/{odaId}/sabitler")
    @Operation(summary = "Mesajı sabitle")
    public ResponseEntity<SohbetSabitlemeDTO> sabitle(@PathVariable Long odaId,
                                                      @RequestBody Map<String, Object> body,
                                                      HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        Long mesajId = sayi(body != null ? body.get("mesajId") : null);
        return ResponseEntity.ok(etkilesimService.sabitle(odaId, mesajId, sirketId, kullaniciId));
    }

    @DeleteMapping("/odalar/{odaId}/sabitler/{mesajId}")
    @Operation(summary = "Mesaj sabitlemesini kaldır")
    public ResponseEntity<Void> sabitleKaldir(@PathVariable Long odaId, @PathVariable Long mesajId,
                                              HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        etkilesimService.sabitleKaldir(odaId, mesajId, sirketId, kullaniciId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mesajlar/{mesajId}/okuyanlar")
    @Operation(summary = "Mesajı okuyan kullanıcıları getir")
    public ResponseEntity<List<SohbetOkuyanDTO>> okuyanlar(@PathVariable Long mesajId, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(etkilesimService.okuyanlar(mesajId, sirketId, kullaniciId));
    }

    @PostMapping("/okuyan-sayilari")
    @Operation(summary = "Mesaj başına okuyan sayılarını toplu getir")
    public ResponseEntity<Map<Long, Integer>> okuyanSayilari(@RequestBody SohbetOkuyanSayilariIstekDTO istek,
                                                             HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(etkilesimService.okuyanSayilari(istek, sirketId, kullaniciId));
    }

    @GetMapping("/ara")
    @Operation(summary = "Mesajlarda ara")
    public ResponseEntity<List<SohbetAramaSonucDTO>> ara(
            @RequestParam String q,
            @RequestParam(required = false) Long odaId,
            @RequestParam(required = false) Boolean genelOnly,
            @RequestParam(required = false) Long gonderenId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) Boolean icNot,
            @RequestParam(required = false) Long cursor,
            @RequestParam(required = false) Integer limit,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(etkilesimService.ara(q, odaId, genelOnly, gonderenId, baslangic, bitis,
                tur, icNot, cursor, limit, sirketId, kullaniciId));
    }

    @PostMapping("/mesajlar/{mesajId}/gorev")
    @Operation(summary = "Mesajdan görev oluştur")
    public ResponseEntity<SohbetGorevDTO> gorevOlustur(@PathVariable Long mesajId,
                                                       @Valid @RequestBody SohbetGorevIstekDTO istek,
                                                       HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(eylemService.gorevOlustur(mesajId, istek, sirketId, kullaniciId));
    }

    @PostMapping("/mesajlar/{mesajId}/hatirlatici")
    @Operation(summary = "Mesajdan hatırlatıcı oluştur")
    public ResponseEntity<SohbetHatirlaticiDTO> hatirlaticiOlustur(@PathVariable Long mesajId,
                                                                    @Valid @RequestBody SohbetHatirlaticiIstekDTO istek,
                                                                    HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(eylemService.hatirlaticiOlustur(mesajId, istek, sirketId, kullaniciId));
    }

    @GetMapping("/baglantilar")
    @Operation(summary = "Kanaldaki mesaj-görev/hatırlatıcı bağlantıları")
    public ResponseEntity<SohbetBaglantilariDTO> baglantilar(@RequestParam(required = false) Long odaId,
                                                              HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(eylemService.baglantilar(odaId, sirketId, kullaniciId));
    }

    @PostMapping("/gorevler/{gorevId}/tamamla")
    @Operation(summary = "Sohbetten açılan görevi tamamla")
    public ResponseEntity<SohbetGorevDTO> gorevTamamla(@PathVariable Long gorevId, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(eylemService.gorevTamamla(gorevId, sirketId, kullaniciId));
    }

    @GetMapping("/dosyalar")
    @Operation(summary = "Sohbet dosya merkezi")
    public ResponseEntity<List<SohbetDosyaDTO>> dosyalar(
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) Long odaId,
            @RequestParam(required = false) Boolean genelOnly,
            @RequestParam(required = false) Boolean arsivli,
            @RequestParam(required = false) Long yukleyenId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long cursor,
            @RequestParam(required = false) Integer limit,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(dosyaService.dosyalar(sirketId, kullaniciId, tur, odaId, genelOnly,
                arsivli, yukleyenId, q, baslangic, bitis, cursor, limit));
    }

    @PatchMapping("/dosyalar/{id}/arsiv")
    @Operation(summary = "Sohbet dosyasını arşivle / arşivden çıkar")
    public ResponseEntity<SohbetDosyaDTO> dosyaArsivle(@PathVariable Long id,
                                                        @RequestBody Map<String, Object> body,
                                                        HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        boolean arsivli = body != null && Boolean.TRUE.equals(body.get("arsivli"));
        return ResponseEntity.ok(dosyaService.arsivle(id, arsivli, sirketId, kullaniciId));
    }

    private static Long sayi(Object deger) {
        if (deger instanceof Number n) return n.longValue();
        if (deger instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}
