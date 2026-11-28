package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Bir anomali bulgusunun sorumlu kullaniciya atanmasi. */
@Entity
@Table(name = "anomali_atama", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "anahtar"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliAtama {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 64)
    private String anahtar;

    @Column(name = "sorumlu_id", nullable = false)
    private Long sorumluId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = now;
        guncellemeTarihi = now;
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
