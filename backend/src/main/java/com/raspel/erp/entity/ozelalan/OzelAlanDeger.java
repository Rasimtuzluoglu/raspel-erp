package com.raspel.erp.entity.ozelalan;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "deger", schema = "ozel_alan",
        uniqueConstraints = @UniqueConstraint(name = "uq_ozel_alan_deger",
                columnNames = {"alan_id", "kayit_id"}),
        indexes = @Index(name = "idx_ozel_alan_deger_kayit", columnList = "sirket_id, varlik_turu, kayit_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzelAlanDeger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "alan_id", nullable = false)
    private Long alanId;

    @Column(name = "varlik_turu", nullable = false, length = 40)
    private String varlikTuru;

    @Column(name = "kayit_id", nullable = false, length = 80)
    private String kayitId;

    @Column(columnDefinition = "TEXT")
    private String deger;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "guncelleme_kullanici_id")
    private Long guncellemeKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (version == null) version = 0L;
    }
}
