package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_surum", schema = "arsiv",
        uniqueConstraints = @UniqueConstraint(columnNames = {"belge_id", "surum_no"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeSurum {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "surum_no", nullable = false) private Integer surumNo;
    @Column(name = "orijinal_ad", nullable = false, length = 255) private String orijinalAd;
    @Column(name = "depolama_klasoru", nullable = false, length = 200) private String depolamaKlasoru;
    @Column(name = "depolama_adi", nullable = false, length = 255) private String depolamaAdi;
    @Column(name = "mime_tipi", length = 150) private String mimeTipi;
    private Long boyut;
    @Column(length = 64) private String sha256;
    @Column(name = "degisiklik_notu", length = 1000) private String degisiklikNotu;
    @Column(name = "yukleyen_kullanici_id") private Long yukleyenKullaniciId;
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;
    @Column(name = "onay_durumu", nullable = false, length = 20) @Builder.Default private String onayDurumu = "YOK";
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
        if (onayDurumu == null) onayDurumu = "YOK";
    }
}
