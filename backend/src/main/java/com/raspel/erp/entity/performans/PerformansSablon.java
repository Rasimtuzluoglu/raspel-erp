package com.raspel.erp.entity.performans;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sablon", schema = "performans",
        uniqueConstraints = @UniqueConstraint(name = "uq_performans_sablon_ad", columnNames = {"sirket_id", "ad"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformansSablon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "donem_tipi", nullable = false, length = 20)
    @Builder.Default
    private String donemTipi = "YILLIK";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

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
        if (donemTipi == null) donemTipi = "YILLIK";
        if (durum == null) durum = "AKTIF";
    }
}
