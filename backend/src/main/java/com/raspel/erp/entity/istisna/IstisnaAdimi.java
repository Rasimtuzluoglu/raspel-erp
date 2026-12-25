package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Vaka uzerindeki cozum adimi (kural sablonundan kopyalanir veya manuel eklenir). */
@Entity
@Table(name = "adim", schema = "istisna")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaAdimi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "istisna_id", nullable = false)
    private Long istisnaId;

    @Column(nullable = false)
    private Integer sira;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(length = 1000)
    private String aciklama;

    @Column(nullable = false)
    @Builder.Default
    private Boolean zorunlu = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean tamamlandi = false;

    @Column(name = "tamamlayan_kullanici_id")
    private Long tamamlayanKullaniciId;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Column(name = "not_alani", length = 1000)
    private String notAlani;
}
