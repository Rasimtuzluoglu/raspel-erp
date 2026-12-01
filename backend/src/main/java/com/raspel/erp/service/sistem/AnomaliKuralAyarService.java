package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.AnomaliKuralAyar;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.AnomaliKuralAyarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Tenant bazli anomali kural parametrelerini yonetir. */
@Service
@RequiredArgsConstructor
public class AnomaliKuralAyarService {

    public static final BigDecimal VARSAYILAN_YUKSEK_TUTAR_ESIK = BigDecimal.valueOf(500_000);

    private final AnomaliKuralAyarRepository repository;

    @Transactional(readOnly = true)
    public BigDecimal yuksekTutarEsik(Long sirketId) {
        if (sirketId == null) return VARSAYILAN_YUKSEK_TUTAR_ESIK;
        return repository.findBySirketId(sirketId)
                .map(AnomaliKuralAyar::getYuksekTutarEsik)
                .orElse(VARSAYILAN_YUKSEK_TUTAR_ESIK);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ayar(Long sirketId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("yuksekTutarEsik", yuksekTutarEsik(sirketId));
        m.put("varsayilanYuksekTutarEsik", VARSAYILAN_YUKSEK_TUTAR_ESIK);
        return m;
    }

    @Transactional
    public Map<String, Object> kaydet(Long sirketId, BigDecimal esik, Long kullaniciId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami bulunamadi");
        if (esik == null || esik.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Yuksek tutar esigi sifirdan buyuk olmalidir");
        }
        if (esik.compareTo(BigDecimal.valueOf(1_000_000_000L)) > 0) {
            throw new BusinessException("Yuksek tutar esigi cok buyuk");
        }
        AnomaliKuralAyar ayar = repository.findBySirketId(sirketId)
                .orElseGet(() -> AnomaliKuralAyar.builder()
                        .sirketId(sirketId)
                        .build());
        ayar.setYuksekTutarEsik(esik);
        ayar.setGuncelleyenId(kullaniciId);
        repository.save(ayar);
        return ayar(sirketId);
    }
}
