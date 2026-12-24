package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "yedek_kaydi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YedekKaydi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(nullable = false, length = 30) private String islem;
    @Column(name = "dosya_adi", length = 300) private String dosyaAdi;
    @Column(length = 30) private String tur;
    private Long boyut;
    @Column(length = 64) private String sha256;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BASARILI";
    @Column(name = "baslatici_kullanici_id") private Long baslaticiKullaniciId;
    @Column(name = "baslangic_tarihi", nullable = false) private LocalDateTime baslangicTarihi;
    @Column(name = "bitis_tarihi") private LocalDateTime bitisTarihi;
    @Column(length = 500) private String aciklama;
    @Column(name = "hata_mesaji", length = 1000) private String hataMesaji;

    @PrePersist
    protected void onCreate() {
        if (baslangicTarihi == null) baslangicTarihi = LocalDateTime.now();
        if (durum == null) durum = "BASARILI";
    }
}
