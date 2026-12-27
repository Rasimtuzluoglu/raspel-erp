package com.raspel.erp.entity.performans;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "degerlendirme_puan", schema = "performans",
        uniqueConstraints = @UniqueConstraint(name = "uq_performans_degerlendirme_puan",
                columnNames = {"degerlendirme_id", "kriter_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DegerlendirmePuan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "degerlendirme_id", nullable = false)
    private Long degerlendirmeId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kriter_id", nullable = false)
    private Long kriterId;

    private Integer puan;

    @Column(length = 500)
    private String yorum;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
