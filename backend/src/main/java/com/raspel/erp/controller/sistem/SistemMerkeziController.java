package com.raspel.erp.controller.sistem;

import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Sistem Merkezi", description = "Oturum, cihaz, IP geçmişi, yetki simülasyonu, işlem onayı, risk, sağlık, hata, yedek ve güncelleme merkezi")
@RestController
@RequestMapping("/api/sistem")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'SISTEM_READ')")
public class SistemMerkeziController {

    private final SistemGuvenlikService guvenlikService;
    private final IslemOnayService islemOnayService;
    private final RiskService riskService;
    private final SistemSaglikService saglikService;
    private final HataMerkeziService hataMerkeziService;
    private final SistemYedekService yedekService;
    private final SurumGecmisiService surumGecmisiService;
    private final GuncellemeService guncellemeService;
    private final KullaniciRepository kullaniciRepository;

    private Long sirket(HttpServletRequest r) { return (Long) r.getAttribute("sirketId"); }
    private Long kullanici(HttpServletRequest r) { return (Long) r.getAttribute("kullaniciId"); }

    // ---- Oturumlar ----
    @GetMapping("/oturumlar")
    @Operation(summary = "Aktif ve geçmiş oturumlar")
    public ResponseEntity<List<Map<String, Object>>> oturumlar(HttpServletRequest r,
                                                               @RequestParam(required = false) Boolean aktif,
                                                               @RequestParam(required = false) Long kullaniciId,
                                                               @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(guvenlikService.oturumlar(sirket(r), aktif, kullaniciId, limit));
    }

    @DeleteMapping("/oturumlar/{jti}")
    @Operation(summary = "Oturumu sonlandır")
    public ResponseEntity<Void> oturumSonlandir(HttpServletRequest r, @PathVariable String jti) {
        guvenlikService.oturumSonlandir(sirket(r), kullanici(r), jti);
        return ResponseEntity.noContent().build();
    }

    // ---- Cihazlar ----
    @GetMapping("/cihazlar")
    @Operation(summary = "Cihaz envanteri")
    public ResponseEntity<List<Map<String, Object>>> cihazlar(HttpServletRequest r,
                                                              @RequestParam(required = false) Long kullaniciId) {
        boolean admin = isAdmin(r);
        return ResponseEntity.ok(guvenlikService.cihazlar(sirket(r), kullaniciId != null ? kullaniciId : kullanici(r), admin));
    }

    @PutMapping("/cihazlar/{id}")
    @Operation(summary = "Cihaz güven/engelleme durumunu güncelle")
    public ResponseEntity<Map<String, Object>> cihazGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                              @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(guvenlikService.cihazGuncelle(sirket(r), kullanici(r), id, body));
    }

    private boolean isAdmin(HttpServletRequest r) {
        Object role = r.getAttribute("role");
        if (role != null) return "ADMIN".equalsIgnoreCase(String.valueOf(role));
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    // ---- IP geçmişi ----
    @GetMapping("/ip-gecmisi")
    @Operation(summary = "IP / erişim geçmişi")
    public ResponseEntity<List<Map<String, Object>>> ipGecmisi(
            HttpServletRequest r,
            @RequestParam(required = false) Long kullaniciId,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String path,
            @RequestParam(required = false) Integer durumKodu,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(defaultValue = "200") int limit) {
        return ResponseEntity.ok(guvenlikService.ipGecmisi(sirket(r), kullaniciId, ip, path, durumKodu, baslangic, bitis, limit));
    }

    // ---- Yetki simülasyonu ----
    @GetMapping("/yetki-simulasyonu")
    @Operation(summary = "Kullanıcı/rol yetki simülasyonu (salt okunur)")
    public ResponseEntity<Map<String, Object>> yetkiSimulasyonu(HttpServletRequest r,
                                                                 @RequestParam(required = false) Long kullaniciId,
                                                                 @RequestParam(required = false) String rol) {
        return ResponseEntity.ok(guvenlikService.yetkiSimulasyonu(sirket(r), kullaniciId, rol));
    }

    @GetMapping("/kullanicilar")
    @Operation(summary = "Sistem merkezi kullanıcı seçici listesi")
    public ResponseEntity<List<Map<String, Object>>> kullanicilar(HttpServletRequest r) {
        return ResponseEntity.ok(kullaniciRepository.findBySirketId(sirket(r)).stream()
                .filter(k -> !Boolean.FALSE.equals(k.getActive()))
                .map(k -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", k.getId()); m.put("username", k.getUsername());
                    m.put("displayName", k.getDisplayName() != null ? k.getDisplayName() : k.getUsername());
                    m.put("role", k.getRole()); m.put("departman", k.getDepartman());
                    return m;
                }).toList());
    }

    // ---- İşlem onayı ----
    @GetMapping("/islem-onay/politikalar")
    @Operation(summary = "Kritik işlem onay politikaları")
    public ResponseEntity<List<Map<String, Object>>> onayPolitikalari(HttpServletRequest r) {
        return ResponseEntity.ok(islemOnayService.politikalar(sirket(r)).stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId()); m.put("islemKodu", p.getIslemKodu()); m.put("ad", p.getAd());
            m.put("aciklama", p.getAciklama()); m.put("modul", p.getModul()); m.put("aktif", p.getAktif());
            m.put("gerekenOnay", p.getGerekenOnay()); m.put("onaylayiciRoller", p.getOnaylayiciRoller());
            m.put("gecerlilikDakika", p.getGecerlilikDakika()); m.put("uygulamaModu", p.getUygulamaModu());
            return m;
        }).toList());
    }

    @PostMapping("/islem-onay/politikalar")
    @Operation(summary = "İşlem onay politikası kaydet")
    public ResponseEntity<Map<String, Object>> onayPolitikaKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(islemOnayService.politikaKaydet(sirket(r), kullanici(r), body));
    }

    @DeleteMapping("/islem-onay/politikalar/{id}")
    @Operation(summary = "İşlem onay politikası sil")
    public ResponseEntity<Void> onayPolitikaSil(HttpServletRequest r, @PathVariable Long id) {
        islemOnayService.politikaSil(sirket(r), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/islem-onay/talepler")
    @Operation(summary = "İşlem onay talepleri")
    public ResponseEntity<List<Map<String, Object>>> onayTalepleri(HttpServletRequest r,
                                                                    @RequestParam(required = false) String durum) {
        return ResponseEntity.ok(islemOnayService.talepler(sirket(r), durum));
    }

    @GetMapping("/islem-onay/benim-bekleyenler")
    @Operation(summary = "Onayımı bekleyen kritik işlem talepleri")
    public ResponseEntity<List<Map<String, Object>>> benimBekleyenler(HttpServletRequest r) {
        return ResponseEntity.ok(islemOnayService.benimBekleyenler(sirket(r), kullanici(r)));
    }

    @PostMapping("/islem-onay/talepler")
    @Operation(summary = "Kritik işlem onay talebi oluştur")
    public ResponseEntity<Map<String, Object>> onayTalepOlustur(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(islemOnayService.talepOlustur(sirket(r), kullanici(r), body));
    }

    @PostMapping("/islem-onay/talepler/{id}/onayla")
    @Operation(summary = "Kritik işlem talebini onayla")
    public ResponseEntity<Map<String, Object>> onayTalepOnayla(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody(required = false) Map<String, Object> body) {
        return ResponseEntity.ok(islemOnayService.onayla(sirket(r), kullanici(r), id,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PostMapping("/islem-onay/talepler/{id}/reddet")
    @Operation(summary = "Kritik işlem talebini reddet")
    public ResponseEntity<Map<String, Object>> onayTalepReddet(HttpServletRequest r, @PathVariable Long id,
                                                               @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(islemOnayService.reddet(sirket(r), kullanici(r), id,
                body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null));
    }

    @PostMapping("/islem-onay/talepler/{id}/iptal")
    @Operation(summary = "İşlem onay talebini iptal et")
    public ResponseEntity<Map<String, Object>> onayTalepIptal(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(islemOnayService.iptal(sirket(r), kullanici(r), id));
    }

    // ---- Risk ----
    @GetMapping("/risk/kurallar")
    @Operation(summary = "Şüpheli işlem kuralları")
    public ResponseEntity<List<Map<String, Object>>> riskKurallari(HttpServletRequest r) {
        return ResponseEntity.ok(riskService.kurallar(sirket(r)));
    }

    @PostMapping("/risk/kurallar")
    @Operation(summary = "Risk kuralı kaydet")
    public ResponseEntity<Map<String, Object>> riskKuralKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(riskService.kuralKaydet(sirket(r), kullanici(r), body));
    }

    @GetMapping("/risk/uyarilar")
    @Operation(summary = "Şüpheli işlem uyarıları")
    public ResponseEntity<List<Map<String, Object>>> riskUyarilari(HttpServletRequest r,
                                                                   @RequestParam(required = false) String durum) {
        return ResponseEntity.ok(riskService.uyarilar(sirket(r), durum));
    }

    @PutMapping("/risk/uyarilar/{id}")
    @Operation(summary = "Risk uyarısı durumunu güncelle")
    public ResponseEntity<Map<String, Object>> riskUyariGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                                 @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(riskService.uyariGuncelle(sirket(r), id, body));
    }

    @PostMapping("/risk/tara")
    @Operation(summary = "Risk kurallarını şimdi tara")
    public ResponseEntity<Map<String, Object>> riskTara(HttpServletRequest r) {
        return ResponseEntity.ok(riskService.tara(sirket(r), kullanici(r)));
    }

    @GetMapping("/risk/ozet")
    @Operation(summary = "Risk özeti")
    public ResponseEntity<Map<String, Object>> riskOzet(HttpServletRequest r) {
        return ResponseEntity.ok(riskService.riskOzeti(sirket(r)));
    }

    // ---- Sağlık ----
    @GetMapping("/saglik")
    @Operation(summary = "Anlık sistem sağlık durumu (CPU, RAM, disk, DB, Redis, RabbitMQ)")
    public ResponseEntity<Map<String, Object>> saglik(HttpServletRequest r) {
        return ResponseEntity.ok(saglikService.anlik(sirket(r)));
    }

    @GetMapping("/saglik/gecmis")
    @Operation(summary = "Sağlık snapshot geçmişi (trend)")
    public ResponseEntity<List<Map<String, Object>>> saglikGecmis(HttpServletRequest r,
                                                                  @RequestParam(defaultValue = "24") int saat) {
        return ResponseEntity.ok(saglikService.gecmis(saat));
    }

    @PostMapping("/saglik/snapshot")
    @Operation(summary = "Manuel sağlık snapshot al")
    public ResponseEntity<Map<String, Object>> saglikSnapshot(HttpServletRequest r) {
        saglikService.snapshotAl();
        return ResponseEntity.ok(Map.of("mesaj", "Snapshot alındı"));
    }

    // ---- Hata Merkezi ----
    @GetMapping("/hatalar")
    @Operation(summary = "Hata gruplarını listele")
    public ResponseEntity<Page<Map<String, Object>>> hatalar(
            HttpServletRequest r,
            @RequestParam(required = false) String kaynak,
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String seviye,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangic,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(hataMerkeziService.gruplar(sirket(r), kaynak, durum, seviye, q, baslangic, bitis,
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)))));
    }

    @GetMapping("/hatalar/ozet")
    @Operation(summary = "Hata merkezi özeti")
    public ResponseEntity<Map<String, Object>> hataOzet(HttpServletRequest r) {
        return ResponseEntity.ok(hataMerkeziService.ozet(sirket(r)));
    }

    @GetMapping("/hatalar/{id}")
    @Operation(summary = "Hata grubu detayı ve olaylar")
    public ResponseEntity<Map<String, Object>> hataDetay(HttpServletRequest r, @PathVariable Long id) {
        return ResponseEntity.ok(hataMerkeziService.grupDetay(sirket(r), id));
    }

    @PutMapping("/hatalar/{id}")
    @Operation(summary = "Hata grubunu güncelle (durum, atama, çözüm notu)")
    public ResponseEntity<Map<String, Object>> hataGuncelle(HttpServletRequest r, @PathVariable Long id,
                                                            @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(hataMerkeziService.guncelle(sirket(r), id, body));
    }

    // ---- Yedekleme Merkezi ----
    @GetMapping("/yedekleme/ozet")
    @Operation(summary = "Yedekleme merkezi özeti")
    public ResponseEntity<Map<String, Object>> yedekOzet() {
        return ResponseEntity.ok(yedekService.ozet());
    }

    @GetMapping("/yedekleme/gecmis")
    @Operation(summary = "Yedekleme/restore işlem geçmişi")
    public ResponseEntity<List<Map<String, Object>>> yedekGecmis() {
        return ResponseEntity.ok(yedekService.gecmis());
    }

    @PostMapping("/yedekleme/manuel")
    @Operation(summary = "Manuel yedek al")
    public ResponseEntity<Map<String, Object>> yedekAl(HttpServletRequest r,
                                                        @RequestParam(defaultValue = "DAILY") String type) {
        return ResponseEntity.ok(yedekService.manuel(kullanici(r), type));
    }

    @PostMapping("/yedekleme/dogrula")
    @Operation(summary = "Yedek doğrula")
    public ResponseEntity<Map<String, Object>> yedekDogrula(HttpServletRequest r) {
        return ResponseEntity.ok(yedekService.dogrula(kullanici(r)));
    }

    @PostMapping("/yedekleme/tatbikat")
    @Operation(summary = "Yedek geri yükleme tatbikatı (dry-run)")
    public ResponseEntity<Map<String, Object>> yedekTatbikat(HttpServletRequest r,
                                                              @RequestParam(required = false) String filename) {
        return ResponseEntity.ok(yedekService.tatbikat(kullanici(r), filename));
    }

    @PostMapping("/yedekleme/restore/{filename:.+}")
    @Operation(summary = "Yedekten geri yükle (şifre + gerekçe)")
    public ResponseEntity<Map<String, Object>> yedekRestore(HttpServletRequest r, @PathVariable String filename,
                                                            @RequestBody Map<String, Object> body) {
        String sifre = body != null && body.get("sifre") != null ? String.valueOf(body.get("sifre")) : null;
        String gerekce = body != null && body.get("gerekce") != null ? String.valueOf(body.get("gerekce")) : null;
        Long talepId = body != null && body.get("onayTalepId") instanceof Number n ? n.longValue()
                : (body != null && body.get("onayTalepId") != null && !String.valueOf(body.get("onayTalepId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("onayTalepId"))) : null);
        return ResponseEntity.ok(yedekService.restore(kullanici(r), filename, sifre, gerekce, talepId));
    }

    @DeleteMapping("/yedekleme/{filename:.+}")
    @Operation(summary = "Yedeği sil")
    public ResponseEntity<Void> yedekSil(HttpServletRequest r, @PathVariable String filename) {
        yedekService.sil(kullanici(r), filename);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/yedekleme/indir/{filename:.+}")
    @Operation(summary = "Yedeği indir")
    public ResponseEntity<byte[]> yedekIndir(HttpServletRequest r, @PathVariable String filename) {
        byte[] data = yedekService.indir(kullanici(r), filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(data);
    }

    @GetMapping("/yedekleme/cloud-config")
    @Operation(summary = "Bulut yedekleme ayarları")
    public ResponseEntity<Map<String, Object>> bulutAyarlari(HttpServletRequest r) {
        return ResponseEntity.ok(yedekService.bulutAyarlari(kullanici(r)));
    }

    @PostMapping("/yedekleme/cloud-config")
    @Operation(summary = "Bulut yedekleme ayarlarını kaydet")
    public ResponseEntity<Map<String, Object>> bulutAyarKaydet(HttpServletRequest r, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(yedekService.bulutAyarKaydet(kullanici(r), body));
    }

    @PostMapping("/yedekleme/cloud-sync")
    @Operation(summary = "Bulut senkronizasyonu başlat")
    public ResponseEntity<Map<String, Object>> bulutSenkron(HttpServletRequest r,
                                                             @RequestParam(required = false) String filename) {
        return ResponseEntity.ok(yedekService.cloudSenkron(kullanici(r), filename));
    }

    // ---- Güncelleme / sürüm geçmişi ----
    @GetMapping("/surum-gecmisi")
    @Operation(summary = "Sürüm ve dağıtım geçmişi")
    public ResponseEntity<List<Map<String, Object>>> surumGecmisi() {
        return ResponseEntity.ok(surumGecmisiService.liste());
    }

}
