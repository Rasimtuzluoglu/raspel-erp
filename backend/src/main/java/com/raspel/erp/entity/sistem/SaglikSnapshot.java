package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "saglik_snapshot", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaglikSnapshot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(name = "cpu_yuzde", precision = 6, scale = 2) private BigDecimal cpuYuzde;
    @Column(name = "sistem_cpu", precision = 6, scale = 2) private BigDecimal sistemCpu;
    @Column(name = "load_ortalama", precision = 10, scale = 2) private BigDecimal loadOrtalama;
    @Column(name = "heap_kullanilan") private Long heapKullanilan;
    @Column(name = "heap_max") private Long heapMax;
    @Column(name = "ram_kullanilan") private Long ramKullanilan;
    @Column(name = "ram_toplam") private Long ramToplam;
    @Column(name = "disk_kullanilan") private Long diskKullanilan;
    @Column(name = "disk_toplam") private Long diskToplam;
    @Column(name = "db_durum", length = 20) private String dbDurum;
    @Column(name = "db_pool_aktif") private Integer dbPoolAktif;
    @Column(name = "db_pool_bos") private Integer dbPoolBos;
    @Column(name = "db_pool_bekleyen") private Integer dbPoolBekleyen;
    @Column(name = "redis_durum", length = 20) private String redisDurum;
    @Column(name = "rabbit_durum", length = 20) private String rabbitDurum;
    @Column(name = "hata_orani", precision = 6, scale = 2) private BigDecimal hataOrani;
    @Column(name = "aktif_oturum") private Integer aktifOturum;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "UP";
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "UP";
    }
}
