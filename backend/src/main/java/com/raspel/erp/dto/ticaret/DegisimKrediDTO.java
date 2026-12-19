package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DegisimKrediDTO {
    private Long id;
    private Long sirketId;
    private Long cariHesapId;
    private Long iadeId;
    private BigDecimal tutar;
    private BigDecimal kullanilanTutar;
    private BigDecimal kalanTutar;
    private String durum;
    /** Bu istekte uygulanan mahsup tutarı (kullanım cevabında dolar). */
    private BigDecimal uygulananTutar;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime guncellemeTarihi;
}
