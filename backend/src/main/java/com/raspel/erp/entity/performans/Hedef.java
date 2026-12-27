package com.raspel.erp.entity.performans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "hedef", schema = "performans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hedef {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(name = "donem_id")
    private Long donemId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "hedef_deger", nullable = false, precision = 19, scale = 2)
    private BigDecimal hedefDeger;

    @Column(name = "gerceklesen_deger", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal gerceklesenDeger = BigDecimal.ZERO;

    @Column(length = 30)
    private String birim;

    @Column(name = "baslangic_tarihi")
    private LocalDate baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDate bitisTarihi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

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
        if (durum == null) durum = "ACIK";
        if (gerceklesenDeger == null) gerceklesenDeger = BigDecimal.ZERO;
    }
}
