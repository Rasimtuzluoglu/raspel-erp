package com.raspel.erp.entity.kalite;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "kontrol_noktasi", schema = "kalite")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KontrolNoktasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 0;

    @Column(nullable = false, length = 250)
    private String ad;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "kontrol_turu", nullable = false, length = 20)
    @Builder.Default
    private String kontrolTuru = "OLCUM";

    @Column(name = "hedef_deger", length = 100)
    private String hedefDeger;

    @Column(name = "tolerans_min", precision = 19, scale = 4)
    private BigDecimal toleransMin;

    @Column(name = "tolerans_max", precision = 19, scale = 4)
    private BigDecimal toleransMax;

    @Column(length = 20)
    private String birim;

    @Column(nullable = false)
    @Builder.Default
    private Boolean zorunlu = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (kontrolTuru == null) kontrolTuru = "OLCUM";
        if (zorunlu == null) zorunlu = true;
        if (aktif == null) aktif = true;
        if (sira == null) sira = 0;
    }
}
