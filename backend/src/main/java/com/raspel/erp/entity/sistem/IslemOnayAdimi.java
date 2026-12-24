package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "islem_onay_adimi", schema = "sistem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IslemOnayAdimi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "talep_id", nullable = false) private Long talepId;
    @Column(name = "adim_no", nullable = false) @Builder.Default private Integer adimNo = 1;
    @Column(name = "onaylayici_kullanici_id", nullable = false) private Long onaylayiciKullaniciId;
    @Column(name = "onaylayici_rol", length = 60) private String onaylayiciRol;
    @Column(nullable = false, length = 20) @Builder.Default private String durum = "BEKLIYOR";
    @Column(length = 500) private String gerekce;
    @Column(name = "karar_tarihi") private LocalDateTime kararTarihi;
}
