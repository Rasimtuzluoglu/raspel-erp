package com.raspel.erp.dto.sistem;

import lombok.*;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetSabitlemeDTO {
    private Long id;
    private Long odaId;
    private Long mesajId;
    private String mesaj;
    private String dosyaUrl;
    private Long kullaniciId;
    private String kullaniciAd;
    private Long sabitleyenKullaniciId;
    private String sabitleyenAd;
    private Instant olusturmaTarihi;
}
