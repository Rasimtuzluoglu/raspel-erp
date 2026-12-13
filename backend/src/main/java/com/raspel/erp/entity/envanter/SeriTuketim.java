package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * FEFO tuketim defteri: bir stok hareketinde hangi seri/lot'tan ne kadar
 * tuketildigini kaydeder. Fatura/irsaliye iptalinde seri kalan miktarinin
 * geri yuklenebilmesi icin gereklidir.
 */
@Entity
@Table(name = "seri_tuketim", schema = "stok", indexes = {
        @Index(name = "idx_seri_tuketim_hareket", columnList = "stok_hareket_id"),
        @Index(name = "idx_seri_tuketim_seri", columnList = "seri_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeriTuketim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "seri_id", nullable = false)
    private Long seriId;

    @Column(name = "stok_hareket_id")
    private Long stokHareketId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal miktar;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    void olusturmaTarihiAta() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
