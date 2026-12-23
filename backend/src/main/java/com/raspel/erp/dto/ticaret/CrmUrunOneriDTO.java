package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmUrunOneriDTO {
    private Long stokId;
    private String urunAd;
    private String gerekce;
    private Integer skor;
    /** BIREYSEL | BIRLIKTE | POPULER */
    private String kaynak;
    private LocalDate tahminiYenidenAlimTarihi;
}
