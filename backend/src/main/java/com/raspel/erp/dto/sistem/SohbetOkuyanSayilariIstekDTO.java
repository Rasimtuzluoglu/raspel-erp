package com.raspel.erp.dto.sistem;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetOkuyanSayilariIstekDTO {
    private Long odaId;
    private List<Long> mesajIdler;
}
