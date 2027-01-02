package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkOzetDTO {
    private long taslak;
    private long hazir;
    private long gonderilen;
    private long onaylanan;
    private long reddedilen;
    private long iptal;
    private long toplam;
}
