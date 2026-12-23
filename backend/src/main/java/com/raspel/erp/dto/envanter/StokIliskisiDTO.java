package com.raspel.erp.dto.envanter;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokIliskisiDTO {
    private Long id;
    private Long kaynakStokId;
    private String kaynakAd;
    private String kaynakKod;
    private Long hedefStokId;
    private String hedefAd;
    private String hedefKod;
    private String hedefBirim;
    private BigDecimal hedefMiktar;
    private BigDecimal hedefFiyat;
    private String tur; // UYUMLULUK | ALTERNATIF
    private Integer oncelik;
    private Boolean aktif;
    private String aciklama;
    private LocalDateTime olusturmaTarihi;
}
