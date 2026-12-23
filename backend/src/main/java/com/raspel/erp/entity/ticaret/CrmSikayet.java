package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Musteri sikayet kaydi. */
@Entity
@Table(name = "crm_sikayet", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmSikayet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(nullable = false, length = 200)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(length = 50)
    private String kategori;

    /** DUSUK | ORTA | YUKSEK | KRITIK */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "ORTA";

    /** ACIK | INCELENIYOR | COZULDU | KAPANDI */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(length = 30)
    private String kaynak;

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(name = "cozum_notu", columnDefinition = "TEXT")
    private String cozumNotu;

    @Column(name = "fatura_id")
    private Long faturaId;

    @Column(name = "siparis_id")
    private Long siparisId;

    @Column(name = "acilis_tarihi", nullable = false)
    private LocalDateTime acilisTarihi;

    @Column(name = "cozum_tarihi")
    private LocalDateTime cozumTarihi;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (guncellemeTarihi == null) guncellemeTarihi = now;
        if (acilisTarihi == null) acilisTarihi = now;
        if (oncelik == null) oncelik = "ORTA";
        if (durum == null) durum = "ACIK";
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
