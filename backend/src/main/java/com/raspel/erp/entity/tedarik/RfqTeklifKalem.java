package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "rfq_teklif_kalem", schema = "tedarik",
        uniqueConstraints = @UniqueConstraint(name = "uq_tedarik_teklif_kalem", columnNames = {"teklif_id", "rfq_kalem_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RfqTeklifKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "teklif_id", nullable = false)
    private Long teklifId;

    @Column(name = "rfq_kalem_id", nullable = false)
    private Long rfqKalemId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "birim_fiyat", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal birimFiyat = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal miktar = BigDecimal.ZERO;

    @Column(name = "kdv_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal kdvOrani = new BigDecimal("20");

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplam = BigDecimal.ZERO;

    @Column(name = "marka_model", length = 150)
    private String markaModel;

    @Column(name = "teslim_suresi_gun")
    private Integer teslimSuresiGun;
}
