package com.raspel.erp.dto.sistem;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Saha portalinden gonderilen konum guncelleme istegi. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SahaKonumIstek {

    private Double enlem;
    private Double boylam;
    private Double dogruluk;
    private Double hiz;
    private Double yon;
    /** PERIYODIK | TESLIMAT | ZIYARET */
    private String kaynak;
    private Long teslimatId;
}
