package com.raspel.erp.entity.ozelalan;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "form_duzeni", schema = "ozel_alan",
        uniqueConstraints = @UniqueConstraint(name = "uq_ozel_alan_form_duzeni",
                columnNames = {"sirket_id", "varlik_turu"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzelAlanFormDuzeni {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "varlik_turu", nullable = false, length = 40)
    private String varlikTuru;

    @Column(name = "bolumler_json", nullable = false, columnDefinition = "TEXT")
    private String bolumlerJson;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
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
