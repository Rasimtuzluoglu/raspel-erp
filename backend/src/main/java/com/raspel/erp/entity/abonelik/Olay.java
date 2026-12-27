package com.raspel.erp.entity.abonelik;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "olay", schema = "abonelik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Olay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "abonelik_id", nullable = false)
    private Long abonelikId;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
