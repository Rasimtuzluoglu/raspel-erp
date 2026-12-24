package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "risk_uyarisi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskUyarisi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "kural_kodu", nullable = false, length = 80) private String kuralKodu;
    @Column(nullable = false, length = 250) private String baslik;
    @Column(length = 1000) private String aciklama;
    @Column(nullable = false, length = 20) @Builder.Default private String seviye = "ORTA";
    @Column(name = "risk_skoru", nullable = false) @Builder.Default private Integer riskSkoru = 50;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "kaynak_tur", length = 60) private String kaynakTur;
    @Column(name = "kaynak_id", length = 120) private String kaynakId;
    @Column(name = "correlation_id", length = 80) private String correlationId;
    @Column(columnDefinition = "TEXT") private String kanit;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "YENI";
    @Column(name = "atanan_kullanici_id") private Long atananKullaniciId;
    @Column(name = "cozum_notu", length = 1000) private String cozumNotu;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Column(name = "guncelleme_tarihi") private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "YENI";
        if (seviye == null) seviye = "ORTA";
        if (riskSkoru == null) riskSkoru = 50;
    }
}
