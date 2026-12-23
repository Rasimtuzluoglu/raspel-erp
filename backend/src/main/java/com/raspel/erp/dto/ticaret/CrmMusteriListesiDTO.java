package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMusteriListesiDTO {
    private List<CrmMusteriMetrikDTO> icerik;
    private Long toplam;
    private Integer sayfa;
    private Integer boyut;
    private Instant hesaplamaTarihi;
}
