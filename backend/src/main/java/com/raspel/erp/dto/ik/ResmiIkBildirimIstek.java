package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkBildirimIstek {
    private Long personelId;
    private String tur;
    private String altTur;
    private String donem;
    private LocalDate islemTarihi;
    /** Personel formundaki çıkış kodu (işten ayrılış taslağına işlenir). */
    private String cikisKodu;
    private Integer primGunSayisi;
    private BigDecimal kazanc;
    private String notlar;
}
