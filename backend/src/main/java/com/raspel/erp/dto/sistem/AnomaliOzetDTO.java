package com.raspel.erp.dto.sistem;

import lombok.*;

/** Anomali gelen kutusu ozet sayaclari (global, filtre oncesi). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliOzetDTO {
    private long toplam;
    private long acik;
    private long yuksek;
    private long incelendi;
    private long gizlenen;
    private long ertelenen;
    private long atanmamis;
}
