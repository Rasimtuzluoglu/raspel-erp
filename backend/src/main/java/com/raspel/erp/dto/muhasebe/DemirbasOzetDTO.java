package com.raspel.erp.dto.muhasebe;

import lombok.*;

import java.math.BigDecimal;

/** Demirbas KPI ozeti. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasOzetDTO {
    private long toplamVarlik;
    private long aktifVarlik;
    private BigDecimal toplamMaliyet;
    private BigDecimal birikmisAmortisman;
    private BigDecimal netDefterDegeri;
    private BigDecimal buYilAmortisman;
    private BigDecimal aktifNetDefterDegeri;
}
