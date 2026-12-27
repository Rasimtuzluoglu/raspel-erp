package com.raspel.erp.entity.kalite;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "kontrol_kaydi", schema = "kalite")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KontrolKaydi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "nokta_id")
    private Long noktaId;

    @Column(name = "uretim_emri_id")
    private Long uretimEmriId;

    @Column(name = "urun_id")
    private Long urunId;

    @Column(name = "lot_no", length = 80)
    private String lotNo;

    @Column(name = "ornek_adet", precision = 19, scale = 2)
    private BigDecimal ornekAdet;

    @Column(name = "olcum_deger", precision = 19, scale = 4)
    private BigDecimal olcumDeger;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String sonuc = "BEKLIYOR";

    @Column(length = 500)
    private String aciklama;

    @Column(name = "kaydeden_kullanici_id")
    private Long kaydedenKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (sonuc == null) sonuc = "BEKLIYOR";
    }
}
