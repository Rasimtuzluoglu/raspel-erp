package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Tenant bazli eskalasyon politikasi (ornek: Standart). */
@Entity
@Table(name = "eskalasyon_politikasi", schema = "istisna",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "ad"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaEskalasyonPolitikasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false)
    @Builder.Default
    private Boolean varsayilan = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (varsayilan == null) varsayilan = false;
        if (aktif == null) aktif = true;
    }
}
