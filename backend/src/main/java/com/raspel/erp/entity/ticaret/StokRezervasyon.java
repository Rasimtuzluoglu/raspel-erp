package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Siparis icin stok rezervasyonu; fiziksel stogu dusurmez, kullanilabilir stogu azaltir. */
@Entity
@Table(name = "stok_rezervasyon", schema = "siparis")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokRezervasyon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "siparis_id", nullable = false)
    private Long siparisId;

    @Column(name = "siparis_kalem_id")
    private Long siparisKalemId;

    @Column(name = "stok_id", nullable = false)
    private Long stokId;

    @Column(name = "depo_id")
    private Long depoId;

    @Column(name = "seri_id")
    private Long seriId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal miktar;

    /** ACIK | TOPLAMA | TOPLANDI | TESLIM_EDILDI | IPTAL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "kapanma_tarihi")
    private LocalDateTime kapanmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "ACIK";
    }
}
