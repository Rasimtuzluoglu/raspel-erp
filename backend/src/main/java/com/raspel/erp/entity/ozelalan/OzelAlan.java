package com.raspel.erp.entity.ozelalan;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "alan", schema = "ozel_alan",
        uniqueConstraints = @UniqueConstraint(name = "uq_ozel_alan_kod",
                columnNames = {"sirket_id", "varlik_turu", "alan_kodu"}),
        indexes = @Index(name = "idx_ozel_alan_sirket_varlik", columnList = "sirket_id, varlik_turu"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzelAlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "varlik_turu", nullable = false, length = 40)
    private String varlikTuru;

    @Column(name = "alan_kodu", nullable = false, length = 60)
    private String alanKodu;

    @Column(nullable = false, length = 150)
    private String etiket;

    @Column(name = "alan_tipi", nullable = false, length = 20)
    @Builder.Default
    private String alanTipi = "METIN";

    @Column(nullable = false)
    @Builder.Default
    private Boolean zorunlu = false;

    @Column(name = "varsayilan_deger", length = 500)
    private String varsayilanDeger;

    @Column(name = "secenekler_json", columnDefinition = "TEXT")
    private String seceneklerJson;

    @Column(name = "dogrulama_json", columnDefinition = "TEXT")
    private String dogrulamaJson;

    @Column(nullable = false)
    @Builder.Default
    private Integer sira = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturan_kullanici_id")
    private Long olusturanKullaniciId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Version
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (alanTipi == null) alanTipi = "METIN";
        if (zorunlu == null) zorunlu = false;
        if (sira == null) sira = 0;
        if (aktif == null) aktif = true;
        if (version == null) version = 0L;
    }
}
