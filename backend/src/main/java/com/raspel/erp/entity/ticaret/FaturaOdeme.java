package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Fatura ödeme tender satırı (karma/parçalı ödeme kırılımı). */
@Entity
@Table(name = "fatura_odeme", schema = "fatura")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaturaOdeme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fatura_id", nullable = false)
    private Long faturaId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    private Integer sira;

    @Column(name = "odeme_yontemi", nullable = false, length = 20)
    private String odemeYontemi;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "kasa_id")
    private Long kasaId;

    @Column(name = "banka_id")
    private Long bankaId;

    @Column(name = "pos_terminali_id")
    private Long posTerminaliId;

    @Column(name = "pos_ad", length = 150)
    private String posAd;

    @Column(name = "taksit_kurum", length = 255)
    private String taksitKurum;

    @Column(name = "taksit_tutar", precision = 19, scale = 2)
    private BigDecimal taksitTutar;

    @Column(name = "taksit_sayisi")
    private Integer taksitSayisi;

    @Column(name = "periyot_ay")
    private Integer periyotAy;

    @Column(name = "komisyon_tutar", precision = 19, scale = 2)
    private BigDecimal komisyonTutar;

    @Column(name = "valor_tarihi")
    private LocalDate valorTarihi;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
