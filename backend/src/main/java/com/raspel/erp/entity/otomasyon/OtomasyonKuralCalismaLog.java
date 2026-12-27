package com.raspel.erp.entity.otomasyon;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "calisma_log", schema = "otomasyon",
        indexes = @Index(name = "idx_otomasyon_calisma_log_calisma", columnList = "calisma_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtomasyonKuralCalismaLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "calisma_id", nullable = false)
    private Long calismaId;

    @Column(name = "kural_id")
    private Long kuralId;

    @Column(name = "aksiyon_tip", nullable = false, length = 30)
    private String aksiyonTip;

    @Column(length = 120)
    private String hedef;

    @Column(nullable = false)
    @Builder.Default
    private Boolean basarili = true;

    @Column(length = 600)
    private String mesaj;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (basarili == null) basarili = true;
    }
}

