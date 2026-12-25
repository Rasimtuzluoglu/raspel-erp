package com.raspel.erp.entity.istisna;

import jakarta.persistence.*;
import lombok.*;

/** Kural sablonundaki cozum adimi. Vaka acilirken kopyalanir. */
@Entity
@Table(name = "kural_adimi", schema = "istisna")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IstisnaKuralAdimi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kural_id", nullable = false)
    private Long kuralId;

    @Column(nullable = false)
    private Integer sira;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(length = 1000)
    private String aciklama;

    @Column(nullable = false)
    @Builder.Default
    private Boolean zorunlu = false;
}
