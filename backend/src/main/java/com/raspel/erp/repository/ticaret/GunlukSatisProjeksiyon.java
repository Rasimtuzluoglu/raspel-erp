package com.raspel.erp.repository.ticaret;

import java.math.BigDecimal;

/** Yonetici kokpiti: ay icindeki gunlere gore toplam satis cirosu. */
public interface GunlukSatisProjeksiyon {
    Integer getGun();
    BigDecimal getCiro();
}
