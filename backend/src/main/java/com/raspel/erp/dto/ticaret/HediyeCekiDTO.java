package com.raspel.erp.dto.ticaret;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HediyeCekiDTO {
    private Long id;
    private Long sirketId;
    @Size(max = 50, message = "Kod en fazla 50 karakter olabilir")
    private String kod;
    @NotNull(message = "Tutar zorunludur")
    @DecimalMin(value = "0.01", message = "Tutar 0'dan büyük olmalıdır")
    private BigDecimal tutar;
    private BigDecimal kalanTutar;
    private LocalDate gecerliBaslangic;
    private LocalDate gecerliBitis;
    private Boolean aktif;
    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir")
    private String aciklama;
    private LocalDateTime olusturmaTarihi;
}
