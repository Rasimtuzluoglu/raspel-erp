package com.raspel.erp.dto.finans;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvansMahsupIstek {

    @NotNull(message = "Avans hareketi zorunludur")
    private Long avansHareketId;

    @NotNull(message = "Fatura zorunludur")
    private Long faturaId;

    /** Boş bırakılırsa min(kalan avans, faturanın açık tutarı) uygulanır. */
    @DecimalMin(value = "0.01", message = "Tutar 0'dan büyük olmalıdır")
    @Digits(integer = 17, fraction = 2, message = "Tutar en fazla 17 tam ve 2 ondalık basamak içerebilir")
    private BigDecimal tutar;

    /** Boş bırakılırsa bugün kullanılır. */
    private LocalDate tarih;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;
}
