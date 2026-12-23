package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Birlikte satin alinan urun cifti (oneri motoru). */
@Entity
@Table(name = "crm_urun_iliskisi", schema = "ticaret",
        uniqueConstraints = @UniqueConstraint(name = "uq_crm_urun_iliskisi", columnNames = {"sirket_id", "urun_a_id", "urun_b_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmUrunIliskisi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "urun_a_id", nullable = false)
    private Long urunAId;

    @Column(name = "urun_b_id", nullable = false)
    private Long urunBId;

    @Column(name = "birlikte_adet", nullable = false)
    @Builder.Default
    private Integer birlikteAdet = 0;

    @Column(precision = 8, scale = 4)
    private BigDecimal guven;

    @Column(name = "hesaplama_tarihi", nullable = false)
    private LocalDateTime hesaplamaTarihi;

    @PrePersist
    protected void onCreate() {
        if (hesaplamaTarihi == null) hesaplamaTarihi = LocalDateTime.now();
    }
}
