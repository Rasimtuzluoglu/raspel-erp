package com.raspel.erp.dto.ticaret;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YoneticiOnayDTO {
    private String onayToken;
    private Long kullaniciId;
    private String kullaniciAd;
    private long gecerlilikSaniye;
}
