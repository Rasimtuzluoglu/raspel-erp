package com.raspel.erp.dto.sistem;

import lombok.*;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetDosyaDTO {
    private Long id;
    private Long sirketId;
    private Long odaId;
    private String odaAd;
    private Long mesajId;
    private Long yukleyenKullaniciId;
    private String yukleyenKullaniciAd;
    private String dosyaAdi;
    private String dosyaUrl;
    private String mimeTipi;
    private Long boyut;
    /** GORSEL | SESLI | PDF | BELGE | DIGER */
    private String tur;
    private Integer sesSuresiMs;
    private Boolean arsivli;
    private Long arsivleyenKullaniciId;
    private Instant arsivTarihi;
    private Instant olusturmaTarihi;
}
