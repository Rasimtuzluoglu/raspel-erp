package com.raspel.erp.dto.ik;

import lombok.*;

import java.math.BigDecimal;

/**
 * Yillik izin bakiyesi: hak edis + devir - kullanilan.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IzinHakkiDTO {
    private Long personelId;
    private Integer yil;
    private BigDecimal hakGun;
    private BigDecimal devirGun;
    /** Onaylanmis yillik izin gunleri. */
    private BigDecimal kullanilanGun;
    /** Onay bekleyen yillik izin gunleri (bilgi amacli). */
    private BigDecimal bekleyenGun;
    /** hak + devir - kullanilan. */
    private BigDecimal kalanGun;
    /** Hak, kidemden varsayilan olarak mi hesaplandi? */
    private Boolean varsayilanMi;
    private String aciklama;
}
