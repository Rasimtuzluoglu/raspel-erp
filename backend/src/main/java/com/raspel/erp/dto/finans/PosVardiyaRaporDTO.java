package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaRaporDTO {
    private Long vardiyaId;
    private Long kasaId;
    private String kasaAd;
    private Long kullaniciId;
    private String kullaniciAd;
    private String durum;
    private LocalDateTime acilisZamani;
    private LocalDateTime kapanisZamani;
    private BigDecimal acilisSayim;
    private BigDecimal nakitGiris;
    private BigDecimal nakitCikis;
    private BigDecimal beklenenNakit;
    private BigDecimal kapanisSayim;
    private BigDecimal fark;
    private String farkAciklama;
    private String aciklama;
    private long satisAdedi;
    private BigDecimal satisToplam;
    @Builder.Default
    private List<PosVardiyaKupurDTO> acilisKupurler = new ArrayList<>();
    @Builder.Default
    private List<PosVardiyaKupurDTO> kapanisKupurler = new ArrayList<>();
    @Builder.Default
    private List<Hareket> hareketler = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Hareket {
        private Long id;
        private LocalDate hareketTarihi;
        private LocalDateTime olusturmaTarihi;
        private String tur;
        private BigDecimal tutar;
        private String aciklama;
        private String kaynakTip;
    }
}
