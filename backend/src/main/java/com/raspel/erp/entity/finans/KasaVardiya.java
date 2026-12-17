package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Kasiyer vardiyasi / kasa oturumu. Bir kasa icin ayni anda yalnizca bir
 * ACIK vardiya bulunabilir (DB tarafinda kismi benzersiz indeks).
 */
@Entity
@Table(name = "kasa_vardiya", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KasaVardiya {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kasa_id", nullable = false)
    private Long kasaId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kullanici_id", nullable = false)
    private Long kullaniciId;

    @Column(name = "kapanis_kullanici_id")
    private Long kapanisKullaniciId;

    @Column(name = "acilis_zamani", nullable = false)
    private LocalDateTime acilisZamani;

    @Column(name = "kapanis_zamani")
    private LocalDateTime kapanisZamani;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(name = "acilis_sayim", nullable = false, precision = 19, scale = 2)
    private BigDecimal acilisSayim;

    @Column(name = "kapanis_sayim", precision = 19, scale = 2)
    private BigDecimal kapanisSayim;

    @Column(name = "beklenen_nakit", precision = 19, scale = 2)
    private BigDecimal beklenenNakit;

    @Column(precision = 19, scale = 2)
    private BigDecimal fark;

    @Column(name = "fark_aciklama", length = 500)
    private String farkAciklama;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (acilisZamani == null) acilisZamani = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "ACIK";
        if (acilisSayim == null) acilisSayim = BigDecimal.ZERO;
    }
}
