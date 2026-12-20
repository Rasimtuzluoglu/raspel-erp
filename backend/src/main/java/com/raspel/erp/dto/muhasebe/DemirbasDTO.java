package com.raspel.erp.dto.muhasebe;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Demirbas karti DTO'su (istek + yanit). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemirbasDTO {

    private Long id;
    private Long sirketId;
    private Long subeId;

    @NotBlank(message = "Demirbas kodu zorunludur")
    private String demirbasKodu;

    @NotBlank(message = "Demirbas adi zorunludur")
    private String ad;

    private String kategori;
    private String seriNo;
    private String marka;
    private String model;
    private Long tedarikciCariId;

    @NotNull(message = "Alis tarihi zorunludur")
    private LocalDate alisTarihi;

    @NotNull(message = "Maliyet bedeli zorunludur")
    @DecimalMin(value = "0.0", message = "Maliyet bedeli negatif olamaz")
    private BigDecimal maliyetBedeli;

    @NotNull(message = "Faydali omur zorunludur")
    @Min(value = 1, message = "Faydali omur en az 1 yil olmalidir")
    private Integer faydaliOmurYil;

    /** NORMAL, AZALAN_BAKIYELER, KIST */
    private String amortismanYontemi;
    private Boolean kistUygula;

    @DecimalMin(value = "0.0", message = "Kalinti deger negatif olamaz")
    private BigDecimal kalintiDeger;

    private BigDecimal birikmisAmortisman;
    private BigDecimal netDefterDegeri;

    /** AKTIF, SATILDI, ISKARTA, TAMAMEN_AMORTIS */
    private String durum;

    private LocalDate cikisTarihi;
    private BigDecimal cikisBedeli;
    private Long sorumluKullaniciId;
    private String aciklama;
    private Long olusturanKullaniciId;
    private LocalDateTime olusturmaTarihi;
    private LocalDateTime guncellemeTarihi;

    /** Detay yanitinda (GET /{id}) doldurulan amortisman plani. */
    private List<DemirbasAmortismanDTO> amortismanlar;
}
