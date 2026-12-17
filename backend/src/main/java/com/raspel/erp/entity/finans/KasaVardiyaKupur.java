package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "kasa_vardiya_kupur", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KasaVardiyaKupur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vardiya_id", nullable = false)
    private Long vardiyaId;

    /** ACILIS veya KAPANIS */
    @Column(nullable = false, length = 10)
    private String yon;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal kupur;

    @Column(nullable = false)
    private Integer adet;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;
}
