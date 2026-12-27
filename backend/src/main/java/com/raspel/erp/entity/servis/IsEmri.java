package com.raspel.erp.entity.servis;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "is_emri", schema = "servis",
        uniqueConstraints = @UniqueConstraint(name = "uq_servis_is_emri_no", columnNames = {"sirket_id", "is_emri_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IsEmri {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "is_emri_no", nullable = false, length = 40)
    private String isEmriNo;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "YENI";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "NORMAL";

    @Column(name = "musteri_ad", length = 200)
    private String musteriAd;

    @Column(name = "iletisim_telefon", length = 40)
    private String iletisimTelefon;

    @Column(length = 500)
    private String adres;

    @Column(name = "cihaz_adi", length = 200)
    private String cihazAdi;

    @Column(name = "cihaz_seri_no", length = 100)
    private String cihazSeriNo;

    @Column(name = "garanti_bitis")
    private LocalDate garantiBitis;

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(name = "randevu_baslangic")
    private LocalDateTime randevuBaslangic;

    @Column(name = "randevu_bitis")
    private LocalDateTime randevuBitis;

    @Column(name = "sla_dakika")
    private Integer slaDakika;

    @Column(name = "sla_hedef")
    private LocalDateTime slaHedef;

    @Column(precision = 19, scale = 2)
    private BigDecimal ucret;

    @Column(columnDefinition = "TEXT")
    private String notlar;

    @Column(name = "cari_id")
    private Long cariId;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (durum == null) durum = "YENI";
        if (oncelik == null) oncelik = "NORMAL";
    }
}
