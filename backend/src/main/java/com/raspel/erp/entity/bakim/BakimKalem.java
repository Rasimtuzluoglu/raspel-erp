package com.raspel.erp.entity.bakim;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bakim_kalem", schema = "bakim")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BakimKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "emir_id", nullable = false)
    private Long emirId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "PARCA";

    @Column(nullable = false, length = 300)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal miktar;

    @Column(name = "birim_fiyat", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal birimFiyat = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplam = BigDecimal.ZERO;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tur == null) tur = "PARCA";
        if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
        if (toplam == null) toplam = BigDecimal.ZERO;
    }
}
