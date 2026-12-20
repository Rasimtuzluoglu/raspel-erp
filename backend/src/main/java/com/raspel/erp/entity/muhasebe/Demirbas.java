package com.raspel.erp.entity.muhasebe;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Duran varlık (demirbaş) kartı.
 *
 * <p>Amortisman yöntemleri: {@code NORMAL} (eşit tutar), {@code AZALAN_BAKIYELER}
 * (azalan bakiyeler, oran = min(%40, 2/faydalı ömür)) ve {@code KIST} (kıst
 * amortisman uygulanan eşit tutar). Kıst ayrıca {@code kistUygula} bayrağıyla
 * her yöntemde ilk yıl için uygulanabilir.</p>
 */
@Entity
@Table(name = "demirbas", schema = "muhasebe")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Demirbas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "sube_id")
    private Long subeId;

    @Column(name = "demirbas_kodu", nullable = false, length = 50)
    private String demirbasKodu;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(length = 100)
    private String kategori;

    @Column(name = "seri_no", length = 100)
    private String seriNo;

    @Column(length = 100)
    private String marka;

    @Column(length = 100)
    private String model;

    @Column(name = "tedarikci_cari_id")
    private Long tedarikciCariId;

    @Column(name = "alis_tarihi", nullable = false)
    private LocalDate alisTarihi;

    @Column(name = "maliyet_bedeli", nullable = false, precision = 19, scale = 2)
    private BigDecimal maliyetBedeli;

    @Column(name = "faydali_omur_yil", nullable = false)
    private Integer faydaliOmurYil;

    @Column(name = "amortisman_yontemi", nullable = false, length = 20)
    @Builder.Default
    private String amortismanYontemi = "NORMAL";

    @Column(name = "kist_uygula", nullable = false)
    @Builder.Default
    private Boolean kistUygula = false;

    @Column(name = "kalinti_deger", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kalintiDeger = BigDecimal.ZERO;

    @Column(name = "birikmis_amortisman", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal birikmisAmortisman = BigDecimal.ZERO;

    @Column(name = "net_defter_degeri", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal netDefterDegeri = BigDecimal.ZERO;

    /** AKTIF, SATILDI, ISKARTA, TAMAMEN_AMORTIS */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "cikis_tarihi")
    private LocalDate cikisTarihi;

    @Column(name = "cikis_bedeli", precision = 19, scale = 2)
    private BigDecimal cikisBedeli;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        olusturmaTarihi = now;
        guncellemeTarihi = now;
        if (durum == null) durum = "AKTIF";
        if (amortismanYontemi == null) amortismanYontemi = "NORMAL";
        if (kistUygula == null) kistUygula = false;
        if (kalintiDeger == null) kalintiDeger = BigDecimal.ZERO;
        if (birikmisAmortisman == null) birikmisAmortisman = BigDecimal.ZERO;
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
