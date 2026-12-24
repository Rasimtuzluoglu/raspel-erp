package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_onay", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeOnay {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "surum_id") private Long surumId;
    @Column(name = "adim_no", nullable = false) private Integer adimNo;
    @Column(name = "toplam_adim", nullable = false) private Integer toplamAdim;
    @Column(name = "onaylayici_kullanici_id", nullable = false) private Long onaylayiciKullaniciId;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BEKLIYOR";
    @Column(length = 500) private String gerekce;
    @Column(name = "talep_eden_kullanici_id") private Long talepEdenKullaniciId;
    @Column(name = "talep_tarihi", nullable = false) private LocalDateTime talepTarihi;
    @Column(name = "karar_tarihi") private LocalDateTime kararTarihi;

    @PrePersist
    protected void onCreate() {
        if (talepTarihi == null) talepTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
    }
}
