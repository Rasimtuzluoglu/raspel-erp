package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Gecelik hesaplanan musteri metrik snapshot'i. */
@Entity
@Table(name = "crm_musteri_metrik", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriMetrik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "temsilci_id")
    private Long temsilciId;

    @Column(name = "son_alisveris_tarihi")
    private LocalDate sonAlisverisTarihi;

    @Column(name = "gecen_gun")
    private Integer gecenGun;

    @Column(name = "fatura_sayisi", nullable = false)
    @Builder.Default
    private Integer faturaSayisi = 0;

    @Column(name = "alisveris_sayisi", nullable = false)
    @Builder.Default
    private Integer alisverisSayisi = 0;

    @Column(name = "toplam_ciro", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplamCiro = BigDecimal.ZERO;

    @Column(name = "toplam_maliyet", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal toplamMaliyet = BigDecimal.ZERO;

    @Column(name = "brut_kar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal brutKar = BigDecimal.ZERO;

    @Column(name = "kar_marji_yuzde", precision = 8, scale = 2)
    private BigDecimal karMarjiYuzde;

    @Column(name = "maliyet_verisi_tam", nullable = false)
    @Builder.Default
    private Boolean maliyetVerisiTam = false;

    @Column(name = "ortalama_siparis_tutari", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal ortalamaSiparisTutari = BigDecimal.ZERO;

    @Column(name = "medyan_siparis_tutari", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal medyanSiparisTutari = BigDecimal.ZERO;

    @Column(name = "ortalama_alisveris_araligi_gun", precision = 8, scale = 2)
    private BigDecimal ortalamaAlisverisAraligiGun;

    @Column(name = "aralik_degiskenligi_yuzde", precision = 8, scale = 2)
    private BigDecimal aralikDegiskenligiYuzde;

    @Column(name = "aylik_siparis_sikligi", precision = 8, scale = 2)
    private BigDecimal aylikSiparisSikligi;

    @Column(name = "son90_siparis_sayisi", nullable = false)
    @Builder.Default
    private Integer son90SiparisSayisi = 0;

    @Column(name = "onceki90_siparis_sayisi", nullable = false)
    @Builder.Default
    private Integer onceki90SiparisSayisi = 0;

    @Column(name = "siparis_trend_yuzde", precision = 8, scale = 2)
    private BigDecimal siparisTrendYuzde;

    @Column(name = "ltv_gerceklesen", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal ltvGerceklesen = BigDecimal.ZERO;

    @Column(name = "ltv_tahmini_12ay", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal ltvTahmini12Ay = BigDecimal.ZERO;

    @Column(name = "risk_seviyesi", nullable = false, length = 20)
    @Builder.Default
    private String riskSeviyesi = "DUSUK";

    @Column(name = "risk_skoru", nullable = false)
    @Builder.Default
    private Integer riskSkoru = 0;

    @Column(name = "risk_guveni", nullable = false, length = 20)
    @Builder.Default
    private String riskGuveni = "DUSUK";

    @Column(name = "risk_gerekceleri", columnDefinition = "TEXT")
    private String riskGerekceleri;

    @Column(name = "gecikme_orani", precision = 8, scale = 2)
    private BigDecimal gecikmeOrani;

    @Column(name = "beklenen_aralik_gun", precision = 8, scale = 2)
    private BigDecimal beklenenAralikGun;

    @Column(name = "aktif_risk_sinyali_id")
    private Long aktifRiskSinyaliId;

    @Column(name = "acik_risk_gorevi_var", nullable = false)
    @Builder.Default
    private Boolean acikRiskGoreviVar = false;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String segment = "GELISMEDE";

    @Column(name = "segment_gerekce", columnDefinition = "TEXT")
    private String segmentGerekce;

    @Column(precision = 19, scale = 2)
    private BigDecimal bakiye;

    @Column(name = "kredi_limiti", precision = 19, scale = 2)
    private BigDecimal krediLimiti;

    @Column(name = "hesaplama_tarihi", nullable = false)
    private LocalDateTime hesaplamaTarihi;

    @PrePersist
    protected void onCreate() {
        if (hesaplamaTarihi == null) hesaplamaTarihi = LocalDateTime.now();
    }
}
