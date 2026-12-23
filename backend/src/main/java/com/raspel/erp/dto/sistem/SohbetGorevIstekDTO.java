package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetGorevIstekDTO {
    @Size(max = 200, message = "Gorev basligi en fazla 200 karakter olabilir")
    private String baslik;
    @Size(max = 2000, message = "Gorev aciklamasi en fazla 2000 karakter olabilir")
    private String aciklama;
    private LocalDate bitisTarihi;
    private String oncelik;
    private Long kullaniciId;
}
