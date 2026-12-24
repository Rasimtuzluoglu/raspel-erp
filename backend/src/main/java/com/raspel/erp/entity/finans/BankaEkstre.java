package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "banka_ekstre", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BankaEkstre {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "banka_id", nullable = false) private Long bankaId;
    @Column(name = "baslangic_tarihi") private LocalDate baslangicTarihi;
    @Column(name = "bitis_tarihi") private LocalDate bitisTarihi;
    @Column(name = "acilis_bakiye", precision = 19, scale = 2) private BigDecimal acilisBakiye;
    @Column(name = "kapanis_bakiye", precision = 19, scale = 2) private BigDecimal kapanisBakiye;
    @Column(name = "dosya_adi", length = 255) private String dosyaAdi;
    @Column(name = "dosya_hash", length = 64) private String dosyaHash;
    @Column(name = "satir_sayisi", nullable = false) @Builder.Default private Integer satirSayisi = 0;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "YUKLENDI";
    @Column(name = "yukleyen_id") private Long yukleyenId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "YUKLENDI";
        if (satirSayisi == null) satirSayisi = 0;
    }
}
