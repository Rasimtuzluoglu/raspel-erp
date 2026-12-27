package com.raspel.erp.entity.imza;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "zarf", schema = "imza")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImzaZarf {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(length = 1000)
    private String aciklama;

    @Column(name = "belge_id")
    private Long belgeId;

    @Column(name = "kaynak_turu", length = 30)
    @Builder.Default
    private String kaynakTuru = "ARSIV_BELGE";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "son_tarih")
    private LocalDateTime sonTarih;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
        if (kaynakTuru == null) kaynakTuru = "ARSIV_BELGE";
    }
}
