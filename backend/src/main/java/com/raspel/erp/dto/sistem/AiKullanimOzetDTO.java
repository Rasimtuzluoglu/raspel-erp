package com.raspel.erp.dto.sistem;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** AI günlük sorgu ve aylık tahmini maliyet bütçesi özeti. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiKullanimOzetDTO {
    private Long gunlukKullanim;
    private Integer gunlukLimit;
    private BigDecimal aylikMaliyet;
    private BigDecimal aylikButce;
    /** 0-1 arası aylık bütçe kullanım oranı. */
    private BigDecimal butceKullanimOrani;
    private BigDecimal kalanButce;
    private Boolean limitAsildi;
    private LocalDateTime sonKullanim;
}
