package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmFiyatGecmisDTO {
    private Long id;
    private Long cariHesapId;
    private Long stokId;
    private String urunAd;
    private BigDecimal eskiFiyat;
    private BigDecimal yeniFiyat;
    private LocalDateTime degisimTarihi;
    private Long degistirenKullaniciId;
    private String degistirenKullaniciAd;
    private String kaynak;
    private String aciklama;
}
