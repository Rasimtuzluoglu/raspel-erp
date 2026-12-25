package com.raspel.erp.service.istisna;

import com.raspel.erp.entity.istisna.IstisnaKurali;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Senkronizasyon hatalari Hata Merkezi uzerinden olay olarak gelir (periyodik
 * yeniden tarama yapilmaz; ayni entegrasyon icin tek vaka birlestirilir).
 */
@Component
@RequiredArgsConstructor
public class SenkronizasyonHataTespitci implements IstisnaTespitci {

    @Override
    public String kod() {
        return "SENKRONIZASYON_HATASI";
    }

    @Override
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        return List.of();
    }

    public IstisnaAdayi adayOlustur(String entegrasyon, String mesaj, String endpoint,
                                    String correlationId, Map<String, Object> ek) {
        String ent = IstisnaSabitleri.normalize(entegrasyon);
        if (ent.isBlank()) ent = "GENEL";
        ent = IstisnaSabitleri.sanitize(ent);
        Map<String, Object> kanit = new LinkedHashMap<>();
        kanit.put("entegrasyon", ent);
        kanit.put("mesaj", IstisnaSabitleri.limit(mesaj, 1500));
        kanit.put("endpoint", endpoint);
        kanit.put("correlationId", correlationId);
        if (ek != null) kanit.putAll(ek);
        return IstisnaAdayi.builder()
                .kuralKodu(kod())
                .olayAnahtari("SENKRONIZASYON:" + ent)
                .baslik("Senkronizasyon hatasi: " + ent)
                .aciklama("Entegrasyon senkronizasyonu basarisiz oldu: " + IstisnaSabitleri.limit(mesaj, 1000))
                .kaynakTuru("ENTEGRASYON").kaynakNo(ent)
                .correlationId(correlationId)
                .kanit(kanit).build();
    }
}
