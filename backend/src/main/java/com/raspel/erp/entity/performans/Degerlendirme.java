package com.raspel.erp.entity.performans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "degerlendirme", schema = "performans",
        uniqueConstraints = @UniqueConstraint(name = "uq_performans_degerlendirme",
                columnNames = {"donem_id", "personel_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Degerlendirme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "donem_id", nullable = false)
    private Long donemId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(name = "degerlendiren_kullanici_id")
    private Long degerlendirenKullaniciId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "genel_puan", precision = 5, scale = 2)
    private BigDecimal genelPuan;

    @Column(name = "genel_yorum", columnDefinition = "TEXT")
    private String genelYorum;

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
