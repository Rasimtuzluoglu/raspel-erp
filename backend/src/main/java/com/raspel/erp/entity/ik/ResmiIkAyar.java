package com.raspel.erp.entity.ik;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "resmi_ik_ayar", schema = "personel")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkAyar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false, unique = true)
    private Long sirketId;

    @Column(name = "isyeri_sicil_no", length = 50)
    private String isyeriSicilNo;

    @Column(name = "isyeri_adi", length = 200)
    private String isyeriAdi;

    @Column(name = "isveren_unvan", length = 255)
    private String isverenUnvan;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @Column(name = "guncelleme_tarihi")
    private LocalDateTime guncellemeTarihi;

    @PrePersist
    protected void onCreate() {
        olusturmaTarihi = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        guncellemeTarihi = LocalDateTime.now();
    }
}
