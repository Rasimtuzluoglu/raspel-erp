package com.raspel.erp.dto.ticaret;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PosKampanyaHesaplamaIstek {

    @NotEmpty(message = "Sepet kalemleri boş olamaz")
    @Valid
    private List<Kalem> kalemler;

    private String kuponKodu;
    private String hediyeCekiKodu;
    /** Seçili cari; segment hedefli kampanyalar için segment kontrolünde kullanılır. */
    private Long cariHesapId;
    @DecimalMin(value = "0.00", message = "Manuel indirim negatif olamaz")
    private BigDecimal manuelIndirim;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Kalem {
        @NotNull(message = "Stok seçilmelidir")
        private Long stokId;
        @NotNull(message = "Adet zorunludur")
        @DecimalMin(value = "0.01", message = "Adet 0'dan büyük olmalıdır")
        private BigDecimal adet;
        @NotNull(message = "Birim fiyat zorunludur")
        @DecimalMin(value = "0.00", message = "Birim fiyat negatif olamaz")
        private BigDecimal birimFiyat;
        private BigDecimal kdvOrani;
    }
}
