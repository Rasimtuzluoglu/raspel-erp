package com.raspel.erp.entity.isealim;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ilan", schema = "isealim",
        uniqueConstraints = @UniqueConstraint(name = "uq_isealim_ilan_no", columnNames = {"sirket_id", "ilan_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ilan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "ilan_no", nullable = false, length = 40)
    private String ilanNo;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(length = 100)
    private String departman;

    @Column(length = 150)
    private String pozisyon;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(length = 150)
    private String konum;

    @Column(name = "calisma_sekli", nullable = false, length = 30)
    @Builder.Default
    private String calismaSekli = "TAM_ZAMANLI";

    @Column(name = "deneyim_seviyesi", nullable = false, length = 20)
    @Builder.Default
    private String deneyimSeviyesi = "UZMAN";

    @Column(name = "maas_alt", precision = 19, scale = 2)
    private BigDecimal maasAlt;

    @Column(name = "maas_ust", precision = 19, scale = 2)
    private BigDecimal maasUst;

    @Column(name = "acilis_tarihi")
    private LocalDate acilisTarihi;

    @Column(name = "kapanis_tarihi")
    private LocalDate kapanisTarihi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
        if (calismaSekli == null) calismaSekli = "TAM_ZAMANLI";
        if (deneyimSeviyesi == null) deneyimSeviyesi = "UZMAN";
    }
}
