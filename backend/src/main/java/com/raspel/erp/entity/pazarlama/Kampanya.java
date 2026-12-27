package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kampanya", schema = "pazarlama")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Kampanya {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(nullable = false, length = 10)
    private String tur;

    @Column(name = "sablon_id")
    private Long sablonId;

    @Column(name = "segment_id")
    private Long segmentId;

    @Column(length = 250)
    private String konu;

    @Column(columnDefinition = "TEXT")
    private String icerik;

    @Column(name = "planlanan_tarih")
    private LocalDateTime planlananTarih;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "toplam_alici")
    @Builder.Default
    private Integer toplamAlici = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer gonderilen = 0;

    @Column(name = "hata_sayisi", nullable = false)
    @Builder.Default
    private Integer hataSayisi = 0;

    @Column(name = "hata_mesaji", length = 500)
    private String hataMesaji;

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
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (durum == null) durum = "TASLAK";
        if (toplamAlici == null) toplamAlici = 0;
        if (gonderilen == null) gonderilen = 0;
        if (hataSayisi == null) hataSayisi = 0;
    }
}
