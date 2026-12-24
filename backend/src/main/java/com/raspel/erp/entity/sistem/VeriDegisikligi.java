package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "veri_degisikligi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VeriDegisikligi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "correlation_id", length = 80) private String correlationId;
    @Column(name = "varlik_turu", nullable = false, length = 120) private String varlikTuru;
    @Column(name = "varlik_id", length = 120) private String varlikId;
    @Column(name = "tablo_adi", length = 160) private String tabloAdi;
    @Column(nullable = false, length = 20) private String islem;
    @Column(name = "eski_deger", columnDefinition = "TEXT") private String eskiDeger;
    @Column(name = "yeni_deger", columnDefinition = "TEXT") private String yeniDeger;
    @Column(name = "degisen_alanlar", columnDefinition = "TEXT") private String degisenAlanlar;
    @Column(length = 20) @Builder.Default private String kaynak = "API";
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
