package com.raspel.erp.entity.plm;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "degisiklik_talebi", schema = "plm",
        uniqueConstraints = @UniqueConstraint(name = "uq_plm_degisiklik_talep_no",
                columnNames = {"sirket_id", "talep_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DegisiklikTalebi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "talep_no", nullable = false, length = 40)
    private String talepNo;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String kaynak = "DIGER";

    @Column(name = "urun_id")
    private Long urunId;

    @Column(name = "mevcut_revizyon_id")
    private Long mevcutRevizyonId;

    @Column(name = "hedef_revizyon_id")
    private Long hedefRevizyonId;

    @Column(columnDefinition = "TEXT")
    private String gerekce;

    @Column(name = "etki_analizi", columnDefinition = "TEXT")
    private String etkiAnalizi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "NORMAL";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "hedef_tarih")
    private LocalDate hedefTarih;

    @Column(name = "onaylayan_kullanici_id")
    private Long onaylayanKullaniciId;

    @Column(name = "onay_tarihi")
    private LocalDateTime onayTarihi;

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
        if (oncelik == null) oncelik = "NORMAL";
        if (durum == null) durum = "ACIK";
    }
}
