package com.raspel.erp.entity.filo;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "surucu", schema = "filo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Surucu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "arac_id")
    private Long aracId;

    @Column(name = "personel_id")
    private Long personelId;

    @Column(nullable = false, length = 150)
    private String ad;

    @Column(length = 150)
    private String soyad;

    @Column(name = "tc_kimlik", length = 11)
    private String tcKimlik;

    @Column(length = 40)
    private String telefon;

    @Column(name = "ehliyet_sinifi", length = 10)
    private String ehliyetSinifi;

    @Column(name = "ehliyet_no", length = 50)
    private String ehliyetNo;

    @Column(name = "ehliyet_bitis")
    private LocalDate ehliyetBitis;

    @Column(nullable = false)
    @Builder.Default
    private Boolean aktif = true;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (aktif == null) aktif = true;
    }
}
