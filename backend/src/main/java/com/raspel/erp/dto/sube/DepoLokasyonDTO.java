package com.raspel.erp.dto.sube;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DepoLokasyonDTO {
    private Long id;
    private Long depoId;
    private String depoAd;
    private String kod;
    private String ad;
    private String koridor;
    private String raf;
    private String bolum;
    private String barkod;
    private Boolean aktif;
    private BigDecimal toplamMiktar;
    private List<LokasyonStokDTO> stoklar;

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class LokasyonStokDTO {
        private Long stokId;
        private String stokKodu;
        private String stokAd;
        private String birim;
        private BigDecimal miktar;
    }
}
