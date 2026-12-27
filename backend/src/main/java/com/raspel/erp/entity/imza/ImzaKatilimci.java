package com.raspel.erp.entity.imza;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "katilimci", schema = "imza",
        indexes = {
                @Index(name = "idx_imza_katilimci_zarf", columnList = "zarf_id, sira"),
                @Index(name = "idx_imza_katilimci_token", columnList = "token")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImzaKatilimci {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "zarf_id", nullable = false)
    private Long zarfId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 1;

    @Column(nullable = false, length = 200)
    private String ad;

    @Column(nullable = false, length = 200)
    private String eposta;

    @Column(length = 40)
    private String telefon;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String rol = "IMZACI";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(length = 80, unique = true)
    private String token;

    @Column(name = "token_gecerlilik")
    private LocalDateTime tokenGecerlilik;

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(name = "imza_zamani")
    private LocalDateTime imzaZamani;

    @Column(name = "imza_ip", length = 64)
    private String imzaIp;

    @Column(name = "imza_hash", length = 64)
    private String imzaHash;

    @Column(name = "imza_dosya", length = 255)
    private String imzaDosya;

    @Column(name = "red_nedeni", length = 500)
    private String redNedeni;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (rol == null) rol = "IMZACI";
        if (durum == null) durum = "BEKLIYOR";
        if (sira == null) sira = 1;
    }
}
