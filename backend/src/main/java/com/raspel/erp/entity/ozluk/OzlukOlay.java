package com.raspel.erp.entity.ozluk;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "olay", schema = "ozluk")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OzlukOlay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "dosya_id", nullable = false)
    private Long dosyaId;

    @Column(name = "personel_id", nullable = false)
    private Long personelId;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
