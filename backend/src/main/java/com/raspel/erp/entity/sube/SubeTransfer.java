package com.raspel.erp.entity.sube;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Çok kalemli şube/depo transferi. Durumlar:
 * TASLAK -> ONAYLANDI -> SEVK_EDILDI (transit) -> KISMI_TESLIM / TESLIM_ALINDI,
 * ayrıca TASLAK/ONAYLANDI iken REDDEDILDI veya IPTAL.
 */
@Entity
@Table(name = "sube_transfer", schema = "sube")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubeTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "transfer_no", nullable = false, length = 50)
    private String transferNo;

    @Column(name = "kaynak_sube_id")
    private Long kaynakSubeId;

    @Column(name = "hedef_sube_id")
    private Long hedefSubeId;

    @Column(name = "kaynak_depo_id", nullable = false)
    private Long kaynakDepoId;

    @Column(name = "hedef_depo_id", nullable = false)
    private Long hedefDepoId;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "onaylayan_kullanici_id")
    private Long onaylayanKullaniciId;

    @Column(name = "sevk_eden_kullanici_id")
    private Long sevkEdenKullaniciId;

    @Column(name = "teslim_alan_kullanici_id")
    private Long teslimAlanKullaniciId;

    @Column(name = "onay_tarihi")
    private LocalDateTime onayTarihi;

    @Column(name = "sevk_tarihi")
    private LocalDateTime sevkTarihi;

    @Column(name = "teslim_tarihi")
    private LocalDateTime teslimTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (guncellemeTarihi == null) guncellemeTarihi = simdi;
        if (durum == null) durum = "TASLAK";
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
