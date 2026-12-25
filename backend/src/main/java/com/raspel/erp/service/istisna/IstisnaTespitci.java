package com.raspel.erp.service.istisna;

import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;

import java.util.List;

/** Istisna kural motoru tespit bileseni. Her kural kodu icin bir uygulama bulunur. */
public interface IstisnaTespitci {

    /** Kural kodu (istisna.kural.kod). */
    String kod();

    /** Aktif tespit adaylarini dondurur (tam tarama). */
    List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural);

    /**
     * Acik bir vakanin kaynak durumu duzeldi mi?
     * @return true: duzeldi, false: halen devam ediyor, null: veriden anlasilamiyor
     */
    default Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        return null;
    }
}
