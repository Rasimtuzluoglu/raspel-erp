package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "masraf", schema = "filo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AracMasraf {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "arac_id", nullable = false)
    private Long aracId;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "DIGER";

    @Column(length = 300)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "belge_no", length = 80)
    private String belgeNo;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tur == null) tur = "DIGER";
        if (tarih == null) tarih = LocalDate.now();
    }
}
