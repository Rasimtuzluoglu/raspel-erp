package com.raspel.erp.dto.muhasebe;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Kaydedilmis veya onizleme amortisman plani satiri. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasAmortismanDTO {
    private Long id;
    private Long demirbasId;
    private Integer yil;
    private Integer ay;
    private BigDecimal tutar;
    private BigDecimal birikmisAmortisman;
    private BigDecimal netDefterDegeri;
    private Boolean islendi;
    private Long fisId;
    private LocalDateTime islemTarihi;
    /** Onizleme satirlarinda true (henuz kaydedilmedi). */
    private Boolean onizleme;
}
