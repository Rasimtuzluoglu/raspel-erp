package com.raspel.erp.service.sistem;

import com.raspel.erp.service.sistem.depolama.NesneDeposu;
import com.raspel.erp.service.sistem.depolama.YerelNesneDeposu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Yerel depolama modunda (S3 kapali) dosya kaydetme/okuma davranislari.
 */
class DosyaDepolamaServiceTest {

    @TempDir
    Path tempDir;

    private DosyaDepolamaService service;

    @BeforeEach
    void setUp() {
        service = new DosyaDepolamaService(new YerelNesneDeposu(tempDir));
    }

    @Test
    void kaydetVeGetir_icerigiKorur() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", "merhaba".getBytes());

        String filename = service.kaydet("belgeler", file);
        assertNotNull(filename);
        assertTrue(filename.endsWith(".txt"));

        DosyaDepolamaService.DepolananDosya dosya = service.getir("belgeler", filename);
        assertNotNull(dosya);
        assertEquals("merhaba", new String(dosya.icerik()));
    }

    @Test
    void getir_olmayanDosyaIcinNullDoner() {
        assertNull(service.getir("belgeler", "yok-12345.txt"));
    }

    @Test
    void getir_yolGezinmeDenemesiniReddeder() {
        assertNull(service.getir("belgeler", "../gizli.txt"));
    }

    @Test
    void kaydetBytes_dosyayiYazar() throws Exception {
        service.kaydetBytes("belgeler", "sabit.txt", "icerik".getBytes(), "text/plain");

        DosyaDepolamaService.DepolananDosya dosya = service.getir("belgeler", "sabit.txt");
        assertNotNull(dosya);
        assertEquals("icerik", new String(dosya.icerik()));
    }

    @Test
    void yerelModdaNesneDeposuAktifDegildirVeKullanimYerelDoner() {
        assertFalse(service.isNesneDeposuAktif());
        assertEquals("local", service.kullanim().get("tip"));
        assertEquals(0L, service.kullanim().get("nesneSayisi"));
        assertNull(service.presignedUrl("belgeler", "a.txt", 60));
        assertTrue(service.listele("belgeler").isEmpty());
    }

    @Test
    void sil_dosyayiKaldirir() throws Exception {
        service.kaydetBytes("belgeler", "silinecek.txt", "x".getBytes(), "text/plain");
        service.sil("belgeler", "silinecek.txt");
        assertNull(service.getir("belgeler", "silinecek.txt"));
    }

    @Test
    void presignedUrl_gecersizNesneParcalariniReddeder() {
        assertNull(service.presignedUrl("..", "a.txt", 60));
        assertNull(service.presignedUrl("belgeler", "a/b.txt", 60));
        assertNull(service.presignedUrl("avatars/../gizli", "a.txt", 60));
    }

    @Test
    void presignedUrl_guvenliCokluKlasorYolunuKabulEder() {
        NesneDeposu depo = mock(NesneDeposu.class);
        when(depo.tip()).thenReturn("s3");
        when(depo.presignedUrl("avatars/s4/a.png", 120)).thenReturn("http://s3.test/imzali");
        DosyaDepolamaService s3Service = new DosyaDepolamaService(depo);

        assertEquals("http://s3.test/imzali", s3Service.presignedUrl("avatars/s4", "a.png", 120));
        verify(depo).presignedUrl("avatars/s4/a.png", 120);
        assertEquals("s3", s3Service.kullanim().get("tip"));
    }
}
