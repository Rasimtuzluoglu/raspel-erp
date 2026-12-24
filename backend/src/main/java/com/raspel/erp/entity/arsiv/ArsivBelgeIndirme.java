package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_indirme", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeIndirme {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "surum_id") private Long surumId;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(nullable = false, length = 20) private String islem; // ONIZLEME | INDIRME
    @Column(nullable = false) @Builder.Default private Boolean basarili = true;
    @Column(length = 64) private String ip;
    @Column(name = "user_agent", length = 300) private String userAgent;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (basarili == null) basarili = true;
    }
}
