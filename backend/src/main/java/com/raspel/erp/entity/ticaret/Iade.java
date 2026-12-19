package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "iade", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Iade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sube_id")
    private Long subeId;

    @Column(name = "fatura_id")
    private Long faturaId;

    /** Faturasız iadelerde cari bağı; doluysa cari bakiye bu hesaba işlenir. */
    @Column(name = "cari_hesap_id")
    private Long cariHesapId;

    /** Tamamlanınca para iadesi yapılan kasa/banka (yalnızca biri dolu olur). */
    @Column(name = "kasa_id")
    private Long kasaId;

    @Column(name = "banka_id")
    private Long bankaId;

    @Column(nullable = false, length = 20)
    private String tur;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(length = 500)
    private String aciklama;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    /** İade nedeni kodu: YANLIS_URUN | KUSURLU_URUN | DEGISIM | MEMNUN_KALMADI | DIGER. */
    @Column(name = "neden_kodu", length = 30)
    private String nedenKodu;

    @Column(name = "neden_aciklama", length = 500)
    private String nedenAciklama;

    /** Eşik aşıldığında iadeyi onaylayan yönetici. */
    @Column(name = "yonetici_onaylayan_id")
    private Long yoneticiOnaylayanId;

    @Column(name = "yonetici_onay_tarihi")
    private LocalDateTime yoneticiOnayTarihi;

    @Column(name = "iade_fis_no", length = 50)
    private String iadeFisNo;

    /** İyimser kilitleme. */
    @Version
    private Long version;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Transient
    @Builder.Default
    private List<IadeKalem> kalemler = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
        if (tur == null) tur = "SATIS";
    }
}
