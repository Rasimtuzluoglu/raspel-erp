package com.raspel.erp.entity.ebelge;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ayar", schema = "ebelge")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EBelgeAyar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false, unique = true)
    private Long sirketId;

    @Column(name = "entegrator_adi", length = 150)
    private String entegratorAdi;

    @Column(name = "api_url", length = 300)
    private String apiUrl;

    @Column(name = "api_anahtar", length = 500)
    private String apiAnahtar;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String ortam = "TEST";

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (ortam == null) ortam = "TEST";
        if (aktif == null) aktif = true;
        if (version == null) version = 0L;
    }
}
