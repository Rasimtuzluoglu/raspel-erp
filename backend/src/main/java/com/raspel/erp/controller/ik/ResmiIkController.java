package com.raspel.erp.controller.ik;

import com.raspel.erp.dto.ik.*;
import com.raspel.erp.service.ik.ResmiIkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(name = "Resmî İK", description = "SGK/İŞKUR bildirim hazırlık ve manuel gönderim takibi")
@RestController
@RequestMapping("/api/resmi-ik")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MUHASEBE')")
public class ResmiIkController {

    private final ResmiIkService resmiIkService;

    // ------------------------------------------------------------- Ayarlar

    @GetMapping("/ayar")
    @Operation(summary = "İşyeri ayarları", description = "SGK işyeri sicil no ve işveren bilgilerini getirir")
    public ResponseEntity<ResmiIkAyarDTO> ayarGetir(HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.ayarGetir(sirketId(request)));
    }

    @PutMapping("/ayar")
    @Operation(summary = "İşyeri ayarlarını kaydet")
    public ResponseEntity<ResmiIkAyarDTO> ayarKaydet(@RequestBody ResmiIkAyarDTO istek,
                                                     HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.ayarKaydet(istek, sirketId(request)));
    }

    // ------------------------------------------------------------- Özet / liste

    @GetMapping("/ozet")
    @Operation(summary = "Bildirim özeti", description = "Durum bazlı bildirim sayılarını getirir")
    public ResponseEntity<ResmiIkOzetDTO> ozet(HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.ozet(sirketId(request)));
    }

    @GetMapping("/bildirimler")
    @Operation(summary = "Bildirimleri listele", description = "Tür, durum, dönem ve arama filtreleriyle getirir")
    public ResponseEntity<List<ResmiIkBildirimDTO>> bildirimler(
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String donem,
            @RequestParam(required = false) String q,
            HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.bildirimleriGetir(sirketId(request), tur, durum, donem, q));
    }

    @PostMapping("/bildirimler")
    @Operation(summary = "Yeni bildirim taslağı oluştur")
    public ResponseEntity<ResmiIkBildirimDTO> bildirimOlustur(@RequestBody ResmiIkBildirimIstek istek,
                                                               HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.bildirimOlustur(
                istek, sirketId(request), (Long) request.getAttribute("kullaniciId")));
    }

    @PutMapping("/bildirimler/{id}")
    @Operation(summary = "Bildirim taslağını güncelle")
    public ResponseEntity<ResmiIkBildirimDTO> bildirimGuncelle(@PathVariable Long id,
                                                                @RequestBody ResmiIkBildirimIstek istek,
                                                                HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.bildirimGuncelle(id, istek, sirketId(request)));
    }

    @DeleteMapping("/bildirimler/{id}")
    @Operation(summary = "Taslak bildirimi sil")
    public ResponseEntity<Void> bildirimSil(@PathVariable Long id, HttpServletRequest request) {
        resmiIkService.bildirimSil(id, sirketId(request));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/bildirimler/{id}/durum")
    @Operation(summary = "Bildirim durumunu güncelle",
            description = "e-Devlet üzerinden manuel gönderim sonrası durum, referans ve tarih bilgisini işler")
    public ResponseEntity<ResmiIkBildirimDTO> durumGuncelle(@PathVariable Long id,
                                                             @RequestBody ResmiIkDurumIstek istek,
                                                             HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.durumGuncelle(id, istek, sirketId(request)));
    }

    @PostMapping(value = "/bildirimler/{id}/dosya", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Bildirime dosya yükle", description = "e-Devlet makbuzu veya belge ekler")
    public ResponseEntity<ResmiIkBildirimDTO> dosyaYukle(@PathVariable Long id,
                                                          @RequestParam("file") MultipartFile file,
                                                          HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.dosyaYukle(id, file, sirketId(request)));
    }

    @GetMapping("/bildirimler/{id}/dosya")
    @Operation(summary = "Bildirim dosyasını indir")
    public ResponseEntity<byte[]> dosyaIndir(@PathVariable Long id, HttpServletRequest request) {
        ResmiIkService.DosyaIndirme dosya = resmiIkService.dosyaGetir(id, sirketId(request));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dosya.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(dosya.dosyaAdi(), StandardCharsets.UTF_8).build().toString())
                .body(dosya.icerik());
    }

    @PostMapping("/taslaklari-tamamla")
    @Operation(summary = "Eksik işe giriş/çıkış taslaklarını tamamla")
    public ResponseEntity<TaslakTamamlamaSonucDTO> taslaklariTamamla(HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.taslaklariTamamla(
                sirketId(request), (Long) request.getAttribute("kullaniciId")));
    }

    // ------------------------------------------------------------- e-Bildirge

    @GetMapping("/ebildirge/{donem}/mutabakat")
    @Operation(summary = "Aylık e-Bildirge mutabakatı",
            description = "Dönemdeki personel, prim gün/kazanç ve bildirim durumlarını listeler")
    public ResponseEntity<EbildirgeMutabakatDTO> ebildirgeMutabakat(
            @PathVariable String donem,
            @RequestParam(required = false, defaultValue = "ASIL") String altTur,
            HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.ebildirgeMutabakat(donem, altTur, sirketId(request)));
    }

    @PostMapping("/ebildirge/{donem}/olustur")
    @Operation(summary = "Aylık e-Bildirge taslaklarını oluştur",
            description = "Dönemde çalışan personel için eksik taslakları oluşturur, mevcut taslakları günceller")
    public ResponseEntity<EbildirgeOlusturSonucDTO> ebildirgeOlustur(
            @PathVariable String donem,
            @RequestParam(required = false, defaultValue = "ASIL") String altTur,
            HttpServletRequest request) {
        return ResponseEntity.ok(resmiIkService.ebildirgeTaslakOlustur(
                donem, altTur, sirketId(request), (Long) request.getAttribute("kullaniciId")));
    }

    @GetMapping("/ebildirge/{donem}/disa-aktar")
    @Operation(summary = "Aylık e-Bildirge listesini indir",
            description = "CSV veya Excel biçiminde e-Devlet/entegratör aktarımı için çıktı üretir")
    public ResponseEntity<byte[]> ebildirgeDisaAktar(
            @PathVariable String donem,
            @RequestParam(required = false, defaultValue = "ASIL") String altTur,
            @RequestParam(required = false, defaultValue = "csv") String format,
            HttpServletRequest request) {
        ResmiIkService.DosyaCikti cikti = resmiIkService.ebildirgeDisariAktar(donem, altTur, format, sirketId(request));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(cikti.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(cikti.dosyaAdi(), StandardCharsets.UTF_8).build().toString())
                .body(cikti.icerik());
    }

    private Long sirketId(HttpServletRequest request) {
        return (Long) request.getAttribute("sirketId");
    }
}
