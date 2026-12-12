package com.raspel.erp.entity.muhasebe;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "irsaliye_kalem", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IrsaliyeKalem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "irsaliye_id", nullable = false)
    private Long irsaliyeId;

    @Column(name = "stok_id")
    private Long stokId;

    @Column(length = 200)
    private String aciklama;

    @Column(nullable = false)
    private BigDecimal miktar;

    @Column(length = 20)
    private String birim;

    /**
     * Belge anındaki birim fiyat anlık görüntüsü (KDV dahil kabul edilir).
     * İrsaliye faturaya dönüştürülürken stok kartının <b>güncel</b> fiyatı değil bu
     * değer kullanılır; böylece belge tarihi ile tutarlı fatura kesilir.
     */
    @Column(name = "birim_fiyat", precision = 19, scale = 4)
    private BigDecimal birimFiyat;

    /** Belge anındaki KDV oranı (%) anlık görüntüsü. */
    @Column(name = "kdv_orani", precision = 5, scale = 2)
    private BigDecimal kdvOrani;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    /** İyimser kilitleme. */
    @Version
    private Long version;

    @PrePersist
    protected void onCreate() { olusturmaTarihi = LocalDateTime.now(); }
}