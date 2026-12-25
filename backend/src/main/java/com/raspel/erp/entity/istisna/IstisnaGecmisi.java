package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Vaka zaman cizelgesi kaydi (olusturma, atama, durum, adim, eskalasyon, yorum...). */
@Entity
@Table(name = "gecmis", schema = "istisna")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaGecmisi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "istisna_id", nullable = false)
    private Long istisnaId;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(nullable = false, length = 40)
    private String islem;

    @Column(length = 2000)
    private String aciklama;

    @Column(name = "eski_deger", columnDefinition = "TEXT")
    private String eskiDeger;

    @Column(name = "yeni_deger", columnDefinition = "TEXT")
    private String yeniDeger;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
