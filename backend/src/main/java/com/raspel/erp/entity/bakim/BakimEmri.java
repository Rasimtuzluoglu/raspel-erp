package com.raspel.erp.entity.bakim;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bakim_emri", schema = "bakim",
        uniqueConstraints = @UniqueConstraint(name = "uq_bakim_emri_no", columnNames = {"sirket_id", "emir_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BakimEmri {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "emir_no", nullable = false, length = 40)
    private String emirNo;

    @Column(name = "ekipman_id", nullable = false)
    private Long ekipmanId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "PERIYODIK";

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "NORMAL";

    @Column(name = "planlanan_tarih")
    private LocalDate planlananTarih;

    @Column(name = "baslangic_tarihi")
    private LocalDateTime baslangicTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal maliyet = BigDecimal.ZERO;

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
        if (tur == null) tur = "PERIYODIK";
        if (durum == null) durum = "ACIK";
        if (oncelik == null) oncelik = "NORMAL";
        if (maliyet == null) maliyet = BigDecimal.ZERO;
    }
}
