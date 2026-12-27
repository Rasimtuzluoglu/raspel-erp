package com.raspel.erp.entity.kalite;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ncr", schema = "kalite",
        uniqueConstraints = @UniqueConstraint(name = "uq_kalite_ncr_no", columnNames = {"sirket_id", "ncr_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ncr {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "ncr_no", nullable = false, length = 40)
    private String ncrNo;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String kaynak = "DIGER";

    @Column(name = "uretim_emri_id")
    private Long uretimEmriId;

    @Column(name = "urun_id")
    private Long urunId;

    @Column(name = "cari_id")
    private Long cariId;

    @Column(name = "kok_neden", columnDefinition = "TEXT")
    private String kokNeden;

    @Column(name = "duzeltici_faaliyet", columnDefinition = "TEXT")
    private String duzelticiFaaliyet;

    @Column(name = "onleyici_faaliyet", columnDefinition = "TEXT")
    private String onleyiciFaaliyet;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "hedef_tarih")
    private LocalDate hedefTarih;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(name = "kapanma_tarihi")
    private LocalDateTime kapanmaTarihi;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (kaynak == null) kaynak = "DIGER";
        if (durum == null) durum = "ACIK";
    }
}
