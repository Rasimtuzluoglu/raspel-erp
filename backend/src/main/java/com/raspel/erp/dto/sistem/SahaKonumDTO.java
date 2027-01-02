package com.raspel.erp.dto.sistem;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Kaydedilmis tek bir saha konum kaydi. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SahaKonumDTO {
    private Long id;
    private Long personelId;
    private Double enlem;
    private Double boylam;
    private Double dogruluk;
    private Double hiz;
    private Double yon;
    private String kaynak;
    private Long teslimatId;
    private LocalDateTime olusturmaTarihi;
}
