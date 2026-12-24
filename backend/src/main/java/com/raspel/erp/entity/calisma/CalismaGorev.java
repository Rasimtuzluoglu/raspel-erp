package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "gorev", schema = "calisma", indexes = {
        @Index(name = "idx_gorev_sirket_durum", columnList = "sirket_id, durum, son_teslim_tarihi"),
        @Index(name = "idx_gorev_sirket_sorumlu", columnList = "sirket_id, sorumlu_kullanici_id, durum"),
        @Index(name = "idx_gorev_tekrar", columnList = "sirket_id, tekrar_kok, tekrar_tip, tekrar_sonraki_tarih")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalismaGorev {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "departman_id")
    private Long departmanId;

    @Column(name = "proje_id")
    private Long projeId;

    @Column(name = "ust_gorev_id")
    private Long ustGorevId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(length = 4000)
    private String aciklama;

    /** YAPILACAK, DEVAM_EDIYOR, BEKLEMEDE, ONAY_BEKLIYOR, TAMAMLANDI, IPTAL */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "YAPILACAK";

    /** DUSUK, ORTA, YUKSEK, ACIL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "ORTA";

    @Column(name = "ilerleme_yuzde", nullable = false)
    @Builder.Default
    private Integer ilerlemeYuzde = 0;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "baslangic_tarihi")
    private LocalDate baslangicTarihi;

    @Column(name = "son_teslim_tarihi")
    private LocalDate sonTeslimTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDate tamamlanmaTarihi;

    @Column(name = "son_hatirlatma_tarihi")
    private LocalDate sonHatirlatmaTarihi;

    @Column(name = "onay_gerekli", nullable = false)
    @Builder.Default
    private Boolean onayGerekli = false;

    /** YOK, BEKLIYOR, ONAYLANDI, REDDEDILDI */
    @Column(name = "onay_durumu", nullable = false, length = 20)
    @Builder.Default
    private String onayDurumu = "YOK";

    @Column(name = "onaylayan_kullanici_id")
    private Long onaylayanKullaniciId;

    @Column(name = "onay_tarihi")
    private LocalDateTime onayTarihi;

    @Column(name = "red_gerekcesi", length = 500)
    private String redGerekcesi;

    @Column(name = "kaynak_tur", length = 30)
    private String kaynakTur;

    @Column(name = "kaynak_id")
    private Long kaynakId;

    /** DEPARTMAN, KISISEL, SIRKET */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String gorunurluk = "DEPARTMAN";

    @Column(name = "tekrar_kok", nullable = false)
    @Builder.Default
    private Boolean tekrarKok = false;

    @Column(name = "tekrar_kok_id")
    private Long tekrarKokId;

    /** YOK, GUNLUK, HAFTALIK, AYLIK, YILLIK, ISGUNU */
    @Column(name = "tekrar_tip", nullable = false, length = 20)
    @Builder.Default
    private String tekrarTip = "YOK";

    @Column(name = "tekrar_aralik", nullable = false)
    @Builder.Default
    private Integer tekrarAralik = 1;

    @Column(name = "tekrar_hafta_gunleri", length = 30)
    private String tekrarHaftaGunleri;

    @Column(name = "tekrar_bitis_tarihi")
    private LocalDate tekrarBitisTarihi;

    @Column(name = "tekrar_sonraki_tarih")
    private LocalDate tekrarSonrakiTarih;

    @Column(name = "tekrar_sira", nullable = false)
    @Builder.Default
    private Integer tekrarSira = 0;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (guncellemeTarihi == null) guncellemeTarihi = now;
        if (durum == null) durum = "YAPILACAK";
        if (oncelik == null) oncelik = "ORTA";
        if (ilerlemeYuzde == null) ilerlemeYuzde = 0;
        if (onayGerekli == null) onayGerekli = false;
        if (onayDurumu == null) onayDurumu = "YOK";
        if (gorunurluk == null) gorunurluk = "DEPARTMAN";
        if (tekrarKok == null) tekrarKok = false;
        if (tekrarTip == null) tekrarTip = "YOK";
        if (tekrarAralik == null || tekrarAralik < 1) tekrarAralik = 1;
        if (tekrarSira == null) tekrarSira = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
