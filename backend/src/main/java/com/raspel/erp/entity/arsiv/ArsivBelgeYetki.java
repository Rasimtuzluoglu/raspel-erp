package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_yetki", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeYetki {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "hedef_tur", nullable = false, length = 20) private String hedefTur; // KLASOR | BELGE
    @Column(name = "hedef_id", nullable = false) private Long hedefId;
    @Column(name = "ozne_tur", nullable = false, length = 20) private String ozneTur; // KULLANICI | ROL | DEPARTMAN
    @Column(name = "ozne_id") private Long ozneId;
    @Column(name = "ozne_rol", length = 60) private String ozneRol;
    @Column(nullable = false, length = 20) private String yetki; // OKUMA | YAZMA | ONAY | YONETIM
    @Column(nullable = false, length = 10) @Builder.Default private String etki = "IZIN"; // IZIN | YASAK
    @Column(name = "olusturan_kullanici_id") private Long olusturanKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (etki == null) etki = "IZIN";
    }
}
