package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EbildirgeMutabakatDTO {
    private String donem;
    private String altTur;
    private int personelSayisi;
    private int taslakSayisi;
    private int gonderilenSayisi;
    private int eksikSayisi;
    private List<Satir> satirlar;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Satir {
        private Long personelId;
        private String adSoyad;
        private String tcKimlik;
        private String meslekKodu;
        private Integer primGunSayisi;
        private BigDecimal kazanc;
        private Long bildirimId;
        private String durum;
        private String referansNo;
        private LocalDateTime gonderimTarihi;
    }
}
