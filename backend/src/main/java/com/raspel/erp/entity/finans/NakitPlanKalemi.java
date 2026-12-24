package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "nakit_plan_kalemi", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class NakitPlanKalemi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(nullable = false, length = 10) private String tur; // GELIR | GIDER
    @Column(length = 100) private String kategori;
    @Column(nullable = false, length = 500) private String aciklama;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal tutar;
    @Column(nullable = false) private LocalDate tarih;
    @Column(nullable = false, length = 20) @Builder.Default private String tekrar = "TEK";
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;
    @Column(name = "olusturan_kullanici_id") private Long olusturanKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tekrar == null) tekrar = "TEK";
        if (aktif == null) aktif = true;
    }
}
