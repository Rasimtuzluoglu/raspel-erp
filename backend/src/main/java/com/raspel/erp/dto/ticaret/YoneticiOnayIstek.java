package com.raspel.erp.dto.ticaret;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YoneticiOnayIstek {
    @NotBlank(message = "Yönetici kullanıcı adı zorunludur")
    private String kullaniciAdi;
    @NotBlank(message = "Yönetici şifresi zorunludur")
    private String sifre;
}
