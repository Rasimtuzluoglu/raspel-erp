package com.raspel.erp.dto.sistem;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Canli saha haritasinda personel bazli son konum ve aktif is ozeti. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SahaCanliKonumDTO {

    private Long personelId;
    private String adSoyad;
    private String telefon;
    private String rol;
    private Long kullaniciId;
    private String aracPlaka;
    private SonKonum sonKonum;
    private AktifTeslimat aktifTeslimat;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SonKonum {
        private Double enlem;
        private Double boylam;
        private Double dogruluk;
        private Double hiz;
        private Double yon;
        private String kaynak;
        private Long teslimatId;
        private LocalDateTime olusturmaTarihi;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AktifTeslimat {
        private Long id;
        private String faturaNumarasi;
        private String durum;
        private String musteriAdi;
    }
}
