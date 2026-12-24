package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_not", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeNot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "kullanici_id", nullable = false) private Long kullaniciId;
    @Column(nullable = false, length = 4000) private String icerik;
    @Column(nullable = false) @Builder.Default private Boolean dahili = false;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Column(name = "guncelleme_tarihi") private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (dahili == null) dahili = false;
    }
}
