package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cerceve_anlasma", schema = "tedarik",
        uniqueConstraints = @UniqueConstraint(name = "uq_tedarik_cerceve_anlasma_no", columnNames = {"sirket_id", "anlasma_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CerceveAnlasma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "anlasma_no", nullable = false, length = 40)
    private String anlasmaNo;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "baslangic_tarihi")
    private LocalDate baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDate bitisTarihi;

    @Column(name = "para_birimi", nullable = false, length = 10)
    @Builder.Default
    private String paraBirimi = "TRY";

    @Column(name = "limit_tutar", precision = 19, scale = 2)
    private BigDecimal limitTutar;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "AKTIF";
        if (paraBirimi == null || paraBirimi.isBlank()) paraBirimi = "TRY";
    }
}
