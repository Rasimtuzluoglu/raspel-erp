package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_baglanti", schema = "arsiv",
        uniqueConstraints = @UniqueConstraint(columnNames = {"belge_id", "varlik_turu", "varlik_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeBaglanti {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "varlik_turu", nullable = false, length = 40) private String varlikTuru;
    @Column(name = "varlik_id", nullable = false) private Long varlikId;
    @Column(nullable = false, length = 20) @Builder.Default private String kaynak = "MANUEL";
    @Column(name = "guven_skoru") private Integer guvenSkoru;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "ONAYLANDI";
    @Column(length = 300) private String aciklama;
    @Column(name = "olusturan_kullanici_id") private Long olusturanKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (kaynak == null) kaynak = "MANUEL";
        if (durum == null) durum = "ONAYLANDI";
    }
}
