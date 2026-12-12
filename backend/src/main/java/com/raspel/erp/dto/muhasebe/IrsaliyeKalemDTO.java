package com.raspel.erp.dto.muhasebe;

import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IrsaliyeKalemDTO {
    private Long id;
    private Long irsaliyeId;
    private Long stokId;
    private String stokAdi;
    private String aciklama;
    private java.math.BigDecimal miktar;
    private String birim;
    /** Belge anındaki birim fiyat (KDV dahil); faturaya bu değer taşınır. */
    private java.math.BigDecimal birimFiyat;
    /** Belge anındaki KDV oranı (%). */
    private java.math.BigDecimal kdvOrani;
    private LocalDateTime olusturmaTarihi;
}