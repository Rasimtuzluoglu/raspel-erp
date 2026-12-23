package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

/** Toplama listesi kalemi: istenen/toplanan miktar, secilen rulo ve lokasyon. */
@Entity
@Table(name = "siparis_toplama_kalem", schema = "siparis")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SiparisToplamaKalem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "toplama_id", nullable = false)
    private Long toplamaId;

    @Column(name = "siparis_kalem_id")
    private Long siparisKalemId;

    @Column(name = "stok_id", nullable = false)
    private Long stokId;

    @Column(name = "istenen_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal istenenMiktar = BigDecimal.ZERO;

    @Column(name = "toplanan_miktar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplananMiktar = BigDecimal.ZERO;

    @Column(name = "seri_id")
    private Long seriId;

    @Column(name = "lokasyon_id")
    private Long lokasyonId;

    @Column(name = "fark_nedeni", length = 300)
    private String farkNedeni;

    @Column(length = 500)
    private String notlar;

    /** BEKLIYOR | TOPLANDI | KISMEN_TOPLANDI */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Version
    private Long version;
}
