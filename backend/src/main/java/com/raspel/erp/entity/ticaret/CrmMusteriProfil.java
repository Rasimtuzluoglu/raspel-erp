package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Musteriyle ilgili CRM profil bilgileri (dogum gunu/ayi, iletisim izni). */
@Entity
@Table(name = "crm_musteri_profil", schema = "ticaret",
        uniqueConstraints = @UniqueConstraint(name = "uq_crm_musteri_profil", columnNames = {"sirket_id", "cari_hesap_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriProfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    /** 1-31; yil saklanmaz (veri minimizasyonu). */
    @Column(name = "dogum_gunu")
    private Integer dogumGunu;

    /** 1-12 */
    @Column(name = "dogum_ayi")
    private Integer dogumAyi;

    @Column(name = "iletisim_izni", nullable = false)
    @Builder.Default
    private Boolean iletisimIzni = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (guncellemeTarihi == null) guncellemeTarihi = now;
        if (iletisimIzni == null) iletisimIzni = false;
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
