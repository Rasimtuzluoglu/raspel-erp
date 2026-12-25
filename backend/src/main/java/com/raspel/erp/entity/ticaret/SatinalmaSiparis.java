package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "satinalma_siparis", schema = "satinalma")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SatinalmaSiparis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "siparis_no", nullable = false, length = 50)
    private String siparisNo;

    @Column(name = "tarih", nullable = false)
    private LocalDate tarih;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "talep_id")
    private Long talepId;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(name = "ara_toplam", precision = 19, scale = 2)
    private BigDecimal araToplam;

    @Column(precision = 19, scale = 2)
    private BigDecimal kdv;

    @Column(name = "genel_toplam", precision = 19, scale = 2)
    private BigDecimal genelToplam;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "sirket_id")
    private Long sirketId;

    /** Mal teslim alındığında stok girişi işlendi mi? Çift girişi önler. */
    @Column(name = "stok_islendi", nullable = false)
    @Builder.Default
    private Boolean stokIslendi = false;

    /** Malın teslim alınacağı depo; boşsa varsayılan aktif depo kullanılır. */
    @Column(name = "depo_id")
    private Long depoId;

    /** Tedarikci ile sozlesilen beklenen teslim tarihi (bos ise kuraldaki varsayilan gun kullanilir). */
    @Column(name = "beklenen_teslim_tarihi")
    private LocalDate beklenenTeslimTarihi;

    /** Sipariş para birimi; kalem fiyatları bu birimdedir (maliyet TL'ye çevrilir). */
    @Column(name = "para_birimi", length = 3)
    @Builder.Default
    private String paraBirimi = "TRY";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
        if (paraBirimi == null || paraBirimi.isBlank()) paraBirimi = "TRY";
        if (stokIslendi == null) stokIslendi = false;
    }
}