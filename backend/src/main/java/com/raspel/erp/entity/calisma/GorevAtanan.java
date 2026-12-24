package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_atanan", schema = "calisma",
        uniqueConstraints = @UniqueConstraint(columnNames = {"gorev_id", "kullanici_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevAtanan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(name = "kullanici_id", nullable = false)
    private Long kullaniciId;

    /** SORUMLU, UYE, IZLEYICI */
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String rol = "UYE";

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
        if (rol == null) rol = "UYE";
    }
}
