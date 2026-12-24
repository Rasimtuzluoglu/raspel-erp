package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "klasor", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivKlasor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(name = "ust_klasor_id") private Long ustKlasorId;
    @Column(nullable = false, length = 150) private String ad;
    @Column(length = 500) private String aciklama;
    @Column(length = 20) private String renk;
    @Column(name = "sistem_klasoru", nullable = false) @Builder.Default private Boolean sistemKlasoru = false;
    @Column(name = "herkese_acik", nullable = false) @Builder.Default private Boolean herkeseAcik = false;
    @Column(name = "olusturan_kullanici_id") private Long olusturanKullaniciId;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;
    @Column(name = "guncelleme_tarihi") private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (sistemKlasoru == null) sistemKlasoru = false;
        if (herkeseAcik == null) herkeseAcik = false;
    }
}
