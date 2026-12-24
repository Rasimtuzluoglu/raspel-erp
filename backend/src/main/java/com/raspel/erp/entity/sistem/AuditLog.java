package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(nullable = false, length = 50)
    private String islem;

    @Column(name = "entity_adi", length = 100)
    private String entityAdi;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(columnDefinition = "TEXT")
    private String detay;

    @Column(name = "ip_adresi", length = 50)
    private String ipAdresi;

    @Column(name = "correlation_id", length = 80)
    private String correlationId;

    @Column(name = "oturum_id", length = 100)
    private String oturumId;

    @Column(name = "cihaz_id", length = 100)
    private String cihazId;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "http_path", length = 500)
    private String httpPath;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "sure_ms")
    private Long sureMs;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(length = 20)
    @Builder.Default
    private String kaynak = "API";

    @Column(length = 80)
    private String modul;

    @Column(name = "risk_skoru", nullable = false)
    @Builder.Default
    private Integer riskSkoru = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean basarili = true;

    @Column(name = "uygulama_surumu", length = 40)
    private String uygulamaSurumu;

    @Column(name = "onceki_hash", length = 64)
    private String oncekiHash;

    @Column(name = "kayit_hash", length = 64)
    private String kayitHash;

    @Column(name = "zincir_sira")
    private Long zincirSira;

    @Column(nullable = false)
    private LocalDateTime tarih;

    @PrePersist
    protected void onCreate() {
        if (tarih == null) tarih = LocalDateTime.now();
    }
}