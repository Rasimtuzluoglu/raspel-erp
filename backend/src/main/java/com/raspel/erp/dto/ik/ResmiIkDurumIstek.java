package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkDurumIstek {
    private String durum;
    private String referansNo;
    private LocalDateTime gonderimTarihi;
    private String notlar;
}
