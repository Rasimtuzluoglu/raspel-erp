package com.raspel.erp.entity.servis;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "is_emri_kalem", schema = "servis")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IsEmriKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "is_emri_id", nullable = false)
    private Long isEmriId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 20)
    private String tur;

    @Column(name = "stok_id")
    private Long stokId;

    @Column(length = 300)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal adet = BigDecimal.ONE;

    @Column(name = "birim_fiyat", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal birimFiyat = BigDecimal.ZERO;

    @Column(name = "kdv_orani", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal kdvOrani = new BigDecimal("20");

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplam = BigDecimal.ZERO;

    @Column(name = "stok_dusuldu", nullable = false)
    @Builder.Default
    private Boolean stokDusuldu = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (stokDusuldu == null) stokDusuldu = false;
    }
}
