package com.raspel.erp.entity.bakim;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ariza", schema = "bakim")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ariza {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "ekipman_id", nullable = false)
    private Long ekipmanId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String oncelik = "NORMAL";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(length = 200)
    private String bildiren;

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(name = "bakim_emri_id")
    private Long bakimEmriId;

    @Column(name = "baslangic_tarihi", nullable = false)
    private LocalDateTime baslangicTarihi;

    @Column(name = "cozum_tarihi")
    private LocalDateTime cozumTarihi;

    @Column(columnDefinition = "TEXT")
    private String cozum;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (baslangicTarihi == null) baslangicTarihi = now;
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        if (oncelik == null) oncelik = "NORMAL";
        if (durum == null) durum = "ACIK";
    }
}
