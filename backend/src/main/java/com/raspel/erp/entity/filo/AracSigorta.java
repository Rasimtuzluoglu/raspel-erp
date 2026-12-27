package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "sigorta", schema = "filo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AracSigorta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "arac_id", nullable = false)
    private Long aracId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "TRAFIK";

    @Column(name = "sirket_adi", length = 200)
    private String sirketAdi;

    @Column(name = "police_no", length = 80)
    private String policeNo;

    @Column(name = "baslangic_tarihi")
    private LocalDate baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDate bitisTarihi;

    @Column(precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tur == null) tur = "TRAFIK";
    }
}
