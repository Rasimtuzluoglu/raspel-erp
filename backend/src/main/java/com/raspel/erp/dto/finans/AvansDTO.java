package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Cari avans/fazla ödeme raporu satırı (faturasız TAHSILAT/ODEME hareketi). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvansDTO {

    private Long hareketId;
    private Long cariId;
    private String cariAd;
    /** TAHSILAT (müşteri avansı) veya ODEME (tedarikçi avansı). */
    private String tur;
    private LocalDate tarih;
    private BigDecimal tutar;
    private BigDecimal kullanilan;
    private BigDecimal kalan;
    private String aciklama;
    private String odemeYontemi;
}
