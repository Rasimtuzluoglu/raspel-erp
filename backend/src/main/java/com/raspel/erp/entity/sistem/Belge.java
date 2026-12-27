package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "belge", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Belge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_adi", nullable = false, length = 50)
    private String entityAdi;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "dosya_adi", nullable = false, length = 255)
    private String dosyaAdi;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "arsiv_no", length = 40)
    private String arsivNo;

    /** Belgenin kaynagi: MANUEL (normal yukleme) veya EPOSTA (e-posta eki). */
    @Column(length = 20)
    @Builder.Default
    private String kaynak = "MANUEL";

    @Column(name = "eposta_gonderen", length = 255)
    private String epostaGonderen;

    @Column(name = "eposta_konu", length = 500)
    private String epostaKonu;

    @Column(length = 30)
    @Builder.Default
    private String tur = "DIGER";

    @Column(length = 30)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "klasor_id")
    private Long klasorId;

    @Column(length = 2000)
    private String aciklama;

    @Column(name = "dahili_not", length = 4000)
    private String dahiliNot;

    @Column(name = "mime_tipi", length = 150)
    private String mimeTipi;

    private Long boyut;

    @Column(length = 64)
    private String sha256;

    @Column(name = "guncel_surum_id")
    private Long guncelSurumId;

    @Column(name = "onay_gerekli", nullable = false)
    @Builder.Default
    private Boolean onayGerekli = false;

    @Column(name = "onay_durumu", nullable = false, length = 20)
    @Builder.Default
    private String onayDurumu = "YOK";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String gizlilik = "NORMAL";

    @Column(name = "son_kullanma_tarihi")
    private LocalDate sonKullanmaTarihi;

    @Column(name = "sozlesme_baslangic")
    private LocalDate sozlesmeBaslangic;

    @Column(name = "sozlesme_bitis")
    private LocalDate sozlesmeBitis;

    @Column(name = "hatirlatma_gunleri", length = 60)
    @Builder.Default
    private String hatirlatmaGunleri = "30,15,7,1";

    @Column(name = "hatirlatma_aktif", nullable = false)
    @Builder.Default
    private Boolean hatirlatmaAktif = true;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "sorumlu_departman_id")
    private Long sorumluDepartmanId;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "guncelleyen_kullanici_id")
    private Long guncelleyenKullaniciId;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Column(nullable = false)
    @Builder.Default
    private Boolean arsivlendi = false;

    @Column(name = "arsivlenme_tarihi")
    private LocalDateTime arsivlenmeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (kaynak == null) kaynak = "MANUEL";
        if (tur == null) tur = "DIGER";
        if (durum == null) durum = "AKTIF";
        if (onayGerekli == null) onayGerekli = false;
        if (onayDurumu == null) onayDurumu = "YOK";
        if (gizlilik == null) gizlilik = "NORMAL";
        if (hatirlatmaAktif == null) hatirlatmaAktif = true;
        if (arsivlendi == null) arsivlendi = false;
    }
}
