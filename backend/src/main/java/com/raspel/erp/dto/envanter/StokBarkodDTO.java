package com.raspel.erp.dto.envanter;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StokBarkodDTO {
    private Long id;
    private Long stokId;
    private String barkod;
    private String tip;
    private String aciklama;
    private LocalDateTime olusturmaTarihi;
}
