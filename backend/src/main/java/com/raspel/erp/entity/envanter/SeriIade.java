package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Kismi satis iadesinde stoga geri donen seri/lot miktari. Iade iptalinde
 * ayni seriden ayni miktar yeniden tuketilir.
 */
@Entity
@Table(name = "seri_iade", schema = "stok", indexes = {
        @Index(name = "idx_seri_iade_iade", columnList = "iade_id"),
        @Index(name = "idx_seri_iade_seri", columnList = "seri_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeriIade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "iade_id", nullable = false)
    private Long iadeId;

    @Column(name = "stok_hareket_id")
    private Long stokHareketId;

    @Column(name = "seri_id", nullable = false)
    private Long seriId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal miktar;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    void olusturmaTarihiAta() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
