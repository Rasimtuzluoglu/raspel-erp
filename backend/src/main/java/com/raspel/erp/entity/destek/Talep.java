package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "talep", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Talep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "talep_no", length = 40)
    private String talepNo;

    @Column(nullable = false, length = 300)
    private String konu;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "YENI";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "NORMAL";

    @Column(length = 60)
    private String kategori;

    @Column(length = 500)
    private String etiketler;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String kanal = "WEB";

    @Column(name = "cari_id")
    private Long cariId;

    @Column(name = "kisi_ad", length = 200)
    private String kisiAd;

    @Column(name = "kisi_eposta", length = 255)
    private String kisiEposta;

    @Column(name = "kisi_telefon", length = 50)
    private String kisiTelefon;

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(length = 100)
    private String ekip;

    @Column(name = "sla_politika_id")
    private Long slaPolitikaId;

    @Column(name = "ilk_yanit_hedef")
    private LocalDateTime ilkYanitHedef;

    @Column(name = "cozum_hedef")
    private LocalDateTime cozumHedef;

    @Column(name = "ilk_yanit_tarihi")
    private LocalDateTime ilkYanitTarihi;

    @Column(name = "cozulme_tarihi")
    private LocalDateTime cozulmeTarihi;

    @Column(name = "son_mesaj_tarihi")
    private LocalDateTime sonMesajTarihi;

    @Column(name = "memnuniyet_puani")
    private Integer memnuniyetPuani;

    @Column(name = "portal_token", unique = true, length = 100)
    private String portalToken;

    @Column(name = "ilk_yanit_gecikme_bildirildi", nullable = false)
    @Builder.Default
    private Boolean ilkYanitGecikmeBildirildi = false;

    @Column(name = "cozum_gecikme_bildirildi", nullable = false)
    @Builder.Default
    private Boolean cozumGecikmeBildirildi = false;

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
        if (durum == null) durum = "YENI";
        if (oncelik == null) oncelik = "NORMAL";
        if (kanal == null) kanal = "WEB";
        if (ilkYanitGecikmeBildirildi == null) ilkYanitGecikmeBildirildi = false;
        if (cozumGecikmeBildirildi == null) cozumGecikmeBildirildi = false;
    }
}
