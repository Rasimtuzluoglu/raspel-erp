package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvansMahsupDTO {

    private Long id;
    private Long avansHareketId;
    private Long faturaId;
    private String faturaNo;
    private String faturaTuru;
    private Long cariId;
    private String cariAd;
    private BigDecimal tutar;
    private LocalDate tarih;
    private String aciklama;
    private Long olusturanId;
    private LocalDateTime olusturmaTarihi;
}
