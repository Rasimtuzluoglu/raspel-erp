package com.raspel.erp.dto.envanter;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokYaslandirmaDTO {
    private Long stokId;
    private String stokKodu;
    private String ad;
    private String birim;
    private String izlemeTipi;
    private BigDecimal miktar;
    private BigDecimal deger;
    private LocalDate enEskiGirisTarihi;
    private Integer yasGun;
    private LocalDate sonCikisTarihi;
    private Integer hareketsizGun;
    private String yasAraligi;
}
