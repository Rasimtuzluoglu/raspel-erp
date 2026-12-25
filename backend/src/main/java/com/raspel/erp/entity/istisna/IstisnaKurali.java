package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Istisna kurali/sablonu: hangi olayin nasil tespit edilecegi, SLA, sorumlu rol ve adim sablonu. */
@Entity
@Table(name = "kural", schema = "istisna",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "kod"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaKurali {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 60)
    private String kod;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, length = 40)
    private String kategori;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "varsayilan_onem", nullable = false, length = 20)
    @Builder.Default
    private String varsayilanOnem = "ORTA";

    /** OLAY (anlik tetik + tarama), PERIYODIK (periyodik tarama) */
    @Column(name = "tespit_tipi", nullable = false, length = 20)
    @Builder.Default
    private String tespitTipi = "PERIYODIK";

    /** Kural bazli SLA (dakika); bos ise onem seviyesi varsayilani kullanilir. */
    @Column(name = "sla_dakika")
    private Integer slaDakika;

    @Column(name = "ilk_sorumlu_rol", length = 40)
    private String ilkSorumluRol;

    @Column(name = "eskalasyon_politikasi_id")
    private Long eskalasyonPolitikasiId;

    @Column(name = "otomatik_kapat", nullable = false)
    @Builder.Default
    private Boolean otomatikKapat = false;

    @Column(name = "tekrar_birlestir", nullable = false)
    @Builder.Default
    private Boolean tekrarBirlestir = true;

    /** Kurala ozgu esikler (JSON): hazirlikSaat, tedarikGun, maxIskontoYuzde vb. */
    @Column(name = "kosul_json", columnDefinition = "TEXT")
    private String kosulJson;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (varsayilanOnem == null) varsayilanOnem = "ORTA";
        if (tespitTipi == null) tespitTipi = "PERIYODIK";
        if (otomatikKapat == null) otomatikKapat = false;
        if (tekrarBirlestir == null) tekrarBirlestir = true;
    }
}
