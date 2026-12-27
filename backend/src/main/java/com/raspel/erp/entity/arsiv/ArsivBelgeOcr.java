package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "belge_ocr", schema = "arsiv",
        uniqueConstraints = @UniqueConstraint(columnNames = {"belge_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeOcr {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "belge_id", nullable = false)
    private Long belgeId;

    @Column(nullable = false, length = 10)
    @Builder.Default
    private String durum = "OK";

    @Column(name = "fatura_no", length = 80)
    private String faturaNo;

    private LocalDate tarih;

    @Column(name = "cari_adi", length = 255)
    private String cariAdi;

    @Column(name = "genel_toplam", precision = 19, scale = 2)
    private BigDecimal genelToplam;

    @Column(name = "kalemler_json", columnDefinition = "TEXT")
    private String kalemlerJson;

    @Column(name = "ham_metin", columnDefinition = "TEXT")
    private String hamMetin;

    @Column(name = "hata_mesaji", length = 500)
    private String hataMesaji;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "OK";
    }
}
