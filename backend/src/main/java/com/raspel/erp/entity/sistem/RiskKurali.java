package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "risk_kurali", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "kod"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskKurali {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(nullable = false, length = 80) private String kod;
    @Column(nullable = false, length = 200) private String ad;
    @Column(length = 500) private String aciklama;
    @Column(nullable = false, length = 20) @Builder.Default private String seviye = "ORTA";
    @Column(name = "esik_sayi") private Integer esikSayi;
    @Column(name = "esik_tutar", precision = 19, scale = 2) private BigDecimal esikTutar;
    @Column(name = "pencere_dakika", nullable = false) @Builder.Default private Integer pencereDakika = 15;
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (pencereDakika == null) pencereDakika = 15;
        if (seviye == null) seviye = "ORTA";
    }
}
