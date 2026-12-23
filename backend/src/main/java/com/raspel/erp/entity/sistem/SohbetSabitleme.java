package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Oda ici sabitlenmis mesaj. Bir kanalda en fazla 10 sabit mesaj tutulur.
 */
@Entity
@Table(name = "sohbet_sabitleme", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(name = "uq_sohbet_sabitleme_oda_mesaj",
                columnNames = {"oda_id", "mesaj_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetSabitleme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "oda_id", nullable = false)
    private Long odaId;

    @Column(name = "mesaj_id", nullable = false)
    private Long mesajId;

    @Column(name = "sabitleyen_kullanici_id", nullable = false)
    private Long sabitleyenKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private Instant olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = Instant.now();
    }
}
