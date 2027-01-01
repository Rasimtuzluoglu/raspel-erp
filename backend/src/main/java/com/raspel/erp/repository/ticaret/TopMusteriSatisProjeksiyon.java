package com.raspel.erp.repository.ticaret;

import java.math.BigDecimal;

/** Yonetici kokpiti: musteri bazinda toplam satis ozeti (SQL agregasyonu). */
public interface TopMusteriSatisProjeksiyon {
    Long getCariId();
    String getUnvan();
    BigDecimal getToplamCiro();
    Long getFaturaSayisi();
}
