package com.raspel.erp.dto.sistem;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private Long id;
    private String username;
    private String displayName;
    private String avatarUrl;
    private Long sirketId;
    private String sirketAdi;
    private String companyName;
    private String role;
    private Boolean sahaKullanici;
    private Long personelId;
    /**
     * JWT yalnizca HttpOnly cookie ile tasinir; yanit govdesine asla yazilmaz.
     * Sunucu tarafi cookie olusturmak icin getter'i kullanir.
     */
    @JsonIgnore
    private String token;

    private Boolean twoFactorGerekli;
    private String girisToken;
    private List<SirketDTO> sirketler;

    /** JWT'nin sona ereceği an (epoch ms). İstemci oturum sayacı için kullanılır; token'ın kendisi httpOnly cookie'dedir. */
    private Long tokenExpiresAt;

    /**
     * Sunucu tarafından hesaplanan kalan oturum süresi (ms). İstemci, kendi saatine
     * güvenmek yerine yerel bitişi `Date.now() + expiresInMs` ile hesaplar; böylece
     * istemci/sunucu saat farkı geri sayımı bozamaz.
     */
    private Long expiresInMs;
}