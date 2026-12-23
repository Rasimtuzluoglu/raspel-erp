package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmSegmentOzetDTO {
    private String segment;
    private Integer adet;
    private BigDecimal toplamCiro;
    private BigDecimal brutKar;
    private BigDecimal ortalamaLtv;
    private Integer riskliSayisi;
}
