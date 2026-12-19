package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tamamlanan değişim (DEGISIM) iadesinden doğan ve POS sepetinde otomatik
 * mahsup edilebilen kredi. Kullanıldıkça kalan tutar düşer.
 */
@Entity
@Table(name = "degisim_kredi", schema = "ticaret", indexes = {
        @Index(name = "idx_degisim_kredi_cari", columnList = "sirket_id, cari_hesap_id, durum, olusturma_tarihi")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DegisimKredi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_hesap_id")
    private Long cariHesapId;

    @Column(name = "iade_id", nullable = false, unique = true)
    private Long iadeId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal tutar;

    @Column(name = "kullanilan_tutar", nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal kullanilanTutar = BigDecimal.ZERO;

    @Column(name = "kalan_tutar", nullable = false, precision = 19, scale = 2)
    private BigDecimal kalanTutar;

    /** ACIK | KAPALI | IPTAL */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "ACIK";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi", nullable = false)
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (guncellemeTarihi == null) guncellemeTarihi = LocalDateTime.now();
        if (kullanilanTutar == null) kullanilanTutar = BigDecimal.ZERO;
        if (durum == null) durum = "ACIK";
        if (kalanTutar == null) kalanTutar = tutar != null ? tutar : BigDecimal.ZERO;
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
