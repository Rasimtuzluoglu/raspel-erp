package com.raspel.erp.entity.sistem;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Bulut dosya yedegi yapilandirmasi ve son calisma durumu.
 *
 * <p>Kimlik bilgileri bilerek burada tutulmaz: rclone remote tanimi (OAuth
 * token'lari dahil) sunucudaki rclone.conf dosyasindadir. Bu tablo yalnizca
 * remote adini, hedef klasoru, zamanlamayi ve kullaniciya gosterilen durumu
 * saklar.
 */
@Entity
@Table(name = "dosya_yedek_ayar", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DosyaYedekAyar {

    public static final long TEK_KAYIT_ID = 1L;

    @Id
    private Long id;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = false;

    @Column(name = "rclone_remote", nullable = false, length = 255)
    @Builder.Default
    private String rcloneRemote = "";

    @Column(name = "hedef_klasor", nullable = false, length = 255)
    @Builder.Default
    private String hedefKlasor = "RasPel/Yedek";

    @Column(name = "gunluk_saat", nullable = false, length = 5)
    @Builder.Default
    private String gunlukSaat = "03:10";

    /** HIC | CALISIYOR | BASARILI | BASARISIZ */
    @Column(name = "son_durum", nullable = false, length = 20)
    @Builder.Default
    private String sonDurum = "HIC";

    @Column(name = "son_baslama")
    private LocalDateTime sonBaslama;

    @Column(name = "son_bitis")
    private LocalDateTime sonBitis;

    @Column(name = "son_basari")
    private LocalDateTime sonBasari;

    @Column(name = "son_otomatik_tarih")
    private LocalDate sonOtomatikTarih;

    @Column(name = "son_hata", length = 2000)
    private String sonHata;

    @Column(name = "son_nesne_sayisi")
    private Long sonNesneSayisi;

    @Column(name = "son_boyut")
    private Long sonBoyut;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @jakarta.persistence.PrePersist
    @jakarta.persistence.PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
