package com.raspel.erp.entity.abonelik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "abonelik_fatura", schema = "abonelik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AbonelikFatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "abonelik_id", nullable = false)
    private Long abonelikId;

    @Column(name = "fatura_id")
    private Long faturaId;

    @Column(name = "fatura_numarasi", length = 50)
    private String faturaNumarasi;

    @Column(name = "donem_baslangic")
    private LocalDate donemBaslangic;

    @Column(name = "donem_bitis")
    private LocalDate donemBitis;

    @Column(precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(length = 20)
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
