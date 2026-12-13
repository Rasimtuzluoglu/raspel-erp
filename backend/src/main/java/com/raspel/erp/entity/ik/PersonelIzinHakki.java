package com.raspel.erp.entity.ik;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Personelin belirli bir yil icin yillik izin hak edisi ve devreden gun sayisi.
 * Kayit yoksa hak, kideme gore varsayilan olarak hesaplanir (servis).
 */
@Entity
@Table(name = "izin_hakki", schema = "personel",
        uniqueConstraints = @UniqueConstraint(name = "uk_izin_hakki_personel_yil",
                columnNames = {"personel_id", "yil"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PersonelIzinHakki {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id")
    private Long sirketId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(nullable = false)
    private Integer yil;

    @Column(name = "hak_gun", nullable = false, precision = 5, scale = 1)
    private BigDecimal hakGun;

    @Column(name = "devir_gun", nullable = false, precision = 5, scale = 1)
    @Builder.Default
    private BigDecimal devirGun = BigDecimal.ZERO;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (hakGun == null) hakGun = BigDecimal.ZERO;
        if (devirGun == null) devirGun = BigDecimal.ZERO;
    }
}
