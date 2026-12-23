package com.raspel.erp.dto.envanter;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StokSayimOturumDTO {
    private Long id;
    private Long depoId;
    private String depoAd;
    private String baslik;
    private String durum;
    private String aciklama;
    private LocalDateTime baslangicTarihi;
    private LocalDateTime bitisTarihi;
    private Integer kalemSayisi;
    private Integer farkliKalemSayisi;
    private BigDecimal toplamFark;
    private List<StokSayimDTO> satirlar;
}
