package com.raspel.erp.dto.ticaret;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketPublicDTO {
    private String baslik;
    private String aciklama;
    private String tur;
    /** AKTIF | TAMAMLANDI | GECERSIZ */
    private String durum;
    private Boolean zatenCevaplandi;
}
