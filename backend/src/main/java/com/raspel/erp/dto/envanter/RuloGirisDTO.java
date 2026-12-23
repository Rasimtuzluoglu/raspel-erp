package com.raspel.erp.dto.envanter;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RuloGirisDTO {
    private Long stokId;
    private Long depoId;
    private Long lokasyonId;
    private String seriNo;
    private BigDecimal uzunluk;
    private BigDecimal birimMaliyet;
    private LocalDate girisTarihi;
    private String aciklama;
}
