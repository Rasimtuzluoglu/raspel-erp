package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Memnuniyet anketi cevabi (NPS 0-10, CSAT 1-5). */
@Entity
@Table(name = "crm_anket_cevap", schema = "ticaret")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketCevap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "anket_id", nullable = false)
    private Long anketId;

    @Column(name = "davet_id", nullable = false, unique = true)
    private Long davetId;

    @Column(name = "cari_hesap_id")
    private Long cariHesapId;

    @Column(nullable = false)
    private Integer puan;

    @Column(columnDefinition = "TEXT")
    private String yorum;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
