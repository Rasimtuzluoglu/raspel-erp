package com.raspel.erp.entity.ozluk;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "dosya", schema = "ozluk",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_ozluk_dosya_personel", columnNames = {"sirket_id", "personel_id"}),
                @UniqueConstraint(name = "uq_ozluk_dosya_no", columnNames = {"sirket_id", "dosya_no"})
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzlukDosya {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(name = "dosya_no", nullable = false, length = 40)
    private String dosyaNo;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "ise_giris_tarihi")
    private LocalDate iseGirisTarihi;

    @Column(name = "cikis_tarihi")
    private LocalDate cikisTarihi;

    @Column(columnDefinition = "TEXT")
    private String notlar;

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
