package com.raspel.erp.dto.sistem;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetOkuyanDTO {
    private Long kullaniciId;
    private String kullaniciAd;
    private String avatarUrl;
    private java.time.Instant okumaTarihi;
}
