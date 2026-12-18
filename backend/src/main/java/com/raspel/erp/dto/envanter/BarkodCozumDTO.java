package com.raspel.erp.dto.envanter;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BarkodCozumDTO {
    private String barkod;
    /** true ise 13 haneli terazi barkodu cozumlendi; miktar/birimFiyat gomulu degerden gelir. */
    private boolean terazi;
    private StokDTO stok;
    private BigDecimal miktar;
    private BigDecimal birimFiyat;
    private String pluKodu;
}
