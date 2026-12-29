package com.raspel.erp.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class ProdGuvenlikKontroluTest {

    private ProdGuvenlikKontrolu olustur(boolean prodAktif) {
        MockEnvironment env = new MockEnvironment();
        if (prodAktif) env.setActiveProfiles("prod");
        ProdGuvenlikKontrolu kontrol = new ProdGuvenlikKontrolu(env);
        ReflectionTestUtils.setField(kontrol, "jwtSecret", "bu-cok-uzun-ve-guclu-bir-jwt-secret-degeri-1234567890");
        ReflectionTestUtils.setField(kontrol, "aiEncryptionKey", "guclu-ai-anahtari-1234");
        ReflectionTestUtils.setField(kontrol, "vaultEncryptionKey", "guclu-vault-anahtari-1234");
        ReflectionTestUtils.setField(kontrol, "storageType", "local");
        ReflectionTestUtils.setField(kontrol, "s3AccessKey", "");
        ReflectionTestUtils.setField(kontrol, "s3SecretKey", "");
        ReflectionTestUtils.setField(kontrol, "s3Endpoint", "");
        ReflectionTestUtils.setField(kontrol, "relayEnabled", false);
        ReflectionTestUtils.setField(kontrol, "rabbitmqPassword", "rabbit-guclu");
        ReflectionTestUtils.setField(kontrol, "dbPassword", "db-guclu-sifre");
        ReflectionTestUtils.setField(kontrol, "redisPassword", "redis-guclu-sifre");
        ReflectionTestUtils.setField(kontrol, "corsAllowedOrigins", "https://erp.raspel.com");
        ReflectionTestUtils.setField(kontrol, "frontendUrl", "https://erp.raspel.com");
        ReflectionTestUtils.setField(kontrol, "strictDomains", false);
        ReflectionTestUtils.setField(kontrol, "httpsOnly", false);
        return kontrol;
    }

    @Test
    void devProfilindeKontrolYapilmaz() {
        ProdGuvenlikKontrolu kontrol = olustur(false);
        ReflectionTestUtils.setField(kontrol, "jwtSecret", "");
        assertDoesNotThrow(kontrol::kontrol);
    }

    @Test
    void prodGecerliAyarlarlaBasarili() {
        assertDoesNotThrow(() -> olustur(true).kontrol());
    }

    @Test
    void prodZayifJwtSecretReddedilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "jwtSecret", "kisa");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodEksikAiAnahtariReddedilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "aiEncryptionKey", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodEksikVaultAnahtariReddedilir() {
        // Sifre kasasi anahtari kaybolursa kayitli sifreler kalici olarak
        // cozulemez; prod'da baslangicta zorunludur.
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "vaultEncryptionKey", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodBosDbSifresiReddedilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "dbPassword", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodBosCorsReddedilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "corsAllowedOrigins", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void strictDomainsLocalhostReddedilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "strictDomains", true);
        ReflectionTestUtils.setField(kontrol, "corsAllowedOrigins", "https://localhost");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void strictDomainsGercekAlanAdiKabulEdilir() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "strictDomains", true);
        ReflectionTestUtils.setField(kontrol, "httpsOnly", true);
        assertDoesNotThrow(kontrol::kontrol);
    }

    @Test
    void strictDomainsHttpsZorunludur() {
        // HTTPS kapaliyken JWT cookie'si Secure olmadan HTTP uzerinden gonderilir.
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "strictDomains", true);
        ReflectionTestUtils.setField(kontrol, "httpsOnly", false);
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    private ProdGuvenlikKontrolu s3Kontrol() {
        ProdGuvenlikKontrolu kontrol = olustur(true);
        ReflectionTestUtils.setField(kontrol, "storageType", "s3");
        ReflectionTestUtils.setField(kontrol, "s3Endpoint", "http://seaweedfs:8333");
        ReflectionTestUtils.setField(kontrol, "s3AccessKey", "raspel-storage");
        ReflectionTestUtils.setField(kontrol, "s3SecretKey", "cok-guclu-s3-anahtari-2026");
        return kontrol;
    }

    @Test
    void prodS3GecerliAyarlarlaBasarili() {
        assertDoesNotThrow(() -> s3Kontrol().kontrol());
    }

    @Test
    void prodS3EksikKimlikBilgileriReddedilir() {
        ProdGuvenlikKontrolu kontrol = s3Kontrol();
        ReflectionTestUtils.setField(kontrol, "s3SecretKey", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodS3ZayifParolaReddedilir() {
        ProdGuvenlikKontrolu kontrol = s3Kontrol();
        ReflectionTestUtils.setField(kontrol, "s3SecretKey", "changeme");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodS3ZayifKullaniciAdiReddedilir() {
        ProdGuvenlikKontrolu kontrol = s3Kontrol();
        ReflectionTestUtils.setField(kontrol, "s3AccessKey", "admin");
        assertThrows(IllegalStateException.class, kontrol::kontrol);
    }

    @Test
    void prodS3EksikVeyaGecersizEndpointReddedilir() {
        ProdGuvenlikKontrolu kontrol = s3Kontrol();
        ReflectionTestUtils.setField(kontrol, "s3Endpoint", "");
        assertThrows(IllegalStateException.class, kontrol::kontrol);

        ProdGuvenlikKontrolu kontrol2 = s3Kontrol();
        ReflectionTestUtils.setField(kontrol2, "s3Endpoint", "seaweedfs:8333");
        assertThrows(IllegalStateException.class, kontrol2::kontrol);
    }
}
