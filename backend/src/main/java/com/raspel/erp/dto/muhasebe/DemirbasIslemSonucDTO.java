package com.raspel.erp.dto.muhasebe;

import lombok.*;

import java.math.BigDecimal;

/** Demirbas donem amortisman isleme sonucu. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasIslemSonucDTO {
    private Integer yil;
    private Integer ay;
    private int islenenAdet;
    private int atlananAdet;
    private BigDecimal toplamTutar;
    private Long fisId;
}
