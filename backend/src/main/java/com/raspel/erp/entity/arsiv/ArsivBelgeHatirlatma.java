package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "belge_hatirlatma", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeHatirlatma {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(nullable = false, length = 30) private String tur;
    @Column(name = "gun_once", nullable = false) private Integer gunOnce;
    @Column(name = "hedef_tarih", nullable = false) private LocalDate hedefTarih;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "gonderim_tarihi", nullable = false) private LocalDateTime gonderimTarihi;

    @PrePersist
    protected void onCreate() {
        if (gonderimTarihi == null) gonderimTarihi = LocalDateTime.now();
    }
}
