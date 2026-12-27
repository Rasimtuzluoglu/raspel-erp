package com.raspel.erp.entity.plm;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bom_kalem", schema = "plm")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BomKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "revizyon_id", nullable = false)
    private Long revizyonId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "hammadde_id")
    private Long hammaddeId;

    @Column(length = 300)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal miktar;

    @Column(length = 20)
    private String birim;

    @Column(name = "fire_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal fireOrani = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 0;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (fireOrani == null) fireOrani = BigDecimal.ZERO;
        if (sira == null) sira = 0;
    }
}
