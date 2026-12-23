package com.raspel.erp.dto.ticaret;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrmMemnuniyetOzetDTO {
    private BigDecimal nps;
    private BigDecimal csat;
    private Integer cevapSayisi;
    private Integer npsCevapSayisi;
    private Integer csatCevapSayisi;
    @Builder.Default
    private List<CrmAnketCevapDTO> sonCevaplar = new ArrayList<>();
}
