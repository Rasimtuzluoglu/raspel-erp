package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kullanici_oturumu", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KullaniciOturumu {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100) private String jti;
    @Column(name = "kullanici_id") private Long kullaniciId;
    @Column(name = "sirket_id") private Long sirketId;
    @Column(name = "cihaz_id") private Long cihazId;
    @Column(length = 64) private String ip;
    @Column(name = "user_agent", length = 500) private String userAgent;
    @Column(name = "giris_tarihi", nullable = false) private LocalDateTime girisTarihi;
    @Column(name = "son_aktivite", nullable = false) private LocalDateTime sonAktivite;
    @Column(name = "cikis_tarihi") private LocalDateTime cikisTarihi;
    @Column(name = "bitis_tarihi") private LocalDateTime bitisTarihi;
    @Column(name = "sonlanma_nedeni", length = 40) private String sonlanmaNedeni;
    @Column(nullable = false) @Builder.Default private Boolean aktif = true;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (girisTarihi == null) girisTarihi = now;
        if (sonAktivite == null) sonAktivite = now;
        if (aktif == null) aktif = true;
    }
}
