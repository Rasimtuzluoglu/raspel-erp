package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "yakit", schema = "filo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AracYakit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "arac_id", nullable = false)
    private Long aracId;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal km;

    @Column(nullable = false, precision = 11, scale = 2)
    private BigDecimal litre;

    @Column(name = "birim_fiyat", precision = 19, scale = 4)
    private BigDecimal birimFiyat;

    @Column(precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(length = 200)
    private String istasyon;

    @Column(name = "yakit_tipi", length = 20)
    private String yakitTipi;

    @Column(name = "fis_no", length = 50)
    private String fisNo;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tarih == null) tarih = LocalDate.now();
    }
}
