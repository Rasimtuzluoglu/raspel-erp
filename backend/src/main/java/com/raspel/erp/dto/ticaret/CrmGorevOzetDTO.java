package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmGorevOzetDTO {
    private Long id;
    private String baslik;
    private String aciklama;
    private LocalDate bitisTarihi;
    private String oncelik;
    private String durum;
    private String kaynakTur;
    private Long kaynakId;
    private LocalDateTime olusturmaTarihi;
}
