package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmTemsilciPerformansDTO {
    private Long temsilciId;
    private String temsilciAd;
    private Integer musteriSayisi;
    private Integer riskliMusteriSayisi;
    private BigDecimal toplamCiro;
    private BigDecimal brutKar;
    private BigDecimal karMarjiYuzde;
    private Integer yeniMusteriSayisi;
    private Integer riskGoreviSayisi;
    private Integer tamamlananRiskGoreviSayisi;
    private BigDecimal riskGorevTamamlamaOrani;
    private Integer planlananZiyaretSayisi;
    private Integer tamamlananZiyaretSayisi;
    private Integer teklifSayisi;
    private Integer donusanTeklifSayisi;
    private BigDecimal teklifDonusumOrani;
    private Integer acikSikayetSayisi;
    private BigDecimal ortalamaNps;
    private BigDecimal ortalamaCsat;
}
