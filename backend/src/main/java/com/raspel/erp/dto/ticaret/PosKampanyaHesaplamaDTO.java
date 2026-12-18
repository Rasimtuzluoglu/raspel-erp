package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosKampanyaHesaplamaDTO {
    private BigDecimal araToplam;
    private BigDecimal kampanyaIndirimi;
    private BigDecimal manuelIndirim;
    private BigDecimal hediyeCekiTutari;
    private BigDecimal genelToplam;
    @Builder.Default
    private List<UygulananKampanya> kampanyalar = new ArrayList<>();
    private KuponSonuc kupon;
    private HediyeCekiSonuc hediyeCeki;
    @Builder.Default
    private List<SatirIndirimi> satirIndirimleri = new ArrayList<>();
    private boolean yoneticiOnayiGerekli;
    private BigDecimal yoneticiOnayEsigiTutar;
    private BigDecimal yoneticiOnayEsigiYuzde;
    private BigDecimal manuelIndirimOrani;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UygulananKampanya {
        private Long id;
        private String ad;
        private String tur;
        private String kapsamTuru;
        private String kuponKodu;
        private BigDecimal indirimTutari;
        private String aciklama;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class KuponSonuc {
        private String kod;
        private boolean gecerli;
        private boolean uygulandi;
        private String mesaj;
        private Long kampanyaId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HediyeCekiSonuc {
        private String kod;
        private boolean gecerli;
        private BigDecimal kullanilacakTutar;
        private BigDecimal kalanBakiye;
        private String mesaj;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SatirIndirimi {
        private int sira;
        private Long stokId;
        private BigDecimal kampanyaIndirimi;
    }
}
