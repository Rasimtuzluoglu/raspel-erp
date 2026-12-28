package com.raspel.erp.entity.ebelge;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "esmm", schema = "ebelge",
        uniqueConstraints = @UniqueConstraint(name = "uq_ebelge_esmm_no",
                columnNames = {"sirket_id", "smm_no"}),
        indexes = {
                @Index(name = "idx_ebelge_esmm_tarih", columnList = "sirket_id, tarih")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ESmm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "smm_no", nullable = false, length = 40)
    private String smmNo;

    @Column(name = "musteri_cari_id")
    private Long musteriCariId;

    @Column(name = "musteri_ad", nullable = false, length = 250)
    private String musteriAd;

    @Column(name = "musteri_vergi_no", length = 20)
    private String musteriVergiNo;

    @Column(name = "musteri_adres", length = 500)
    private String musteriAdres;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(name = "kalemler_json", nullable = false, columnDefinition = "TEXT")
    private String kalemlerJson;

    @Column(name = "brut_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal brutTutar = BigDecimal.ZERO;

    @Column(name = "kdv_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal kdvOrani = new BigDecimal("20");

    @Column(name = "kdv_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kdvTutar = BigDecimal.ZERO;

    @Column(name = "net_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal netTutar = BigDecimal.ZERO;

    @Column(name = "stopaj_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal stopajOrani = BigDecimal.ZERO;

    @Column(name = "stopaj_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal stopajTutar = BigDecimal.ZERO;

    @Column(name = "tahsil_edilecek", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal tahsilEdilecek = BigDecimal.ZERO;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(name = "entegrator_yanit", columnDefinition = "TEXT")
    private String entegratorYanit;

    @Column(name = "hata_mesaji", columnDefinition = "TEXT")
    private String hataMesaji;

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
        if (durum == null) durum = "TASLAK";
        if (tarih == null) tarih = LocalDate.now();
        if (brutTutar == null) brutTutar = BigDecimal.ZERO;
        if (kdvOrani == null) kdvOrani = new BigDecimal("20");
        if (kdvTutar == null) kdvTutar = BigDecimal.ZERO;
        if (netTutar == null) netTutar = BigDecimal.ZERO;
        if (stopajOrani == null) stopajOrani = BigDecimal.ZERO;
        if (stopajTutar == null) stopajTutar = BigDecimal.ZERO;
        if (tahsilEdilecek == null) tahsilEdilecek = BigDecimal.ZERO;
        if (version == null) version = 0L;
    }
}
