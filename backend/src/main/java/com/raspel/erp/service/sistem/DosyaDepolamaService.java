package com.raspel.erp.service.sistem;

import com.raspel.erp.service.sistem.depolama.NesneDeposu;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dosya depolama soyutlamasi. app.storage.type=s3 ise S3 uyumlu nesne deposuna
 * (SeaweedFS, RustFS, R2/B2 vb.), degilse yerel dosya sistemine yazar. Ust katman
 * (FileUploadController, BelgeController, BackupService) bu farki bilmez.
 */
@Service
@Slf4j
public class DosyaDepolamaService {

    private final NesneDeposu nesneDeposu;

    public DosyaDepolamaService(NesneDeposu nesneDeposu) {
        this.nesneDeposu = nesneDeposu;
    }

    private boolean s3Aktif() {
        return "s3".equalsIgnoreCase(nesneDeposu.tip());
    }

    /** Nesne depolama (S3) aktif mi? (Bulut yedek senkronizasyonu vb. icin.) */
    public boolean isNesneDeposuAktif() {
        return s3Aktif();
    }

    /**
     * S3 icin sureli (imzali) erisim URL'i uretir. Yerel modda null doner.
     */
    public String presignedUrl(String klasor, String filename, int saniye) {
        if (!s3Aktif()) return null;
        // Path traversal ve anahtar kacisi engeli: klasor guvenli segmentlerden
        // olusabilir (ör. avatars/s4), dosya adi tek segmenttir; sure 7 gune kisitlanir.
        String k = guvenliKlasorYolu(klasor);
        String d = guvenliNesneParcasi(filename);
        if (k == null || d == null) {
            log.warn("İmzalı URL reddedildi (geçersiz nesne yolu)");
            return null;
        }
        int sure = Math.max(60, Math.min(saniye, 604800));
        try {
            nesneDeposu.hazirla();
            return nesneDeposu.presignedUrl(k + "/" + d, sure);
        } catch (Exception e) {
            log.warn("İmzalı URL üretilemedi: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Klasor yolu icin '/' ile ayrilmis guvenli segmentler dondurur; '..', '.', bos
     * segment, ters bolu veya mutlak yol icerirse null doner.
     */
    private static String guvenliKlasorYolu(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty() || t.startsWith("/") || t.endsWith("/") || t.contains("\\") || t.contains("\u0000")) {
            return null;
        }
        for (String parca : t.split("/")) {
            if (parca.isEmpty() || parca.equals(".") || parca.equals("..") || parca.startsWith(".")) {
                return null;
            }
        }
        return t;
    }

    /** Klasor/dosya adi icin tek segment ve '..'-guvenli deger dondurur; gecersizse null. */
    private static String guvenliNesneParcasi(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty() || t.contains("..") || t.contains("/") || t.contains("\\")
                || t.contains("\u0000") || t.startsWith(".")) {
            return null;
        }
        return t;
    }

    /**
     * Depolama kullanım bilgisi (S3 aktifse nesne sayısı ve toplam boyut).
     */
    public Map<String, Object> kullanim() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("tip", nesneDeposu.tip());
        r.put("bucket", nesneDeposu.bucketAdi());
        if (!s3Aktif()) {
            r.put("nesneSayisi", 0L);
            r.put("toplamBoyut", 0L);
            return r;
        }
        try {
            nesneDeposu.hazirla();
            NesneDeposu.Kullanim k = nesneDeposu.kullanim();
            r.put("nesneSayisi", k.nesneSayisi());
            r.put("toplamBoyut", k.toplamBoyut());
        } catch (Exception e) {
            r.put("hata", e.getMessage());
        }
        return r;
    }

    /**
     * Ham byte dizisini kaydeder (yedekleme gibi multipart olmayan akislar icin).
     */
    public void kaydetBytes(String klasor, String filename, byte[] icerik, String contentType) {
        try {
            nesneDeposu.koyBytes(klasor + "/" + filename, icerik, contentType);
        } catch (Exception e) {
            log.warn("Dosya kaydedilemedi ({}): {}", filename, e.getMessage());
            throw new RuntimeException("Dosya kaydedilemedi: " + e.getMessage(), e);
        }
    }

    /**
     * Resim icerik imzasi (magic byte) dogrulamasi. Tarayici-beyanli MIME/uzantiya
     * guvenmek yerine icerik gercekten resim mi diye kontrol eder (polyglot/stored XSS engeli).
     */
    public static boolean resimMagicByteGecerli(byte[] b) {
        if (b == null || b.length < 12) return false;
        // JPEG: FF D8 FF
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return true;
        // PNG: 89 50 4E 47
        if ((b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) return true;
        // GIF: "GIF8"
        if (b[0] == 0x47 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x38) return true;
        // WEBP: "RIFF"...."WEBP"
        if (b[0] == 0x52 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x46
                && b[8] == 0x57 && b[9] == 0x45 && b[10] == 0x42 && b[11] == 0x50) return true;
        return false;
    }

    /** İçerik imzası geçerli resim değilse hata fırlatan kaydetme (upload uçları için). */
    public String kaydetResimDogrulamali(String klasor, MultipartFile file) throws IOException {
        byte[] bas;
        try (InputStream in = file.getInputStream()) {
            bas = in.readNBytes(12);
        }
        if (!resimMagicByteGecerli(bas)) {
            throw new IOException("Dosya içeriği geçerli bir resim değil");
        }
        return kaydet(klasor, file);
    }

    /**
     * Dosyayi ilgili klasor altina kaydeder ve uretilen benzersiz dosya adini dondurur.
     * Sunucu tarafinda content-type'i uzantiya gore belirler (istemci beyanina guvenmez).
     */
    public String kaydet(String klasor, MultipartFile file) throws IOException {
        String orjinalAd = file.getOriginalFilename() != null ? file.getOriginalFilename() : "dosya";
        String uzanti = "";
        if (orjinalAd.contains(".")) {
            uzanti = orjinalAd.substring(orjinalAd.lastIndexOf(".")).toLowerCase();
        }
        String filename = UUID.randomUUID().toString() + uzanti;

        // Sunucu-tarafi content-type: uzantidan turetilir (istemci Content-Type'ina guvenilmez).
        String sunucuMime = mimeFromUzanti(uzanti);
        try (InputStream is = file.getInputStream()) {
            nesneDeposu.koy(klasor + "/" + filename, is, file.getSize(), sunucuMime);
        } catch (RuntimeException e) {
            throw new IOException("Dosya depolanamadi: " + e.getMessage(), e);
        }
        return filename;
    }

    /** Uzantiya karsilik gelen MIME turu (bilinmeyenler octet-stream). */
    private static String mimeFromUzanti(String uzanti) {
        if (uzanti == null) return "application/octet-stream";
        return switch (uzanti.toLowerCase()) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".webp" -> "image/webp";
            case ".gif" -> "image/gif";
            case ".sv\u0067" -> "image/svg+xml";
            case ".pdf" -> "application/pdf";
            case ".txt" -> "text/plain";
            case ".csv" -> "text/csv";
            case ".doc" -> "application/msword";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".xls" -> "application/vnd.ms-excel";
            case ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case ".zip" -> "application/zip";
            default -> "application/octet-stream";
        };
    }

    /**
     * Dosyayi icerik + icerik tipi olarak dondurur.
     */
    public DepolananDosya getir(String klasor, String filename) {
        try {
            NesneDeposu.NesneVerisi veri = nesneDeposu.al(klasor + "/" + filename);
            if (veri == null) return null;
            return new DepolananDosya(veri.icerik(), veri.contentType());
        } catch (Exception e) {
            log.warn("Dosya okunamadı ({}): {}", filename, e.getMessage());
            return null;
        }
    }

    public void sil(String klasor, String filename) {
        try {
            nesneDeposu.sil(klasor + "/" + filename);
        } catch (Exception e) {
            log.warn("Dosya silinemedi ({}): {}", filename, e.getMessage());
        }
    }

    /**
     * S3 deposunda bir klasor altindaki nesneleri (ad, boyut, degistirme zamani) listeler.
     * Yerel modda bos liste doner.
     */
    public List<NesneBilgi> listele(String klasor) {
        List<NesneBilgi> sonuc = new ArrayList<>();
        if (!s3Aktif()) return sonuc;
        try {
            String onek = klasor + "/";
            for (NesneDeposu.NesneMeta meta : nesneDeposu.listele(onek)) {
                String ad = meta.ad();
                if (ad.startsWith(onek)) {
                    ad = ad.substring(onek.length());
                }
                sonuc.add(new NesneBilgi(ad, meta.boyut(), meta.sonDegistirme()));
            }
        } catch (Exception e) {
            log.warn("Nesneler listelenemedi ({}): {}", klasor, e.getMessage());
        }
        return sonuc;
    }

    public record NesneBilgi(String ad, long boyut, long sonDegistirme) {}

    public record DepolananDosya(byte[] icerik, String contentType) {}
}
