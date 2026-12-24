package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "hata_grubu", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HataGrubu {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) @Builder.Default private Long sirketId = 0L;
    @Column(name = "parmak_izi", nullable = false, length = 80) private String parmakIzi;
    @Column(nullable = false, length = 20) @Builder.Default private String kaynak = "BACKEND";
    @Column(length = 120) private String modul;
    @Column(nullable = false, length = 20) @Builder.Default private String seviye = "ERROR";
    @Column(length = 200) private String tur;
    @Column(length = 1000) private String mesaj;
    @Column(length = 500) private String endpoint;
    @Column(name = "ilk_gorulme", nullable = false) private LocalDateTime ilkGorulme;
    @Column(name = "son_gorulme", nullable = false) private LocalDateTime sonGorulme;
    @Column(name = "tekrar_sayisi", nullable = false) @Builder.Default private Integer tekrarSayisi = 1;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "YENI";
    @Column(name = "atanan_kullanici_id") private Long atananKullaniciId;
    @Column(name = "cozum_notu", length = 1000) private String cozumNotu;
    @Column(name = "son_surum", length = 40) private String sonSurum;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (sirketId == null) sirketId = 0L;
        if (ilkGorulme == null) ilkGorulme = now;
        if (sonGorulme == null) sonGorulme = now;
        if (tekrarSayisi == null) tekrarSayisi = 1;
        if (durum == null) durum = "YENI";
        if (kaynak == null) kaynak = "BACKEND";
        if (seviye == null) seviye = "ERROR";
    }
}
