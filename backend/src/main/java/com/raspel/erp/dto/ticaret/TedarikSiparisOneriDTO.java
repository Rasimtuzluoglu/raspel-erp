package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Tedarikçi bazlı otomatik sipariş önerisi sonucu. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TedarikSiparisOneriDTO {
    private Integer gunSayisi;
    private Integer tedarikSuresiGun;
    private Integer guvenlikGun;
    private BigDecimal toplamTahminiTutar;
    private List<Grup> gruplar;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Grup {
        private Long tedarikciId;
        private String tedarikciAd;
        /** Tedarikçi atanmamış grupta true; UI "Tedarikçi ata" uyarısı gösterir. */
        private boolean tedarikciAtanmamis;
        private int urunSayisi;
        private BigDecimal tahminiTutar;
        @Builder.Default
        private List<Kalem> kalemler = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Kalem {
        private Long stokId;
        private String stokKodu;
        private String ad;
        private String birim;
        private BigDecimal mevcut;
        private BigDecimal minMiktar;
        private BigDecimal gunlukTuketim;
        private Integer tedarikSuresiGun;
        private BigDecimal acikSiparis;
        private BigDecimal oneriMiktar;
        private BigDecimal birimMaliyet;
        private BigDecimal tahminiTutar;
        private Long tedarikciId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaslakIstek {
        private Long tedarikciId;
        @Builder.Default
        private List<TaslakKalem> kalemler = new ArrayList<>();
        private String aciklama;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaslakKalem {
        private Long stokId;
        private BigDecimal miktar;
        private BigDecimal birimFiyat;
        private BigDecimal kdvOrani;
    }
}
