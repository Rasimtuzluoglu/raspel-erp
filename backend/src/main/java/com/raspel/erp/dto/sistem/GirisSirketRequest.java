package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Şirket seçimiyle girişi tamamlama isteği (girisToken kısa ömürlü, tek kullanımlık). */
@Data
public class GirisSirketRequest {
    @NotBlank(message = "Giriş oturumu bilgisi zorunludur")
    private String girisToken;

    @NotNull(message = "Şirket seçilmelidir")
    private Long sirketId;

    private Boolean rememberMe;
}
