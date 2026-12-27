package com.raspel.erp.entity.otomasyon;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "olay", schema = "otomasyon",
        uniqueConstraints = @UniqueConstraint(name = "uq_otomasyon_olay_idempotency",
                columnNames = {"idempotency_key"}),
        indexes = {
                @Index(name = "idx_otomasyon_olay_durum", columnList = "sirket_id, durum"),
                @Index(name = "idx_otomasyon_olay_tarih", columnList = "sirket_id, olusturma_tarihi")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtomasyonOlay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "olay_turu", nullable = false, length = 80)
    private String olayTuru;

    @Column(name = "varlik_turu", nullable = false, length = 40)
    private String varlikTuru;

    @Column(name = "kayit_id", nullable = false, length = 80)
    private String kayitId;

    @Column(nullable = false, length = 30)
    private String olay;

    @Column(columnDefinition = "TEXT")
    private String veri;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(name = "idempotency_key", nullable = false, length = 160)
    private String idempotencyKey;

    @Column(nullable = false)
    @Builder.Default
    private Integer derinlik = 0;

    @Column(name = "hata_mesaji", columnDefinition = "TEXT")
    private String hataMesaji;

    @Column(name = "deneme_sayisi", nullable = false)
    @Builder.Default
    private Integer denemeSayisi = 0;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "isleme_tarihi")
    private LocalDateTime islemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
        if (derinlik == null) derinlik = 0;
        if (denemeSayisi == null) denemeSayisi = 0;
    }
}
