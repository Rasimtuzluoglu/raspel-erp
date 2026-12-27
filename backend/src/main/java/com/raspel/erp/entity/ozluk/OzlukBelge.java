package com.raspel.erp.entity.ozluk;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "belge", schema = "ozluk")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzlukBelge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "dosya_id", nullable = false)
    private Long dosyaId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(name = "dosya_adi", length = 300)
    private String dosyaAdi;

    @Column(name = "belge_id")
    private Long belgeId;

    @Column(name = "gecerlilik_tarihi")
    private LocalDate gecerlilikTarihi;

    @Column(name = "hatirlatma_gun", nullable = false)
    @Builder.Default
    private Integer hatirlatmaGun = 30;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "GECERLI";

    @Column(columnDefinition = "TEXT")
    private String aciklama;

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
        if (hatirlatmaGun == null) hatirlatmaGun = 30;
        if (durum == null) durum = "GECERLI";
    }
}
