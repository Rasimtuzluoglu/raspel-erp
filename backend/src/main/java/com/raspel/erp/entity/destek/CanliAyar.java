package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "canli_ayar", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanliAyar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false, unique = true)
    private Long sirketId;

    @Column(name = "widget_anahtari", nullable = false, unique = true, length = 100)
    private String widgetAnahtari;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "karsilama_mesaji", length = 500)
    private String karsilamaMesaji;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (aktif == null) aktif = true;
    }
}
