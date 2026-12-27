package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bakim", schema = "filo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AracBakim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "arac_id", nullable = false)
    private Long aracId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "PERIYODIK";

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(precision = 19, scale = 2)
    private BigDecimal km;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal tutar = BigDecimal.ZERO;

    @Column(length = 200)
    private String servis;

    @Column(name = "sonraki_bakim_km", precision = 19, scale = 2)
    private BigDecimal sonrakiBakimKm;

    @Column(name = "sonraki_bakim_tarihi")
    private LocalDate sonrakiBakimTarihi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TAMAMLANDI";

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
        if (tutar == null) tutar = BigDecimal.ZERO;
        if (durum == null) durum = "TAMAMLANDI";
        if (tarih == null) tarih = LocalDate.now();
    }
}
