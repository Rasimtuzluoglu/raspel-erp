package com.raspel.erp.dto.finans;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosVardiyaAcilisRequest {
    @NotNull(message = "Kasa secilmelidir")
    private Long kasaId;
    @DecimalMin(value = "0.00", message = "Acilis sayimi negatif olamaz")
    private BigDecimal acilisSayim;
    @Valid
    private List<PosVardiyaKupurDTO> kupurler;
    @jakarta.validation.constraints.Size(max = 500, message = "Aciklama en fazla 500 karakter olabilir")
    private String aciklama;
}
