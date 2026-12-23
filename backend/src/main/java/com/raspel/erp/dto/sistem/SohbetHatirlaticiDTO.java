package com.raspel.erp.dto.sistem;

import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetHatirlaticiDTO {
    private Long baglantiId;
    private Long mesajId;
    private Long odaId;
    private Long hatirlaticiId;
    private String baslik;
    private LocalDateTime hatirlatmaZamani;
    private Boolean bildirildi;
    private Long olusturanKullaniciId;
    private Instant olusturmaTarihi;
}
