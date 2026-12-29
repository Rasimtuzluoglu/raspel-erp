package com.raspel.erp.controller.sistem;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.config.TenantChecker;

@Tag(name = "Dosya Yükleme", description = "Dosya yükleme ve sunma API")
@RestController
@RequestMapping("/api")
public class FileUploadController {

    private static final String AVATAR_KLASOR = "avatars";
    private static final String LOGO_KLASOR = "sirket-logos";
    private static final String FOTO_KLASOR = "fotolar";

    private static final List<String> IZIN_VERILEN_UZANTILAR = List.of(".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final List<String> IZIN_VERILEN_MIME = List.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private final DosyaDepolamaService dosyaDepolama;
    private final TenantChecker tenantChecker;
    private final com.raspel.erp.service.sistem.ResimIslemeService resimIslemeService;

    /**
     * Logo gibi public dosyalarda "dosya adi -> tenant klasoru" cozumunun kisa sureli
     * onbellegi. Aksi halde her istekte S3 nesne deposunda tum klasor listelenir (yuksek gecikme).
     */
    private static final long COZUM_TTL_MS = 10 * 60 * 1000L;
    private record KlasorCozumu(String klasor, long zaman) {}
    private final java.util.concurrent.ConcurrentHashMap<String, KlasorCozumu> klasorCozumCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    public FileUploadController(DosyaDepolamaService dosyaDepolama, TenantChecker tenantChecker,
                                com.raspel.erp.service.sistem.ResimIslemeService resimIslemeService) {
        this.dosyaDepolama = dosyaDepolama;
        this.tenantChecker = tenantChecker;
        this.resimIslemeService = resimIslemeService;
    }

    /**
     * Tenant'a özel klasör yolu. Dosyalar şirket bazında izole edilir; böylece
     * tahmin edilebilir bir dosya adıyla başka şirketin dosyası okunamaz.
     * Sirket bağlamı yoksa (kurulum/public) ortak kök kullanılır.
     */
    private String tenantKlasor(String klasor) {
        Long sirketId = tenantChecker.getCurrentSirketId();
        return sirketId != null ? klasor + "/s" + sirketId : klasor;
    }

    /**
     * Tenant'sız (eski) düz klasöre yazılmış ve okunması tenant izolasyonunu
     * delen klasörler. Bu klasörlerde geriye dönük düz-klasör fallback'i KAPALI:
     * sohbet dosyaları düz `sohbet/` altına yazılıyordu ve okuma ucu önce
     * `sohbet/s{id}` sonra düz `sohbet` klasörünü deniyordu. Dosyalar düz
     * klasörde olduğu için her istek oraya düşüyor ve UUID'yi bilen herhangi bir
     * kullanıcı BAŞKA ŞİRKETİN sohbet dosyasını indirebiliyordu.
     *
     * <p>Eski düz klasördeki dosyalara erişim bilinçli olarak kesildi. Yeni
     * yüklemeler tenant klasörüne yapılır; eski dosyaların kaybı tek bir sohbet
     * eki seviyesindedir, güvenlik açığı ise sürekli açıktı.
     */
    private static final java.util.Set<String> TENANTSIZ_KLASOR_YOK = java.util.Set.of("sohbet");

    /**
     * REDTEAM H-2: İmzalı URL üretilen uç için <b>platform yöneticisi</b>
     * şartı. Bu uç S3 nesne deposunda key'i olan HER dosya için geçerli, süreli URL
     * üretiyordu; testte kanıtlandı: Şirket B admin'i
     * {@code klasor=backups&dosya=raspelerp_DAILY_*.sql.gz} ile TÜM şirketlerin
     * veritabanı yedeğinin imzalı URL'sini aldı. {@code hasRole('ADMIN')} şirkete
     * bağlı olduğu için yeterli değildi.
     */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.raspel.erp.service.sistem.KullaniciService kullaniciService;

    /** Bucket içeriğinin tenant'a bölünmediği, tüm şirketleri içeren klasörler. */
    private static final java.util.Set<String> GLOBAL_KLASORLER = java.util.Set.of("backups", "yedek");

    /**
     * Okuma için aday klasörler: önce aktif tenant klasörü, sonra (yalnızca izinli
     * klasörlerde) eski tenant'sız ortak klasör — geriye dönük uyumluluk için.
     */
    private List<String> okumaKlasorleri(String klasor) {
        Long sirketId = tenantChecker.getCurrentSirketId();
        if (sirketId == null) {
            // Tenant bağlamı yoksa düz (ortak) klasöre düşmek YASAK: o klasör
            // tenant izolasyonu taşımadığı için "hangi şirketin dosyası" ayırt
            // edilemez. Tenant'sız liste tek istisnadır (kurulum/public içerik).
            return TENANTSIZ_KLASOR_YOK.contains(klasor) ? List.of() : List.of(klasor);
        }
        String tenantKlasor = klasor + "/s" + sirketId;
        if (TENANTSIZ_KLASOR_YOK.contains(klasor)) {
            return List.of(tenantKlasor);
        }
        return List.of(tenantKlasor, klasor);
    }

    @PostMapping("/upload/avatar")
    @Operation(summary = "Avatar yükle", description = "Kullanıcı avatarı yükler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return dosyaYukle(file, tenantKlasor(AVATAR_KLASOR), "/api/uploads/avatars/");
    }

    @GetMapping("/uploads/avatars/{filename}")
    @Operation(summary = "Avatar getir", description = "Kullanıcı avatarını döndürür")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<byte[]> getAvatar(@PathVariable String filename) {
        return dosyaGetirTenantli(filename, AVATAR_KLASOR);
    }

    @PostMapping("/upload/sirket-logo")
    @Operation(summary = "Şirket logosu yükle", description = "Şirket logosu yükler (ADMIN/USER/MUHASEBE, kendi şirketi)")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
    public ResponseEntity<Map<String, String>> uploadSirketLogo(@RequestParam("file") MultipartFile file) {
        // Logolar public oldugu icin tenant alt klasoru yerine duz klasore yazilir; okuma
        // dogrudan tek S3 cagrisiyla yapilir (eski dosyalar fallback ile bulunur).
        return dosyaYukle(file, LOGO_KLASOR, "/api/uploads/sirket-logos/");
    }

    @PostMapping("/upload/foto")
    @Operation(summary = "Cari/ürün fotoğrafı yükle",
            description = "Cari hesap veya ürün fotoğrafı yükler; görsel sunucuda sıkıştırılır ve küçük thumbnail üretilir")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Map<String, String>> uploadFoto(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dosya boş"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !IZIN_VERILEN_MIME.contains(contentType.toLowerCase())) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Geçersiz dosya tipi. Yalnızca resim yükleyebilirsiniz (JPG, PNG, WEBP)."));
        }
        try {
            byte[] kaynak = file.getBytes();
            if (!DosyaDepolamaService.resimMagicByteGecerli(kaynak)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Dosya içeriği geçerli bir resim değil."));
            }
            var islenmis = resimIslemeService.isle(kaynak, java.util.UUID.randomUUID().toString(),
                    1600, 320, 0.80f);
            String klasor = tenantKlasor(FOTO_KLASOR);
            dosyaDepolama.kaydetBytes(klasor, islenmis.dosyaAdi(), islenmis.icerik(), islenmis.contentType());
            dosyaDepolama.kaydetBytes(klasor, islenmis.thumbDosyaAdi(), islenmis.thumbIcerik(), islenmis.thumbContentType());
            java.util.Map<String, String> yanit = new java.util.LinkedHashMap<>();
            yanit.put("url", "/api/uploads/fotolar/" + islenmis.dosyaAdi());
            yanit.put("thumbUrl", "/api/uploads/fotolar/" + islenmis.thumbDosyaAdi());
            return ResponseEntity.ok(yanit);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Görsel işlenemedi: " + e.getMessage()));
        }
    }

    @GetMapping("/uploads/fotolar/{filename}")
    @Operation(summary = "Fotoğraf getir", description = "Cari/ürün fotoğrafını döndürür")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SATIS', 'DEPO', 'PERSONEL')")
    public ResponseEntity<byte[]> getFoto(@PathVariable String filename) {
        return dosyaGetirTenantli(filename, FOTO_KLASOR);
    }

    @GetMapping("/uploads/sirket-logos/{filename}")
    @Operation(summary = "Şirket logosu getir", description = "Şirket logosunu döndürür (public)")
    public ResponseEntity<byte[]> getSirketLogo(@PathVariable String filename) {
        // Logo public uçtur (giriş ekranı firma seçiminde gösterilir); tenant klasörü
        // bilinmediği için tüm şirket klasörleri taranır.
        for (String aday : List.of(LOGO_KLASOR)) {
            ResponseEntity<byte[]> r = dosyaGetirAnyTenant(filename, aday);
            if (r != null) {
                // Dosya adlari UUID'dir ve icerik degismez: uzun sureli tarayici onbellegi
                // guvenlidir. Boylece her giriste logo yeniden indirilmez (1sn -> aninda).
                return ResponseEntity.status(r.getStatusCode())
                        .contentType(r.getHeaders().getContentType() != null
                                ? r.getHeaders().getContentType() : MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename.replace("\"", "") + "\"")
                        .header("X-Content-Type-Options", "nosniff")
                        .cacheControl(org.springframework.http.CacheControl
                                .maxAge(java.time.Duration.ofDays(7)).cachePublic().immutable())
                        .eTag("\"" + filename + "\"")
                        .body(r.getBody());
            }
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/uploads/teslimat-fotolari/{filename}")
    @Operation(summary = "Teslimat fotoğrafı getir", description = "Teslimat fotoğrafını döndürür")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'DRIVER')")
    public ResponseEntity<byte[]> getTeslimatFoto(@PathVariable String filename) {
        return dosyaGetirTenantli(filename, "teslimat-fotolari");
    }

    @GetMapping("/uploads/teslimat-imzalari/{filename}")
    @Operation(summary = "Teslimat imzası getir", description = "Dijital teslim imzası PNG'sini döndürür")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'DRIVER')")
    public ResponseEntity<byte[]> getTeslimatImza(@PathVariable String filename) {
        return dosyaGetirTenantli(filename, "teslimat-imzalari");
    }

    @GetMapping("/uploads/sohbet/{filename}")
    @Operation(summary = "Sohbet dosyası getir", description = "Sohbette paylaşılan dosyayı/görseli döndürür")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<byte[]> getSohbetDosya(@PathVariable String filename) {
        return dosyaGetirTenantli(filename, "sohbet", true);
    }

    @GetMapping("/dosya/imzali-url")
    @Operation(summary = "İmzalı (presigned) URL", description = "Bir dosya için süreli erişim URL'i üretir. Yalnızca platform yöneticisi ve tenant'a ait klasörler.")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> imzaliUrl(
            @RequestParam String klasor,
            @RequestParam String dosya,
            @RequestParam(defaultValue = "3600") int sure) {
        // REDTEAM H-2: `backups/` (ve eski adıyla `yedek/`) tenant'a bölünmemiş
        // TÜM şirketlerin veritabanı dump'unu içerir. Platform geneli içerik
        // yalnızca gerçek platform yöneticisine açık olmalı.
        boolean platformYoneticisi = kullaniciService != null && kullaniciService.platformYoneticisiMi();
        if (klasor != null && GLOBAL_KLASORLER.contains(klasor.trim().toLowerCase(java.util.Locale.ROOT))) {
            if (!platformYoneticisi) {
                return ResponseEntity.status(403).body(Map.of(
                        "error", "Bu klasör platform genelidir; erişim yalnızca platform yöneticisine açıktır"));
            }
        }
        // Tenant yöneticisi yalnızca kendi şirket klasörü için imzalı URL alabilir.
        if (!platformYoneticisi) {
            Long tenantId = tenantChecker.getCurrentSirketId();
            String norm = klasor == null ? "" : klasor.trim().replaceAll("/+$", "");
            if (tenantId == null || !norm.endsWith("/s" + tenantId)) {
                return ResponseEntity.status(403).body(Map.of(
                        "error", "Bu klasöre erişim yetkiniz yok"));
            }
        }
        String url = dosyaDepolama.presignedUrl(klasor, dosya, sure);
        if (url == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "İmzalı URL üretilemedi (S3 depolama aktif olmayabilir)"));
        }
        return ResponseEntity.ok(Map.of("url", url));
    }

    private ResponseEntity<Map<String, String>> dosyaYukle(MultipartFile file, String klasor, String urlPrefix) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dosya boş"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !IZIN_VERILEN_MIME.contains(contentType.toLowerCase())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Geçersiz dosya tipi. Yalnızca resim yükleyebilirsiniz (JPG, PNG, WEBP, GIF)."));
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        }
        if (!IZIN_VERILEN_UZANTILAR.contains(ext)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Geçersiz dosya uzantısı. Yalnızca resim yükleyebilirsiniz (JPG, PNG, WEBP, GIF)."));
        }

        // Magic-byte doğrulaması: istemcinin beyan ettiği MIME/uzantıya güvenmek yerine
        // içerik imzasını kontrol et (depolanmış XSS/polyglot dosya engeli).
        try {
            byte[] bas;
            try (java.io.InputStream in = file.getInputStream()) {
                bas = in.readNBytes(12);
            }
            if (!magicByteGecerli(bas)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Dosya içeriği geçerli bir resim değil."));
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Dosya okunamadı."));
        }

        try {
            String filename = dosyaDepolama.kaydet(klasor, file);
            return ResponseEntity.ok(Map.of("url", urlPrefix + filename));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Dosya yüklenemedi: " + e.getMessage()));
        }
    }

    /** JPEG/PNG/GIF/WEBP içerik imzası kontrolü. */
    private static boolean magicByteGecerli(byte[] b) {
        if (b == null || b.length < 12) return false;
        // JPEG: FF D8 FF
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return true;
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) return true;
        // GIF: "GIF8"
        if (b[0] == 0x47 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x38) return true;
        // WEBP: "RIFF" .... "WEBP"
        if (b[0] == 0x52 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x46
                && b[8] == 0x57 && b[9] == 0x45 && b[10] == 0x42 && b[11] == 0x50) return true;
        return false;
    }

    private ResponseEntity<byte[]> dosyaGetir(String filename, String klasor) {
        return dosyaGetir(filename, klasor, false);
    }

    /**
     * Tenant'a özel klasörden okur; bulunamazsa eski (tenant'sız) ortak klasöre düşer.
     */
    private ResponseEntity<byte[]> dosyaGetirTenantli(String filename, String klasor) {
        return dosyaGetirTenantli(filename, klasor, false);
    }

    private ResponseEntity<byte[]> dosyaGetirTenantli(String filename, String klasor, boolean resimDegilseIndir) {
        for (String aday : okumaKlasorleri(klasor)) {
            DosyaDepolamaService.DepolananDosya dosya = dosyaDepolama.getir(aday, filename);
            if (dosya != null) {
                return dosyaYanitla(filename, dosya, resimDegilseIndir);
            }
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Logo gibi public dosyalar için tüm tenant klasörlerini tarar. Çözülen klasör
     * kısa süreli bellekte tutulur; böylece her istekte S3 list çağrısı yapılmaz.
     */
    private ResponseEntity<byte[]> dosyaGetirAnyTenant(String filename, String klasor) {
        String anahtar = klasor + "/" + filename;
        KlasorCozumu cozum = klasorCozumCache.get(anahtar);
        if (cozum != null) {
            if (System.currentTimeMillis() - cozum.zaman() < COZUM_TTL_MS) {
                DosyaDepolamaService.DepolananDosya onbellekli = dosyaDepolama.getir(cozum.klasor(), filename);
                if (onbellekli != null) {
                    return dosyaYanitla(filename, onbellekli, false);
                }
            }
            klasorCozumCache.remove(anahtar);
        }

        DosyaDepolamaService.DepolananDosya dogrudan = dosyaDepolama.getir(klasor, filename);
        if (dogrudan != null) {
            klasorCozumCache.put(anahtar, new KlasorCozumu(klasor, System.currentTimeMillis()));
            return dosyaYanitla(filename, dogrudan, false);
        }
        for (DosyaDepolamaService.NesneBilgi nesne : dosyaDepolama.listele(klasor)) {
            String ad = nesne.ad();
            if (ad.startsWith("s") && ad.contains("/") && ad.substring(ad.indexOf('/') + 1).equals(filename)) {
                String cozulenKlasor = klasor + "/" + ad.substring(0, ad.indexOf('/'));
                DosyaDepolamaService.DepolananDosya dosya = dosyaDepolama.getir(cozulenKlasor, filename);
                if (dosya != null) {
                    klasorCozumCache.put(anahtar, new KlasorCozumu(cozulenKlasor, System.currentTimeMillis()));
                    return dosyaYanitla(filename, dosya, false);
                }
            }
        }
        return null;
    }

    /**
     * Guvenli dosya yaniti. SVG gibi script calistirabilen "aktif" resim turleri ve
     * resim disi icerikler her zaman attachment olarak indirilir; yalnizca guvenli
     * raster resimler (jpeg/png/gif/webp) inline sunulur. Boylece stored XSS engellenir.
     */
    private ResponseEntity<byte[]> dosyaYanitla(String filename, DosyaDepolamaService.DepolananDosya dosya, boolean resimDegilseIndir) {
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(dosya.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        String tip = mediaType.getType() + "/" + mediaType.getSubtype();
        boolean guvenliRasterResim = java.util.Set.of(
                "image/jpeg", "image/png", "image/gif", "image/webp").contains(tip.toLowerCase());
        boolean attachment = !guvenliRasterResim || resimDegilseIndir && !"image".equalsIgnoreCase(mediaType.getType());
        String disposition = (attachment ? "attachment" : "inline")
                + "; filename=\"" + filename.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .header("X-Content-Type-Options", "nosniff")
                .body(dosya.icerik());
    }

    private ResponseEntity<byte[]> dosyaGetir(String filename, String klasor, boolean resimDegilseIndir) {
        DosyaDepolamaService.DepolananDosya dosya = dosyaDepolama.getir(klasor, filename);
        if (dosya == null) {
            return ResponseEntity.notFound().build();
        }
        return dosyaYanitla(filename, dosya, resimDegilseIndir);
    }
}
