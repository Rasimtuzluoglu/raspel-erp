package com.raspel.erp.config;

import com.raspel.erp.service.sistem.depolama.NesneDeposu;
import com.raspel.erp.service.sistem.depolama.S3NesneDeposu;
import com.raspel.erp.service.sistem.depolama.YerelNesneDeposu;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.nio.file.Paths;
import java.time.Duration;

/**
 * Nesne depolama yapilandirmasi. app.storage.type=s3 ise AWS SDK v2 S3 istemcisi
 * (SeaweedFS / RustFS / R2 / B2 / S3 uyumlu herhangi bir endpoint), local ise
 * yerel dosya sistemi kullanilir.
 */
@Configuration
public class StorageConfig {

    @Value("${app.storage.type:local}")
    private String storageType;

    @PostConstruct
    public void tipKontrol() {
        if (!"local".equalsIgnoreCase(storageType) && !"s3".equalsIgnoreCase(storageType)) {
            throw new IllegalStateException(
                    "Desteklenmeyen app.storage.type degeri: " + storageType + " (local veya s3 olmalidir)");
        }
    }

    private URI endpointUri(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalStateException("S3 depolama icin S3_ENDPOINT zorunludur.");
        }
        URI uri;
        try {
            uri = URI.create(endpoint.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("S3_ENDPOINT gecersiz URL: " + endpoint);
        }
        String scheme = uri.getScheme();
        if (uri.getHost() == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            throw new IllegalStateException("S3_ENDPOINT http:// veya https:// ile baslamalidir: " + endpoint);
        }
        return uri;
    }

    private StaticCredentialsProvider kimlikler(String accessKey, String secretKey) {
        if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("S3 depolama icin S3_ACCESS_KEY ve S3_SECRET_KEY zorunludur.");
        }
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey.trim(), secretKey.trim()));
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
    public S3Client s3Client(
            @Value("${app.storage.s3.endpoint:http://localhost:8333}") String endpoint,
            @Value("${app.storage.s3.region:us-east-1}") String region,
            @Value("${app.storage.s3.access-key:}") String accessKey,
            @Value("${app.storage.s3.secret-key:}") String secretKey,
            @Value("${app.storage.s3.path-style:true}") boolean pathStyle,
            @Value("${app.storage.s3.connect-timeout-ms:5000}") long connectTimeoutMs,
            @Value("${app.storage.s3.write-timeout-ms:15000}") long writeTimeoutMs,
            @Value("${app.storage.s3.read-timeout-ms:15000}") long readTimeoutMs) {

        long ioTimeoutMs = Math.max(writeTimeoutMs, readTimeoutMs);
        UrlConnectionHttpClient.Builder httpClient = UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(Math.max(1, connectTimeoutMs)))
                .socketTimeout(Duration.ofMillis(Math.max(1, ioTimeoutMs)));

        return S3Client.builder()
                .endpointOverride(endpointUri(endpoint))
                .region(Region.of(region == null || region.isBlank() ? "us-east-1" : region.trim()))
                .credentialsProvider(kimlikler(accessKey, secretKey))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build())
                .httpClientBuilder(httpClient)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
    public S3Presigner s3Presigner(
            @Value("${app.storage.s3.endpoint:http://localhost:8333}") String endpoint,
            @Value("${app.storage.s3.public-endpoint:}") String publicEndpoint,
            @Value("${app.storage.s3.region:us-east-1}") String region,
            @Value("${app.storage.s3.access-key:}") String accessKey,
            @Value("${app.storage.s3.secret-key:}") String secretKey,
            @Value("${app.storage.s3.path-style:true}") boolean pathStyle) {
        // Imzali URL istemci tarafindan acilir; backend'in ic Docker endpoint'i yerine
        // tarayiciya erisilebilir genel adres tanimlanabilir (S3_PUBLIC_ENDPOINT).
        String imzaEndpoint = (publicEndpoint == null || publicEndpoint.isBlank()) ? endpoint : publicEndpoint;
        return S3Presigner.builder()
                .endpointOverride(endpointUri(imzaEndpoint))
                .region(Region.of(region == null || region.isBlank() ? "us-east-1" : region.trim()))
                .credentialsProvider(kimlikler(accessKey, secretKey))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build())
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
    public NesneDeposu s3NesneDeposu(S3Client s3Client, S3Presigner s3Presigner,
                                     @Value("${app.storage.s3.bucket:raspel-erp}") String bucket) {
        return new S3NesneDeposu(s3Client, s3Presigner, bucket);
    }

    @Bean
    @ConditionalOnMissingBean(NesneDeposu.class)
    public NesneDeposu yerelNesneDeposu(
            @Value("${app.storage.local.dir:uploads}") String localDir) {
        return new YerelNesneDeposu(Paths.get(localDir));
    }
}
