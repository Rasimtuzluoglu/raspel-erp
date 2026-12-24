package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "surum_gecmisi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SurumGecmisi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40) private String surum;
    @Column(name = "commit_sha", length = 80) private String commitSha;
    @Column(name = "yayin_tarihi", nullable = false) private LocalDateTime yayinTarihi;
    @Column(length = 40) private String ortam;
    @Column(name = "dagitim_turu", length = 40) private String dagitimTuru;
    @Column(length = 120) private String uygulayan;
    @Column(columnDefinition = "TEXT") private String migrationlar;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BASARILI";
    @Column(name = "saglik_kontrolu", length = 30) private String saglikKontrolu;
    @Column(length = 1000) private String notlar;

    @PrePersist
    protected void onCreate() {
        if (yayinTarihi == null) yayinTarihi = LocalDateTime.now();
        if (durum == null) durum = "BASARILI";
    }
}
