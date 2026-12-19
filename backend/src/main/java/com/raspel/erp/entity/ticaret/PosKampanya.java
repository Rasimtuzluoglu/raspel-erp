package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * POS kampanyasi: yuzde/tutar indirimi veya "X al Y ode" mekanigi.
 * Kapsam sepetteki tum urunler, tek urun, kategori veya marka olabilir.
 * Kupon kodu doluysa kampanya yalnizca bu kod girilince uygulanir.
 */
@Entity
@Table(name = "pos_kampanya", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosKampanya {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(length = 500)
    private String aciklama;

    /** YUZDE | TUTAR | AL_X_ODE_Y */
    @Column(nullable = false, length = 20)
    private String tur;

    /** TUM_SEPET | URUN | KATEGORI | MARKA */
    @Column(name = "kapsam_turu", nullable = false, length = 20)
    @Builder.Default
    private String kapsamTuru = "TUM_SEPET";

    /** URUN ise stok id, KATEGORI ise kategori adi, MARKA ise marka. */
    @Column(name = "hedef_deger", length = 300)
    private String hedefDeger;

    @Column(precision = 19, scale = 2)
    private BigDecimal deger;

    @Column(name = "al_adet")
    private Integer alAdet;

    @Column(name = "ode_adet")
    private Integer odeAdet;

    @Column(name = "min_tutar", precision = 19, scale = 2)
    private BigDecimal minTutar;

    @Column(name = "min_adet", precision = 19, scale = 2)
    private BigDecimal minAdet;

    @Column(name = "maksimum_indirim", precision = 19, scale = 2)
    private BigDecimal maksimumIndirim;

    @Column(name = "kupon_kodu", length = 50)
    private String kuponKodu;

    /**
     * Müşteri segmenti hedefi: null/TUM_MUSTERILER, YENI_MUSTERI, SADIK_MUSTERI,
     * BORCLU_MUSTERI, PUANLI_MUSTERI. Seçili cari segmenti uymuyorsa kampanya uygulanmaz.
     */
    @Column(name = "hedef_segment", length = 40)
    private String hedefSegment;

    @Column(nullable = false)
    @Builder.Default
    private Integer oncelik = 100;

    @Column(nullable = false)
    @Builder.Default
    private Boolean birlesebilir = true;

    @Column(name = "gecerli_baslangic")
    private LocalDate gecerliBaslangic;

    @Column(name = "gecerli_bitis")
    private LocalDate gecerliBitis;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (oncelik == null) oncelik = 100;
        if (birlesebilir == null) birlesebilir = true;
        if (kapsamTuru == null || kapsamTuru.isBlank()) kapsamTuru = "TUM_SEPET";
    }
}
