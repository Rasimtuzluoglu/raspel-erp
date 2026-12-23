package com.raspel.erp.dto.ticaret;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class SiparisToplamaDTO {
    private Long id;
    private Long siparisId;
    private String siparisNo;
    private String toplamaNo;
    private Long depoId;
    private String durum;
    private String aciklama;
    private Long olusturanKullaniciId;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime tamamlanmaTarihi;
    private List<KalemDTO> kalemler;

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class KalemDTO {
        private Long id;
        private Long siparisKalemId;
        private Long stokId;
        private String stokKodu;
        private String stokAd;
        private String birim;
        private String izlemeTipi;
        private BigDecimal istenenMiktar;
        private BigDecimal toplananMiktar;
        private BigDecimal kalanMiktar;
        private BigDecimal mevcutStok;
        private BigDecimal kullanilabilirStok;
        private Long seriId;
        private String seriNo;
        private Long lokasyonId;
        private String lokasyonKod;
        private String farkNedeni;
        private String notlar;
        private String durum;
    }
}
