package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmOzelGunYaklasanDTO {
    private Long cariHesapId;
    private String cariAd;
    /** DOGUM_GUNU | OZEL_GUN */
    private String tur;
    private String ad;
    private LocalDate tarih;
    private Integer kalanGun;
}
