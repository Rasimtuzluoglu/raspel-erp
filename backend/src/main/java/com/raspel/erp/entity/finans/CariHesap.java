package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cari Hesap Entity
 * Muhasebede yer alan müşteri veya tedarikçi hesaplarını temsil eder.
 */
@Entity
@Table(name = "cari_hesap", schema = "cari", indexes = {
    @Index(name = "idx_cari_hesap_sirket", columnList = "sirket_id"),
    @Index(name = "idx_cari_hesap_ad", columnList = "ad")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CariHesap {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /** Cari hesap adı */
    @Column(nullable = false, length = 255)
    private String ad;
    
    /** Vergi numarası (T.C. Vergi Numarası veya Vergi Kimlik Numarası) */
    @Column(length = 50)
    private String vergiNumarasi;
    
    /** Telefon numarası */
    @Column(length = 20)
    private String telefon;

    /** E-posta adresi */
    @Column(length = 100)
    private String email;

    /** Fiziksel adres */
    @Column(length = 500)
    private String adres;

    @Column(name = "tur", length = 20)
    private String tur;

    @Column(length = 50)
    private String il;

    @Column(length = 50)
    private String ilce;

    @Column(name = "vergi_dairesi", length = 100)
    private String vergiDairesi;

    @Column(name = "yetkili_kisi", length = 100)
    private String yetkiliKisi;

    @Column(name = "yetkili_telefon", length = 20)
    private String yetkiliTelefon;

    @Column(length = 50)
    private String iban;

    @Column(length = 1000)
    private String notlar;

    /** Virgülle ayrık etiketler (ör. "vip, bayilik"). Faz 2.4. */
    @Column(name = "etiketler", length = 500)
    private String etiketler;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    /** Küçük (thumbnail) görsel adresi; liste/kart görünümleri bunu kullanır. */
    @Column(name = "foto_thumb_url", length = 500)
    private String fotoThumbUrl;

    /** MERSİS numarası */
    @Column(name = "mersis_no", length = 30)
    private String mersisNo;

    /** Ticaret sicil numarası */
    @Column(name = "ticaret_sicil_no", length = 50)
    private String ticaretSicilNo;

    /** Web sitesi adresi */
    @Column(name = "web_sitesi", length = 255)
    private String webSitesi;

    /** KEP (Kayıtlı Elektronik Posta) adresi */
    @Column(name = "kep_adresi", length = 255)
    private String kepAdresi;

    /** e-Fatura mükellefi mi? */
    @Column(name = "e_fatura_mukellefi", nullable = false)
    @Builder.Default
    private Boolean eFaturaMukellefi = false;

    /** e-Arşiv mükellefi mi? */
    @Column(name = "e_arsiv_mukellefi", nullable = false)
    @Builder.Default
    private Boolean eArsivMukellefi = false;

    @Column(nullable = false)
    private Boolean aktif;

    /** Cari çalışma para birimi (TRY/USD/EUR/GBP). Faz 2.9. */
    @Column(name = "para_birimi", length = 3)
    @Builder.Default
    private String paraBirimi = "TRY";

    /** Kredi limiti (TL) */
    @Column(name = "kredi_limiti", precision = 19, scale = 2)
    private BigDecimal krediLimiti;

    /** Ödeme vadesi (gün) */
    @Column(name = "odeme_vadesi")
    private Integer odemeVadesi;

    /** Cari hesabın bakiyesi (negatif = cari bize borçlu, pozitif = biz cariye borçluyuz) */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal bakiye;

    /** POS sadakat puanı (1 puan = 1 TL indirim; her 10 TL net satışta 1 puan). */
    @Column(name = "sadakat_puan", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal sadakatPuan = BigDecimal.ZERO;

    /** Es zamanli bakiye guncellemelerinde kayip guncellemeyi onler. */
    @jakarta.persistence.Version
    private Integer version;
    
    @Column(name = "sirket_id")
    private Long sirketId;

    /** Satis temsilcisi kullanici ID */
    @Column(name = "temsilci_id")
    private Long temsilciId;

    /** Satis temsilcisi adi (denormalize) */
    @Column(name = "temsilci_ad", length = 255)
    private String temsilciAd;

    /** Oluşturma tarihi */
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturmaTarihi;
    
    /** Son güncelleme tarihi */
    @Column(nullable = false)
    private LocalDateTime guncellemeTarihi;
    
    @PrePersist
    protected void onCreate() {
        this.olusturmaTarihi = LocalDateTime.now();
        this.guncellemeTarihi = LocalDateTime.now();
        if (this.bakiye == null) {
            this.bakiye = BigDecimal.ZERO;
        }
        if (this.aktif == null) {
            this.aktif = true;
        }
        if (this.eFaturaMukellefi == null) {
            this.eFaturaMukellefi = false;
        }
        if (this.eArsivMukellefi == null) {
            this.eArsivMukellefi = false;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        this.guncellemeTarihi = LocalDateTime.now();
    }
}