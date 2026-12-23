package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmTeklifDonusumDTO {
    private LocalDate baslangic;
    private LocalDate bitis;
    private Integer toplamTeklifSayisi;
    private Integer gonderilenTeklifSayisi;
    private Integer donusanTeklifSayisi;
    private BigDecimal donusumOrani;
    private BigDecimal tutarBazliDonusumOrani;
    private BigDecimal ortalamaDonusumGun;
    @Builder.Default
    private List<CrmTeklifDonusumSatirDTO> temsilciler = new ArrayList<>();
}
