package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;

import java.math.BigDecimal;

/** AI nakit akışı senaryosu girdileri. Hesaplama sunucuda deterministik yapılır. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NakitAkisiSenaryoIstek {
    @Min(value = 7, message = "Projeksiyon en az 7 gün olabilir")
    @Max(value = 180, message = "Projeksiyon en fazla 180 gün olabilir")
    @Builder.Default
    private Integer gunSayisi = 60;

    /** Satış cirosu değişimi (%): -90 ile +200 arası. */
    @DecimalMin(value = "-90.0", message = "Satış değişimi -90% altında olamaz")
    @DecimalMax(value = "200.0", message = "Satış değişimi 200% üzerinde olamaz")
    @Builder.Default
    private BigDecimal satisDegisimYuzde = BigDecimal.ZERO;

    /** Tahsilatların ertelenmesi (gün): 0-90. */
    @Min(value = 0, message = "Tahsilat vadesi negatif olamaz")
    @Max(value = 90, message = "Tahsilat vadesi en fazla 90 gün olabilir")
    @Builder.Default
    private Integer tahsilatVadesiGun = 0;

    /** Tahsilat oranı (%): beklenen tahsilatların ne kadarı gerçekleşir. */
    @DecimalMin(value = "0.0", message = "Tahsilat oranı negatif olamaz")
    @DecimalMax(value = "100.0", message = "Tahsilat oranı 100% üzerinde olamaz")
    @Builder.Default
    private BigDecimal tahsilatOrani = BigDecimal.valueOf(100);

    /** Ödemelerin ertelenmesi (gün): 0-90. */
    @Min(value = 0, message = "Ödeme erteleme negatif olamaz")
    @Max(value = 90, message = "Ödeme erteleme en fazla 90 gün olabilir")
    @Builder.Default
    private Integer odemeErtelemeGun = 0;

    /** Aylık ek gider (günlük eşit yayılır). */
    @DecimalMin(value = "0.0", message = "Ek aylık gider negatif olamaz")
    @Builder.Default
    private BigDecimal ekAylikGider = BigDecimal.ZERO;

    /** İlk güne eklenecek tek seferlik yatırım çıkışı. */
    @DecimalMin(value = "0.0", message = "Yatırım tutarı negatif olamaz")
    @Builder.Default
    private BigDecimal tekSeferlikYatirim = BigDecimal.ZERO;

    /** LLM yorumu istenir mi? (bütçe/limit yoksa kural tabanlı yorum döner) */
    @Builder.Default
    private Boolean aiYorum = true;
}
