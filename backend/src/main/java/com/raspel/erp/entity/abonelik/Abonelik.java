package com.raspel.erp.entity.abonelik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "abonelik", schema = "abonelik", indexes = {
        @Index(name = "idx_abonelik_durum", columnList = "sirket_id, durum"),
        @Index(name = "idx_abonelik_sonraki", columnList = "sirket_id, sonraki_fatura_tarihi")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Abonelik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "abone_no", nullable = false, length = 40)
    private String aboneNo;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "baslangic_tarihi", nullable = false)
    private LocalDate baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDate bitisTarihi;

    @Column(name = "sonraki_fatura_tarihi")
    private LocalDate sonrakiFaturaTarihi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "otomatik_yenile")
    @Builder.Default
    private Boolean otomatikYenile = true;

    @Column(precision = 19, scale = 2)
    private BigDecimal fiyat;

    @Column(length = 20)
    private String periyot;

    @Column(name = "kdv_orani", precision = 5, scale = 2)
    private BigDecimal kdvOrani;

    @Column(name = "para_birimi", length = 10)
    private String paraBirimi;

    @Column(length = 1000)
    private String notlar;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (durum == null) durum = "AKTIF";
        if (otomatikYenile == null) otomatikYenile = true;
        if (paraBirimi == null || paraBirimi.isBlank()) paraBirimi = "TRY";
    }
}
