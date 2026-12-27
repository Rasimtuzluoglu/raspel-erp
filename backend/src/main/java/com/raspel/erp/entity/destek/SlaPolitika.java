package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sla_politika", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SlaPolitika {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(nullable = false, length = 20)
    private String oncelik;

    @Column(name = "ilk_yanit_dakika", nullable = false)
    private Integer ilkYanitDakika;

    @Column(name = "cozum_dakika", nullable = false)
    private Integer cozumDakika;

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
        if (aktif == null) aktif = true;
    }
}
