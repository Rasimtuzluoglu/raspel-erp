package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "canli_oturum", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanliOturum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(unique = true, length = 100)
    private String token;

    @Column(name = "ziyaretci_ad", length = 200)
    private String ziyaretciAd;

    @Column(name = "ziyaretci_eposta", length = 255)
    private String ziyaretciEposta;

    @Column(name = "kvkk_onay", nullable = false)
    @Builder.Default
    private Boolean kvkkOnay = false;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(name = "son_mesaj_tarihi")
    private LocalDateTime sonMesajTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "kapanma_tarihi")
    private LocalDateTime kapanmaTarihi;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (durum == null) durum = "BEKLIYOR";
        if (kvkkOnay == null) kvkkOnay = false;
    }
}
