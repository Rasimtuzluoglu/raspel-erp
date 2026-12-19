package com.raspel.erp.dto.sube;

import lombok.*;

import java.math.BigDecimal;

/** Şube transferinde yolda (transit) görünen stok satırı. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubeTransferTransitDTO {
    private Long transferId;
    private String transferNo;
    private Long stokId;
    private String stokKodu;
    private String stokAd;
    private String birim;
    private BigDecimal transitMiktar;
    private Long kaynakDepoId;
    private String kaynakDepoAd;
    private Long hedefDepoId;
    private String hedefDepoAd;
    private Long kaynakSubeId;
    private String kaynakSubeAd;
    private Long hedefSubeId;
    private String hedefSubeAd;
}
