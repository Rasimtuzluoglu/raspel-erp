package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rfq", schema = "tedarik",
        uniqueConstraints = @UniqueConstraint(name = "uq_tedarik_rfq_no", columnNames = {"sirket_id", "rfq_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rfq {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "rfq_no", nullable = false, length = 40)
    private String rfqNo;

    @Column(nullable = false, length = 250)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    @Column(name = "talep_id")
    private Long talepId;

    @Column(name = "son_teklif_tarihi")
    private LocalDate sonTeklifTarihi;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "TASLAK";
    }
}
