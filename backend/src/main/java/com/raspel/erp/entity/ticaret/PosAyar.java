package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Sirket bazli POS ayarlari (yonetici onay esikleri). */
@Entity
@Table(name = "pos_ayar", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosAyar {

    @Id
    @Column(name = "sirket_id")
    private Long sirketId;

    /** Manuel indirim bu tutara (TL) ulasirsa yonetici onayi gerekir; 0 = devre disi. */
    @Column(name = "yonetici_onay_esigi_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal yoneticiOnayEsigiTutar = new BigDecimal("100.00");

    /** Manuel indirim orani bu yuzdeye ulasirsa yonetici onayi gerekir; 0 = devre disi. */
    @Column(name = "yonetici_onay_esigi_yuzde", nullable = false, precision = 9, scale = 2)
    @Builder.Default
    private BigDecimal yoneticiOnayEsigiYuzde = new BigDecimal("20.00");

    /** Bu tutara ulasan iadelerde tamamlama icin yonetici onayi gerekir; 0 = devre disi. */
    @Column(name = "iade_onay_esigi_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal iadeOnayEsigiTutar = new BigDecimal("1000.00");

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    @PreUpdate
    protected void dokun() {
        if (guncellemeTarihi == null) guncellemeTarihi = LocalDateTime.now();
        if (yoneticiOnayEsigiTutar == null) yoneticiOnayEsigiTutar = BigDecimal.ZERO;
        if (yoneticiOnayEsigiYuzde == null) yoneticiOnayEsigiYuzde = BigDecimal.ZERO;
        if (iadeOnayEsigiTutar == null) iadeOnayEsigiTutar = BigDecimal.ZERO;
    }
}
