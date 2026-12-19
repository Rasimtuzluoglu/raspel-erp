package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SadakatHareketDTO {
    private Long id;
    private String tur;
    private BigDecimal puan;
    private BigDecimal bakiyeSonrasi;
    private String aciklama;
    private String kaynakTip;
    private Long kaynakId;
    private LocalDateTime olusturmaTarihi;
}
