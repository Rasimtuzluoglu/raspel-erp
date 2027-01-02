package com.raspel.erp.entity.ik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "resmi_ik_bildirim", schema = "personel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkBildirim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "personel_id")
    private Long personelId;

    /** ISEGIRIS | ISCIKIS | AYLIK_EBILDIRGE | ISKUR */
    @Column(nullable = false, length = 30)
    private String tur;

    /** ASIL | EK | ISBAS_EGITIM | KURSIYER | TESVIK | DIGER */
    @Column(name = "alt_tur", length = 30)
    private String altTur;

    /** YYYY-MM */
    @Column(length = 7)
    private String donem;

    @Column(name = "islem_tarihi")
    private LocalDate islemTarihi;

    /** TASLAK | HAZIR | E_DEVLETTE_GONDERILDI | ONAYLANDI | REDDEDILDI | IPTAL */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "prim_gun_sayisi")
    private Integer primGunSayisi;

    @Column(precision = 14, scale = 2)
    private BigDecimal kazanc;

    @Column(name = "referans_no", length = 100)
    private String referansNo;

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(columnDefinition = "TEXT")
    private String notlar;

    @Column(name = "dosya_adi", length = 255)
    private String dosyaAdi;

    @Column(name = "dosya_yolu", length = 500)
    private String dosyaYolu;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
