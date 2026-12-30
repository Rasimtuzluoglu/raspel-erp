package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Virman: CARI / BANKA / KASA hesaplari arasinda kaynak -> hedef yonlu
 * bakiye aktarimi. Cari-cari kayitlar mahsup olarak defterlenir.
 */
@Entity
@Table(name = "virman", schema = "finans",
        uniqueConstraints = @UniqueConstraint(name = "uq_virman_no", columnNames = {"sirket_id", "virman_no"}),
        indexes = {
                @Index(name = "idx_virman_sirket_tarih", columnList = "sirket_id,tarih"),
                @Index(name = "idx_virman_sirket_durum", columnList = "sirket_id,durum")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Virman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "virman_no", nullable = false, length = 30)
    private String virmanNo;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(name = "kaynak_tur", nullable = false, length = 20)
    private String kaynakTur;

    @Column(name = "kaynak_id", nullable = false)
    private Long kaynakId;

    @Column(name = "kaynak_ad", length = 255)
    private String kaynakAd;

    @Column(name = "hedef_tur", nullable = false, length = 20)
    private String hedefTur;

    @Column(name = "hedef_id", nullable = false)
    private Long hedefId;

    @Column(name = "hedef_ad", length = 255)
    private String hedefAd;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    /** 1 doviz = ? TL (satis kuru); TL islemlerde 1. */
    @Column(precision = 19, scale = 6)
    private BigDecimal kur;

    /** Islemin doviz cinsinden tutari (pozitif); tutar TL karsiligidir. */
    @Column(name = "doviz_tutar", precision = 19, scale = 2)
    private BigDecimal dovizTutar;

    @Column(name = "para_birimi", nullable = false, length = 10)
    @Builder.Default
    private String paraBirimi = "TRY";

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "TAMAMLANDI";

    @Column(name = "kaynak_hareket_id")
    private Long kaynakHareketId;

    @Column(name = "hedef_hareket_id")
    private Long hedefHareketId;

    @Column(name = "referans_tip", length = 30)
    private String referansTip;

    @Column(name = "referans_id")
    private Long referansId;

    @Column(name = "olusturan_id")
    private Long olusturanId;

    @Column(name = "iptal_eden_id")
    private Long iptalEdenId;

    @Column(name = "iptal_tarihi")
    private LocalDateTime iptalTarihi;

    @Column(name = "iptal_nedeni", length = 500)
    private String iptalNedeni;

    @Column(name = "olusturma_tarihi", updatable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.olusturmaTarihi == null) this.olusturmaTarihi = LocalDateTime.now();
        if (this.durum == null) this.durum = "TAMAMLANDI";
        if (this.paraBirimi == null) this.paraBirimi = "TRY";
    }
}
