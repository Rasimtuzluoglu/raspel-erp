package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Ekip içi grup sohbet odası.
 */
@Entity
@Table(name = "sohbet_oda", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetOda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(nullable = false, length = 100)
    private String ad;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    /** Ozel kanal: uye olmayanlar listede gormez ve kendi kendine katilamaz. */
    @Column(nullable = false)
    @Builder.Default
    private boolean ozel = false;

    /** STANDART | KONU | DEPARTMAN */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "STANDART";

    /** KONU odalari icin bagli kayit turu: FATURA, CARI_HESAP, SIPARIS, TEKLIF, IRSALIYE. */
    @Column(name = "baglam_turu", length = 30)
    private String baglamTuru;

    @Column(name = "baglam_id")
    private Long baglamId;

    /** Duyuru modu: yalnizca oda yoneticisi/global ADMIN yazabilir. */
    @Column(name = "duyuru_modu", nullable = false)
    @Builder.Default
    private boolean duyuruModu = false;

    /** DEPARTMAN odalari icin kod: SATIS, MUHASEBE, DEPO, YONETIM. */
    @Column(name = "departman_kodu", length = 30)
    private String departmanKodu;

    @Column(name = "olusturma_tarihi", nullable = false)
    private Instant olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = Instant.now();
        if (tur == null || tur.isBlank()) tur = "STANDART";
    }
}
