package com.raspel.erp.entity.voip;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "olay", schema = "voip",
        indexes = {
                @Index(name = "idx_voip_olay_cagri", columnList = "cagri_id")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoipOlay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "cagri_id", nullable = false)
    private Long cagriId;

    @Column(nullable = false, length = 30)
    private String olay;

    @Column(length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi")
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
