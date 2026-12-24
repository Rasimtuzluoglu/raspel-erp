package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "butunluk_kontrol", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivButunlukKontrol {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "surum_id") private Long surumId;
    @Column(name = "beklenen_sha256", length = 64) private String beklenenSha256;
    @Column(name = "bulunan_sha256", length = 64) private String bulunanSha256;
    @Column(nullable = false, length = 10) @Builder.Default private String durum = "OK";
    @Column(name = "hata_mesaji", length = 500) private String hataMesaji;
    @Column(name = "kontrol_eden_kullanici_id") private Long kontrolEdenKullaniciId;
    @Column(name = "kontrol_tarihi", nullable = false) private LocalDateTime kontrolTarihi;

    @PrePersist
    protected void onCreate() {
        if (kontrolTarihi == null) kontrolTarihi = LocalDateTime.now();
        if (durum == null) durum = "OK";
    }
}
