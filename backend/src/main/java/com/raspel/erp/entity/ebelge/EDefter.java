package com.raspel.erp.entity.ebelge;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "edefter", schema = "ebelge",
        uniqueConstraints = @UniqueConstraint(name = "uq_ebelge_edefter_no",
                columnNames = {"sirket_id", "defter_no"}),
        indexes = {
                @Index(name = "idx_ebelge_edefter_donem", columnList = "sirket_id, donem_yil, donem_ay")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EDefter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "defter_no", nullable = false, length = 40)
    private String defterNo;

    @Column(name = "donem_yil", nullable = false)
    private Integer donemYil;

    @Column(name = "donem_ay", nullable = false)
    private Integer donemAy;

    @Column(name = "defter_turu", nullable = false, length = 20)
    @Builder.Default
    private String defterTuru = "YEVMIYE";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "toplam_borc", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplamBorc = BigDecimal.ZERO;

    @Column(name = "toplam_alacak", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplamAlacak = BigDecimal.ZERO;

    @Column(name = "kayit_sayisi", nullable = false)
    @Builder.Default
    private Integer kayitSayisi = 0;

    @Column(length = 500)
    private String aciklama;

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
        if (defterTuru == null) defterTuru = "YEVMIYE";
        if (durum == null) durum = "TASLAK";
        if (toplamBorc == null) toplamBorc = BigDecimal.ZERO;
        if (toplamAlacak == null) toplamAlacak = BigDecimal.ZERO;
        if (kayitSayisi == null) kayitSayisi = 0;
        if (version == null) version = 0L;
    }
}
