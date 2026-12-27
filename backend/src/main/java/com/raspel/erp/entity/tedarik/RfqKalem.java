package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "rfq_kalem", schema = "tedarik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RfqKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_id", nullable = false)
    private Long rfqId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "stok_id")
    private Long stokId;

    @Column(length = 300)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal miktar = BigDecimal.ONE;

    @Column(length = 20)
    private String birim;

    @Column(name = "hedef_fiyat", precision = 19, scale = 2)
    private BigDecimal hedefFiyat;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
