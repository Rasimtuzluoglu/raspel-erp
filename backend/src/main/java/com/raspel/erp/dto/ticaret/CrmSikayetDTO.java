package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmSikayetDTO {
    private Long id;
    private Long cariHesapId;
    private String cariHesapAd;
    private String baslik;
    private String aciklama;
    private String kategori;
    private String oncelik;
    private String durum;
    private String kaynak;
    private Long atananKullaniciId;
    private String atananKullaniciAd;
    private String cozumNotu;
    private Long faturaId;
    private Long siparisId;
    private LocalDateTime acilisTarihi;
    private LocalDateTime cozumTarihi;
    private LocalDateTime slaSonTarihi;
    private String slaDurumu;
    private LocalDateTime olusturmaTarihi;
}
