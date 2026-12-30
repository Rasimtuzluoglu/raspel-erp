package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "banka", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Banka {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(name = "hesap_no", length = 50)
    private String hesapNo;

    @Column(name = "iban", length = 50)
    private String iban;

    /** Her zaman TL karsiligidir (baz para birimi). */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal bakiye;

    /** Hesabin para birimi: TRY, USD, EUR, GBP. */
    @Column(name = "para_birimi", nullable = false, length = 3)
    @Builder.Default
    private String paraBirimi = "TRY";

    /** Yalnizca dovizli hesaplarda anlamli; hesabin kendi para birimindeki bakiye. */
    @Column(name = "doviz_bakiye", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal dovizBakiye = BigDecimal.ZERO;

    /** Es zamanli bakiye guncellemelerinde kayip guncellemeyi onler. */
    @jakarta.persistence.Version
    private Integer version;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (bakiye == null) bakiye = BigDecimal.ZERO;
        if (paraBirimi == null) paraBirimi = "TRY";
        if (dovizBakiye == null) dovizBakiye = BigDecimal.ZERO;
    }
}