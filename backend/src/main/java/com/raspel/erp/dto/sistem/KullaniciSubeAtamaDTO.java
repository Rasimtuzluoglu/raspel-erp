package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KullaniciSubeAtamaDTO {
    /** Bos liste: kullanici icin sube kisiti yok (sirket geneli) demektir. */
    @NotNull
    private List<Long> subeIds;
    private Long varsayilanSubeId;
}
