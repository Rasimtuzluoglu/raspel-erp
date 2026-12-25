package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Istisna vakasi (case). Acik vakalar `acikAnahtar` uzerinden tekillestirilir;
 * kapaninca `acikAnahtar` bosaltilir, boylece ayni sorun tekrar edince yeni
 * vaka acilabilir.
 */
@Entity
@Table(name = "kayit", schema = "istisna")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaKaydi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "vaka_no", length = 40)
    private String vakaNo;

    @Column(name = "kural_id")
    private Long kuralId;

    @Column(name = "kural_kodu", length = 60)
    private String kuralKodu;

    @Column(nullable = false, length = 40)
    private String kategori;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String onem = "ORTA";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    /** OTOMATIK | MANUEL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String kaynak = "OTOMATIK";

    @Column(name = "kaynak_turu", length = 50)
    private String kaynakTuru;

    @Column(name = "kaynak_id")
    private Long kaynakId;

    @Column(name = "kaynak_no", length = 120)
    private String kaynakNo;

    @Column(name = "olay_anahtari", length = 220)
    private String olayAnahtari;

    @Column(name = "acik_anahtar", length = 220)
    private String acikAnahtar;

    @Column(name = "correlation_id", length = 80)
    private String correlationId;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "sorumlu_rol", length = 40)
    private String sorumluRol;

    @Column(name = "atayan_kullanici_id")
    private Long atayanKullaniciId;

    @Column(name = "atanma_tarihi")
    private LocalDateTime atanmaTarihi;

    @Column(name = "sla_dakika")
    private Integer slaDakika;

    @Column(name = "son_tarih")
    private LocalDateTime sonTarih;

    @Column(name = "sla_uyari_tarihi")
    private LocalDateTime slaUyariTarihi;

    @Column(name = "ilk_yanit_tarihi")
    private LocalDateTime ilkYanitTarihi;

    @Column(name = "cozum_tarihi")
    private LocalDateTime cozumTarihi;

    @Column(name = "cozumleyen_kullanici_id")
    private Long cozumleyenKullaniciId;

    @Column(name = "cozum_aciklamasi", columnDefinition = "TEXT")
    private String cozumAciklamasi;

    @Column(name = "kapanis_tarihi")
    private LocalDateTime kapanisTarihi;

    @Column(name = "kapanis_nedeni", length = 1000)
    private String kapanisNedeni;

    @Column(name = "bekleme_nedeni", length = 500)
    private String beklemeNedeni;

    @Column(name = "ilk_tespit", nullable = false)
    private LocalDateTime ilkTespit;

    @Column(name = "son_tespit", nullable = false)
    private LocalDateTime sonTespit;

    @Column(name = "tekrar_sayisi", nullable = false)
    @Builder.Default
    private Integer tekrarSayisi = 1;

    @Column(name = "son_eskalasyon_seviyesi", nullable = false)
    @Builder.Default
    private Integer sonEskalasyonSeviyesi = 0;

    @Column(name = "son_eskalasyon_tarihi")
    private LocalDateTime sonEskalasyonTarihi;

    @Column(name = "kaynak_duzeldi", nullable = false)
    @Builder.Default
    private Boolean kaynakDuzeldi = false;

    @Column(name = "kanit_json", columnDefinition = "TEXT")
    private String kanitJson;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (ilkTespit == null) ilkTespit = simdi;
        if (sonTespit == null) sonTespit = simdi;
        if (durum == null) durum = "ACIK";
        if (onem == null) onem = "ORTA";
        if (kaynak == null) kaynak = "OTOMATIK";
        if (tekrarSayisi == null) tekrarSayisi = 1;
        if (sonEskalasyonSeviyesi == null) sonEskalasyonSeviyesi = 0;
        if (kaynakDuzeldi == null) kaynakDuzeldi = false;
    }
}
