package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Planlanan/gerceklesen musteri ziyareti. */
@Entity
@Table(name = "crm_ziyaret", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmZiyaret {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "temsilci_id")
    private Long temsilciId;

    /** SAHA | TELEFON | OFIS | ONLINE */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String tur = "OFIS";

    @Column(name = "planlanan_tarih", nullable = false)
    private LocalDateTime planlananTarih;

    @Column(name = "gerceklesen_tarih")
    private LocalDateTime gerceklesenTarih;

    /** PLANLANDI | TAMAMLANDI | IPTAL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "PLANLANDI";

    @Column(columnDefinition = "TEXT")
    private String notlar;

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
        if (tur == null) tur = "OFIS";
        if (durum == null) durum = "PLANLANDI";
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
