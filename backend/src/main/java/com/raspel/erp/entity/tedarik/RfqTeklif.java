package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rfq_teklif", schema = "tedarik",
        uniqueConstraints = @UniqueConstraint(name = "uq_tedarik_rfq_teklif_tedarikci", columnNames = {"rfq_tedarikci_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RfqTeklif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_id", nullable = false)
    private Long rfqId;

    @Column(name = "rfq_tedarikci_id", nullable = false)
    private Long rfqTedarikciId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(name = "para_birimi", nullable = false, length = 10)
    @Builder.Default
    private String paraBirimi = "TRY";

    @Column(name = "gecerlilik_tarihi")
    private LocalDate gecerlilikTarihi;

    @Column(name = "teslim_suresi_gun")
    private Integer teslimSuresiGun;

    @Column(name = "genel_toplam", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal genelToplam = BigDecimal.ZERO;

    @Column(length = 500)
    private String notlar;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "VERILDI";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (paraBirimi == null || paraBirimi.isBlank()) paraBirimi = "TRY";
        if (durum == null) durum = "VERILDI";
        if (genelToplam == null) genelToplam = BigDecimal.ZERO;
    }
}
