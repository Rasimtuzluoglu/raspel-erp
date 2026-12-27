package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Oturum açıkken şirket değiştirme isteği. */
@Data
public class SirketDegistirRequest {
    @NotNull(message = "Şirket seçilmelidir")
    private Long sirketId;

    private Boolean rememberMe;
}
