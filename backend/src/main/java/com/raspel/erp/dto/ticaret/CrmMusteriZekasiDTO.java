package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriZekasiDTO {
    private Long cariHesapId;
    private String cariAd;
    private String telefon;
    private String email;
    private Long temsilciId;
    private String temsilciAd;
    private BigDecimal bakiye;
    private BigDecimal krediLimiti;
    private Boolean aktif;
    private String etiketler;
    /** Metrikteki guncel segment kodu (musteri 360 ust baslikta gosterilir). */
    private String segment;
    private CrmMusteriProfilDTO profil;
    private CrmMusteriMetrikDTO metrik;
    private CrmRiskSinyaliDTO aktifRiskSinyali;
    private List<CrmGorevOzetDTO> acikGorevler;
    private List<CrmUrunOneriDTO> oneriler;
}
