package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmAnketDTO {
    private Long id;
    private String baslik;
    private String aciklama;
    private String tur;
    private Boolean aktif;
    private LocalDateTime olusturmaTarihi;
}
