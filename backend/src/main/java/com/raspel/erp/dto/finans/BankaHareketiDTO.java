package com.raspel.erp.dto.finans;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankaHareketiDTO {
    private Long id;
    private Long bankaId;
    private LocalDate tarih;
    private LocalDate valorTarihi;
    private String aciklama;
    private BigDecimal borc;
    private BigDecimal alacak;
    private BigDecimal bakiye;
    private Long eslesenFaturaId;
    private String eslesenFaturaNo;
    private Boolean eslestirildi;
    /** Eşleşmemiş hareketler için en olası fatura önerisi (ID) */
    private Long onerilenFaturaId;
    /** Eşleşmemiş hareketler için en olası fatura numarası */
    private String onerilenFaturaNo;
    /** 0-100 arası eşleşme güven skoru */
    private Integer guvenSkoru;
    private Long sirketId;
    private LocalDateTime olusturmaTarihi;

    /** DEFTER = operasyonel banka defteri, EKSTRE = dış banka ekstresi satırı. */
    private String kaynak;
    /** Kaynak türü (CARI_TAHSILAT, CARI_ODEME, MASRAF, BANKA_GELIRI, EKSTRE_VIRMAN, MANUEL, ...). */
    private String kaynakTip;
    /** Kaynak belge/karşı hareket kimliği. */
    private Long kaynakId;
    /** CARI_TAHSILAT/CARI_ODEME satırları için kaynak cari hareketin cari hesabı. */
    private Long kaynakCariId;
    private String paraBirimi;
    private BigDecimal kur;
    private BigDecimal dovizTutar;
    private Long transferId;
}
