package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_gecmis", schema = "calisma")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevGecmis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(nullable = false, length = 40)
    private String olay;

    @Column(name = "eski_deger", length = 1000)
    private String eskiDeger;

    @Column(name = "yeni_deger", length = 1000)
    private String yeniDeger;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
