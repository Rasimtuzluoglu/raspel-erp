package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "sablon", schema = "pazarlama")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sablon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(nullable = false, length = 10)
    private String tur;

    @Column(length = 250)
    private String konu;

    @Column(columnDefinition = "TEXT")
    private String icerik;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (aktif == null) aktif = true;
    }
}
