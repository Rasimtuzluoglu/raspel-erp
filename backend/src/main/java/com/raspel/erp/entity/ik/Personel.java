package com.raspel.erp.entity.ik;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "personel", schema = "personel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Personel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String ad;

    @Column(nullable = false, length = 50)
    private String soyad;

    @Column(name = "tc_kimlik", length = 11, unique = true)
    private String tcKimlik;

    @Column(name = "dogum_tarihi")
    private LocalDate dogumTarihi;

    @Column(name = "ise_giris_tarihi")
    private LocalDate iseGirisTarihi;

    @Column(name = "cikis_tarihi")
    private LocalDate cikisTarihi;

    @Column(length = 100)
    private String departman;

    @Column(length = 100)
    private String pozisyon;

    /** Görev/rol: SOFOR | DEPOCU | DIGER (boş ise tanımsız). */
    @Column(length = 20)
    private String rol;

    /** Şoför personelin bağlı olduğu kullanıcı hesabı (teslimat şoför seçimi için). */
    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "sigorta_no", length = 30)
    private String sigortaNo;

    /** SGK meslek kodu (e-Bildirge / işe giriş bildirgesi). */
    @Column(name = "meslek_kodu", length = 20)
    private String meslekKodu;

    /** TAM_ZAMANLI | KISMI_ZAMANLI | BELIRLI_SUREDLI | BELIRSIZ_SUREDLI | DENEME_SUREDLI. */
    @Column(name = "calisma_turu", length = 30)
    private String calismaTuru;

    /** SGK işten ayrılış/çıkış kodu. */
    @Column(name = "cikis_kodu", length = 10)
    private String cikisKodu;

    @Column(length = 30)
    private String uyruk;

    @Column(precision = 19, scale = 2)
    private BigDecimal maas;

    @Column(length = 20)
    private String telefon;

    @Column(length = 100)
    private String email;

    @Column(length = 500)
    private String adres;

    @Column(nullable = false)
    private Boolean aktif;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
    }
}