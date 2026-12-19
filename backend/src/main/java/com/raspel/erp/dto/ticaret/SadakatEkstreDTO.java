package com.raspel.erp.dto.ticaret;

import lombok.*;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SadakatEkstreDTO {
    private Long cariHesapId;
    private String cariHesapAd;
    private BigDecimal guncelPuan;
    private BigDecimal toplamKazanim;
    private BigDecimal toplamKullanim;
    private Long hareketSayisi;
    private Page<SadakatHareketDTO> hareketler;
}
