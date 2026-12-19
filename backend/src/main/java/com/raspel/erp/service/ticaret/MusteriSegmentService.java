package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

/**
 * POS kampanyalarında müşteri segmenti hedeflemesi.
 *
 * <p>Segmentler deterministik müşteri verisinden hesaplanır; istemciden gelen
 * segment bilgisine güvenilmez.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MusteriSegmentService {

    public static final String TUM_MUSTERILER = "TUM_MUSTERILER";
    public static final Set<String> GECERLI_SEGMENTLER = Set.of(
            TUM_MUSTERILER, "YENI_MUSTERI", "SADIK_MUSTERI", "BORCLU_MUSTERI", "PUANLI_MUSTERI");

    private static final int SADIK_FATURA_ESIGI = 3;

    private final CariHesapRepository cariHesapRepository;
    private final FaturaRepository faturaRepository;

    public static boolean gecerliMi(String segment) {
        return segment != null && GECERLI_SEGMENTLER.contains(segment.toUpperCase(Locale.ROOT));
    }

    /**
     * Seçili cari verilen segment hedefine uygun mu? Segment boş/TUM_MUSTERILER ise herkes
     * uygundur. Cari yoksa veya başka şirkete aitse segmentli kampanya uygulanmaz (fail-closed).
     */
    public boolean uygunMu(Long sirketId, Long cariHesapId, String segment) {
        if (segment == null || segment.isBlank()) return true;
        String hedef = segment.trim().toUpperCase(Locale.ROOT);
        if (TUM_MUSTERILER.equals(hedef)) return true;
        if (sirketId == null || cariHesapId == null) return false;
        CariHesap cari = cariHesapRepository.findById(cariHesapId).orElse(null);
        if (cari == null) return false;
        if (cari.getSirketId() != null && !sirketId.equals(cari.getSirketId())) return false;
        long tamamlananSatis = faturaRepository.countBySirketIdAndCariHesapIdAndTurAndDurum(
                sirketId, cariHesapId, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI);
        return switch (hedef) {
            case "YENI_MUSTERI" -> tamamlananSatis == 0;
            case "SADIK_MUSTERI" -> tamamlananSatis >= SADIK_FATURA_ESIGI;
            case "BORCLU_MUSTERI" -> cari.getBakiye() != null && cari.getBakiye().signum() < 0;
            case "PUANLI_MUSTERI" -> cari.getSadakatPuan() != null && cari.getSadakatPuan().compareTo(BigDecimal.ZERO) > 0;
            default -> false;
        };
    }
}
