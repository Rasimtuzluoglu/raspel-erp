package com.raspel.erp.entity.otomasyon;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kural", schema = "otomasyon",
        uniqueConstraints = @UniqueConstraint(name = "uq_otomasyon_kural_no",
                columnNames = {"sirket_id", "kural_no"}),
        indexes = {
                @Index(name = "idx_otomasyon_kural_durum", columnList = "sirket_id, durum"),
                @Index(name = "idx_otomasyon_kural_olay", columnList = "sirket_id, varlik_turu, olay")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtomasyonKural {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kural_no", nullable = false, length = 40)
    private String kuralNo;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "varlik_turu", nullable = false, length = 40)
    private String varlikTuru;

    @Column(nullable = false, length = 30)
    private String olay;

    @Column(name = "kosullar_json", columnDefinition = "TEXT")
    private String kosullarJson;

    @Column(name = "aksiyonlar_json", nullable = false, columnDefinition = "TEXT")
    private String aksiyonlarJson;

    @Column(nullable = false)
    @Builder.Default
    private Integer oncelik = 100;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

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
        if (oncelik == null) oncelik = 100;
        if (durum == null) durum = "AKTIF";
        if (version == null) version = 0L;
    }
}
