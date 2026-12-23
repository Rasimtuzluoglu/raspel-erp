package com.raspel.erp.dto.sistem;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChurnRiskDTO {
    private Long cariId;
    private String cariAd;
    private String seviye; // YUKSEK, ORTA, DUSUK
    private int skor; // 0-100
    private Integer sonIslemGunOnce;
    private Long toplamIslemSayisi;
    private BigDecimal toplamCiro;
    private String oneri;
    /** Kisisel ritim risk motoru ek alanlari (geriye uyumlu, null olabilir). */
    private String riskGuveni;
    /** Frontend churn tablosu icin kisa guven alani (riskGuveni ile ayni deger). */
    private String guven;
    private BigDecimal beklenenAralikGun;
    private BigDecimal gecikmeOrani;
    private java.util.List<String> riskGerekceleri;
}
