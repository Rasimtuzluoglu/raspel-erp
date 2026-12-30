package com.raspel.erp.dto.finans;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VirmanOlusturIstek {

    @NotBlank(message = "Kaynak türü zorunludur")
    private String kaynakTur;

    @NotNull(message = "Kaynak hesap zorunludur")
    private Long kaynakId;

    @NotBlank(message = "Hedef türü zorunludur")
    private String hedefTur;

    @NotNull(message = "Hedef hesap zorunludur")
    private Long hedefId;

    @NotNull(message = "Tutar zorunludur")
    @DecimalMin(value = "0.01", message = "Tutar 0'dan büyük olmalıdır")
    @Digits(integer = 17, fraction = 2, message = "Tutar en fazla 17 tam ve 2 ondalık basamak içerebilir")
    private BigDecimal tutar;

    private LocalDate tarih;

    private LocalDate valorTarihi;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;
}
