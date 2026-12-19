package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sadakat puan hareket defteri: kazanım, kullanım, iade/iptal düzeltmeleri ve açılış bakiyesi.
 * Cari hesap üzerindeki güncel puan ile aynı transaction içinde yazılır.
 */
@Entity
@Table(name = "sadakat_hareket", schema = "ticaret", indexes = {
        @Index(name = "idx_sadakat_hareket_cari", columnList = "sirket_id, cari_hesap_id, olusturma_tarihi")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SadakatHareket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    /** KAZANIM | KULLANIM | IADE_KULLANIM | IADE_KAZANIM | DUZELTME | ACILIS */
    @Column(nullable = false, length = 30)
    private String tur;

    /** İşaretli puan: kazanım pozitif, kullanım negatif. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal puan;

    @Column(name = "bakiye_sonrasi", nullable = false, precision = 19, scale = 2)
    private BigDecimal bakiyeSonrasi;

    @Column(length = 300)
    private String aciklama;

    @Column(name = "kaynak_tip", length = 30)
    private String kaynakTip;

    @Column(name = "kaynak_id")
    private Long kaynakId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
