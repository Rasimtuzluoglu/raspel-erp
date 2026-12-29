package com.raspel.erp.service.sistem.depolama;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * S3 uyumlu nesne deposu (SeaweedFS, RustFS, Garage, Ceph RGW, Cloudflare R2, B2, AWS S3).
 * Path-style erisim ve ozel endpoint destegi StorageConfig uzerinden gelir.
 */
@Slf4j
public class S3NesneDeposu implements NesneDeposu {

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    private volatile boolean bucketHazir;

    public S3NesneDeposu(S3Client s3, S3Presigner presigner, String bucket) {
        this.s3 = s3;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    @Override
    public String tip() {
        return "s3";
    }

    @Override
    public String bucketAdi() {
        return bucket;
    }

    @Override
    public void hazirla() {
        if (bucketHazir) return;
        synchronized (this) {
            if (bucketHazir) return;
            try {
                s3.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
                bucketHazir = true;
                return;
            } catch (S3Exception e) {
                if (e.statusCode() != 404 && e.statusCode() != 403) {
                    log.warn("S3 bucket kontrolu basarisiz ({}): {}", bucket, e.getMessage());
                    return;
                }
            } catch (SdkException e) {
                log.warn("S3 bucket kontrolu basarisiz ({}): {}", bucket, e.getMessage());
                return;
            }
            try {
                s3.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                bucketHazir = true;
                log.info("S3 bucket olusturuldu: {}", bucket);
            } catch (S3Exception e) {
                // Basariyla olusturulduysa (ornegin baska istek ayni anda olusturduysa) hazir say.
                if (e.statusCode() == 409) {
                    bucketHazir = true;
                } else {
                    log.warn("S3 bucket olusturulamadi ({}): {}", bucket, e.getMessage());
                }
            } catch (SdkException e) {
                log.warn("S3 bucket olusturulamadi ({}): {}", bucket, e.getMessage());
            }
        }
    }

    @Override
    public void koy(String anahtar, InputStream icerik, long boyut, String contentType) throws IOException {
        hazirla();
        try {
            PutObjectRequest istek = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(anahtar)
                    .contentType(contentType != null ? contentType : "application/octet-stream")
                    .build();
            s3.putObject(istek, RequestBody.fromInputStream(icerik, boyut));
        } catch (SdkException e) {
            throw new IOException("S3 nesne yuklenemedi: " + e.getMessage(), e);
        }
    }

    @Override
    public NesneVerisi al(String anahtar) {
        try (ResponseInputStream<GetObjectResponse> yanit = s3.getObject(
                GetObjectRequest.builder().bucket(bucket).key(anahtar).build())) {
            byte[] icerik = yanit.readAllBytes();
            String contentType = yanit.response().contentType();
            if (contentType == null || contentType.isBlank()) contentType = "application/octet-stream";
            return new NesneVerisi(icerik, contentType);
        } catch (NoSuchKeyException e) {
            return null;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return null;
            throw new RuntimeException("S3 nesne okunamadi: " + e.getMessage(), e);
        } catch (IOException | SdkException e) {
            throw new RuntimeException("S3 nesne okunamadi: " + e.getMessage(), e);
        }
    }

    @Override
    public void sil(String anahtar) {
        try {
            s3.deleteObject(b -> b.bucket(bucket).key(anahtar));
        } catch (SdkException e) {
            throw new RuntimeException("S3 nesne silinemedi: " + e.getMessage(), e);
        }
    }

    @Override
    public List<NesneMeta> listele(String onek) {
        List<NesneMeta> sonuc = new ArrayList<>();
        try {
            String prefix = onek == null ? "" : onek;
            for (ListObjectsV2Response yanit : s3.listObjectsV2Paginator(
                    ListObjectsV2Request.builder().bucket(bucket).prefix(prefix).build())) {
                for (S3Object o : yanit.contents()) {
                    sonuc.add(new NesneMeta(o.key(), o.size() != null ? o.size() : 0L,
                            o.lastModified() != null ? o.lastModified().toEpochMilli() : 0L));
                }
            }
        } catch (SdkException e) {
            throw new RuntimeException("S3 nesneleri listelenemedi: " + e.getMessage(), e);
        }
        return sonuc;
    }

    @Override
    public String presignedUrl(String anahtar, int saniye) {
        try {
            GetObjectRequest nesneIstek = GetObjectRequest.builder().bucket(bucket).key(anahtar).build();
            GetObjectPresignRequest presignIstek = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofSeconds(saniye))
                    .getObjectRequest(nesneIstek)
                    .build();
            return presigner.presignGetObject(presignIstek).url().toString();
        } catch (SdkException e) {
            throw new RuntimeException("S3 imzali URL uretilemedi: " + e.getMessage(), e);
        }
    }

    @Override
    public Kullanim kullanim() {
        List<NesneMeta> nesneler = listele("");
        long boyut = nesneler.stream().mapToLong(NesneMeta::boyut).sum();
        return new Kullanim(nesneler.size(), boyut);
    }
}
