package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Stok kartina bagli ek barkodlar (tedarikci barkodu, alternatif perakende
 * barkodu vb.). Ana barkod {@code stok.barkod} alaninda kalir.
 */
@Entity
@Table(name = "stok_barkod", schema = "stok")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StokBarkod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "stok_id", nullable = false)
    private Long stokId;

    @Column(nullable = false, length = 100)
    private String barkod;

    /** PERAKENDE | TEDARIKCI | TERAZI | DIGER */
    @Column(nullable = false, length = 20)
    private String tip;

    @Column(length = 200)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (tip == null || tip.isBlank()) tip = "PERAKENDE";
    }
}
