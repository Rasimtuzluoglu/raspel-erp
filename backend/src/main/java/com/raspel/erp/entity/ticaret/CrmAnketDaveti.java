package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Anket daveti: tek kullanimlik public link ve cevap durumu. */
@Entity
@Table(name = "crm_anket_daveti", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketDaveti {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "anket_id", nullable = false)
    private Long anketId;

    @Column(name = "cari_hesap_id")
    private Long cariHesapId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    /** OLUSTURULDU | TAMAMLANDI | IPTAL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "OLUSTURULDU";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "son_gecerlilik_tarihi", nullable = false)
    private LocalDateTime sonGecerlilikTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "OLUSTURULDU";
    }
}
