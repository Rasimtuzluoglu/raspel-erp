package com.raspel.erp.dto.ticaret;

import lombok.*;
import java.math.BigDecimal;

/**
 * Kısmi mal kabul isteği: sipariş kalemi bazında bu sefer teslim alınan miktar.
 * {@code miktar} boşsa kalemin kalan tamamı kabul edilir.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeslimAlinanKalemDTO {
    private Long kalemId;
    private BigDecimal miktar;
    /** Boşsa siparişin (yoksa varsayılan aktif) deposu kullanılır. */
    private Long depoId;
}
