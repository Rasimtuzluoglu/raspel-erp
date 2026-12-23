package com.raspel.erp.dto.ticaret;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmOzelGunDTO {
    private Long id;
    private Long cariHesapId;
    private String ad;
    private Integer ay;
    private Integer gun;
    private Integer hatirlatmaGunOnce;
    private Boolean aktif;
}
