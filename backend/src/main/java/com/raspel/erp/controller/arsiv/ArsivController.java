package com.raspel.erp.controller.arsiv;

import com.raspel.erp.service.arsiv.ArsivService;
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

@Tag(name = "Belge Arşivi", description = "Merkezi belge arşivi: klasör, etiket, sürüm, izin, onay, önizleme, bütünlük, hatırlatma ve otomatik ilişkilendirme")
@RestController
@RequestMapping("/api/arsiv")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SAHA')")
public class ArsivController {

    private final ArsivService service;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---- Kimlik / kullanıcı / departman / etiket ----

    @GetMapping("/ben")
    @Operation(summary = "Arşiv oturum bilgisi")
    public ResponseEntity<Map<String, Object>> ben(HttpServletRequest r) {
        return ResponseEntity.ok(service.ben(sirket(r), kullanici(r)));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Arşiv kullanıcıları")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(service.kullanicilar(sirket(r), kullanici(r)));
    }

    @GetMapping("/departmanlar")
    @Operation(summary = "Departman listesi")
    public ResponseEntity<List<Map<String, Object>>> departmanlar(HttpServletRequest r) {
        return ResponseEntity.ok(service.departmanlar(sirket(r), kullanici(r)));
    }

    @GetMapping("/etiketler")
    @Operation(summary = "Etiketleri listele")
    public ResponseEntity<List<Map<String, Object>>> etiketler(HttpServletRequest r) {
        return ResponseEntity.ok(service.etiketler(sirket(r), kullanici(r)));
    }

    @PostMapping("/etiketler")
    @Operation(summary = "Etiket ekle/güncelle")
    public ResponseEntity<Map<String, Object>> etiketKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.etiketKaydet(sirket(r), kullanici(r), body));
    }

    @DeleteMapping("/etiketler/{id}")
    @Operation(summary = "Etiket sil")
    public ResponseEntity<Void> etiketSil(HttpServletRequest r, @PathVariable Long id) {
        service.etiketSil(sirket(r), kullanici(r), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Klasörler ----

    @GetMapping("/klasorler")
    @Operation(summary = "Klasör ağacı")
    public ResponseEntity<List<Map<String, Object>>> klasorler(HttpServletRequest r) {
        return ResponseEntity.ok(service.klasorAgaci(sirket(r), kullanici(r)));
    }

    @PostMapping("/klasorler")
    @Operation(summary = "Klasör oluştur")
    public ResponseEntity<Map<String, Object>> klasorOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.klasorKaydet(sirket(r), kullanici(r), body, null));
    }

    @PutMapping("/klasorler/{id}")
    @Operation(summary = "Klasör güncelle")
    public ResponseEntity<Map<String, Object>> klasorGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.klasorKaydet(sirket(r), kullanici(r), body, id));
    }

    @DeleteMapping("/klasorler/{id}")
    @Operation(summary = "Klasör sil")
    public ResponseEntity<Void> klasorSil(HttpServletRequest r, @PathVariable Long id) {
        service.klasorSil(sirket(r), kullanici(r), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/klasorler/{id}/yetkiler")
    @Operation(summary = "Klasör erişim izinleri")
    public ResponseEntity<Map<String, Object>> klasorYetkileri(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.yetkileriGetir(sirket(r), kullanici(r), "KLASOR", id));
    }

    @PutMapping("/klasorler/{id}/yetkiler")
    @Operation(summary = "Klasör erişim izinlerini kaydet")
    public ResponseEntity<Map<String, Object>> klasorYetkiKaydet(HttpServletRequest r, @PathVariable Long id,
                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.yetkiKaydet(sirket(r), kullanici(r), "KLASOR", id, yetkiListesi(body)));
    }

    // ---- Belgeler ----

    @GetMapping("/belgeler")
    @Operation(summary = "Belgeleri filtreli listele / ara")
    public ResponseEntity<List<Map<String, Object>>> belgeler(
            HttpServletRequest r,
            @RequestParam(required = false) Long klasorId,
            @RequestParam(required = false) Boolean altKlasorlerDahil,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) Long etiketId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean arsivli,
            @RequestParam(required = false) String onayDurumu,
            @RequestParam(required = false) Long sorumluKullaniciId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sonKullanmaBaslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sonKullanmaBitis,
            @RequestParam(required = false) Integer limit) {
        Map<String, Object> f = new LinkedHashMap<>();
        if (klasorId != null) f.put("klasorId", klasorId);
        if (altKlasorlerDahil != null) f.put("altKlasorlerDahil", altKlasorlerDahil);
        if (tur != null) f.put("tur", tur);
        if (etiketId != null) f.put("etiketId", etiketId);
        if (q != null) f.put("q", q);
        if (arsivli != null) f.put("arsivli", arsivli);
        if (onayDurumu != null) f.put("onayDurumu", onayDurumu);
        if (sorumluKullaniciId != null) f.put("sorumluKullaniciId", sorumluKullaniciId);
        if (baslangic != null) f.put("baslangic", baslangic);
        if (bitis != null) f.put("bitis", bitis);
        if (sonKullanmaBaslangic != null) f.put("sonKullanmaBaslangic", sonKullanmaBaslangic);
        if (sonKullanmaBitis != null) f.put("sonKullanmaBitis", sonKullanmaBitis);
        if (limit != null) f.put("limit", limit);
        return ResponseEntity.ok(service.belgeler(sirket(r), kullanici(r), f));
    }

    @PostMapping("/belgeler")
    @Operation(summary = "Belge yükle")
    public ResponseEntity<Map<String, Object>> belgeYukle(
            HttpServletRequest r,
            @RequestParam("dosya") MultipartFile dosya,
            @RequestParam(required = false) Long klasorId,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String aciklama,
            @RequestParam(required = false) String dahiliNot,
            @RequestParam(required = false) String gizlilik,
            @RequestParam(required = false) Boolean onayGerekli,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sonKullanmaTarihi,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sozlesmeBaslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sozlesmeBitis,
            @RequestParam(required = false) String hatirlatmaGunleri,
            @RequestParam(required = false) Boolean hatirlatmaAktif,
            @RequestParam(required = false) Long sorumluKullaniciId,
            @RequestParam(required = false) Long sorumluDepartmanId,
            @RequestParam(required = false) String etiketIdleri,
            @RequestParam(required = false) String baglantilar,
            @RequestParam(required = false) String degisiklikNotu) {
        Map<String, String> p = new LinkedHashMap<>();
        if (klasorId != null) p.put("klasorId", String.valueOf(klasorId));
        if (tur != null) p.put("tur", tur);
        if (aciklama != null) p.put("aciklama", aciklama);
        if (dahiliNot != null) p.put("dahiliNot", dahiliNot);
        if (gizlilik != null) p.put("gizlilik", gizlilik);
        if (onayGerekli != null) p.put("onayGerekli", String.valueOf(onayGerekli));
        if (sonKullanmaTarihi != null) p.put("sonKullanmaTarihi", sonKullanmaTarihi.toString());
        if (sozlesmeBaslangic != null) p.put("sozlesmeBaslangic", sozlesmeBaslangic.toString());
        if (sozlesmeBitis != null) p.put("sozlesmeBitis", sozlesmeBitis.toString());
        if (hatirlatmaGunleri != null) p.put("hatirlatmaGunleri", hatirlatmaGunleri);
        if (hatirlatmaAktif != null) p.put("hatirlatmaAktif", String.valueOf(hatirlatmaAktif));
        if (sorumluKullaniciId != null) p.put("sorumluKullaniciId", String.valueOf(sorumluKullaniciId));
        if (sorumluDepartmanId != null) p.put("sorumluDepartmanId", String.valueOf(sorumluDepartmanId));
        Map<String, Object> body = new LinkedHashMap<>();
        if (etiketIdleri != null && !etiketIdleri.isBlank()) body.put("etiketIdleri", etiketIdleri);
        if (baglantilar != null && !baglantilar.isBlank()) body.put("baglantilar", parseBaglantilar(baglantilar));
        if (degisiklikNotu != null) body.put("degisiklikNotu", degisiklikNotu);
        return ResponseEntity.ok(service.belgeYukle(sirket(r), kullanici(r), dosya, p, body));
    }

    @PostMapping("/eposta-eki")
    @Operation(summary = "E-posta ekini arşive kaydet")
    public ResponseEntity<Map<String, Object>> epostaEki(
            HttpServletRequest r,
            @RequestParam("dosya") MultipartFile dosya,
            @RequestParam(required = false) String gonderen,
            @RequestParam(required = false) String konu,
            @RequestParam(required = false) Long klasorId) {
        return ResponseEntity.ok(service.epostaEkiYukle(sirket(r), kullanici(r), dosya,
                gonderen, konu, klasorId));
    }

    private List<Map<String, Object>> parseBaglantilar(String raw) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String parca : raw.split("[,;]")) {
            if (parca.isBlank()) continue;
            String[] p = parca.trim().split("[:|]");
            if (p.length != 2) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("varlikTuru", p[0].trim());
            try { m.put("varlikId", Long.parseLong(p[1].trim())); } catch (Exception ignored) { continue; }
            list.add(m);
        }
        return list;
    }

    @GetMapping("/belgeler/{id}")
    @Operation(summary = "Belge detayı")
    public ResponseEntity<Map<String, Object>> belgeDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.belgeDetay(sirket(r), kullanici(r), id));
    }

    @PutMapping("/belgeler/{id}")
    @Operation(summary = "Belge meta verisini güncelle")
    public ResponseEntity<Map<String, Object>> belgeGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                             @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.belgeGuncelle(sirket(r), kullanici(r), id, body));
    }

    @DeleteMapping("/belgeler/{id}")
    @Operation(summary = "Belgeyi arşivle (soft delete); kalici=true ise kalıcı sil")
    public ResponseEntity<?> belgeSil(HttpServletRequest r, @PathVariable Long id,
                                      @RequestParam(required = false, defaultValue = "false") boolean kalici) {
        if (kalici) {
            service.kaliciSil(sirket(r), kullanici(r), id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(service.arsivle(sirket(r), kullanici(r), id, true));
    }

    @PostMapping("/belgeler/{id}/arsivle")
    @Operation(summary = "Belgeyi arşivle")
    public ResponseEntity<Map<String, Object>> arsivle(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.arsivle(sirket(r), kullanici(r), id, true));
    }

    @PostMapping("/belgeler/{id}/geri-al")
    @Operation(summary = "Belgeyi arşivden geri al")
    public ResponseEntity<Map<String, Object>> geriAl(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.arsivle(sirket(r), kullanici(r), id, false));
    }

    @PostMapping("/belgeler/{id}/surumler")
    @Operation(summary = "Yeni sürüm yükle")
    public ResponseEntity<Map<String, Object>> surumYukle(HttpServletRequest r, @PathVariable Long id,
                                                          @RequestParam("dosya") MultipartFile dosya,
                                                          @RequestParam(required = false) String degisiklikNotu) {
        return ResponseEntity.ok(service.surumYukle(sirket(r), kullanici(r), id, dosya, degisiklikNotu));
    }

    @PostMapping("/belgeler/{id}/surumler/{surumId}/geri-yukle")
    @Operation(summary = "Eski sürümü yeni sürüm olarak geri yükle")
    public ResponseEntity<Map<String, Object>> surumGeriYukle(HttpServletRequest r, @PathVariable Long id,
                                                              @PathVariable Long surumId) {
        return ResponseEntity.ok(service.surumGeriYukle(sirket(r), kullanici(r), id, surumId));
    }

    @GetMapping("/belgeler/{id}/onizleme")
    @Operation(summary = "Belgeyi önizle (PDF/resim inline)")
    public ResponseEntity<byte[]> onizleme(HttpServletRequest r, @PathVariable Long id,
                                           @RequestParam(required = false) Long surumId) {
        var cevap = service.dosyaGetir(sirket(r), kullanici(r), id, surumId, "ONIZLEME", true,
                r.getRemoteAddr(), r.getHeader("User-Agent"));
        return dosyaYanitla(cevap, true);
    }

    @GetMapping("/belgeler/{id}/indir")
    @Operation(summary = "Belgeyi indir")
    public ResponseEntity<byte[]> indir(HttpServletRequest r, @PathVariable Long id,
                                        @RequestParam(required = false) Long surumId) {
        var cevap = service.dosyaGetir(sirket(r), kullanici(r), id, surumId, "INDIRME", false,
                r.getRemoteAddr(), r.getHeader("User-Agent"));
        return dosyaYanitla(cevap, false);
    }

    private ResponseEntity<byte[]> dosyaYanitla(ArsivService.DosyaCevap cevap, boolean onizleme) {
        MediaType mediaType;
        try { mediaType = MediaType.parseMediaType(cevap.contentType()); }
        catch (Exception e) { mediaType = MediaType.APPLICATION_OCTET_STREAM; }
        boolean inline = onizleme && (MediaType.APPLICATION_PDF.includes(mediaType) || "image".equals(mediaType.getType()));
        ContentDisposition cd = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(cevap.dosyaAdi() != null ? cevap.dosyaAdi() : "belge", StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store")
                .body(cevap.icerik());
    }

    // ---- Bağlantılar ----

    @PostMapping("/belgeler/{id}/baglantilar")
    @Operation(summary = "Manuel bağlantı ekle")
    public ResponseEntity<Map<String, Object>> baglantiEkle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.baglantiEkle(sirket(r), kullanici(r), id,
                body != null && body.get("varlikTuru") != null ? String.valueOf(body.get("varlikTuru")) : null,
                body != null && body.get("varlikId") instanceof Number n ? n.longValue()
                        : (body != null && body.get("varlikId") != null ? Long.valueOf(String.valueOf(body.get("varlikId"))) : null)));
    }

    @PostMapping("/belgeler/{id}/baglantilar/{baglantiId}/karar")
    @Operation(summary = "Otomatik bağlantı önerisini onayla/reddet")
    public ResponseEntity<Map<String, Object>> baglantiKarar(HttpServletRequest r, @PathVariable Long id,
                                                             @PathVariable Long baglantiId,
                                                             @RequestBody Map<String, Object> body) {
        boolean onay = body != null && Boolean.TRUE.equals(body.get("onay"))
                || (body != null && "true".equalsIgnoreCase(String.valueOf(body.get("onay"))));
        return ResponseEntity.ok(service.baglantiKarar(sirket(r), kullanici(r), id, baglantiId, onay));
    }

    @DeleteMapping("/belgeler/{id}/baglantilar/{baglantiId}")
    @Operation(summary = "Bağlantıyı sil")
    public ResponseEntity<Map<String, Object>> baglantiSil(HttpServletRequest r, @PathVariable Long id,
                                                           @PathVariable Long baglantiId) {
        return ResponseEntity.ok(service.baglantiSil(sirket(r), kullanici(r), id, baglantiId));
    }

    // ---- Notlar ----

    @PostMapping("/belgeler/{id}/notlar")
    @Operation(summary = "Belgeye not ekle")
    public ResponseEntity<Map<String, Object>> notEkle(HttpServletRequest r, @PathVariable Long id,
                                                       @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.notEkle(sirket(r), kullanici(r), id, body));
    }

    @PutMapping("/belgeler/{id}/notlar/{notId}")
    @Operation(summary = "Notu düzenle")
    public ResponseEntity<Map<String, Object>> notGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                           @PathVariable Long notId,
                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.notGuncelle(sirket(r), kullanici(r), id, notId, body));
    }

    @DeleteMapping("/belgeler/{id}/notlar/{notId}")
    @Operation(summary = "Notu sil")
    public ResponseEntity<Void> notSil(HttpServletRequest r, @PathVariable Long id, @PathVariable Long notId) {
        service.notSil(sirket(r), kullanici(r), id, notId);
        return ResponseEntity.noContent().build();
    }

    // ---- İndirme geçmişi ----

    @GetMapping("/belgeler/{id}/indirmeler")
    @Operation(summary = "Belge indirme/önizleme geçmişi")
    public ResponseEntity<List<Map<String, Object>>> indirmeler(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.indirmeGecmisi(sirket(r), kullanici(r), id));
    }

    // ---- Bütünlük ----

    @PostMapping("/belgeler/{id}/butunluk-dogrula")
    @Operation(summary = "Belge sürümünün SHA-256 bütünlüğünü doğrula")
    public ResponseEntity<Map<String, Object>> butunlukDogrula(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestParam(required = false) Long surumId) {
        return ResponseEntity.ok(service.butunlukDogrula(sirket(r), kullanici(r), id, surumId));
    }

    @GetMapping("/butunluk/rapor")
    @Operation(summary = "Bütünlük hata raporu")
    public ResponseEntity<Map<String, Object>> butunlukRapor(HttpServletRequest r) {
        return ResponseEntity.ok(service.butunlukRaporu(sirket(r), kullanici(r)));
    }

    // ---- Yetkiler ----

    @GetMapping("/belgeler/{id}/yetkiler")
    @Operation(summary = "Belge erişim izinleri")
    public ResponseEntity<Map<String, Object>> belgeYetkileri(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(service.yetkileriGetir(sirket(r), kullanici(r), "BELGE", id));
    }

    @PutMapping("/belgeler/{id}/yetkiler")
    @Operation(summary = "Belge erişim izinlerini kaydet")
    public ResponseEntity<Map<String, Object>> belgeYetkiKaydet(HttpServletRequest r, @PathVariable Long id,
                                                                @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.yetkiKaydet(sirket(r), kullanici(r), "BELGE", id, yetkiListesi(body)));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> yetkiListesi(Map<String, Object> body) {
        if (body == null) return List.of();
        Object v = body.get("yetkiler");
        if (v instanceof List<?> l) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Object o : l) if (o instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
            return out;
        }
        return List.of();
    }

    // ---- Onay akışı ----

    @PostMapping("/belgeler/{id}/onaya-gonder")
    @Operation(summary = "Belgeyi çok kademeli onaya gönder")
    public ResponseEntity<Map<String, Object>> onayaGonder(HttpServletRequest r, @PathVariable Long id,
                                                           @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.onayaGonder(sirket(r), kullanici(r), id, body));
    }

    @GetMapping("/onaylar")
    @Operation(summary = "Onay bekleyen belgeler")
    public ResponseEntity<List<Map<String, Object>>> onaylar(HttpServletRequest r) {
        return ResponseEntity.ok(service.onayBekleyenler(sirket(r), kullanici(r)));
    }

    @PostMapping("/onaylar/{onayId}/onayla")
    @Operation(summary = "Belge onay adımını onayla")
    public ResponseEntity<Map<String, Object>> onayla(HttpServletRequest r, @PathVariable Long onayId,
                                                      @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(service.onayla(sirket(r), kullanici(r), onayId,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PostMapping("/onaylar/{onayId}/reddet")
    @Operation(summary = "Belge onay adımını reddet")
    public ResponseEntity<Map<String, Object>> reddet(HttpServletRequest r, @PathVariable Long onayId,
                                                      @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(service.reddet(sirket(r), kullanici(r), onayId,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    // ---- Cari 360 / özet / hatırlatmalar ----

    @GetMapping("/cari/{cariId}/belgeler")
    @Operation(summary = "Müşteriye doğrudan/dolaylı bağlı belgeler")
    public ResponseEntity<List<Map<String, Object>>> cariBelgeler(HttpServletRequest r, @PathVariable Long cariId) {
        return ResponseEntity.ok(service.cariBelgeler(sirket(r), kullanici(r), cariId));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Arşiv özet KPI")
    public ResponseEntity<Map<String, Object>> ozet(HttpServletRequest r) {
        return ResponseEntity.ok(service.ozet(sirket(r), kullanici(r)));
    }

    @GetMapping("/suresi-yaklasanlar")
    @Operation(summary = "Son kullanma / sözleşme tarihi yaklaşan belgeler")
    public ResponseEntity<List<Map<String, Object>>> suresiYaklasanlar(HttpServletRequest r,
                                                                       @RequestParam(required = false) Integer gun) {
        return ResponseEntity.ok(service.suresiYaklasanlar(sirket(r), kullanici(r), gun));
    }
}
