package com.raspel.erp.repository.ticaret;

import java.math.BigDecimal;

/** Yonetici kokpiti: urun bazinda satis miktari ve cirosu (SQL agregasyonu). */
public interface TopUrunSatisProjeksiyon {
    Long getStokId();
    String getStokKodu();
    String getStokAdi();
    String getAciklama();
    BigDecimal getSatisMiktari();
    BigDecimal getToplamCiro();
}
