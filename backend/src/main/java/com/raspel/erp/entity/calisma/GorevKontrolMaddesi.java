package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_kontrol_maddesi", schema = "calisma")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevKontrolMaddesi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 1;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(nullable = false)
    @Builder.Default
    private Boolean tamamlandi = false;

    @Column(name = "tamamlayan_kullanici_id")
    private Long tamamlayanKullaniciId;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (sira == null) sira = 1;
        if (tamamlandi == null) tamamlandi = false;
    }
}
