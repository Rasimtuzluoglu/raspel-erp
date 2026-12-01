package com.raspel.erp.dto.sistem;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tek bir anomali vakasının (tür + cari) sayfa dışındaki üyeler dahil tam
 * görünümü. Gelen kutusu sayfası yalnız o sayfadaki bulguları taşıdığı için
 * vaka detayı bu uçtan beslenir.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliVakaDTO {
    private String tur;
    private Long cariId;
    private String cariAd;
    private int adet;
    private BigDecimal toplamTutar;
    private int acik;
    private int incelendi;
    private int yokSayildi;
    private int ertelenen;
    private List<AnomaliDTO> uyeler;
}
