package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "etiket", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivEtiket {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sirket_id", nullable = false) private Long sirketId;
    @Column(nullable = false, length = 80) private String ad;
    @Column(length = 20) private String renk;
    @Column(name = "olusturma_tarihi", nullable = false) private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
