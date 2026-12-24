package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "erisim_kaydi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErisimKaydi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "oturum_id", length = 100) private String oturumId;
    @Column(name = "cihaz_id", length = 120) private String cihazId;
    @Column(length = 64) private String ip;
    @Column(name = "http_method", length = 10) private String httpMethod;
    @Column(length = 500) private String path;
    @Column(name = "durum_kodu") private Integer durumKodu;
    @Column(name = "sure_ms") private Long sureMs;
    @Column(name = "user_agent", length = 500) private String userAgent;
    @Column(name = "correlation_id", length = 80) private String correlationId;
    @Column(nullable = false) private LocalDateTime tarih;

    @PrePersist
    protected void onCreate() {
        if (tarih == null) tarih = LocalDateTime.now();
    }
}
