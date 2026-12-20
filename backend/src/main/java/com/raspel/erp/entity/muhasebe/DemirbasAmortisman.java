package com.raspel.erp.entity.muhasebe;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Demirbaş bazlı aylık amortisman kaydı. {@code (demirbas_id, yil, ay)} tekildir;
 * dönem işleme idempotenttir.
 */
@Entity
@Table(name = "demirbas_amortisman", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasAmortisman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demirbas_id", nullable = false)
    private Long demirbasId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    private Integer yil;

    @Column(nullable = false)
    private Integer ay;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "birikmis_amortisman", nullable = false, precision = 19, scale = 2)
    private BigDecimal birikmisAmortisman;

    @Column(name = "net_defter_degeri", nullable = false, precision = 19, scale = 2)
    private BigDecimal netDefterDegeri;

    @Column(nullable = false)
    @Builder.Default
    private Boolean islendi = true;

    @Column(name = "fis_id")
    private Long fisId;

    @Column(name = "islem_tarihi")
    private LocalDateTime islemTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (islendi == null) islendi = true;
    }
}
