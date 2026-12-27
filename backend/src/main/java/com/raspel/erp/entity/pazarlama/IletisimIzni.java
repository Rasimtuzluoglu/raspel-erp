package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "iletisim_izni", schema = "pazarlama",
        uniqueConstraints = @UniqueConstraint(name = "uq_iletisim_izni", columnNames = {"sirket_id", "cari_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IletisimIzni {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(nullable = false)
    @Builder.Default
    private Boolean onay = false;

    @Column(name = "iys_onayi", nullable = false)
    @Builder.Default
    private Boolean iysOnayi = false;

    @Column(name = "abonelikten_cikti", nullable = false)
    @Builder.Default
    private Boolean aboneliktenCikti = false;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    @PreUpdate
    protected void onGuncelle() {
        guncellemeTarihi = LocalDateTime.now();
        if (onay == null) onay = false;
        if (iysOnayi == null) iysOnayi = false;
        if (aboneliktenCikti == null) aboneliktenCikti = false;
    }
}
