package com.raspel.erp.entity.finans;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pos_komisyon_kurali", schema = "finans")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class PosKomisyonKurali {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "pos_id") private Long posId;
    @Column(name = "banka_id") private Long bankaId;
    @Column(name = "kart_marka", length = 40) private String kartMarka;
    @Column(name = "taksit_sayisi") private Integer taksitSayisi;
    @Column(name = "komisyon_orani", nullable = false, precision = 8, scale = 4) @Builder.Default private BigDecimal komisyonOrani = BigDecimal.ZERO;
    @Column(name = "sabit_ucret", nullable = false, precision = 19, scale = 2) @Builder.Default private BigDecimal sabitUcret = BigDecimal.ZERO;
    @Column(name = "valor_gunu", nullable = false) @Builder.Default private Integer valorGunu = 1;
    @Column(nullable = false) @Builder.Default private Integer oncelik = 100;
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;
    @Column(length = 300) private String aciklama;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @PrePersist protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (komisyonOrani == null) komisyonOrani = BigDecimal.ZERO;
        if (sabitUcret == null) sabitUcret = BigDecimal.ZERO;
        if (valorGunu == null) valorGunu = 1;
        if (oncelik == null) oncelik = 100;
        if (aktif == null) aktif = true;
    }
}
