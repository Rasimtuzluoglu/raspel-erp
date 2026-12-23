package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketCevapDTO {
    private Long id;
    private Long anketId;
    private String anketBaslik;
    private String anketTur;
    private Long cariHesapId;
    private String cariHesapAd;
    private Integer puan;
    private String yorum;
    private LocalDateTime olusturmaTarihi;
}
