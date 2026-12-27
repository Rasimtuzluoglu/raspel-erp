package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otomasyon_calisma", schema = "pazarlama",
        uniqueConstraints = @UniqueConstraint(name = "uq_otomasyon_calisma", columnNames = {"akis_id", "kayit_turu", "kayit_id"}),
        indexes = @Index(name = "idx_otomasyon_calisma_akis", columnList = "akis_id, olusturma_tarihi DESC"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtomasyonCalisma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "akis_id", nullable = false)
    private Long akisId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id")
    private Long cariId;

    @Column(name = "kayit_turu", nullable = false, length = 20)
    private String kayitTuru;

    @Column(name = "kayit_id", nullable = false)
    private Long kayitId;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(name = "hata_mesaji", length = 500)
    private String hataMesaji;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
