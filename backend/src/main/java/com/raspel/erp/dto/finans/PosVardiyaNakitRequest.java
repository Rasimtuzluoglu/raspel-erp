package com.raspel.erp.dto.finans;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaNakitRequest {
    /** GELIR veya GIDER */
    @NotBlank(message = "Hareket turu secilmelidir")
    private String tur;
    @NotNull(message = "Tutar girilmelidir")
    @DecimalMin(value = "0.01", message = "Tutar 0'dan buyuk olmalidir")
    private BigDecimal tutar;
    @Size(max = 500, message = "Aciklama en fazla 500 karakter olabilir")
    private String aciklama;
}
