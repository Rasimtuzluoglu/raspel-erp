package com.raspel.erp.dto.sistem;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DurumGuncelleRequest {
    @NotBlank(message = "Durum boş olamaz")
    private String durum;

    private String onaylayan;

    /** Tahsilat için opsiyonel kasa hesabı (yalnızca çek/senet tahsilinde kullanılır). */
    private Long kasaId;

    /** Tahsilat için opsiyonel banka hesabı (yalnızca çek/senet tahsilinde kullanılır). */
    private Long bankaId;

    /** Çek/senet tahsilatında bağlanacak fatura (opsiyonel). */
    private Long faturaId;

    /** Yönetici onayı gereken iade/diğer durum geçişleri için kısa süreli onay token'ı. */
    private String yoneticiOnayToken;
}
