package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VirmanDTO {

    private Long id;
    private String virmanNo;
    private String tur;
    private String kaynakTur;
    private Long kaynakId;
    private String kaynakAd;
    private String hedefTur;
    private Long hedefId;
    private String hedefAd;
    private BigDecimal tutar;
    private String paraBirimi;
    private BigDecimal kur;
    private BigDecimal dovizTutar;
    private LocalDate tarih;
    private LocalDate valorTarihi;
    private String aciklama;
    private String durum;
    private Long kaynakHareketId;
    private Long hedefHareketId;
    private String referansTip;
    private Long referansId;
    private Long olusturanId;
    private Long iptalEdenId;
    private LocalDateTime iptalTarihi;
    private String iptalNedeni;
    private LocalDateTime olusturmaTarihi;
}
