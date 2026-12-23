package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** Frizli sayim oturumu: baslangicta beklenen miktarlar snapshot alinir. */
@Entity
@Table(name = "stok_sayim_oturum", schema = "envanter")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokSayimOturum {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "depo_id")
    private Long depoId;

    @Column(length = 200)
    private String baslik;

    /** ACIK | TAMAMLANDI | IPTAL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "baslangic_tarihi", nullable = false)
    private LocalDateTime baslangicTarihi;

    @Column(name = "bitis_tarihi")
    private LocalDateTime bitisTarihi;

    @PrePersist
    protected void onCreate() {
        if (baslangicTarihi == null) baslangicTarihi = LocalDateTime.now();
        if (durum == null) durum = "ACIK";
    }
}
