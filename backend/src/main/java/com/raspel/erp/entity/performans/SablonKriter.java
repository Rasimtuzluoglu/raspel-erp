package com.raspel.erp.entity.performans;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sablon_kriter", schema = "performans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SablonKriter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sablon_id", nullable = false)
    private Long sablonId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 0;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false)
    @Builder.Default
    private Integer agirlik = 20;

    @Column(name = "hedef_aciklama", length = 500)
    private String hedefAciklama;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (sira == null) sira = 0;
        if (agirlik == null) agirlik = 20;
    }
}
