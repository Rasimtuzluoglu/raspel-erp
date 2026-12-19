package com.raspel.erp.dto.sistem;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** İP7 perakende rapor paketi DTO'ları (Z raporu, şube, stok devir, kampanya/sadakat, kasiyer). */
public final class PerakendeRaporDTO {

    private PerakendeRaporDTO() {
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ZRaporuDTO {
        private LocalDate baslangic;
        private LocalDate bitis;
        private Long subeId;
        private int vardiyaSayisi;
        private int acikVardiyaSayisi;
        private int satisAdedi;
        private BigDecimal toplamSatis;
        private BigDecimal nakit;
        private BigDecimal kart;
        private BigDecimal veresiye;
        private BigDecimal diger;
        private BigDecimal iade;
        private BigDecimal iptal;
        private BigDecimal acilisToplam;
        private BigDecimal kapanisToplam;
        private BigDecimal nakitFark;
        @Builder.Default
        private List<VardiyaSatiri> vardiyalar = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VardiyaSatiri {
        private Long vardiyaId;
        private Long kasaId;
        private String kasaAd;
        private Long subeId;
        private String subeAd;
        private Long kasiyerId;
        private String kasiyerAd;
        private LocalDateTime acilisZamani;
        private LocalDateTime kapanisZamani;
        private String durum;
        private BigDecimal acilisSayim;
        private BigDecimal kapanisSayim;
        private BigDecimal beklenenNakit;
        private BigDecimal fark;
        private int satisAdedi;
        private BigDecimal satisToplam;
        private BigDecimal nakit;
        private BigDecimal kart;
        private BigDecimal veresiye;
        private BigDecimal diger;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubePerformansDTO {
        private Long subeId;
        private String subeAd;
        private int satisAdedi;
        private BigDecimal ciro;
        private BigDecimal ortalamaSepet;
        private BigDecimal maliyet;
        private BigDecimal brutKar;
        private BigDecimal marjYuzde;
        private BigDecimal iadeTutari;
        private int iptalAdedi;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StokDevirDTO {
        private Long stokId;
        private String stokKodu;
        private String ad;
        private String birim;
        private BigDecimal mevcut;
        private BigDecimal donemCikis;
        private BigDecimal gunlukTuketim;
        private BigDecimal devirGun;
        private BigDecimal hasarMiktar;
        private BigDecimal hasarOrani;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class KampanyaSadakatDTO {
        private LocalDate baslangic;
        private LocalDate bitis;
        private int faturaSayisi;
        private int etkilenenFaturaSayisi;
        private BigDecimal toplamCiro;
        private BigDecimal kampanyaIndirimi;
        private BigDecimal hediyeCekiTutari;
        private BigDecimal sadakatKullanilanPuan;
        private BigDecimal sadakatKazanilanPuan;
        private BigDecimal degisimKredisiTutari;
        private BigDecimal kampanyaEtkiliCiro;
        private BigDecimal indirimOrani;
        private BigDecimal netEtki;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class KasiyerPerformansDTO {
        private Long kullaniciId;
        private String kullaniciAd;
        private int vardiyaSayisi;
        private int satisAdedi;
        private BigDecimal satisToplam;
        private BigDecimal ortalamaSepet;
        private BigDecimal nakitFark;
        private int iptalAdedi;
    }
}
