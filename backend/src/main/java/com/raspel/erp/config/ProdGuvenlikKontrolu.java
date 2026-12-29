package com.raspel.erp.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.Set;

/**
 * Prod profilinde güvenlik doğrulaması: JWT secret'ı güçlü bir değerle ayarlanmadıysa
 * uygulama başlamaz (fail-fast). Varsayılan/zayıf secret ile prod'a çıkışı engeller.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProdGuvenlikKontrolu {

    private final Environment environment;

    @Value("${app.jwt.secret:}")
    private String jwtSecret;

    @Value("${ai.encryption.key:}")
    private String aiEncryptionKey;

    /**
     * Sifre kasasi sifreleme anahtari. AI anahtarindan AYRI tutulur: bir
     * anahtarin sizmasi digerini etkilememelidir (anahtar ayrismasi).
     */
    @Value("${app.vault.encryption-key:}")
    private String vaultEncryptionKey;

    @Value("${app.storage.type:local}")
    private String storageType;

    @Value("${app.storage.s3.access-key:}")
    private String s3AccessKey;

    @Value("${app.storage.s3.secret-key:}")
    private String s3SecretKey;

    @Value("${app.storage.s3.endpoint:}")
    private String s3Endpoint;

    @Value("${app.websocket.relay-enabled:false}")
    private boolean relayEnabled;

    @Value("${spring.rabbitmq.password:}")
    private String rabbitmqPassword;

    @Value("${spring.datasource.password:}")
    private String dbPassword;

    @Value("${spring.data.redis.password:}")
    private String redisPassword;

    @Value("${app.cors.allowed-origins:}")
    private String corsAllowedOrigins;

    @Value("${app.frontend.url:}")
    private String frontendUrl;

    /**
     * Gercek alan adi zorunlulugu. Yerel/staging ortamlarda localhost kullanilabildigi
     * icin varsayilan false'tur; gercek uretimde true yapilarak fail-fast saglanir.
     */
    @Value("${app.security.strict-domains:false}")
    private boolean strictDomains;

    /**
     * Gercek alan adi/strict modda cerezlerin Secure olmasi ve HSTS'in aktif
     * olmasi zorunludur. Yerel HTTP kurulumlari (localhost) bu bayragi acmadigi
     * icin etkilenmez.
     */
    @Value("${app.security.https-only:false}")
    private boolean httpsOnly;

    /** Repoda/varsayilanlarda bulunan zayif parolalar prod'da kabul edilmez. */
    private static final Set<String> ZAYIF_PAROLALAR = Set.of(
            "postgres", "raspel", "raspelredis2026", "raspel123", "password", "passw0rd",
            "admin", "admin123", "root", "123456", "12345678", "changeme", "secret", "test",
            "raspeldev2026", "test1234!");

    /** Varsayilan/zayif S3 kullanici adlari prod'da kabul edilmez. */
    private static final Set<String> ZAYIF_KULLANICI_ADLARI = Set.of(
            "admin", "root", "test", "raspel", "s3admin", "seaweedfs");

    @PostConstruct
    public void kontrol() {
        boolean prodAktif = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!prodAktif) return;

        if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.length() < 32) {
            throw new IllegalStateException(
                    "prod profilinde JWT_SECRET guclu bir degerle (en az 32 karakter) ayarlanmalidir.");
        }
        if (zayifEntropi(jwtSecret)) {
            throw new IllegalStateException(
                    "prod profilinde JWT_SECRET yeterli entropiye sahip degil (tekrar eden/ardisik karakterler kullanmayin).");
        }
        if (aiEncryptionKey == null || aiEncryptionKey.isBlank() || aiEncryptionKey.length() < 16) {
            throw new IllegalStateException(
                    "prod profilinde AI_ENCRYPTION_KEY zorunludur (en az 16 karakter). Varsayilan dev anahtari kullanilamaz.");
        }
        // Sifre kasasi anahtari kaybolursa kasaya yazilan sifreler KALICI
        // olarak okunamaz. Bu yuzden prod'da baslangicta zorunlu tutulur.
        if (vaultEncryptionKey == null || vaultEncryptionKey.isBlank() || vaultEncryptionKey.length() < 16) {
            throw new IllegalStateException(
                    "prod profilinde APP_VAULT_ENCRYPTION_KEY zorunludur (en az 16 karakter). "
                            + "Sifre kasasi anahtari olmadan sifreler cozulemez.");
        }
        if ("s3".equalsIgnoreCase(storageType)) {
            if (s3AccessKey == null || s3AccessKey.isBlank() || s3SecretKey == null || s3SecretKey.isBlank()) {
                throw new IllegalStateException(
                        "prod profilinde S3_ACCESS_KEY ve S3_SECRET_KEY zorunludur.");
            }
            if (s3Endpoint == null || s3Endpoint.isBlank()
                    || (!s3Endpoint.trim().startsWith("http://") && !s3Endpoint.trim().startsWith("https://"))) {
                throw new IllegalStateException(
                        "prod profilinde S3_ENDPOINT zorunludur ve http:// veya https:// ile baslamalidir.");
            }
        }
        if (relayEnabled && (rabbitmqPassword == null || rabbitmqPassword.isBlank())) {
            throw new IllegalStateException(
                    "prod profilinde WebSocket relay aktifken RABBITMQ_PASSWORD zorunludur.");
        }
        // Veritabani/cache varsayilan veya bos sifreyle prod'a cikmasin.
        if (dbPassword == null || dbPassword.isBlank()) {
            throw new IllegalStateException("prod profilinde DB_PASSWORD (POSTGRES_PASSWORD) zorunludur.");
        }
        if (redisPassword == null || redisPassword.isBlank()) {
            throw new IllegalStateException("prod profilinde REDIS_PASSWORD zorunludur.");
        }
        if (rabbitmqPassword == null || rabbitmqPassword.isBlank()) {
            throw new IllegalStateException("prod profilinde RABBITMQ_PASSWORD zorunludur.");
        }
        // Bos olmayan ama repo/varsayilan kaynakli zayif parolalar da reddedilir.
        zayifParolaKontrol("DB_PASSWORD", dbPassword);
        zayifParolaKontrol("REDIS_PASSWORD", redisPassword);
        zayifParolaKontrol("RABBITMQ_PASSWORD", rabbitmqPassword);
        if ("s3".equalsIgnoreCase(storageType)) {
            zayifParolaKontrol("S3_SECRET_KEY", s3SecretKey);
            if (s3AccessKey != null && ZAYIF_KULLANICI_ADLARI.contains(s3AccessKey.trim().toLowerCase())) {
                throw new IllegalStateException(
                        "prod profilinde S3_ACCESS_KEY varsayilan/zayif bir deger olamaz. Ozel bir hesap kullanin.");
            }
        }
        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank()) {
            throw new IllegalStateException("prod profilinde APP_CORS_ALLOWED_ORIGINS zorunludur.");
        }
        // Joker origin, kimlik bilgileriyle birlikte CORS'u etkisiz kilar.
        if (corsAllowedOrigins.contains("*")) {
            throw new IllegalStateException(
                    "prod profilinde APP_CORS_ALLOWED_ORIGINS joker (*) iceremez; alan adlari acikca yazilmalidir.");
        }
        if (strictDomains) {
            // Gercek uretimde localhost origin'i kabul edilmez.
            if (corsAllowedOrigins.contains("localhost") || corsAllowedOrigins.contains("127.0.0.1")) {
                throw new IllegalStateException(
                        "prod profilinde APP_CORS_ALLOWED_ORIGINS gercek alan adi olmalidir (localhost kabul edilmez).");
            }
            if (frontendUrl != null && !frontendUrl.isBlank()
                    && (frontendUrl.contains("localhost") || frontendUrl.contains("127.0.0.1"))) {
                throw new IllegalStateException(
                        "prod profilinde APP_FRONTEND_URL gercek alan adi olmalidir (localhost kabul edilmez).");
            }
            // JWT cookie'si HttpOnly + SameSite=Strict; ancak HTTPS zorunlu
            // degilse Secure bayragi kapali kalir ve oturum HTTP uzerinden
            // tasinabilir. Gercek alan adinda bunu fail-fast ile engelle.
            if (!httpsOnly) {
                throw new IllegalStateException(
                        "prod profilinde APP_SECURITY_HTTPS_ONLY=true olmalidir; aksi halde oturum cerezi "
                                + "Secure olmadan HTTP uzerinden gonderilebilir.");
            }
        }
        log.info("Prod guvenlik kontrolu tamam: JWT_SECRET, AI_ENCRYPTION_KEY, depolama kredileri ve CORS dogrulandi.");
    }

    /** Basit entropi sezgisi: cok az farkli karakter veya ardisik tekrar zayif sayilir. */
    private boolean zayifEntropi(String deger) {
        if (deger == null) return true;
        long farkli = deger.chars().distinct().count();
        if (farkli < 16) return true;
        // Ayni karakterin 8+ kez ardisik tekrari (ör. "aaaa...") zayiftir.
        int tekrar = 1;
        for (int i = 1; i < deger.length(); i++) {
            tekrar = deger.charAt(i) == deger.charAt(i - 1) ? tekrar + 1 : 1;
            if (tekrar >= 8) return true;
        }
        return false;
    }

    private void zayifParolaKontrol(String ad, String deger) {
        if (deger != null && ZAYIF_PAROLALAR.contains(deger.trim().toLowerCase())) {
            throw new IllegalStateException(
                    "prod profilinde " + ad + " zayif/varsayilan bir parola olamaz. Guclu bir degerle degistirin.");
        }
    }
}
