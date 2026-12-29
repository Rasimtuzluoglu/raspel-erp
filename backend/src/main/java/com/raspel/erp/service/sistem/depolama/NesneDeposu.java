package com.raspel.erp.service.sistem.depolama;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Nesne depolama soyutlamasi. Uygulama S3 uyumlu bir sunucu (SeaweedFS, RustFS,
 * R2/B2 vb.) veya yerel dosya sistemi kullanabilir; ust katmanlar (DosyaDepolamaService,
 * BackupService) bu farki bilmez.
 */
public interface NesneDeposu {

    /** "s3" veya "local". */
    String tip();

    /** S3 bucket adi; yerel modda "-". */
    String bucketAdi();

    /** Bucket/klasor gibi on kosullari hazirlar (S3'te bucket yoksa olusturur). */
    void hazirla();

    /** Nesneyi akistan yazar. */
    void koy(String anahtar, InputStream icerik, long boyut, String contentType) throws IOException;

    /** Nesneyi byte dizisinden yazar. */
    default void koyBytes(String anahtar, byte[] icerik, String contentType) throws IOException {
        try (InputStream in = new ByteArrayInputStream(icerik)) {
            koy(anahtar, in, icerik.length, contentType);
        }
    }

    /** Nesneyi okur; yoksa null doner. */
    NesneVerisi al(String anahtar);

    /** Nesneyi siler (yoksa sessiz gecer). */
    void sil(String anahtar);

    /** Verilen onek altindaki nesneleri listeler. */
    List<NesneMeta> listele(String onek);

    /** S3 icin sureli imzali GET URL'i; yerel modda null. */
    String presignedUrl(String anahtar, int saniye);

    /** Depolama kullanim ozeti (yerel modda 0/0). */
    Kullanim kullanim();

    record NesneVerisi(byte[] icerik, String contentType) {}

    record NesneMeta(String ad, long boyut, long sonDegistirme) {}

    record Kullanim(long nesneSayisi, long toplamBoyut) {}
}
