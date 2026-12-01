package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Tenant bazli anomali kural parametreleri. */
@Entity
@Table(name = "anomali_kural_ayar", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliKuralAyar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "yuksek_tutar_esik", nullable = false, precision = 19, scale = 2)
    private BigDecimal yuksekTutarEsik;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @Column(name = "guncelleyen_id")
    private Long guncelleyenId;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
