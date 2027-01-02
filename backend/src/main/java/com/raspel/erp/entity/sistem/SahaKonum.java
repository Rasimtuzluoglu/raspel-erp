package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Saha personelinin anlik konum kaydi.
 *
 * <p>Kayitlar yalnizca kullanici uygulamayi acikken ve teslim/ziyaret aninda
 * gonderilir; arka plan konum takibi yapilmaz. Eski kayitlar zamanlanmis
 * temizlik goreviyle silinir.
 */
@Entity
@Table(name = "saha_konum", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SahaKonum {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "teslimat_id")
    private Long teslimatId;

    @Column(nullable = false)
    private Double enlem;

    @Column(nullable = false)
    private Double boylam;

    @Column(name = "dogruluk_m")
    private Double dogrulukM;

    @Column(name = "hiz_mps")
    private Double hizMps;

    @Column(name = "yon_derece")
    private Double yonDerece;

    /** PERIYODIK | TESLIMAT | ZIYARET */
    @Column(nullable = false, length = 20)
    private String kaynak;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (kaynak == null || kaynak.isBlank()) kaynak = "PERIYODIK";
    }
}
