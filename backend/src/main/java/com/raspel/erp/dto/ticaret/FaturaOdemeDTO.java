package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fatura ödeme tender satırı. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaturaOdemeDTO {
    private Long id;
    private Integer sira;
    private String odemeYontemi;
    private BigDecimal tutar;
    private Long kasaId;
    private String kasaAd;
    private Long bankaId;
    private String bankaAd;
    private Long posTerminaliId;
    private String posAd;
    private String taksitKurum;
    private BigDecimal taksitTutar;
    private Integer taksitSayisi;
    private Integer periyotAy;
    private BigDecimal komisyonTutar;
    private LocalDate valorTarihi;
    private String aciklama;
}
