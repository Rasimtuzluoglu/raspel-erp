package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_yorum", schema = "calisma")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevYorum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(name = "kullanici_id", nullable = false)
    private Long kullaniciId;

    @Column(nullable = false, length = 2000)
    private String icerik;

    @Column(nullable = false)
    @Builder.Default
    private Boolean duzenlendi = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (duzenlendi == null) duzenlendi = false;
    }
}
