package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "banka_hareketi", schema = "finans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankaHareketi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "banka_id")
    private Long bankaId;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal borc;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal alacak;

    @Column(precision = 19, scale = 2)
    private BigDecimal bakiye;

    @Column(name = "eslesen_fatura_id")
    private Long eslesenFaturaId;

    /** Kaynak fatura (mutabakat eşleşmesinden bağımsız; satış tahsilatı izi/iptal için). */
    @Column(name = "kaynak_fatura_id")
    private Long kaynakFaturaId;

    /** Kaynak türü (ör. FATURA). */
    @Column(name = "kaynak_tip", length = 20)
    private String kaynakTip;

    /** Kaynak belge kimligi (or. tahsilatin cari hareket id'si). */
    @Column(name = "kaynak_id")
    private Long kaynakId;

    @Column(nullable = false)
    private Boolean eslestirildi;

    /** DEFTER = operasyonel banka defteri, EKSTRE = dis banka ekstresi satiri. */
    @Column(length = 20)
    @Builder.Default
    private String kaynak = "DEFTER";

    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    @Column(name = "transfer_id")
    private Long transferId;

    @Column(name = "para_birimi", length = 10)
    @Builder.Default
    private String paraBirimi = "TRY";

    /** 1 doviz = ? TL (satis kuru). */
    @Column(precision = 19, scale = 6)
    private BigDecimal kur;

    /** Islemin doviz cinsinden tutari (pozitif); borc/alacak TL karsiligidir. */
    @Column(name = "doviz_tutar", precision = 19, scale = 2)
    private BigDecimal dovizTutar;

    @Column(name = "sirket_id")
    private Long sirketId;

    /** İyimser kilitleme. */
    @Version
    private Long version;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (eslestirildi == null) eslestirildi = false;
        if (borc == null) borc = BigDecimal.ZERO;
        if (alacak == null) alacak = BigDecimal.ZERO;
        if (kaynak == null) kaynak = "DEFTER";
        if (paraBirimi == null) paraBirimi = "TRY";
    }
}
