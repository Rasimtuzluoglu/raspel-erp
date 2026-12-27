package com.raspel.erp.entity.ozluk;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "gorev", schema = "ozluk")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzlukGorev {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "dosya_id", nullable = false)
    private Long dosyaId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "ONBOARDING";

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean zorunlu = false;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(name = "atanan_kullanici_id")
    private Long atananKullaniciId;

    @Column(name = "son_tarih")
    private LocalDate sonTarih;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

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
        if (tur == null) tur = "ONBOARDING";
        if (sira == null) sira = 0;
        if (zorunlu == null) zorunlu = false;
        if (durum == null) durum = "BEKLIYOR";
    }
}
