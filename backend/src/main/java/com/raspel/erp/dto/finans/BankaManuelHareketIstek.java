package com.raspel.erp.dto.finans;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Banka hesabına manuel (defter) hareket ekleme isteği.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankaManuelHareketIstek {

    /** Opsiyonel; null ise bugün. */
    private LocalDate tarih;

    /** Opsiyonel; null ise tarih. */
    private LocalDate valorTarihi;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;

    @DecimalMin(value = "0", message = "Borç negatif olamaz")
    @Digits(integer = 17, fraction = 2, message = "Borç en fazla 2 ondalık basamak olabilir")
    private BigDecimal borc;

    @DecimalMin(value = "0", message = "Alacak negatif olamaz")
    @Digits(integer = 17, fraction = 2, message = "Alacak en fazla 2 ondalık basamak olabilir")
    private BigDecimal alacak;

    /** Opsiyonel doviz kuru (1 doviz = ? TL); verilmezse tarihe gore kur bulunur. */
    @DecimalMin(value = "0.000001", message = "Döviz kuru 0'dan büyük olmalıdır")
    @Digits(integer = 13, fraction = 6, message = "Döviz kuru en fazla 6 ondalık basamak içerebilir")
    private BigDecimal kur;
}
