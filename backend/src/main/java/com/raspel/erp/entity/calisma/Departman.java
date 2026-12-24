package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "departman", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "ad"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Departman {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(length = 40)
    private String kod;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "yonetici_kullanici_id")
    private Long yoneticiKullaniciId;

    @Column(length = 20)
    private String renk;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
    }
}
