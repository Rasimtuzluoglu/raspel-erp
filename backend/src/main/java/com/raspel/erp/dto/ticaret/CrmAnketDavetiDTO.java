package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketDavetiDTO {
    private Long id;
    private Long anketId;
    private String anketBaslik;
    private String anketTur;
    private Long cariHesapId;
    private String cariHesapAd;
    private String url;
    private String token;
    private String durum;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime sonGecerlilikTarihi;
    private LocalDateTime tamamlanmaTarihi;
}
