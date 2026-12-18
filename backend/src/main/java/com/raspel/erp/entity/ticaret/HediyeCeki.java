package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** POS'ta odeme/tahsilat kalemi olarak kullanilabilen hediye ceki. */
@Entity
@Table(name = "hediye_ceki", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HediyeCeki {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 50)
    private String kod;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "kalan_tutar", nullable = false, precision = 19, scale = 2)
    private BigDecimal kalanTutar;

    @Column(name = "gecerli_baslangic")
    private LocalDate gecerliBaslangic;

    @Column(name = "gecerli_bitis")
    private LocalDate gecerliBitis;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (tutar == null) tutar = BigDecimal.ZERO;
        if (kalanTutar == null) kalanTutar = tutar;
    }
}
