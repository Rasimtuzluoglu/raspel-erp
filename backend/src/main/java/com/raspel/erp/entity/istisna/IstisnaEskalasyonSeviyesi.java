package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

/**
 * Politika seviyesi: hangi tetikte, kime, hangi kanaldan bildirim gidilecegi.
 * tetikTipi: SURE_YUZDE | GECIKME_DAKIKA | SAHIPSIZ_YUZDE
 * hedefTip: SORUMLU | SORUMLU_VE_ADMIN | SORUMLU_ROL | ROL | KULLANICI | ADMIN
 * bildirimKanali: UYGULAMA | EPOSTA | PUSH | TUMU
 */
@Entity
@Table(name = "eskalasyon_seviyesi", schema = "istisna",
        uniqueConstraints = @UniqueConstraint(columnNames = {"politika_id", "seviye"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaEskalasyonSeviyesi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "politika_id", nullable = false)
    private Long politikaId;

    @Column(nullable = false)
    private Integer seviye;

    @Column(name = "tetik_tipi", nullable = false, length = 30)
    private String tetikTipi;

    @Column(name = "tetik_deger", nullable = false)
    private Integer tetikDeger;

    @Column(name = "hedef_tip", nullable = false, length = 30)
    private String hedefTip;

    @Column(name = "hedef_kullanici_id")
    private Long hedefKullaniciId;

    @Column(name = "hedef_rol", length = 40)
    private String hedefRol;

    @Column(name = "onem_yukselt", nullable = false)
    @Builder.Default
    private Boolean onemYukselt = false;

    @Column(name = "bildirim_kanali", nullable = false, length = 20)
    @Builder.Default
    private String bildirimKanali = "UYGULAMA";

    @Column(length = 500)
    private String aciklama;
}
