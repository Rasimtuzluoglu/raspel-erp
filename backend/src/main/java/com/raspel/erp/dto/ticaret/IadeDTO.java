package com.raspel.erp.dto.ticaret;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IadeDTO {
    private Long id;
    private Long faturaId;
    private Long subeId;
    private Long cariHesapId;
    private String cariHesapAd;
    /** İade tamamlandığında para iadesi yapılacak kasa (opsiyonel). */
    private Long kasaId;
    /** İade tamamlandığında para iadesi yapılacak banka (opsiyonel). */
    private Long bankaId;
    private String tur;
    private LocalDate tarih;
    private BigDecimal tutar;
    private String aciklama;
    private String durum;
    private Long sirketId;
    private LocalDateTime olusturmaTarihi;
    private String nedenKodu;
    private String nedenAciklama;
    private Long yoneticiOnaylayanId;
    private LocalDateTime yoneticiOnayTarihi;
    private String iadeFisNo;
    /** Onay esigi asan iadelerde TAMAMLANDI icin yonetici onay token'i (istek). */
    private String yoneticiOnayToken;
    /** Sunucu hesaplar: bu iade icin yonetici onayi gerekiyor mu? */
    private Boolean yoneticiOnayGerekli;
    private List<IadeKalemDTO> kalemler;
}
