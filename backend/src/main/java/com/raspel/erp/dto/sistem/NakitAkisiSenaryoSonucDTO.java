package com.raspel.erp.dto.sistem;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NakitAkisiSenaryoSonucDTO {
    private Integer gunSayisi;
    private BigDecimal baslangicBakiyesi;
    private BigDecimal bazToplamGiris;
    private BigDecimal bazToplamCikis;
    private BigDecimal bazBitisBakiyesi;
    private BigDecimal senaryoToplamGiris;
    private BigDecimal senaryoToplamCikis;
    private BigDecimal senaryoBitisBakiyesi;
    private BigDecimal bazMinimumBakiye;
    private BigDecimal senaryoMinimumBakiye;
    private LocalDate senaryoMinimumTarihi;
    private Integer senaryoNegatifGunSayisi;
    private BigDecimal netEtki;
    private List<String> uyarilar;
    private List<NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO> gunlukAkis;
    private String aiYorum;
    /** LLM | KURAL | YOK */
    private String yorumKaynagi;
    private BigDecimal tahminiMaliyet;
    private String maliyetUyarisi;
}
