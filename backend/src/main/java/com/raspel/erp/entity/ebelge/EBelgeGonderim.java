package com.raspel.erp.entity.ebelge;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gonderim", schema = "ebelge",
        indexes = {
                @Index(name = "idx_ebelge_gonderim_belge", columnList = "sirket_id, belge_turu, belge_id")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EBelgeGonderim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "belge_turu", nullable = false, length = 20)
    private String belgeTuru;

    @Column(name = "belge_id", nullable = false)
    private Long belgeId;

    @Column(name = "istek_no", nullable = false, length = 60)
    private String istekNo;

    @Column(nullable = false, length = 20)
    private String durum;

    @Column(columnDefinition = "TEXT")
    private String mesaj;

    @Column(name = "entegrator_adi", length = 150)
    private String entegratorAdi;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
