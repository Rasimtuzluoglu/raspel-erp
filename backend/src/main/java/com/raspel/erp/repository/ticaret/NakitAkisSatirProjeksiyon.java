package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.Fatura;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Nakit akisi projeksiyonu icin acik fatura basligi satiri (kalemler yuklenmez). */
public interface NakitAkisSatirProjeksiyon {
    Fatura.FaturaTur getTur();
    LocalDate getVadeTarihi();
    LocalDate getTarih();
    BigDecimal getKalanTutar();
}
