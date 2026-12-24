package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "banka_ekstre_satiri", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BankaEkstreSatiri {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "ekstre_id", nullable = false) private Long ekstreId;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "banka_id", nullable = false) private Long bankaId;
    @Column(nullable = false) private LocalDate tarih;
    @Column(name = "valor_tarihi") private LocalDate valorTarihi;
    @Column(length = 500) private String aciklama;
    @Column(nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal borc = BigDecimal.ZERO;
    @Column(nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal alacak = BigDecimal.ZERO;
    @Column(precision = 19, scale = 2) private BigDecimal bakiye;
    @Column(length = 100) private String referans;
    @Column(name = "banka_hareketi_id") private Long bankaHareketiId;
    @Column(name = "eslesme_durumu", nullable = false, length = 20) @Builder.Default private String eslesmeDurumu = "ESLESMEDI";
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (borc == null) borc = BigDecimal.ZERO;
        if (alacak == null) alacak = BigDecimal.ZERO;
        if (eslesmeDurumu == null) eslesmeDurumu = "ESLESMEDI";
    }
}
