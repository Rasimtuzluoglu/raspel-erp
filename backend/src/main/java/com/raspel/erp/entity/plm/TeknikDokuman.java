package com.raspel.erp.entity.plm;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "teknik_dokuman", schema = "plm",
        uniqueConstraints = @UniqueConstraint(name = "uq_plm_teknik_dokuman",
                columnNames = {"sirket_id", "urun_id", "kod", "versiyon"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeknikDokuman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "urun_id", nullable = false)
    private Long urunId;

    @Column(name = "revizyon_id")
    private Long revizyonId;

    @Column(nullable = false, length = 40)
    private String kod;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String tip = "DIGER";

    @Column(nullable = false)
    @Builder.Default
    private Integer versiyon = 1;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "belge_id")
    private Long belgeId;

    @Column(name = "onceki_dokuman_id")
    private Long oncekiDokumanId;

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
        if (tip == null) tip = "DIGER";
        if (versiyon == null) versiyon = 1;
        if (durum == null) durum = "TASLAK";
    }
}
