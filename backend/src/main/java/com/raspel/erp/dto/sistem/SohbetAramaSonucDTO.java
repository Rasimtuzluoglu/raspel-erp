package com.raspel.erp.dto.sistem;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetAramaSonucDTO {
    private Long id;
    private Long odaId;
    private String odaAd;
    private Long kullaniciId;
    private String kullaniciAd;
    private String mesaj;
    private String dosyaUrl;
    private String tur;
    private Boolean icNot;
    private java.time.Instant olusturmaTarihi;
}
