package com.raspel.erp.entity.bilgi;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "makale", schema = "bilgi")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Makale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(length = 1000)
    private String ozet;

    @Column(columnDefinition = "TEXT")
    private String icerik;

    @Column(length = 60)
    private String kategori;

    @Column(length = 500)
    private String etiketler;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String durum = "TASLAK";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String gorunurluk = "SIRKET";

    @Column(name = "olusturan_id")
    private Long olusturanId;

    @Column(name = "guncelleyen_id")
    private Long guncelleyenId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @Column(name = "yayin_tarihi")
    private LocalDateTime yayinTarihi;

    @Column(name = "goruntulenme", nullable = false)
    @Builder.Default
    private Integer goruntulenme = 0;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        LocalDateTime simdi = LocalDateTime.now();
        if (olusturmaTarihi == null) olusturmaTarihi = simdi;
        if (durum == null) durum = "TASLAK";
        if (gorunurluk == null) gorunurluk = "SIRKET";
        if (goruntulenme == null) goruntulenme = 0;
    }
}
