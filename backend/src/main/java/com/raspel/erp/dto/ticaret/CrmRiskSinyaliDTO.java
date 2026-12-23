package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmRiskSinyaliDTO {
    private Long id;
    private Long cariHesapId;
    private String cariAd;
    private Long temsilciId;
    private String temsilciAd;
    private String tur;
    private String seviye;
    private Integer skor;
    private String guven;
    private BigDecimal gecikmeOrani;
    private Integer gecenGun;
    private BigDecimal beklenenAralikGun;
    private LocalDate sonAlisverisTarihi;
    private List<String> gerekceler;
    private String durum;
    private LocalDateTime tespitTarihi;
    private LocalDateTime kapanisTarihi;
    private String kapanisNedeni;
    private Long gorevId;
    private String gorevDurum;
    private String gorevBaslik;
    private LocalDate gorevBitisTarihi;
    private LocalDateTime olusturmaTarihi;
}
