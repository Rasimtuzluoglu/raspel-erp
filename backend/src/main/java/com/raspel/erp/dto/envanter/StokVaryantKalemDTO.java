package com.raspel.erp.dto.envanter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StokVaryantKalemDTO {
    @NotBlank(message = "Varyant özelliği zorunludur")
    @Size(max = 1000, message = "Varyant özelliği en fazla 1000 karakter olabilir")
    private String varyantOzellikleri;
    @Size(max = 50, message = "Stok kodu en fazla 50 karakter olabilir")
    private String stokKodu;
    @Size(max = 100, message = "Barkod en fazla 100 karakter olabilir")
    private String barkod;
    private BigDecimal fiyat;
    private BigDecimal satisFiyati;
    private BigDecimal miktar;
    private BigDecimal minMiktar;
}
