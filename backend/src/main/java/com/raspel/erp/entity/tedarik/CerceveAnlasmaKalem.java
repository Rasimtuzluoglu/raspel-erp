package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "cerceve_anlasma_kalem", schema = "tedarik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CerceveAnlasmaKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "anlasma_id", nullable = false)
    private Long anlasmaId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "stok_id")
    private Long stokId;

    @Column(length = 300)
    private String aciklama;

    @Column(length = 20)
    private String birim;

    @Column(name = "birim_fiyat", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal birimFiyat = BigDecimal.ZERO;

    @Column(name = "kdv_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal kdvOrani = new BigDecimal("20");

    @Column(name = "miktar_limiti", precision = 19, scale = 2)
    private BigDecimal miktarLimiti;

    @Column(name = "kullanilan_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kullanilanMiktar = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;
}
