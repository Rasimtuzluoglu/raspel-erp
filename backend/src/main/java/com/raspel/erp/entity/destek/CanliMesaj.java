package com.raspel.erp.entity.destek;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "canli_mesaj", schema = "destek")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanliMesaj {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "oturum_id", nullable = false)
    private Long oturumId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 20)
    private String gonderen;

    @Column(name = "gonderen_ad", length = 200)
    private String gonderenAd;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String icerik;

    @Column(nullable = false)
    @Builder.Default
    private Boolean okundu = false;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (okundu == null) okundu = false;
    }
}
