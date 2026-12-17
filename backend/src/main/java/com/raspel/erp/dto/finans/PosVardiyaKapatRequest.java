package com.raspel.erp.dto.finans;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaKapatRequest {
    @DecimalMin(value = "0.00", message = "Kapanis sayimi negatif olamaz")
    private BigDecimal kapanisSayim;
    @Valid
    private List<PosVardiyaKupurDTO> kupurler;
    @Size(max = 500, message = "Fark aciklamasi en fazla 500 karakter olabilir")
    private String farkAciklama;
}
