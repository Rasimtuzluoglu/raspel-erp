package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** AI sorgu/yanıt kullanım ve tahmini maliyet kaydı (bütçe kontrolü ve izleme). */
@Entity
@Table(name = "ai_kullanim", schema = "sistem", indexes = {
        @Index(name = "idx_ai_kullanim_sirket_tarih", columnList = "sirket_id, olusturma_tarihi")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiKullanim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    /** SORGU | DASHBOARD_OZET | NAKIT_AKISI_SENARYO | OCR */
    @Column(nullable = false, length = 30)
    private String tur;

    @Column(length = 80)
    private String model;

    @Column(name = "token_tahmini", nullable = false)
    @Builder.Default
    private Integer tokenTahmini = 0;

    @Column(name = "maliyet_tahmini", nullable = false, precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal maliyetTahmini = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Boolean basarili = true;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tokenTahmini == null) tokenTahmini = 0;
        if (maliyetTahmini == null) maliyetTahmini = BigDecimal.ZERO;
        if (basarili == null) basarili = true;
    }
}
