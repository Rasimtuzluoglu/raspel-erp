package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetHatirlaticiIstekDTO {
    @Size(max = 200, message = "Hatirlatici basligi en fazla 200 karakter olabilir")
    private String baslik;
    @NotNull(message = "Hatirlatma zamani zorunludur")
    private LocalDateTime hatirlatmaZamani;
    private Long kullaniciId;
}
