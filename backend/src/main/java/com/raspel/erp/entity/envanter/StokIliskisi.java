package com.raspel.erp.entity.envanter;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** Urun uyumluluk (MDF-PVC bant) veya alternatif urun iliskisi. */
@Entity
@Table(name = "stok_iliskisi", schema = "stok",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sirket_id", "kaynak_stok_id", "hedef_stok_id", "tur"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokIliskisi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "kaynak_stok_id", nullable = false)
    private Long kaynakStokId;

    @Column(name = "hedef_stok_id", nullable = false)
    private Long hedefStokId;

    /** UYUMLULUK | ALTERNATIF */
    @Column(nullable = false, length = 20)
    private String tur;

    @Column(nullable = false)
    @Builder.Default
    private Integer oncelik = 1;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (oncelik == null) oncelik = 1;
        if (aktif == null) aktif = true;
    }
}
