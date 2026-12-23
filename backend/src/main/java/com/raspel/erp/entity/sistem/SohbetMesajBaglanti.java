package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Bir sohbet mesajindan turetilen ajanda gorevi/hatirlaticisi baglantisi.
 * Hedef kayit AjandaGorev veya AjandaHatirlatici'dir; durum canli olarak
 * hedef kayittan okunur.
 */
@Entity
@Table(name = "sohbet_mesaj_baglanti", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetMesajBaglanti {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "oda_id")
    private Long odaId;

    @Column(name = "mesaj_id", nullable = false)
    private Long mesajId;

    /** GOREV | HATIRLATICI */
    @Column(nullable = false, length = 20)
    private String tur;

    @Column(name = "hedef_id", nullable = false)
    private Long hedefId;

    @Column(name = "olusturan_kullanici_id", nullable = false)
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private Instant olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = Instant.now();
    }
}
