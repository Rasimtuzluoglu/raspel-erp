package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmTeklifDonusumSatirDTO {
    private Long temsilciId;
    private String temsilciAd;
    private Integer gonderilen;
    private Integer donusan;
    private BigDecimal donusumOrani;
    private BigDecimal ortalamaDonusumGun;
}
