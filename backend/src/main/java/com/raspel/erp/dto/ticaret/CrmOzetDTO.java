package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmOzetDTO {
    private Integer musteriSayisi;
    private Integer riskliYuksekSayisi;
    private Integer riskliOrtaSayisi;
    private Integer acikRiskGoreviSayisi;
    private Integer acikSikayetSayisi;
    private Integer bugunZiyaretSayisi;
    private Integer gecikmisZiyaretSayisi;
    private BigDecimal nps;
    private BigDecimal csat;
    private Integer anketCevapSayisi;
    private BigDecimal teklifDonusumOrani;
    private BigDecimal toplamCiro;
    private BigDecimal brutKar;
    private BigDecimal ortalamaSiparisTutari;
    private List<CrmSegmentOzetDTO> segmentOzetleri;
    private List<CrmRiskSinyaliDTO> riskSinyalleri;
    private List<CrmMusteriMetrikDTO> bugunAranacaklar;
    private List<CrmOzelGunYaklasanDTO> yaklasanOzelGunler;
    private Instant hesaplamaTarihi;
}
