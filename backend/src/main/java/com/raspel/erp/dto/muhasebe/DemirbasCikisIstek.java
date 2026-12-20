package com.raspel.erp.dto.muhasebe;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Demirbas satis / iskarta istegi. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasCikisIstek {
    private LocalDate tarih;
    private BigDecimal bedel;
    private Boolean iskarta;
    private String aciklama;
}
