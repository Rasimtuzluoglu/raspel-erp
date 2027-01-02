package com.raspel.erp.dto.ik;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResmiIkAyarDTO {
    private Long id;
    private String isyeriSicilNo;
    private String isyeriAdi;
    private String isverenUnvan;
}
