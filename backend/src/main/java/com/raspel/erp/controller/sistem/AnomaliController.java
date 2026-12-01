package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.service.sistem.AnomaliTespitEngine;
import com.raspel.erp.service.sistem.IpWhitelistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.raspel.erp.entity.ticaret.Fatura;

@Tag(name = "Akıllı Anomali Tespiti", description = "Mükerrer fatura, ödeme ve finansal anomali tespit API")
@RestController
@RequestMapping("/api/anomaliler")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class AnomaliController {

    private final AnomaliTespitEngine anomaliTespitEngine;
    private final IpWhitelistService ipWhitelistService;
    private final com.raspel.erp.service.sistem.AnomaliDurumService anomaliDurumService;
    private final com.raspel.erp.service.sistem.AnomaliAtamaService anomaliAtamaService;
    private final com.raspel.erp.service.sistem.AnomaliGelenKutusuService anomaliGelenKutusuService;
    private final com.raspel.erp.service.sistem.AnomaliKuralAyarService anomaliKuralAyarService;

    @GetMapping
    @Operation(summary = "Anomalileri tara ve listele", description = "Sistemdeki mükerrer kayıt ve finansal anomalileri tarar")
    public ResponseEntity<List<AnomaliDTO>> anomalileriGetir(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliGelenKutusuService.tumAnomaliler(sirketId));
    }

    @GetMapping("/sayfa")
    @Operation(summary = "Anomali gelen kutusu sayfasi", description = "Filtreli, sayfali anomali listesi + global ozet")
    public ResponseEntity<com.raspel.erp.dto.sistem.AnomaliSayfaDTO> sayfa(
            @RequestParam(required = false) String durum,
            @RequestParam(required = false) String seviye,
            @RequestParam(required = false) String tur,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long sorumluId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliGelenKutusuService.sayfa(
                sirketId, durum, seviye, tur, q, sorumluId, page, size));
    }

    @GetMapping("/vaka")
    @Operation(summary = "Anomali vakasi", description = "Tur + cari bazinda sayfa disindaki uyeler dahil tam vaka")
    public ResponseEntity<com.raspel.erp.dto.sistem.AnomaliVakaDTO> vaka(
            @RequestParam String tur,
            @RequestParam(required = false) Long cariId,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliGelenKutusuService.vaka(sirketId, tur, cariId));
    }

    @GetMapping("/ozet")
    @Operation(summary = "Anomali ozeti", description = "Global anomali durum/seviye sayaclari")
    public ResponseEntity<com.raspel.erp.dto.sistem.AnomaliOzetDTO> ozet(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliGelenKutusuService.ozet(sirketId));
    }

    @PutMapping("/{anahtar}/durum")
    @Operation(summary = "Anomali inceleme durumunu güncelle",
            description = "INCELENDI / YOK_SAYILDI işaretler; ACIK gönderilirse işaret kaldırılır")
    public ResponseEntity<Void> durumGuncelle(
            @PathVariable String anahtar,
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        String durum = body != null && body.get("durum") != null ? String.valueOf(body.get("durum")) : null;
        String sebep = body != null && body.get("sebep") != null ? String.valueOf(body.get("sebep")) : null;
        anomaliDurumService.isaretle(sirketId, anahtar, durum, sebep, kullaniciId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{anahtar}/ertele")
    @Operation(summary = "Anomaliyi ertele", description = "Bulguya gun bazli snooze uygular; 0/negatif ertelemeyi kaldirir")
    public ResponseEntity<Void> ertele(
            @PathVariable String anahtar,
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        Integer gun = tamsayi(body != null ? body.get("gun") : null);
        anomaliDurumService.ertele(sirketId, anahtar, gun, kullaniciId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/toplu-ertele")
    @Operation(summary = "Toplu anomali erteleme", description = "Secilen bulgulara gun bazli snooze uygular")
    public ResponseEntity<Void> topluErtele(
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        anomaliDurumService.topluErtele(sirketId,
                anahtarlar(body != null ? body.get("anahtarlar") : null),
                tamsayi(body != null ? body.get("gun") : null), kullaniciId);
        return ResponseEntity.noContent().build();
    }

    private Integer tamsayi(Object deger) {
        Long sayi = sayi(deger);
        return sayi == null ? null : sayi.intValue();
    }

    @GetMapping("/kural-ayarlari")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Anomali kural ayarlari", description = "Tenant bazli yuksek tutar esigini getirir")
    public ResponseEntity<java.util.Map<String, Object>> kuralAyarlari(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliKuralAyarService.ayar(sirketId));
    }

    @PutMapping("/kural-ayarlari")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Anomali kural ayarlarini kaydet", description = "Yuksek tutar esigini tenant bazinda gunceller")
    public ResponseEntity<java.util.Map<String, Object>> kuralAyarKaydet(
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(anomaliKuralAyarService.kaydet(sirketId,
                ondalik(body != null ? body.get("yuksekTutarEsik") : null), kullaniciId));
    }

    @PostMapping("/kural-ayarlari/dry-run")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Anomali esik onizlemesi", description = "Esik kaydetmeden kac yuksek tutar sinyali olusacagini hesaplar")
    public ResponseEntity<java.util.Map<String, Object>> kuralDryRun(
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        java.math.BigDecimal esik = ondalik(body != null ? body.get("yuksekTutarEsik") : null);
        if (esik == null || esik.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new com.raspel.erp.exception.BusinessException("Yuksek tutar esigi sifirdan buyuk olmalidir");
        }
        List<AnomaliDTO> liste = anomaliTespitEngine.anomalileriTara(sirketId, esik);
        List<AnomaliDTO> yuksek = liste.stream()
                .filter(a -> "YUKSEK_TUTAR".equals(a.getTur()))
                .toList();
        java.util.Map<String, Object> sonuc = new java.util.LinkedHashMap<>();
        sonuc.put("yuksekTutarEsik", esik);
        sonuc.put("mevcutEsik", anomaliKuralAyarService.yuksekTutarEsik(sirketId));
        sonuc.put("yuksekTutarAdet", yuksek.size());
        sonuc.put("toplamAdet", liste.size());
        sonuc.put("ornekler", yuksek.stream().limit(5).map(a -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("baslik", a.getBaslik());
            m.put("kayitNo", a.getIlgiliKayitNo());
            m.put("tutar", a.getTutar());
            return m;
        }).toList());
        return ResponseEntity.ok(sonuc);
    }

    private java.math.BigDecimal ondalik(Object deger) {
        if (deger == null) return null;
        try {
            return new java.math.BigDecimal(String.valueOf(deger).replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @GetMapping("/sorumlular")
    @Operation(summary = "Anomali sorumlulari", description = "Atama icin aktif kullanicilari listeler")
    public ResponseEntity<List<java.util.Map<String, Object>>> sorumlular(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(anomaliAtamaService.sorumlular(sirketId));
    }

    @PutMapping("/{anahtar}/ata")
    @Operation(summary = "Anomali sorumlusu ata", description = "Bulguya sorumlu kullanici atar; null atama kaldirir")
    public ResponseEntity<Void> ata(
            @PathVariable String anahtar,
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        anomaliAtamaService.ata(sirketId, anahtar,
                sayi(body != null ? body.get("sorumluId") : null), kullaniciId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/toplu-ata")
    @Operation(summary = "Toplu anomali atama", description = "Secilen bulgulara sorumlu kullanici atar")
    public ResponseEntity<Void> topluAta(
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        anomaliAtamaService.topluAta(sirketId, anahtarlar(body != null ? body.get("anahtarlar") : null),
                sayi(body != null ? body.get("sorumluId") : null), kullaniciId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/toplu-durum")
    @Operation(summary = "Toplu anomali durumu", description = "Secilen bulgularin durumunu topluca gunceller")
    public ResponseEntity<Void> topluDurum(
            @RequestBody java.util.Map<String, Object> body,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        String durum = body != null && body.get("durum") != null ? String.valueOf(body.get("durum")) : null;
        String sebep = body != null && body.get("sebep") != null ? String.valueOf(body.get("sebep")) : null;
        anomaliDurumService.topluIsaretle(sirketId,
                anahtarlar(body != null ? body.get("anahtarlar") : null), durum, sebep, kullaniciId);
        return ResponseEntity.noContent().build();
    }

    private Long sayi(Object deger) {
        if (deger == null) return null;
        if (deger instanceof Number n) return n.longValue();
        String s = String.valueOf(deger).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<String> anahtarlar(Object deger) {
        if (!(deger instanceof java.util.Collection<?> liste)) return List.of();
        return liste.stream().map(String::valueOf).filter(s -> !s.isBlank()).toList();
    }

    @GetMapping("/ip-whitelist")
    @Operation(summary = "IP Beyaz Listesini getir", description = "Şirkete tanımlı güvenli IP adreslerini listeler")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<java.util.Map<String, Object>>> getIpWhitelist(HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(ipWhitelistService.listele(sirketId));
    }

    @PostMapping("/ip-whitelist")
    @Operation(summary = "IP Beyaz Listesine IP ekle", description = "Yeni bir güvenli IP adresi tanımlar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<java.util.Map<String, Object>>> addIpWhitelist(
            @RequestBody java.util.Map<String, Object> entry, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(ipWhitelistService.ekle(sirketId, entry));
    }

    @PutMapping("/ip-whitelist/{id}")
    @Operation(summary = "IP Beyaz Listesi kaydını güncelle", description = "IP/CIDR, açıklama ve durumu günceller")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<java.util.Map<String, Object>>> updateIpWhitelist(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, Object> entry,
            HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(ipWhitelistService.guncelle(sirketId, id, entry));
    }

    @DeleteMapping("/ip-whitelist/{id}")
    @Operation(summary = "IP Beyaz Listesinden IP sil", description = "Tanımlı IP adresini listeden kaldırır")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<java.util.Map<String, Object>>> deleteIpWhitelist(
            @PathVariable Long id, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(ipWhitelistService.sil(sirketId, id));
    }
}