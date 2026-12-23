package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Memnuniyet anketi sablonu (NPS / CSAT). */
@Entity
@Table(name = "crm_anket", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 200)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String aciklama;

    /** NPS | CSAT */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String tur = "NPS";

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tur == null) tur = "NPS";
        if (aktif == null) aktif = true;
    }
}
