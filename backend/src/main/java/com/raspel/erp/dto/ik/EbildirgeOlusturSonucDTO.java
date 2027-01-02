package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EbildirgeOlusturSonucDTO {
    private String donem;
    private String altTur;
    private int olusturulan;
    private int guncellenen;
    private int atlanan;
}
