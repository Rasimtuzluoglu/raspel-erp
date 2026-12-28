package com.raspel.erp.entity.voip;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ayar", schema = "voip")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoipAyar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false, unique = true)
    private Long sirketId;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String saglayici = "OZEL";

    @Column(name = "api_url", length = 300)
    private String apiUrl;

    @Column(name = "api_anahtar", length = 500)
    private String apiAnahtar;

    @Column(name = "dahili_no", length = 40)
    private String dahiliNo;

    @Column(name = "arama_yetkisi", nullable = false)
    @Builder.Default
    private Boolean aramaYetkisi = true;

    @Column(name = "gelen_webhook_anahtari", nullable = false, unique = true, length = 80)
    private String gelenWebhookAnahtari;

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
        if (saglayici == null) saglayici = "OZEL";
        if (aramaYetkisi == null) aramaYetkisi = true;
        if (aktif == null) aktif = true;
        if (version == null) version = 0L;
    }
}
