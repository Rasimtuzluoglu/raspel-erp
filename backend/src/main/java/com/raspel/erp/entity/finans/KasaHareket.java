package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.raspel.erp.entity.sistem.Kategori;

@Entity
@Table(name = "kasa_hareket", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KasaHareket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kasa_id", nullable = false)
    private Kasa kasa;

    @Column(nullable = false, length = 20)
    private String tur;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "para_birimi", length = 3)
    @Builder.Default
    private String paraBirimi = "TRY";

    /** 1 doviz = ? TL (satis kuru). */
    @Column(precision = 19, scale = 6)
    private BigDecimal kur;

    /** Islemin doviz cinsinden tutari (pozitif); tutar TL karsiligidir. */
    @Column(name = "doviz_tutar", precision = 19, scale = 2)
    private BigDecimal dovizTutar;

    @Column(name = "hareket_tarihi", nullable = false)
    private LocalDate hareketTarihi;

    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    @Column(length = 500)
    private String aciklama;

    /** Kategori registry'si (kapsam: KASA_GELIR / KASA_GIDER). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kategori_id")
    private Kategori kategori;

    /** Kaynak fatura (satış tahsilatı izlenebilirliği ve iptal ters kaydı için). */
    @Column(name = "fatura_id")
    private Long faturaId;

    /** Kaynak türü (ör. FATURA). */
    @Column(name = "kaynak_tip", length = 20)
    private String kaynakTip;

    /** Kaynak belge kimligi (or. tahsilatin cari hareket id'si). */
    @Column(name = "kaynak_id")
    private Long kaynakId;

    /** İyimser kilitleme. */
    @Version
    private Long version;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (paraBirimi == null) paraBirimi = "TRY";
    }
}