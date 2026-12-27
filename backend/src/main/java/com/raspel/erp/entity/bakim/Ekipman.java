package com.raspel.erp.entity.bakim;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ekipman", schema = "bakim",
        uniqueConstraints = @UniqueConstraint(name = "uq_bakim_ekipman_kodu", columnNames = {"sirket_id", "ekipman_kodu"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ekipman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "ekipman_kodu", nullable = false, length = 40)
    private String ekipmanKodu;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(length = 100)
    private String kategori;

    @Column(length = 100)
    private String marka;

    @Column(length = 100)
    private String model;

    @Column(name = "seri_no", length = 100)
    private String seriNo;

    @Column(name = "demirbas_id")
    private Long demirbasId;

    @Column(length = 200)
    private String lokasyon;

    @Column(name = "sorumlu_kullanici_id")
    private Long sorumluKullaniciId;

    @Column(name = "alis_tarihi")
    private LocalDate alisTarihi;

    @Column(name = "garanti_bitis")
    private LocalDate garantiBitis;

    @Column(name = "periyodik_gun")
    private Integer periyodikGun;

    @Column(name = "son_bakim_tarihi")
    private LocalDate sonBakimTarihi;

    @Column(name = "sonraki_bakim_tarihi")
    private LocalDate sonrakiBakimTarihi;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(columnDefinition = "TEXT")
    private String aciklama;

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
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "AKTIF";
    }
}
