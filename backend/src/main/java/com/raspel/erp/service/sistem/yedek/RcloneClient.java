package com.raspel.erp.service.sistem.yedek;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * rclone tabanli saglayici-bagimsiz bulut yedek istemcisi.
 *
 * <p>Google Drive, OneDrive, Yandex Disk, Dropbox, S3 uyumlu servisler ve
 * WebDAV gibi hedefler rclone remote olarak tanimlanir. Uygulama yalnizca
 * remote adini bilir; OAuth token'lari ve kimlik bilgileri sunucudaki
 * rclone.conf dosyasinda kalir.
 *
 * <p>Yedekleme yonu: birincil nesne deposu (SeaweedFS/S3 veya yerel uploads)
 * -> rclone remote. Kaynak ile hedef arasinda rclone sunucu tarafinda calisir;
 * dosyalar uygulamanin JVM bellegine yuklenmez.
 */
@Service
@Slf4j
public class RcloneClient {

    private static final Pattern REMOTE_DESENI = Pattern.compile("^[A-Za-z0-9_.-]{1,200}:$");
    private static final Pattern KLASOR_DESENI = Pattern.compile("^[\\p{L}\\p{N}._ /-]{1,255}$");
    private static final DateTimeFormatter SURUM_TARIHI = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String KAYNAK_REMOTE = "raspelsrc";

    private final KomutCalistirici komut;
    private final String binary;
    private final String configYolu;
    private final String depolamaTipi;
    private final String yerelDizin;
    private final String s3Endpoint;
    private final String s3AccessKey;
    private final String s3SecretKey;
    private final String s3Bucket;
    private final String s3Region;
    private final boolean s3PathStyle;
    private final int surumSaklamaGun;
    private final int maksSilme;
    private final int zamanAsimiDakika;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RcloneClient(
            KomutCalistirici komut,
            @Value("${app.dosya-yedek.rclone-bin:rclone}") String binary,
            @Value("${app.dosya-yedek.rclone-config:/app/rclone/rclone.conf}") String configYolu,
            @Value("${app.storage.type:local}") String depolamaTipi,
            @Value("${app.storage.local.dir:uploads}") String yerelDizin,
            @Value("${app.storage.s3.endpoint:http://localhost:8333}") String s3Endpoint,
            @Value("${app.storage.s3.access-key:}") String s3AccessKey,
            @Value("${app.storage.s3.secret-key:}") String s3SecretKey,
            @Value("${app.storage.s3.bucket:raspel-erp}") String s3Bucket,
            @Value("${app.storage.s3.region:us-east-1}") String s3Region,
            @Value("${app.storage.s3.path-style:true}") boolean s3PathStyle,
            @Value("${app.dosya-yedek.surum-saklama-gun:30}") int surumSaklamaGun,
            @Value("${app.dosya-yedek.maks-silme:100}") int maksSilme,
            @Value("${app.dosya-yedek.zaman-asimi-dakika:360}") int zamanAsimiDakika) {
        this.komut = komut;
        this.binary = binary;
        this.configYolu = configYolu;
        this.depolamaTipi = depolamaTipi;
        this.yerelDizin = yerelDizin;
        this.s3Endpoint = s3Endpoint;
        this.s3AccessKey = s3AccessKey;
        this.s3SecretKey = s3SecretKey;
        this.s3Bucket = s3Bucket;
        this.s3Region = s3Region;
        this.s3PathStyle = s3PathStyle;
        this.surumSaklamaGun = Math.max(1, surumSaklamaGun);
        this.maksSilme = Math.max(1, maksSilme);
        this.zamanAsimiDakika = Math.max(1, zamanAsimiDakika);
    }

    /** Sunucuda tanimli rclone remote adlarini dondurur (ornek: gdrive:, b2-crypt:). */
    public List<String> remoteListesi() {
        if (!configVarMi()) return List.of();
        KomutSonucu sonuc = calistir(List.of("listremotes"), Map.of(), Duration.ofSeconds(10));
        if (!sonuc.basarili()) {
            throw new BusinessException("rclone remote listesi alinamadi: " + ozet(sonuc));
        }
        List<String> liste = new ArrayList<>();
        for (String satir : sonuc.cikti().split("\\R")) {
            String ad = satir.trim();
            if (REMOTE_DESENI.matcher(ad).matches()) liste.add(ad);
        }
        liste.sort(Comparator.naturalOrder());
        return liste;
    }

    /** rclone surumu; arayuzde kurulum durumunu gostermek icin. */
    public String surum() {
        KomutSonucu sonuc = calistir(List.of("version"), Map.of(), Duration.ofSeconds(5));
        if (!sonuc.basarili()) return null;
        String ilk = sonuc.cikti().lines().findFirst().orElse("").trim();
        return ilk.length() > 120 ? ilk.substring(0, 120) : ilk;
    }

    /** Remote erisimini ve hedef klasore yazma yetkisini dogrular. */
    public void baglantiTest(String remote, String hedefKlasor) {
        String r = normalizeRemote(remote);
        String k = normalizeKlasor(hedefKlasor);
        configGerekli();
        KomutSonucu lsd = calistir(List.of("lsd", r, "--max-depth", "1"), Map.of(), Duration.ofSeconds(20));
        if (!lsd.basarili()) {
            throw new BusinessException("Bulut baglantisi dogrulanamadi: " + ozet(lsd));
        }
        KomutSonucu mkdir = calistir(List.of("mkdir", r + k), Map.of(), Duration.ofSeconds(20));
        if (!mkdir.basarili()) {
            throw new BusinessException("Hedef klasor olusturulamadi/yazilamadi: " + ozet(mkdir));
        }
    }

    /**
     * Birincil depoyu rclone remote'a senkronize eder.
     *
     * <p>Silinen/degisen dosyalar dogrudan kaybolmaz; gunluk surum klasorune
     * tasinir ve surum saklama suresi (varsayilan 30 gun) sonunda temizlenir.
     */
    public YedekSonucu senkronize(String remote, String hedefKlasor) {
        String r = normalizeRemote(remote);
        String k = normalizeKlasor(hedefKlasor);
        configGerekli();
        String kok = r + k;
        String hedef = kok + "/dosyalar";
        String surumKoku = kok + "/.surumler";
        String bugun = LocalDate.now().format(SURUM_TARIHI);
        String yedekDizini = surumKoku + "/" + bugun;

        Kaynak kaynak = kaynakHazirla();
        List<String> args = new ArrayList<>(List.of(
                "sync", kaynak.yol(), hedef,
                "--backup-dir", yedekDizini,
                "--create-empty-src-dirs",
                "--fast-list",
                "--transfers", "4",
                "--checkers", "8",
                "--retries", "3",
                "--low-level-retries", "10",
                "--contimeout", "30s",
                "--timeout", "5m",
                "--max-delete", String.valueOf(maksSilme),
                "--log-level", "ERROR",
                "--stats", "0"
        ));
        KomutSonucu sonuc = calistir(args, kaynak.ortam(), Duration.ofMinutes(zamanAsimiDakika));
        if (!sonuc.basarili()) {
            throw new BusinessException("Bulut dosya yedegi tamamlanamadi: " + ozet(sonuc));
        }

        surumleriTemizle(surumKoku);
        Boyut boyut = hedefBoyut(hedef);
        String mesaj = boyut != null
                ? "Bulut dosya yedegi tamamlandi (" + boyut.nesneSayisi() + " nesne, " + boyut.bayt() + " bayt)."
                : "Bulut dosya yedegi tamamlandi.";
        return new YedekSonucu(boyut != null ? boyut.nesneSayisi() : null,
                boyut != null ? boyut.bayt() : null, mesaj);
    }

    // ------------------------------------------------------------------
    // Yardimcilar
    // ------------------------------------------------------------------

    private boolean configVarMi() {
        return configYolu != null && !configYolu.isBlank() && Files.exists(Paths.get(configYolu));
    }

    private void configGerekli() {
        if (!configVarMi()) {
            throw new BusinessException("rclone yapilandirmasi bulunamadi. Sunucuda 'rclone config' ile bulut hesabini baglayin.");
        }
    }

    public static String normalizeRemote(String remote) {
        String r = remote == null ? "" : remote.trim();
        if (!REMOTE_DESENI.matcher(r).matches()) {
            throw new BusinessException("Gecersiz rclone remote adi. Ornek: gdrive: veya gdrive-crypt:");
        }
        return r;
    }

    public static String normalizeKlasor(String klasor) {
        String k = klasor == null ? "" : klasor.trim();
        if (k.isEmpty() || k.startsWith("/") || k.endsWith("/") || k.contains("\\")
                || !KLASOR_DESENI.matcher(k).matches()) {
            throw new BusinessException("Gecersiz hedef klasor. Ornek: RasPel/Yedek");
        }
        for (String parca : k.split("/")) {
            if (parca.isEmpty() || ".".equals(parca) || "..".equals(parca)) {
                throw new BusinessException("Gecersiz hedef klasor.");
            }
        }
        return k;
    }

    private KomutSonucu calistir(List<String> args, Map<String, String> ortam, Duration zamanAsimi) {
        List<String> tamKomut = new ArrayList<>();
        tamKomut.add(binary);
        tamKomut.addAll(args);
        if (!"version".equals(args.get(0)) && configYolu != null && !configYolu.isBlank()) {
            tamKomut.add("--config");
            tamKomut.add(configYolu);
        }
        try {
            return komut.calistir(tamKomut, ortam, zamanAsimi);
        } catch (IOException e) {
            throw new BusinessException("rclone calistirilamadi (" + binary + "): " + e.getMessage());
        }
    }

    private Kaynak kaynakHazirla() {
        if ("s3".equalsIgnoreCase(depolamaTipi)) {
            if (s3Bucket == null || s3Bucket.isBlank()) {
                throw new BusinessException("Birincil S3 depolama bucket adi bos.");
            }
            Map<String, String> ortam = new LinkedHashMap<>();
            String onek = "RCLONE_CONFIG_" + KAYNAK_REMOTE.toUpperCase(Locale.ROOT) + "_";
            ortam.put(onek + "TYPE", "s3");
            ortam.put(onek + "PROVIDER", "Other");
            ortam.put(onek + "ENV_AUTH", "false");
            ortam.put(onek + "ACCESS_KEY_ID", s3AccessKey == null ? "" : s3AccessKey);
            ortam.put(onek + "SECRET_ACCESS_KEY", s3SecretKey == null ? "" : s3SecretKey);
            ortam.put(onek + "ENDPOINT", s3Endpoint == null ? "" : s3Endpoint);
            ortam.put(onek + "REGION", s3Region == null || s3Region.isBlank() ? "us-east-1" : s3Region);
            ortam.put(onek + "FORCE_PATH_STYLE", String.valueOf(s3PathStyle));
            ortam.put(onek + "NO_CHECK_BUCKET", "true");
            return new Kaynak(KAYNAK_REMOTE + ":" + s3Bucket, ortam);
        }
        Path dizin = Paths.get(yerelDizin == null || yerelDizin.isBlank() ? "uploads" : yerelDizin)
                .toAbsolutePath().normalize();
        if (!Files.isDirectory(dizin)) {
            throw new BusinessException("Yerel dosya depolama dizini bulunamadi: " + dizin);
        }
        return new Kaynak(dizin.toString(), Map.of());
    }

    private void surumleriTemizle(String surumKoku) {
        try {
            KomutSonucu lsf = calistir(List.of("lsf", surumKoku, "--dirs-only"), Map.of(), Duration.ofSeconds(60));
            if (!lsf.basarili()) return;
            LocalDate sinir = LocalDate.now().minusDays(surumSaklamaGun);
            for (String satir : lsf.cikti().split("\\R")) {
                String ad = satir.trim().replace("/", "");
                if (!ad.matches("\\d{8}")) continue;
                LocalDate tarih;
                try {
                    tarih = LocalDate.parse(ad, SURUM_TARIHI);
                } catch (DateTimeParseException e) {
                    continue;
                }
                if (tarih.isBefore(sinir)) {
                    KomutSonucu purge = calistir(List.of("purge", surumKoku + "/" + ad),
                            Map.of(), Duration.ofMinutes(5));
                    if (!purge.basarili()) {
                        log.warn("Eski bulut yedek surumu temizlenemedi ({}): {}", ad, ozet(purge));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Eski bulut yedek surumleri temizlenemedi: {}", e.getMessage());
        }
    }

    private Boyut hedefBoyut(String hedef) {
        try {
            KomutSonucu sonuc = calistir(List.of("size", hedef, "--json"), Map.of(), Duration.ofSeconds(60));
            if (!sonuc.basarili()) return null;
            JsonNode node = objectMapper.readTree(sonuc.cikti());
            long adet = node.path("count").asLong(0);
            long bayt = node.has("bytes") ? node.path("bytes").asLong(0) : node.path("totalBytes").asLong(0);
            return new Boyut(adet, bayt);
        } catch (Exception e) {
            log.debug("Bulut hedef boyutu alinamadi: {}", e.getMessage());
            return null;
        }
    }

    private static String ozet(KomutSonucu sonuc) {
        if (sonuc.zamanAsimi()) return "zaman asimi";
        String c = sonuc.cikti() == null ? "" : sonuc.cikti().trim();
        if (c.isEmpty()) return "cikis kodu " + sonuc.cikisKodu();
        c = c.replaceAll("\\s+", " ");
        return c.length() > 600 ? c.substring(0, 600) + "..." : c;
    }

    private record Kaynak(String yol, Map<String, String> ortam) {
    }

    private record Boyut(long nesneSayisi, long bayt) {
    }

    public record YedekSonucu(Long nesneSayisi, Long boyut, String mesaj) {
    }
}
