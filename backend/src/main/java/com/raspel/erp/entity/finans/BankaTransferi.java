package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "banka_transferi", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BankaTransferi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "kaynak_banka_id", nullable = false) private Long kaynakBankaId;
    @Column(name = "hedef_banka_id", nullable = false) private Long hedefBankaId;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal tutar;
    @Column(name = "para_birimi", length = 10) @Builder.Default private String paraBirimi = "TRY";
    @Column(name = "transfer_tarihi", nullable = false) private LocalDate transferTarihi;
    @Column(name = "valor_tarihi") private LocalDate valorTarihi;
    @Column(length = 500) private String aciklama;
    @Column(nullable = false, length = 30) @Builder.Default private String durum = "ONAY_BEKLIYOR";
    @Column(name = "talep_eden_id") private Long talepEdenId;
    @Column(name = "onaylayan_id") private Long onaylayanId;
    @Column(name = "onay_tarihi") private LocalDateTime onayTarihi;
    @Column(name = "red_gerekcesi", length = 500) private String redGerekcesi;
    @Column(name = "kaynak_hareket_id") private Long kaynakHareketId;
    @Column(name = "hedef_hareket_id") private Long hedefHareketId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Version private Long version;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "ONAY_BEKLIYOR";
        if (paraBirimi == null) paraBirimi = "TRY";
    }
}
