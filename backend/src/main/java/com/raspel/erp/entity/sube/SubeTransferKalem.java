package com.raspel.erp.entity.sube;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "sube_transfer_kalem", schema = "sube")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubeTransferKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transfer_id", nullable = false)
    private Long transferId;

    @Column(name = "stok_id", nullable = false)
    private Long stokId;

    @Column(name = "istenen_miktar", nullable = false, precision = 19, scale = 2)
    private BigDecimal istenenMiktar;

    @Column(name = "sevk_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal sevkMiktar = BigDecimal.ZERO;

    @Column(name = "teslim_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal teslimMiktar = BigDecimal.ZERO;

    @Column(name = "fire_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal fireMiktar = BigDecimal.ZERO;

    @Column(name = "seri_no", length = 80)
    private String seriNo;

    @Column(name = "lot_no", length = 80)
    private String lotNo;

    @Column(name = "skt")
    private LocalDate skt;

    @Column(length = 300)
    private String aciklama;

    @PrePersist
    protected void onCreate() {
        if (sevkMiktar == null) sevkMiktar = BigDecimal.ZERO;
        if (teslimMiktar == null) teslimMiktar = BigDecimal.ZERO;
        if (fireMiktar == null) fireMiktar = BigDecimal.ZERO;
    }

    public BigDecimal kalanSevk() {
        BigDecimal istenen = istenenMiktar != null ? istenenMiktar : BigDecimal.ZERO;
        BigDecimal sevk = sevkMiktar != null ? sevkMiktar : BigDecimal.ZERO;
        return istenen.subtract(sevk).max(BigDecimal.ZERO);
    }

    public BigDecimal transitMiktar() {
        BigDecimal sevk = sevkMiktar != null ? sevkMiktar : BigDecimal.ZERO;
        BigDecimal teslim = teslimMiktar != null ? teslimMiktar : BigDecimal.ZERO;
        BigDecimal fire = fireMiktar != null ? fireMiktar : BigDecimal.ZERO;
        return sevk.subtract(teslim).subtract(fire).max(BigDecimal.ZERO);
    }
}
