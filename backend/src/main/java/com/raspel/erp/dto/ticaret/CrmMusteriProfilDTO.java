package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriProfilDTO {
    private Long id;
    private Long cariHesapId;
    private Integer dogumGunu;
    private Integer dogumAyi;
    private Boolean iletisimIzni;
    private List<CrmOzelGunDTO> ozelGunler;
}
