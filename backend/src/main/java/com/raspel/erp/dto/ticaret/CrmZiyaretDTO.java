package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmZiyaretDTO {
    private Long id;
    private Long cariHesapId;
    private String cariHesapAd;
    private Long temsilciId;
    private String temsilciAd;
    private String tur;
    private LocalDateTime planlananTarih;
    private LocalDateTime gerceklesenTarih;
    private String durum;
    private String notlar;
    private Long olusturanKullaniciId;
    private LocalDateTime olusturmaTarihi;
}
