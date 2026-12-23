package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cariye ozel fiyat degisiklik gecmisi. */
@Entity
@Table(name = "crm_fiyat_gecmis", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmFiyatGecmis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "cari_fiyat_id")
    private Long cariFiyatId;

    @Column(name = "stok_id")
    private Long stokId;

    @Column(name = "eski_fiyat", precision = 19, scale = 2)
    private BigDecimal eskiFiyat;

    @Column(name = "yeni_fiyat", precision = 19, scale = 2)
    private BigDecimal yeniFiyat;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String kaynak = "MANUEL";

    @Column(length = 500)
    private String aciklama;

    @Column(name = "degistiren_kullanici_id")
    private Long degistirenKullaniciId;

    @Column(name = "degisim_tarihi", nullable = false)
    private LocalDateTime degisimTarihi;

    @PrePersist
    protected void onCreate() {
        if (degisimTarihi == null) degisimTarihi = LocalDateTime.now();
        if (kaynak == null) kaynak = "MANUEL";
    }
}
