package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Sohbet dosya merkezi meta verisi. Dosyanin kendisi DosyaDepolamaService'te
 * tutulur; buradaki kayit listeleme, filtreleme ve arsivleme icindir.
 */
@Entity
@Table(name = "sohbet_dosya", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetDosya {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "oda_id")
    private Long odaId;

    @Column(name = "mesaj_id")
    private Long mesajId;

    @Column(name = "yukleyen_kullanici_id")
    private Long yukleyenKullaniciId;

    @Column(name = "dosya_adi", nullable = false, length = 255)
    private String dosyaAdi;

    @Column(name = "dosya_url", nullable = false, columnDefinition = "TEXT")
    private String dosyaUrl;

    @Column(name = "mime_tipi", length = 120)
    private String mimeTipi;

    private Long boyut;

    /** GORSEL | SESLI | PDF | BELGE | DIGER */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "DIGER";

    @Column(name = "ses_suresi_ms")
    private Integer sesSuresiMs;

    @Column(nullable = false)
    @Builder.Default
    private Boolean arsivli = false;

    @Column(name = "arsivleyen_kullanici_id")
    private Long arsivleyenKullaniciId;

    @Column(name = "arsiv_tarihi")
    private Instant arsivTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private Instant olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = Instant.now();
        if (arsivli == null) arsivli = false;
        if (tur == null) tur = "DIGER";
    }
}
