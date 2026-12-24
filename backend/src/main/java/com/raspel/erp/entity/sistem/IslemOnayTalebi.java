package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "islem_onay_talebi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IslemOnayTalebi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "politika_id") private Long politikaId;
    @Column(name = "islem_kodu", nullable = false, length = 80) private String islemKodu;
    @Column(nullable = false, length = 250) private String baslik;
    @Column(length = 1000) private String aciklama;
    @Column(columnDefinition = "TEXT") private String payload;
    @Column(name = "payload_hash", length = 64) private String payloadHash;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BEKLIYOR";
    @Column(name = "talep_eden_kullanici_id") private Long talepEdenKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Column(name = "son_gecerlilik") private LocalDateTime sonGecerlilik;
    @Column(name = "uygulama_tarihi") private LocalDateTime uygulamaTarihi;
    @Column(name = "uygulama_sonucu", length = 500) private String uygulamaSonucu;
    @Version private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "BEKLIYOR";
    }
}
