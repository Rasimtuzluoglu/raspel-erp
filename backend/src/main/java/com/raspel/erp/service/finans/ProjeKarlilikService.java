package com.raspel.erp.service.finans;

import com.raspel.erp.entity.finans.Masraf;
import com.raspel.erp.entity.sistem.Proje;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.ProjeRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Proje kârlılık raporu: proje bazında kesilmiş SATIS/ALIS faturaları
 * (gelir / gider) ve projeye bağlı masrafları karşılaştırır.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProjeKarlilikService {

    private final ProjeRepository projeRepository;
    private final FaturaRepository faturaRepository;
    private final MasrafRepository masrafRepository;

    /**
     * Proje kârlılığı. Tüm projeler (faaliyet olsun olmasın) satır olarak döner.
     * Gelir = KESILDI + SATIS faturaları, gider = KESILDI + ALIS faturaları,
     * masraf = projeye bağlı masraf kayıtları. Net kâr = gelir - gider - masraf.
     */
    public Map<String, Object> karlilik(Long sirketId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bas = baslangic != null ? baslangic : LocalDate.of(2000, 1, 1);
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        if (bas.isAfter(bit)) {
            throw new BusinessException("Başlangıç tarihi bitiş tarihinden sonra olamaz");
        }

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("baslangic", bas);
        sonuc.put("bitis", bit);

        if (sirketId == null) {
            sonuc.put("projeler", List.of());
            sonuc.put("toplamGelir", para(BigDecimal.ZERO));
            sonuc.put("toplamGider", para(BigDecimal.ZERO));
            sonuc.put("toplamMasraf", para(BigDecimal.ZERO));
            sonuc.put("toplamNetKar", para(BigDecimal.ZERO));
            return sonuc;
        }

        List<Proje> projeler = projeRepository.findBySirketIdOrderByAdAsc(sirketId);
        Map<Long, BigDecimal> gelirMap = new HashMap<>();
        Map<Long, BigDecimal> giderMap = new HashMap<>();
        Map<Long, BigDecimal> masrafMap = new HashMap<>();
        for (Proje p : projeler) {
            gelirMap.put(p.getId(), BigDecimal.ZERO);
            giderMap.put(p.getId(), BigDecimal.ZERO);
            masrafMap.put(p.getId(), BigDecimal.ZERO);
        }

        for (Fatura f : faturaRepository.projeFaturalari(sirketId, bas, bit)) {
            Long projeId = f.getProjeId();
            if (projeId == null || !gelirMap.containsKey(projeId)) continue;
            BigDecimal tutar = f.getGenelToplam() != null ? f.getGenelToplam() : BigDecimal.ZERO;
            if (f.getTur() == Fatura.FaturaTur.SATIS) {
                gelirMap.merge(projeId, tutar, BigDecimal::add);
            } else if (f.getTur() == Fatura.FaturaTur.ALIS) {
                giderMap.merge(projeId, tutar, BigDecimal::add);
            }
        }

        for (Masraf m : masrafRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit)) {
            Long projeId = m.getProjeId();
            if (projeId == null || !masrafMap.containsKey(projeId)) continue;
            BigDecimal tutar = m.getTutar() != null ? m.getTutar() : BigDecimal.ZERO;
            masrafMap.merge(projeId, tutar, BigDecimal::add);
        }

        List<Map<String, Object>> satirlar = new ArrayList<>();
        BigDecimal toplamGelir = BigDecimal.ZERO;
        BigDecimal toplamGider = BigDecimal.ZERO;
        BigDecimal toplamMasraf = BigDecimal.ZERO;
        BigDecimal toplamNetKar = BigDecimal.ZERO;

        for (Proje p : projeler) {
            BigDecimal gelirHam = gelirMap.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal giderHam = giderMap.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal masrafHam = masrafMap.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal netHam = gelirHam.subtract(giderHam).subtract(masrafHam);

            BigDecimal gelir = para(gelirHam);
            BigDecimal gider = para(giderHam);
            BigDecimal masraf = para(masrafHam);
            BigDecimal netKar = para(netHam);
            BigDecimal karMarji = gelirHam.signum() > 0
                    ? netHam.multiply(BigDecimal.valueOf(100))
                            .divide(gelirHam, 2, RoundingMode.HALF_UP)
                    : null;

            Map<String, Object> satir = new LinkedHashMap<>();
            satir.put("projeId", p.getId());
            satir.put("projeAd", p.getAd());
            satir.put("durum", p.getDurum());
            satir.put("gelir", gelir);
            satir.put("gider", gider);
            satir.put("masraf", masraf);
            satir.put("netKar", netKar);
            satir.put("karMarji", karMarji);
            satirlar.add(satir);

            toplamGelir = toplamGelir.add(gelir);
            toplamGider = toplamGider.add(gider);
            toplamMasraf = toplamMasraf.add(masraf);
            toplamNetKar = toplamNetKar.add(netKar);
        }

        satirlar.sort(Comparator
                .comparing((Map<String, Object> s) -> (BigDecimal) s.get("netKar"), Comparator.reverseOrder())
                .thenComparing(s -> s.get("projeAd") != null ? (String) s.get("projeAd") : "",
                        Comparator.nullsLast(String::compareTo)));

        sonuc.put("projeler", satirlar);
        sonuc.put("toplamGelir", para(toplamGelir));
        sonuc.put("toplamGider", para(toplamGider));
        sonuc.put("toplamMasraf", para(toplamMasraf));
        sonuc.put("toplamNetKar", para(toplamNetKar));
        return sonuc;
    }

    private static BigDecimal para(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
