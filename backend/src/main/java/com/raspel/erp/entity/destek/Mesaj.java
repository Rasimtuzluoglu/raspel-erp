package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mesaj", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mesaj {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "talep_id", nullable = false)
    private Long talepId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 20)
    private String yon;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String icerik;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "gonderen_ad", length = 200)
    private String gonderenAd;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
