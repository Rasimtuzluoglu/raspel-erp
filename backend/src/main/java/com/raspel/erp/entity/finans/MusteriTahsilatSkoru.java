package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "musteri_tahsilat_skoru", schema = "finans",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "cari_id"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class MusteriTahsilatSkoru {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "cari_id", nullable = false) private Long cariId;
    @Column(nullable = false) private Integer skor;
    @Column(name = "risk_sinifi", nullable = false, length = 20) private String riskSinifi;
    @Column(name = "tahsilat_olasiligi", nullable = false, precision = 8, scale = 4) private BigDecimal tahsilatOlasiligi;
    @Column(name = "ortalama_gecikme_gun", nullable = false, precision = 10, scale = 2) @Builder.Default private BigDecimal ortalamaGecikmeGun = BigDecimal.ZERO;
    @Column(name = "acik_alacak", nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal acikAlacak = BigDecimal.ZERO;
    @Column(name = "vadesi_gecmis_alacak", nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal vadesiGecmisAlacak = BigDecimal.ZERO;
    @Column(name = "fatura_sayisi", nullable = false) @Builder.Default private Integer faturaSayisi = 0;
    @Column(name = "odemeli_fatura_sayisi", nullable = false) @Builder.Default private Integer odemeliFaturaSayisi = 0;
    @Column(name = "hesaplama_tarihi", nullable = false) private LocalDateTime hesaplamaTarihi;
    @PrePersist protected void onCreate() { if (hesaplamaTarihi == null) hesaplamaTarihi = LocalDateTime.now(); }
}
