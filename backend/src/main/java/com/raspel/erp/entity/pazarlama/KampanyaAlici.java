package com.raspel.erp.entity.pazarlama;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kampanya_alici", schema = "pazarlama", indexes = {
        @Index(name = "idx_kampanya_alici_kampanya", columnList = "kampanya_id"),
        @Index(name = "idx_kampanya_alici_token", columnList = "token")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KampanyaAlici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kampanya_id", nullable = false)
    private Long kampanyaId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id")
    private Long cariId;

    @Column(length = 255)
    private String ad;

    @Column(length = 200)
    private String eposta;

    @Column(length = 40)
    private String telefon;

    @Column(unique = true, length = 80)
    private String token;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(name = "hata_mesaji", length = 500)
    private String hataMesaji;

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(name = "acilma_tarihi")
    private LocalDateTime acilmaTarihi;

    @Column(name = "tiklama_tarihi")
    private LocalDateTime tiklamaTarihi;

    @Column(name = "abonelikten_cikti", nullable = false)
    @Builder.Default
    private Boolean aboneliktenCikti = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
        if (aboneliktenCikti == null) aboneliktenCikti = false;
    }
}
