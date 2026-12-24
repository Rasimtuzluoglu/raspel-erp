package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "kredi_limiti_istek", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class KrediLimitiIstek {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "cari_id", nullable = false) private Long cariId;
    @Column(name = "islem_tur", nullable = false, length = 20) @Builder.Default private String islemTur = "FATURA";
    @Column(name = "islem_id") private Long islemId;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal tutar;
    @Column(name = "mevcut_borc", nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal mevcutBorc = BigDecimal.ZERO;
    @Column(name = "kredi_limiti", precision = 19, scale = 2) private BigDecimal krediLimiti;
    @Column(name = "asim_tutar", nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal asimTutar = BigDecimal.ZERO;
    @Column(length = 500) private String gerekce;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BEKLIYOR";
    @Column(name = "talep_eden_id") private Long talepEdenId;
    @Column(name = "karar_veren_id") private Long kararVerenId;
    @Column(name = "karar_tarihi") private LocalDateTime kararTarihi;
    @Column(name = "karar_gerekcesi", length = 500) private String kararGerekcesi;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Version private Long version;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
        if (islemTur == null) islemTur = "FATURA";
        if (mevcutBorc == null) mevcutBorc = BigDecimal.ZERO;
        if (asimTutar == null) asimTutar = BigDecimal.ZERO;
    }
}
