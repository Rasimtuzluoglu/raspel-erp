package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "cihaz", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cihaz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "cihaz_kimlik", nullable = false, length = 120) private String cihazKimlik;
    @Column(length = 200) private String ad;
    @Column(length = 40) private String platform;
    @Column(length = 80) private String tarayici;
    @Column(name = "isletim_sistemi", length = 80) private String isletimSistemi;
    @Column(name = "user_agent", length = 500) private String userAgent;
    @Column(name = "ilk_gorulme", nullable = false) private LocalDateTime ilkGorulme;
    @Column(name = "son_gorulme", nullable = false) private LocalDateTime sonGorulme;
    @Column(name = "son_ip", length = 64) private String sonIp;
    @Column(nullable = false) @Builder.Default private Boolean guvenilir = false;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "AKTIF";
    @Column(name = "engelleme_nedeni", length = 300) private String engellemeNedeni;
    @Column(name = "engelleyen_kullanici_id") private Long engelleyenKullaniciId;
    @Column(name = "engelleme_tarihi") private LocalDateTime engellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (ilkGorulme == null) ilkGorulme = now;
        if (sonGorulme == null) sonGorulme = now;
        if (guvenilir == null) guvenilir = false;
        if (durum == null) durum = "AKTIF";
    }
}
