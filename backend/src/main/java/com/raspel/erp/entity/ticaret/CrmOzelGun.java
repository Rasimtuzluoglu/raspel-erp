package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Musteriye ait yillik ozel gun (yil donumu, sozlesme yenileme vb.). */
@Entity
@Table(name = "crm_ozel_gun", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmOzelGun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(nullable = false)
    private Integer ay;

    @Column(nullable = false)
    private Integer gun;

    @Column(name = "hatirlatma_gun_once", nullable = false)
    @Builder.Default
    private Integer hatirlatmaGunOnce = 3;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (hatirlatmaGunOnce == null) hatirlatmaGunOnce = 3;
    }
}
