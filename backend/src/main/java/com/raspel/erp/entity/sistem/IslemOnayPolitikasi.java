package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "islem_onay_politikasi", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "islem_kodu"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IslemOnayPolitikasi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "islem_kodu", nullable = false, length = 80) private String islemKodu;
    @Column(nullable = false, length = 200) private String ad;
    @Column(length = 500) private String aciklama;
    @Column(length = 80) private String modul;
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;
    @Column(name = "gereken_onay", nullable = false) @Builder.Default private Integer gerekenOnay = 1;
    @Column(name = "onaylayici_roller", length = 300) private String onaylayiciRoller;
    @Column(name = "gecerlilik_dakika", nullable = false) @Builder.Default private Integer gecerlilikDakika = 120;
    @Column(name = "uygulama_modu", nullable = false, length = 20) @Builder.Default private String uygulamaModu = "BLOK";
    @Column(name = "olusturan_kullanici_id") private Long olusturanKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (gerekenOnay == null || gerekenOnay < 1) gerekenOnay = 1;
        if (gecerlilikDakika == null || gecerlilikDakika < 1) gecerlilikDakika = 120;
        if (uygulamaModu == null) uygulamaModu = "BLOK";
    }
}
