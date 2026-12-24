package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "belge_metin", schema = "arsiv",
        uniqueConstraints = @UniqueConstraint(columnNames = "surum_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeMetin {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "surum_id", nullable = false) private Long surumId;
    @Column(columnDefinition = "TEXT") private String icerik;
    @Column(name = "arama_norm", columnDefinition = "TEXT") private String aramaNorm;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "OK";
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "OK";
    }
}
