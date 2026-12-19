package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kullanici_sube", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"kullanici_id", "sube_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KullaniciSube {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kullanici_id", nullable = false)
    private Long kullaniciId;

    @Column(name = "sube_id", nullable = false)
    private Long subeId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    @Builder.Default
    private Boolean varsayilan = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (varsayilan == null) varsayilan = false;
    }
}
