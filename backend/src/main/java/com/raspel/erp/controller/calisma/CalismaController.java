package com.raspel.erp.controller.calisma;

import com.raspel.erp.dto.sistem.SohbetOdaDTO;
import com.raspel.erp.service.calisma.CalismaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Çalışma Yönetimi", description = "Görev, alt görev, bağımlılık, atama, Kanban, takvim, Gantt, iş yükü, performans, onay ve sohbet entegrasyonu API")
@RestController
@RequestMapping("/api/calisma")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SAHA')")
public class CalismaController {

    private final CalismaService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---- Kimlik / kullanıcı / departman ----

    @GetMapping("/ben")
    @Operation(summary = "Çalışma yönetimi oturum bilgisi ve yetkileri")
    public ResponseEntity<Map<String, Object>> ben(HttpServletRequest r) {
        return ResponseEntity.ok(service.ben(sirket(r), kullanici(r)));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Görev atanabilecek aktif kullanıcılar")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(service.kullanicilar(sirket(r), kullanici(r)));
    }

    @GetMapping("/departmanlar")
    @Operation(summary = "Departmanları listele")
    public ResponseEntity<List<Map<String, Object>>> departmanlar(HttpServletRequest r) {
        return ResponseEntity.ok(service.departmanlar(sirket(r), kullanici(r)));
    }

    @PostMapping("/departmanlar")
    @Operation(summary = "Departman ekle/güncelle")
    public ResponseEntity<Map<String, Object>> departmanKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.departmanKaydet(sirket(r), kullanici(r), body));
    }

    @PutMapping("/departmanlar/{id}")
    @Operation(summary = "Departman güncelle")
    public ResponseEntity<Map<String, Object>> departmanGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                 @RequestBody Map<String, Object> body) {
        Map<String, Object> b = body != null ? new LinkedHashMap<>(body) : new LinkedHashMap<>();
        b.put("id", id);
        return ResponseEntity.ok(service.departmanKaydet(sirket(r), kullanici(r), b));
    }

    @DeleteMapping("/departmanlar/{id}")
    @Operation(summary = "Departman sil / pasifleştir")
    public ResponseEntity<Void> departmanSil(HttpServletRequest r, @PathVariable Long id) {
        service.departmanSil(sirket(r), kullanici(r), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Görev listeleme / görünümler ----

    @GetMapping("/gorevler")
    @Operation(summary = "Görevleri filtreli listele")
    public ResponseEntity<List<Map<String, Object>>> gorevler(
            HttpServletRequest r,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String oncelik,
            @RequestParam(required = false) Long departmanId,
            @RequestParam(required = false) Long sorumluKullaniciId,
            @RequestParam(required = false) Long atananKullaniciId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Boolean benim,
            @RequestParam(required = false) Boolean geciken,
            @RequestParam(required = false) Boolean acik) {
        return ResponseEntity.ok(service.gorevler(sirket(r), kullanici(r), durum, oncelik, departmanId,
                sorumluKullaniciId, atananKullaniciId, q, baslangic, bitis, benim, geciken, acik));
    }

    @GetMapping("/gorevler/{id}")
    @Operation(summary = "Görev detayı (atananlar, alt görevler, bağımlılıklar, yetkiler)")
    public ResponseEntity<Map<String, Object>> gorevDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.gorevDetay(sirket(r), kullanici(r), id));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Çalışma yönetimi KPI özeti")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(service.ozet(sirket(r), kullanici(r)));
    }

    @GetMapping("/gorunum/kanban")
    @Operation(summary = "Kanban kolonları")
    public ResponseEntity<Map<String, Object>> kanban(HttpServletRequest r,
                                                       @RequestParam(required = false) Long departmanId,
                                                       @RequestParam(required = false) Long sorumluKullaniciId,
                                                       @RequestParam(required = false) String q,
                                                       @RequestParam(required = false) Boolean benim,
                                                       @RequestParam(required = false) String oncelik) {
        Map<String, Object> f = new LinkedHashMap<>();
        if (departmanId != null) f.put("departmanId", departmanId);
        if (sorumluKullaniciId != null) f.put("sorumluKullaniciId", sorumluKullaniciId);
        if (q != null) f.put("q", q);
        if (benim != null) f.put("benim", benim);
        if (oncelik != null) f.put("oncelik", oncelik);
        return ResponseEntity.ok(service.kanban(sirket(r), kullanici(r), f));
    }

    @GetMapping("/gorunum/takvim")
    @Operation(summary = "Takvim görünümü")
    public ResponseEntity<List<Map<String, Object>>> takvim(
            HttpServletRequest r,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis) {
        return ResponseEntity.ok(service.takvim(sirket(r), kullanici(r), baslangic, bitis));
    }

    @GetMapping("/gorunum/gantt")
    @Operation(summary = "Gantt görünümü")
    public ResponseEntity<List<Map<String, Object>>> gantt(
            HttpServletRequest r,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis) {
        return ResponseEntity.ok(service.gantt(sirket(r), kullanici(r), baslangic, bitis));
    }

    @GetMapping("/is-yuku")
    @Operation(summary = "Personel iş yükü")
    public ResponseEntity<Map<String, Object>> isYuku(HttpServletRequest r) {
        return ResponseEntity.ok(service.isYuku(sirket(r), kullanici(r)));
    }

    @GetMapping("/performans")
    @Operation(summary = "Görev tamamlama performansı")
    public ResponseEntity<Map<String, Object>> performans(
            HttpServletRequest r,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) Long departmanId) {
        return ResponseEntity.ok(service.performans(sirket(r), kullanici(r), baslangic, bitis, departmanId));
    }

    // ---- Görev oluşturma / güncelleme ----

    @PostMapping("/gorevler")
    @Operation(summary = "Görev oluştur")
    public ResponseEntity<Map<String, Object>> gorevOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.gorevOlustur(sirket(r), kullanici(r), body));
    }

    @PostMapping("/gorevler/toplu")
    @Operation(summary = "Ana görev + alt görevleri toplu oluştur (örn. 12 sipariş hazırlama)")
    public ResponseEntity<Map<String, Object>> topluGorevOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.topluGorevOlustur(sirket(r), kullanici(r), body));
    }

    @PutMapping("/gorevler/{id}")
    @Operation(summary = "Görev güncelle")
    public ResponseEntity<Map<String, Object>> gorevGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.gorevGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/gorevler/{id}")
    @Operation(summary = "Görev sil")
    public ResponseEntity<Void> gorevSil(HttpServletRequest r, @PathVariable Long id) {
        service.gorevSil(sirket(r), kullanici(r), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/gorevler/{id}/durum")
    @Operation(summary = "Görev durumunu değiştir")
    public ResponseEntity<Map<String, Object>> durumGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.durumGuncelle(sirket(r), kullanici(r), id,
                body != null && body.get("durum") != null ? String.valueOf(body.get("durum")) : null));
    }

    @PostMapping("/gorevler/{id}/onaya-gonder")
    @Operation(summary = "Görevi tamamlama onayına gönder")
    public ResponseEntity<Map<String, Object>> onayaGonder(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.onayaGonder(sirket(r), kullanici(r), id));
    }

    @PostMapping("/gorevler/{id}/onayla")
    @Operation(summary = "Görev tamamlama onayını ver")
    public ResponseEntity<Map<String, Object>> onayla(HttpServletRequest r, @PathVariable Long id,
                                                      @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.onayla(sirket(r), kullanici(r), id,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PostMapping("/gorevler/{id}/reddet")
    @Operation(summary = "Görev tamamlama onayını reddet")
    public ResponseEntity<Map<String, Object>> reddet(HttpServletRequest r, @PathVariable Long id,
                                                      @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.reddet(sirket(r), kullanici(r), id,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PostMapping("/gorevler/{id}/yeniden-ac")
    @Operation(summary = "Tamamlanmış/iptal görevi yeniden aç")
    public ResponseEntity<Map<String, Object>> yenidenAc(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.yenidenAc(sirket(r), kullanici(r), id,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PutMapping("/gorevler/{id}/atama")
    @Operation(summary = "Görev atamalarını güncelle")
    public ResponseEntity<Map<String, Object>> atamaGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.atamaGuncelle(sirket(r), kullanici(r), id, body));
    }

    @PostMapping("/gorevler/{id}/alt-gorevler")
    @Operation(summary = "Göreve alt görev ekle")
    public ResponseEntity<Map<String, Object>> altGorevOlustur(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.altGorevOlustur(sirket(r), kullanici(r), id, body));
    }

    // ---- Onay listesi ----

    @GetMapping("/onaylar")
    @Operation(summary = "Onay bekleyen görevler")
    public ResponseEntity<List<Map<String, Object>>> onaylar(HttpServletRequest r) {
        return ResponseEntity.ok(service.onayBekleyenler(sirket(r), kullanici(r)));
    }

    // ---- Kontrol maddeleri ----

    @GetMapping("/gorevler/{id}/kontrol-maddeleri")
    @Operation(summary = "Görev kontrol maddeleri")
    public ResponseEntity<List<Map<String, Object>>> kontrolMaddeleri(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.kontrolMaddeleri(sirket(r), kullanici(r), id));
    }

    @PostMapping("/gorevler/{id}/kontrol-maddeleri")
    @Operation(summary = "Kontrol maddesi ekle")
    public ResponseEntity<Map<String, Object>> kontrolEkle(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.kontrolEkle(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/gorevler/{id}/kontrol-maddeleri/{maddeId}")
    @Operation(summary = "Kontrol maddesi güncelle / işaretle")
    public ResponseEntity<Map<String, Object>> kontrolGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                               @PathVariable Long maddeId,
                                                               @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.kontrolGuncelle(sirket(r), kullanici(r), id, maddeId, body));
    }

    @DeleteMapping("/gorevler/{id}/kontrol-maddeleri/{maddeId}")
    @Operation(summary = "Kontrol maddesi sil")
    public ResponseEntity<Void> kontrolSil(HttpServletRequest r, @PathVariable Long id, @PathVariable Long maddeId) {
        service.kontrolSil(sirket(r), kullanici(r), id, maddeId);
        return ResponseEntity.noContent().build();
    }

    // ---- Bağımlılıklar ----

    @PostMapping("/gorevler/{id}/bagimliliklar")
    @Operation(summary = "Görev bağımlılığı ekle (önceki görev tamamlanınca başlanır)")
    public ResponseEntity<Map<String, Object>> bagimlilikEkle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody Map<String, Object> body) {
        Long oncesi = body != null && body.get("oncesiGorevId") != null
                ? Long.valueOf(String.valueOf(body.get("oncesiGorevId"))) : null;
        return ResponseEntity.ok(service.bagimlilikEkle(sirket(r), kullanici(r), id, oncesi));
    }

    @DeleteMapping("/gorevler/{id}/bagimliliklar/{bagimlilikId}")
    @Operation(summary = "Görev bağımlılığını sil")
    public ResponseEntity<Void> bagimlilikSil(HttpServletRequest r, @PathVariable Long id, @PathVariable Long bagimlilikId) {
        service.bagimlilikSil(sirket(r), kullanici(r), id, bagimlilikId);
        return ResponseEntity.noContent().build();
    }

    // ---- Yorumlar ----

    @GetMapping("/gorevler/{id}/yorumlar")
    @Operation(summary = "Görev yorumları")
    public ResponseEntity<List<Map<String, Object>>> yorumlar(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.yorumlar(sirket(r), kullanici(r), id));
    }

    @PostMapping("/gorevler/{id}/yorumlar")
    @Operation(summary = "Göreve yorum ekle")
    public ResponseEntity<Map<String, Object>> yorumEkle(HttpServletRequest r, @PathVariable Long id,
                                                         @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.yorumEkle(sirket(r), kullanici(r), id,
                body != null && body.get("icerik") != null ? String.valueOf(body.get("icerik")) : null));
    }

    @PutMapping("/gorevler/{id}/yorumlar/{yorumId}")
    @Operation(summary = "Yorumu düzenle")
    public ResponseEntity<Map<String, Object>> yorumGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @PathVariable Long yorumId,
                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.yorumGuncelle(sirket(r), kullanici(r), id, yorumId,
                body != null && body.get("icerik") != null ? String.valueOf(body.get("icerik")) : null));
    }

    @DeleteMapping("/gorevler/{id}/yorumlar/{yorumId}")
    @Operation(summary = "Yorumu sil")
    public ResponseEntity<Void> yorumSil(HttpServletRequest r, @PathVariable Long id, @PathVariable Long yorumId) {
        service.yorumSil(sirket(r), kullanici(r), id, yorumId);
        return ResponseEntity.noContent().build();
    }

    // ---- Ekler ----

    @GetMapping("/gorevler/{id}/ekler")
    @Operation(summary = "Görev ekleri")
    public ResponseEntity<List<Map<String, Object>>> ekler(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.ekler(sirket(r), kullanici(r), id));
    }

    @PostMapping("/gorevler/{id}/ekler")
    @Operation(summary = "Göreve dosya ekle")
    public ResponseEntity<Map<String, Object>> ekYukle(HttpServletRequest r, @PathVariable Long id,
                                                       @RequestParam("dosya") MultipartFile dosya) {
        return ResponseEntity.ok(service.ekYukle(sirket(r), kullanici(r), id, dosya));
    }

    @GetMapping("/gorevler/{id}/ekler/{ekId}/indir")
    @Operation(summary = "Görev ekini indir")
    public ResponseEntity<byte[]> ekIndir(HttpServletRequest r, @PathVariable Long id, @PathVariable Long ekId) {
        CalismaService.EkDosya ek = service.ekIndir(sirket(r), kullanici(r), id, ekId);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(ek.contentType() != null ? ek.contentType() : "application/octet-stream");
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition cd = ContentDisposition.attachment()
                .filename(ek.dosyaAdi() != null ? ek.dosyaAdi() : "dosya", StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(ek.icerik());
    }

    @DeleteMapping("/gorevler/{id}/ekler/{ekId}")
    @Operation(summary = "Görev ekini sil")
    public ResponseEntity<Void> ekSil(HttpServletRequest r, @PathVariable Long id, @PathVariable Long ekId) {
        service.ekSil(sirket(r), kullanici(r), id, ekId);
        return ResponseEntity.noContent().build();
    }

    // ---- Geçmiş ----

    @GetMapping("/gorevler/{id}/gecmis")
    @Operation(summary = "Görev geçmişi")
    public ResponseEntity<List<Map<String, Object>>> gecmis(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.gecmis(sirket(r), kullanici(r), id));
    }

    // ---- Sohbet entegrasyonu ----

    @PostMapping("/sohbet/mesajlar/{mesajId}/gorev")
    @Operation(summary = "Sohbet mesajından çalışma görevi oluştur")
    public ResponseEntity<Map<String, Object>> sohbettenGorev(HttpServletRequest r, @PathVariable Long mesajId,
                                                              @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.sohbettenGorev(sirket(r), kullanici(r), mesajId, body));
    }

    @PostMapping("/gorevler/{id}/sohbet-odasi")
    @Operation(summary = "Göreve bağlı sohbet odasını aç/oluştur")
    public ResponseEntity<SohbetOdaDTO> gorevSohbetOdasi(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.gorevSohbetOdasi(sirket(r), kullanici(r), id));
    }
}
