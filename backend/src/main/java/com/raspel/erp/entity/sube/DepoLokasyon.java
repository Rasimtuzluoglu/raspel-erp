package com.raspel.erp.entity.sube;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** Depo icindeki raf/koridor/bolme lokasyonu. */
@Entity
@Table(name = "depo_lokasyon", schema = "sube",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "depo_id", "kod"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DepoLokasyon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "depo_id", nullable = false)
    private Long depoId;

    @Column(nullable = false, length = 50)
    private String kod;

    @Column(length = 150)
    private String ad;

    @Column(length = 50)
    private String koridor;

    @Column(length = 50)
    private String raf;

    @Column(length = 50)
    private String bolum;

    @Column(length = 100)
    private String barkod;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
    }
}
