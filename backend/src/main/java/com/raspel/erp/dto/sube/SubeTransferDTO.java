package com.raspel.erp.dto.sube;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubeTransferDTO {
    private Long id;
    private Long sirketId;
    private String transferNo;
    private Long kaynakSubeId;
    private String kaynakSubeAd;
    private Long hedefSubeId;
    private String hedefSubeAd;

    @NotNull(message = "Kaynak depo seçilmelidir")
    private Long kaynakDepoId;
    private String kaynakDepoAd;

    @NotNull(message = "Hedef depo seçilmelidir")
    private Long hedefDepoId;
    private String hedefDepoAd;

    private String durum;
    private String aciklama;
    private Long olusturanKullaniciId;
    private String olusturanKullaniciAd;
    private Long onaylayanKullaniciId;
    private String onaylayanKullaniciAd;
    private Long sevkEdenKullaniciId;
    private String sevkEdenKullaniciAd;
    private Long teslimAlanKullaniciId;
    private String teslimAlanKullaniciAd;
    private LocalDateTime onayTarihi;
    private LocalDateTime sevkTarihi;
    private LocalDateTime teslimTarihi;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime guncellemeTarihi;

    @Valid
    @NotEmpty(message = "En az bir transfer kalemi eklenmelidir")
    @Builder.Default
    private List<SubeTransferKalemDTO> kalemler = new ArrayList<>();

    public record RedIstek(String sebep) {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SubeTransferKalemDTO {
        private Long id;
        private Long transferId;
        private Long stokId;
        private String stokKodu;
        private String stokAd;
        private String barkod;
        private String birim;

        @Positive(message = "İstenen miktar 0'dan büyük olmalıdır")
        private BigDecimal istenenMiktar;
        private BigDecimal sevkMiktar;
        private BigDecimal teslimMiktar;
        private BigDecimal fireMiktar;
        private BigDecimal kalanSevk;
        private BigDecimal transitMiktar;
        private String seriNo;
        private String lotNo;
        private LocalDate skt;
        private String aciklama;
    }
}
