package com.raspel.erp.entity.plm;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "urun_revizyon", schema = "plm",
        uniqueConstraints = @UniqueConstraint(name = "uq_plm_urun_revizyon",
                columnNames = {"sirket_id", "urun_id", "revizyon_kodu"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UrunRevizyon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "urun_id", nullable = false)
    private Long urunId;

    @Column(name = "revizyon_kodu", nullable = false, length = 20)
    private String revizyonKodu;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "gecerlilik_tarihi")
    private LocalDate gecerlilikTarihi;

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
    }
}
