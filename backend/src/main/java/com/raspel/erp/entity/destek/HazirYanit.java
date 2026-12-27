package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "hazir_yanit", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HazirYanit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String baslik;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String icerik;

    @Column(length = 60)
    private String kategori;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
