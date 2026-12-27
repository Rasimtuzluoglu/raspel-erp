package com.raspel.erp.entity.isealim;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mulakat", schema = "isealim")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mulakat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "basvuru_id", nullable = false)
    private Long basvuruId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "ONLINE";

    @Column(name = "planlanan_tarih", nullable = false)
    private LocalDateTime planlananTarih;

    @Column(name = "sure_dk", nullable = false)
    @Builder.Default
    private Integer sureDk = 60;

    @Column(length = 300)
    private String konum;

    @Column(name = "mulakatci_kullanici_id")
    private Long mulakatciKullaniciId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "PLANLANDI";

    @Column(columnDefinition = "TEXT")
    private String notlar;

    @Column(columnDefinition = "TEXT")
    private String degerlendirme;

    private Integer puan;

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
        if (tur == null) tur = "ONLINE";
        if (durum == null) durum = "PLANLANDI";
        if (sureDk == null) sureDk = 60;
    }
}
