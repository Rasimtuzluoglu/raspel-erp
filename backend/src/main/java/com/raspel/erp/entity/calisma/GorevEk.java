package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_ek", schema = "calisma")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevEk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(name = "yukleyen_kullanici_id")
    private Long yukleyenKullaniciId;

    @Column(name = "dosya_adi", nullable = false, length = 255)
    private String dosyaAdi;

    @Column(name = "depolama_adi", nullable = false, length = 255)
    private String depolamaAdi;

    @Column(name = "mime_tipi", length = 150)
    private String mimeTipi;

    private Long boyut;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
