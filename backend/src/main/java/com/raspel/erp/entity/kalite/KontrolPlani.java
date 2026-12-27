package com.raspel.erp.entity.kalite;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kontrol_plani", schema = "kalite",
        uniqueConstraints = @UniqueConstraint(name = "uq_kalite_kontrol_plani_no", columnNames = {"sirket_id", "plan_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KontrolPlani {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "plan_no", nullable = false, length = 40)
    private String planNo;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "urun_id")
    private Long urunId;

    @Column(name = "recete_id")
    private Long receteId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "AKTIF";

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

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
        if (durum == null) durum = "AKTIF";
    }
}
