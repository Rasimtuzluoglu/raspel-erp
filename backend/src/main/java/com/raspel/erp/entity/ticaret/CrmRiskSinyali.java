package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Musteri kayip riski sinyali (gecmis davranisa dayali tahmin). */
@Entity
@Table(name = "crm_risk_sinyali", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmRiskSinyali {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "temsilci_id")
    private Long temsilciId;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String tur = "ALISVERIS_RITMI";

    /** ORTA | YUKSEK */
    @Column(nullable = false, length = 20)
    private String seviye;

    @Column(nullable = false)
    private Integer skor;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String guven = "ORTA";

    @Column(name = "gecikme_orani", precision = 8, scale = 2)
    private BigDecimal gecikmeOrani;

    @Column(name = "gecen_gun")
    private Integer gecenGun;

    @Column(name = "beklenen_aralik_gun", precision = 8, scale = 2)
    private BigDecimal beklenenAralikGun;

    @Column(name = "son_alisveris_tarihi")
    private LocalDate sonAlisverisTarihi;

    @Column(columnDefinition = "TEXT")
    private String gerekceler;

    /** ACIK | GOREVLENDIRILDI | KAPANDI_ALISVERIS | YOKSAYILDI */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "ACIK";

    @Column(name = "tespit_tarihi", nullable = false)
    private LocalDateTime tespitTarihi;

    @Column(name = "kapanis_tarihi")
    private LocalDateTime kapanisTarihi;

    @Column(name = "kapanis_nedeni", length = 300)
    private String kapanisNedeni;

    @Column(name = "gorev_id")
    private Long gorevId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (guncellemeTarihi == null) guncellemeTarihi = now;
        if (tespitTarihi == null) tespitTarihi = now;
        if (tur == null) tur = "ALISVERIS_RITMI";
        if (durum == null) durum = "ACIK";
        if (guven == null) guven = "ORTA";
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
