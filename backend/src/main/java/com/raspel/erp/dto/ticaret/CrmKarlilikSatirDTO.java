package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmKarlilikSatirDTO {
    private Long cariHesapId;
    private String cariAd;
    private Long temsilciId;
    private String temsilciAd;
    private Integer faturaSayisi;
    private BigDecimal toplamCiro;
    private BigDecimal toplamMaliyet;
    private BigDecimal brutKar;
    private BigDecimal karMarjiYuzde;
    private Boolean maliyetVerisiTam;
    private BigDecimal ortalamaSiparisTutari;
}
