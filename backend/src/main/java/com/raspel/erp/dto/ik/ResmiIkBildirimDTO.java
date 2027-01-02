package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkBildirimDTO {
    private Long id;
    private Long personelId;
    private String personelAdSoyad;
    private String personelTcKimlik;
    private String meslekKodu;
    private String tur;
    private String altTur;
    private String donem;
    private LocalDate islemTarihi;
    private String durum;
    private Integer primGunSayisi;
    private BigDecimal kazanc;
    private String referansNo;
    private LocalDateTime gonderimTarihi;
    private String notlar;
    private String dosyaAdi;
    private Boolean dosyaVar;
    private LocalDateTime olusturmaTarihi;
}
