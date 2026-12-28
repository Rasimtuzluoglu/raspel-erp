package com.raspel.erp.entity.voip;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "cagri", schema = "voip",
        uniqueConstraints = @UniqueConstraint(name = "uq_voip_cagri_no",
                columnNames = {"sirket_id", "cagri_no"}),
        indexes = {
                @Index(name = "idx_voip_cagri_baslangic", columnList = "sirket_id, baslangic_tarihi"),
                @Index(name = "idx_voip_cagri_karsi", columnList = "sirket_id, karsi_taraf"),
                @Index(name = "idx_voip_cagri_saglayici_id", columnList = "sirket_id, saglayici_cagri_id")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoipCagri {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cagri_no", nullable = false, length = 40)
    private String cagriNo;

    @Column(nullable = false, length = 10)
    private String yon;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BASLATILDI";

    @Column(name = "karsi_taraf", length = 60)
    private String karsiTaraf;

    @Column(name = "karsi_ad", length = 200)
    private String karsiAd;

    @Column(name = "musteri_cari_id")
    private Long musteriCariId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "dahili_no", length = 40)
    private String dahiliNo;

    @Column(name = "baslangic_tarihi", nullable = false)
    @Builder.Default
    private LocalDateTime baslangicTarihi = LocalDateTime.now();

    @Column(name = "cevaplanma_tarihi")
    private LocalDateTime cevaplanmaTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDateTime bitisTarihi;

    @Column(name = "sure_sn", nullable = false)
    @Builder.Default
    private Integer sureSn = 0;

    @Column(name = "kayit_url", length = 500)
    private String kayitUrl;

    @Column(length = 500)
    private String notlar;

    @Column(length = 50)
    private String saglayici;

    @Column(name = "saglayici_cagri_id", length = 120)
    private String saglayiciCagriId;

    @Column(name = "disaridan_gelen_veri", columnDefinition = "TEXT")
    private String disaridanGelenVeri;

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
        if (baslangicTarihi == null) baslangicTarihi = LocalDateTime.now();
        if (durum == null) durum = "BASLATILDI";
        if (sureSn == null) sureSn = 0;
        if (version == null) version = 0L;
    }
}
