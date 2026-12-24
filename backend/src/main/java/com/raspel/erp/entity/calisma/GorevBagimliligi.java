package com.raspel.erp.entity.calisma;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gorev_bagimliligi", schema = "calisma",
        uniqueConstraints = @UniqueConstraint(columnNames = {"gorev_id", "oncesi_gorev_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GorevBagimliligi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    /** Bu gorev, oncesi_gorev_id tamamlanmadan tamamlanamaz. */
    @Column(name = "gorev_id", nullable = false)
    private Long gorevId;

    @Column(name = "oncesi_gorev_id", nullable = false)
    private Long oncesiGorevId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
