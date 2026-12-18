package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosAyarDTO {
    private BigDecimal yoneticiOnayEsigiTutar;
    private BigDecimal yoneticiOnayEsigiYuzde;
    private BigDecimal iadeOnayEsigiTutar;
}
