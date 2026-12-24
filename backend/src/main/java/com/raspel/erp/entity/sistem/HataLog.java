package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Sunucu hatası kaydı. Hata tespiti ve müdahale için saklanır.
 */
@Entity
@Table(name = "hata_log", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HataLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(length = 200)
    private String tur;

    @Column(columnDefinition = "TEXT")
    private String mesaj;

    @Column(length = 500)
    private String endpoint;

    @Column(name = "grup_id")
    private Long grupId;

    @Column(length = 20)
    @Builder.Default
    private String kaynak = "BACKEND";

    @Column(length = 20)
    @Builder.Default
    private String seviye = "ERROR";

    @Column(name = "stack_trace", columnDefinition = "TEXT")
    private String stackTrace;

    @Column(name = "correlation_id", length = 80)
    private String correlationId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(length = 40)
    private String surum;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(length = 500)
    private String path;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
    }
}
