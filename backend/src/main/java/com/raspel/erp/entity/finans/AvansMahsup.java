package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Avans mahsubu: fatura ile bağlanmamış avans/fazla ödeme hareketinin
 * (TAHSILAT/ODEME) açık bir faturaya uygulanmasını temsil eder. Cari deftere
 * yeni satır yazılmaz; yalnızca faturanın ödenen/kalan tutarı güncellenir.
 */
@Entity
@Table(name = "avans_mahsup", schema = "cari", indexes = {
        @Index(name = "idx_avans_mahsup_sirket_avans", columnList = "sirket_id,avans_hareket_id"),
        @Index(name = "idx_avans_mahsup_sirket_fatura", columnList = "sirket_id,fatura_id"),
        @Index(name = "idx_avans_mahsup_sirket_cari", columnList = "sirket_id,cari_hesap_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvansMahsup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "avans_hareket_id", nullable = false)
    private Long avansHareketId;

    @Column(name = "fatura_id", nullable = false)
    private Long faturaId;

    @Column(name = "cari_hesap_id", nullable = false)
    private Long cariHesapId;

    @Column(name = "cari_ad", length = 255)
    private String cariAd;

    @Column(name = "fatura_no", length = 100)
    private String faturaNo;

    @Column(name = "fatura_turu", length = 20)
    private String faturaTuru;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(nullable = false)
    private LocalDate tarih;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturan_id")
    private Long olusturanId;

    @Column(name = "olusturma_tarihi", updatable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.olusturmaTarihi == null) this.olusturmaTarihi = LocalDateTime.now();
    }
}
