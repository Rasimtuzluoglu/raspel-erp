package com.raspel.erp.service.sistem.depolama;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Yerel dosya sistemi tabanli nesne deposu (kucuk kurulumlar / gelistirme icin).
 * Nesne anahtari "klasor/dosya" bicimindedir; "../" gibi yol kacislari reddedilir.
 */
public class YerelNesneDeposu implements NesneDeposu {

    private final Path root;

    public YerelNesneDeposu(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public String tip() {
        return "local";
    }

    @Override
    public String bucketAdi() {
        return "-";
    }

    @Override
    public void hazirla() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Yerel depolama dizini olusturulamadi: " + e.getMessage(), e);
        }
    }

    private Path yol(String anahtar) {
        Path hedef = root.resolve(anahtar).normalize();
        if (!hedef.startsWith(root)) {
            throw new IllegalArgumentException("Gecersiz dosya yolu");
        }
        return hedef;
    }

    @Override
    public void koy(String anahtar, InputStream icerik, long boyut, String contentType) throws IOException {
        Path hedef = yol(anahtar);
        Path ust = hedef.getParent();
        if (ust != null) Files.createDirectories(ust);
        Files.copy(icerik, hedef, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public NesneVerisi al(String anahtar) {
        try {
            Path hedef = yol(anahtar);
            if (!Files.exists(hedef) || Files.isDirectory(hedef)) return null;
            byte[] icerik = Files.readAllBytes(hedef);
            String contentType = Files.probeContentType(hedef);
            if (contentType == null) contentType = "application/octet-stream";
            return new NesneVerisi(icerik, contentType);
        } catch (IllegalArgumentException | IOException e) {
            return null;
        }
    }

    @Override
    public void sil(String anahtar) {
        try {
            Files.deleteIfExists(yol(anahtar));
        } catch (IOException e) {
            throw new UncheckedIOException("Yerel dosya silinemedi: " + e.getMessage(), e);
        }
    }

    @Override
    public List<NesneMeta> listele(String onek) {
        return List.of();
    }

    @Override
    public String presignedUrl(String anahtar, int saniye) {
        return null;
    }

    @Override
    public Kullanim kullanim() {
        return new Kullanim(0L, 0L);
    }
}
