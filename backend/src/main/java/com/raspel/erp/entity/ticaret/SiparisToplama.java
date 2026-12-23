package com.raspel.erp.entity.ticaret;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** Depo siparis toplama gorevi. */
@Entity
@Table(name = "siparis_toplama", schema = "siparis")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SiparisToplama {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "siparis_id", nullable = false)
    private Long siparisId;

    @Column(name = "toplama_no", nullable = false, length = 50)
    private String toplamaNo;

    @Column(name = "depo_id")
    private Long depoId;

    /** BEKLIYOR | TOPLANIYOR | TOPLANDI | KISMEN_TOPLANDI | IPTAL */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String durum = "BEKLIYOR";

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "tamamlanma_tarihi")
    private LocalDateTime tamamlanmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
    }
}
