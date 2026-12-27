package com.raspel.erp.entity.bilgi;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "makale_revizyon", schema = "bilgi")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MakaleRevizyon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "makale_id", nullable = false)
    private Long makaleId;

    @Column(name = "sirket_id", nullable = false)
    private Long sirketId;

    @Column(name = "surum_no", nullable = false)
    private Integer surumNo;

    @Column(nullable = false, length = 300)
    private String baslik;

    @Column(columnDefinition = "TEXT")
    private String icerik;

    @Column(name = "degisiklik_notu", length = 500)
    private String degisiklikNotu;

    @Column(name = "olusturan_id")
    private Long olusturanId;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi;

    @PrePersist
    protected void onCreate() {
        if (olusturmaTarihi == null) olusturmaTarihi = LocalDateTime.now();
    }
}
