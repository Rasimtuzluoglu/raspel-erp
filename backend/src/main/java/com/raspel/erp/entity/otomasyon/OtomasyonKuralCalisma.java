package com.raspel.erp.entity.otomasyon;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "calisma", schema = "otomasyon",
        uniqueConstraints = @UniqueConstraint(name = "uq_otomasyon_calisma_idempotency",
                columnNames = {"idempotency_key"}),
        indexes = {
                @Index(name = "idx_otomasyon_calisma_kural", columnList = "sirket_id, kural_id"),
                @Index(name = "idx_otomasyon_calisma_durum", columnList = "sirket_id, durum")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtomasyonKuralCalisma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kural_id", nullable = false)
    private Long kuralId;

    @Column(name = "kural_ad", length = 250)
    private String kuralAd;

    @Column(name = "olay_id")
    private Long olayId;

    @Column(name = "tetikleyici_varlik", length = 40)
    private String tetikleyiciVarlik;

    @Column(name = "kayit_id", length = 80)
    private String kayitId;

    @Column(length = 30)
    private String olay;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String mod = "CANLI";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(name = "idempotency_key", nullable = false, length = 200)
    private String idempotencyKey;

    @Column(nullable = false)
    @Builder.Default
    private Integer derinlik = 0;

    @Column(name = "tetikleyici_veri", columnDefinition = "TEXT")
    private String tetikleyiciVeri;

    @Column(columnDefinition = "TEXT")
    private String sonuc;

    @Column(name = "baslangic_tarihi")
    private LocalDateTime baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDateTime bitisTarihi;

    @Column(name = "hata_mesaji", columnDefinition = "TEXT")
    private String hataMesaji;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (mod == null) mod = "CANLI";
        if (durum == null) durum = "BEKLIYOR";
        if (derinlik == null) derinlik = 0;
    }
}

