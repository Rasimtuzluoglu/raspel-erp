package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "rfq_tedarikci", schema = "tedarik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RfqTedarikci {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rfq_id", nullable = false)
    private Long rfqId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "DAVET_EDILDI";

    @Column(unique = true, length = 80)
    private String token;

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(name = "teklif_verme_tarihi")
    private LocalDateTime teklifVermeTarihi;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (durum == null) durum = "DAVET_EDILDI";
    }
}
