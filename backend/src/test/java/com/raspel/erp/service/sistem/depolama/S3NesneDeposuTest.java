package com.raspel.erp.service.sistem.depolama;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.http.AbortableInputStream;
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
import software.amazon.awssdk.services.s3.paginators.ListObjectsV2Iterable;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class S3NesneDeposuTest {

    private S3Client s3;
    private S3Presigner presigner;
    private S3NesneDeposu depo;

    @BeforeEach
    void setUp() {
        s3 = mock(S3Client.class);
        presigner = mock(S3Presigner.class);
        depo = new S3NesneDeposu(s3, presigner, "raspel-erp");
    }

    @Test
    void tipVeBucketAdiDogruDoner() {
        assertEquals("s3", depo.tip());
        assertEquals("raspel-erp", depo.bucketAdi());
    }

    @Test
    void hazirla_bucketYoksaOlustururVeSonrakiCagridaTekrarSormaz() {
        when(s3.headBucket(any(HeadBucketRequest.class)))
                .thenThrow(S3Exception.builder().statusCode(404).message("yok").build());

        depo.hazirla();
        depo.hazirla();

        verify(s3, times(1)).headBucket(any(HeadBucketRequest.class));
        ArgumentCaptor<CreateBucketRequest> captor = ArgumentCaptor.forClass(CreateBucketRequest.class);
        verify(s3, times(1)).createBucket(captor.capture());
        assertEquals("raspel-erp", captor.getValue().bucket());
    }

    @Test
    void koy_putObjectCagirir() throws Exception {
        when(s3.headBucket(any(HeadBucketRequest.class))).thenReturn(null);

        depo.koy("belgeler/a.txt", new ByteArrayInputStream("abc".getBytes()), 3, "text/plain");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3, times(1)).putObject(captor.capture(), any(software.amazon.awssdk.core.sync.RequestBody.class));
        assertEquals("raspel-erp", captor.getValue().bucket());
        assertEquals("belgeler/a.txt", captor.getValue().key());
        assertEquals("text/plain", captor.getValue().contentType());
        assertEquals("s3", depo.tip());
    }

    @Test
    void al_icerikVeContentTypeDoner() {
        GetObjectResponse yanit = GetObjectResponse.builder().contentType("image/png").build();
        ResponseInputStream<GetObjectResponse> akis = new ResponseInputStream<>(yanit,
                AbortableInputStream.create(new ByteArrayInputStream(new byte[]{1, 2, 3})));
        when(s3.getObject(any(GetObjectRequest.class))).thenReturn(akis);

        NesneDeposu.NesneVerisi veri = depo.al("resimler/a.png");

        assertNotNull(veri);
        assertArrayEquals(new byte[]{1, 2, 3}, veri.icerik());
        assertEquals("image/png", veri.contentType());
    }

    @Test
    void al_olmayanNesneIcinNullDoner() {
        when(s3.getObject(any(GetObjectRequest.class))).thenThrow(NoSuchKeyException.builder().build());

        assertNull(depo.al("yok.txt"));
    }

    @Test
    void listele_nesneleriBoyutVeTarihleDoner() {
        @SuppressWarnings("unchecked")
        ListObjectsV2Iterable iterable = mock(ListObjectsV2Iterable.class);
        ListObjectsV2Response sayfa = ListObjectsV2Response.builder()
                .contents(List.of(
                        S3Object.builder().key("backups/a.sql.gz").size(10L)
                                .lastModified(Instant.ofEpochMilli(1000L)).build(),
                        S3Object.builder().key("backups/b.sql.gz").size(20L)
                                .lastModified(Instant.ofEpochMilli(2000L)).build()))
                .build();
        when(iterable.iterator()).thenAnswer(inv -> List.of(sayfa).iterator());
        when(s3.listObjectsV2Paginator(any(ListObjectsV2Request.class))).thenReturn(iterable);

        List<NesneDeposu.NesneMeta> liste = depo.listele("backups/");

        assertEquals(2, liste.size());
        assertEquals("backups/a.sql.gz", liste.get(0).ad());
        assertEquals(10L, liste.get(0).boyut());
        assertEquals(1000L, liste.get(0).sonDegistirme());

        NesneDeposu.Kullanim kullanim = depo.kullanim();
        assertEquals(2, kullanim.nesneSayisi());
        assertEquals(30L, kullanim.toplamBoyut());
    }

    @Test
    void presignedUrl_presignerSonucunuDoner() throws Exception {
        PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create("http://seaweedfs:8333/raspel-erp/a.txt?X-Amz-Signature=x").toURL());
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presigned);

        String url = depo.presignedUrl("belgeler/a.txt", 120);

        assertNotNull(url);
        assertTrue(url.contains("X-Amz-Signature"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void sil_deleteObjectCagirir() {
        depo.sil("belgeler/a.txt");
        verify(s3, times(1)).deleteObject(any(Consumer.class));
    }
}
