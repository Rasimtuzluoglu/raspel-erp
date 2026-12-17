package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaKupurDTO {
    private BigDecimal kupur;
    private Integer adet;
    private BigDecimal tutar;
}
