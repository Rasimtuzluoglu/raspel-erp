package com.raspel.erp.dto.finans;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaDTO {
    private Long id;
    private Long kasaId;
    private String kasaAd;
    private Long sirketId;
    private Long subeId;
    private Long kullaniciId;
    private String kullaniciAd;
    private Long kapanisKullaniciId;
    private String kapanisKullaniciAd;
    private LocalDateTime acilisZamani;
    private LocalDateTime kapanisZamani;
    private String durum;
    private BigDecimal acilisSayim;
    private BigDecimal kapanisSayim;
    private BigDecimal beklenenNakit;
    private BigDecimal fark;
    private String farkAciklama;
    private String aciklama;
    @Builder.Default
    private List<PosVardiyaKupurDTO> acilisKupurler = new ArrayList<>();
    @Builder.Default
    private List<PosVardiyaKupurDTO> kapanisKupurler = new ArrayList<>();
}
