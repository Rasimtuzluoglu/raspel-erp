package com.raspel.erp.entity.isealim;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "basvuru", schema = "isealim")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Basvuru {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "ilan_id", nullable = false)
    private Long ilanId;

    @Column(name = "aday_ad", nullable = false, length = 150)
    private String adayAd;

    @Column(name = "aday_soyad", nullable = false, length = 150)
    private String adaySoyad;

    @Column(nullable = false, length = 200)
    private String email;

    @Column(length = 40)
    private String telefon;

    @Column(name = "tc_kimlik", length = 11)
    private String tcKimlik;

    @Column(name = "dogum_tarihi")
    private LocalDate dogumTarihi;

    @Column(columnDefinition = "TEXT")
    private String ozgecmis;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String kaynak = "DIGER";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "YENI";

    private Integer puan;

    @Column(columnDefinition = "TEXT")
    private String notlar;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "YENI";
        if (kaynak == null) kaynak = "DIGER";
    }
}
