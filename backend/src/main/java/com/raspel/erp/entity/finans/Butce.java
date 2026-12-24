package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "butce", schema = "finans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Butce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(nullable = false)
    private Integer yil;

    @Column(nullable = false)
    private Integer ay;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(nullable = false, length = 10)
    private String tur;

    @Column(length = 100)
    private String kategori;

    /** Kategori registry bağlantısı (kapsam BUTCE). */
    @Column(name = "kategori_id")
    private Long kategoriId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ONAYLANDI";

    /** Nakit projeksiyonunda butce kaleminin ay icindeki gunu. */
    @Column(name = "nakit_yayilim_gunu", nullable = false)
    @Builder.Default
    private Integer nakitYayilimGunu = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer revizyon = 1;

    @Column(name = "onaylayan_kullanici_id")
    private Long onaylayanKullaniciId;

    @Column(name = "onay_tarihi")
    private LocalDateTime onayTarihi;

    @Column(name = "red_gerekcesi", length = 500)
    private String redGerekcesi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    /** İyimser kilitleme. */
    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (nakitYayilimGunu == null || nakitYayilimGunu < 1) nakitYayilimGunu = 1;
    }
}
