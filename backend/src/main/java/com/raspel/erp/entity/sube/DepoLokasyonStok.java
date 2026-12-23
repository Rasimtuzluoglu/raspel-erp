package com.raspel.erp.entity.sube;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Lokasyon bazli stok miktari. */
@Entity
@Table(name = "depo_lokasyon_stok", schema = "sube",
        uniqueConstraints = @UniqueConstraint(columnNames = {"lokasyon_id", "stok_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DepoLokasyonStok {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "lokasyon_id", nullable = false)
    private Long lokasyonId;

    @Column(name = "stok_id", nullable = false)
    private Long stokId;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal miktar = BigDecimal.ZERO;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (guncellemeTarihi == null) guncellemeTarihi = now;
        if (miktar == null) miktar = BigDecimal.ZERO;
    }

    @PreUpdate
    protected void onUpdate() { guncellemeTarihi = LocalDateTime.now(); }
}
