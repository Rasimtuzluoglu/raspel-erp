package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriMetrikDTO {
    private Long cariHesapId;
    private String cariAd;
    private Long temsilciId;
    private String temsilciAd;
    private String segment;
    private String segmentGerekce;
    private LocalDate sonAlisverisTarihi;
    private Integer gecenGun;
    private Integer faturaSayisi;
    private Integer alisverisSayisi;
    private BigDecimal toplamCiro;
    private BigDecimal toplamMaliyet;
    private BigDecimal brutKar;
    private BigDecimal karMarjiYuzde;
    private Boolean maliyetVerisiTam;
    private BigDecimal ortalamaSiparisTutari;
    private BigDecimal medyanSiparisTutari;
    private BigDecimal ortalamaAlisverisAraligiGun;
    private BigDecimal aralikDegiskenligiYuzde;
    private BigDecimal aylikSiparisSikligi;
    private Integer son90SiparisSayisi;
    private Integer onceki90SiparisSayisi;
    private BigDecimal siparisTrendYuzde;
    private BigDecimal ltvGerceklesen;
    private BigDecimal ltvTahmini12Ay;
    private String riskSeviyesi;
    private Integer riskSkoru;
    private String riskGuveni;
    private List<String> riskGerekceleri;
    private BigDecimal gecikmeOrani;
    private BigDecimal beklenenAralikGun;
    private Long aktifRiskSinyaliId;
    private Boolean acikRiskGoreviVar;
    private BigDecimal bakiye;
    private BigDecimal krediLimiti;
    private Instant hesaplamaTarihi;
}
