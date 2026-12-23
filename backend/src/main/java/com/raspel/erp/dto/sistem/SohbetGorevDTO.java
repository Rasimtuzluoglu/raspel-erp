package com.raspel.erp.dto.sistem;

import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetGorevDTO {
    private Long baglantiId;
    private Long mesajId;
    private Long odaId;
    private Long gorevId;
    private String baslik;
    private String aciklama;
    private LocalDate bitisTarihi;
    private String oncelik;
    private String durum;
    private Long atananKullaniciId;
    private String atananKullaniciAd;
    private Long olusturanKullaniciId;
    private Instant olusturmaTarihi;
}
