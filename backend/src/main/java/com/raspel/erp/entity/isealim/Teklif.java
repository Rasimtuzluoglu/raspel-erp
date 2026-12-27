package com.raspel.erp.entity.isealim;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity(name = "IseAlimTeklif")
@Table(name = "teklif", schema = "isealim",
        uniqueConstraints = @UniqueConstraint(name = "uq_isealim_teklif_basvuru", columnNames = "basvuru_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Teklif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "basvuru_id", nullable = false)
    private Long basvuruId;

    @Column(length = 150)
    private String pozisyon;

    @Column(precision = 19, scale = 2)
    private BigDecimal maas;

    @Column(name = "para_birimi", nullable = false, length = 10)
    @Builder.Default
    private String paraBirimi = "TRY";

    @Column(name = "baslangic_tarihi")
    private LocalDate baslangicTarihi;

    @Column(name = "son_gecerlilik")
    private LocalDate sonGecerlilik;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "HAZIRLANDI";

    @Column(columnDefinition = "TEXT")
    private String notlar;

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
        if (paraBirimi == null) paraBirimi = "TRY";
        if (durum == null) durum = "HAZIRLANDI";
    }
}
