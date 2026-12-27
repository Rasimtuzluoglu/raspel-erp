package com.raspel.erp.entity.imza;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "olay", schema = "imza",
        indexes = @Index(name = "idx_imza_olay_zarf", columnList = "zarf_id, olusturma_tarihi"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImzaOlay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "zarf_id", nullable = false)
    private Long zarfId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "katilimci_id")
    private Long katilimciId;

    @Column(length = 64)
    private String ip;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
