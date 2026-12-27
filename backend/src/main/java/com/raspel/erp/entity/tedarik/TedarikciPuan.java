package com.raspel.erp.entity.tedarik;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tedarikci_puan", schema = "tedarik")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TedarikciPuan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cari_id", nullable = false)
    private Long cariId;

    @Column(name = "rfq_id")
    private Long rfqId;

    @Column(nullable = false)
    private Integer puan;

    @Column(name = "`not`", length = 500)
    private String puanNotu;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
