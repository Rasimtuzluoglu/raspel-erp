package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otomasyon", schema = "pazarlama")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Otomasyon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(nullable = false, length = 30)
    private String tetikleyici;

    @Column(nullable = false, length = 10)
    private String kanal;

    @Column(name = "sablon_id")
    private Long sablonId;

    @Column(name = "gecikme_saat")
    @Builder.Default
    private Integer gecikmeSaat = 0;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (aktif == null) aktif = true;
        if (gecikmeSaat == null) gecikmeSaat = 0;
    }
}
