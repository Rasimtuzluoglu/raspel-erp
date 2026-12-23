package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

/**
 * Ekip içi sohbet mesajı.
 */
@Entity
@Table(name = "sohbet_mesaj", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetMesaj {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "kullanici_adi", length = 100)
    private String kullaniciAd;

    @Column(name = "oda_id")
    private Long odaId;

    @Column(name = "dosya_url", columnDefinition = "TEXT")
    private String dosyaUrl;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mesaj;

    /** METIN | SESLI */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "METIN";

    /** Sesli mesaj suresi (milisecond). */
    @Column(name = "ses_suresi_ms")
    private Integer sesSuresiMs;

    /** Ic not: musteriye/disa donuk gorunumde filtrelenir; ic ekip gorur. */
    @Column(name = "ic_not", nullable = false)
    @Builder.Default
    private boolean icNot = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private Instant olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = Instant.now();
        if (tur == null || tur.isBlank()) tur = "METIN";
    }
}
