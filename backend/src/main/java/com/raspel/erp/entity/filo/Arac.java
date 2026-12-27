package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "arac", schema = "filo",
        uniqueConstraints = @UniqueConstraint(name = "uq_filo_arac_plaka", columnNames = {"sirket_id", "plaka"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Arac {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 20)
    private String plaka;

    @Column(length = 100)
    private String marka;

    @Column(length = 100)
    private String model;

    private Integer yil;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "OTOMOBIL";

    @Column(name = "yakit_tipi", nullable = false, length = 20)
    @Builder.Default
    private String yakitTipi = "DIZEL";

    @Column(length = 50)
    private String renk;

    @Column(name = "sasi_no", length = 100)
    private String sasiNo;

    @Column(name = "motor_no", length = 100)
    private String motorNo;

    @Column(name = "alis_tarihi")
    private LocalDate alisTarihi;

    @Column(name = "alis_fiyati", precision = 19, scale = 2)
    private BigDecimal alisFiyati;

    @Column(name = "guncel_km", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal guncelKm = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "surucu_personel_id")
    private Long surucuPersonelId;

    @Column(name = "sigorta_bitis")
    private LocalDate sigortaBitis;

    @Column(name = "kasko_bitis")
    private LocalDate kaskoBitis;

    @Column(name = "muayene_bitis")
    private LocalDate muayeneBitis;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tur == null) tur = "OTOMOBIL";
        if (yakitTipi == null) yakitTipi = "DIZEL";
        if (guncelKm == null) guncelKm = BigDecimal.ZERO;
        if (durum == null) durum = "AKTIF";
    }
}
