package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kural tabanli finansal anomali tarayicisi.
 *
 * <p>Kurallar yalnizca yuksek guvenilirlikli sinyaller uretir: ayni gun/ayni
 * fatura ile eslesen kayitlar. Yuksek tutar kurali "anomali" degil, dusuk
 * oncelikli izleme sinyalidir.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class AnomaliTespitEngine {

    private final FaturaRepository faturaRepository;
    private final HareketRepository hareketRepository;
    private final AnomaliKuralAyarService kuralAyarService;

    public List<AnomaliDTO> anomalileriTara(Long sirketId) {
        return anomalileriTara(sirketId, null);
    }

    public List<AnomaliDTO> anomalileriTara(Long sirketId, BigDecimal yuksekTutarEsik) {
        List<AnomaliDTO> anomaliler = new ArrayList<>();

        mukerrerFaturaKontrol(sirketId, anomaliler);
        mukerrerHareketKontrol(sirketId, anomaliler);
        yuksekTutarKontrol(sirketId, yuksekTutarEsik, anomaliler);

        log.info("Finansal anomali taramasi tamamlandi - {} sinyal. SirketId: {}",
                anomaliler.size(), sirketId);
        return anomaliler;
    }

    /**
     * Ayni bulgunun her taramada ayni anahtari uretmesini saglar; kalici
     * "incelendi / yok say" durumu bu anahtara baglanir.
     */
    private static String anahtar(String tur, Long kayitId) {
        return UUID.nameUUIDFromBytes((tur + ":" + kayitId)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    private void mukerrerFaturaKontrol(Long sirketId, List<AnomaliDTO> list) {
        for (Map<String, Object> g : faturaRepository.mukerrerFaturaGruplari(sirketId)) {
            Long ilkId = ((Number) g.get("ilkId")).longValue();
            String ilkNo = g.get("faturaNumarasi") != null
                    ? String.valueOf(g.get("faturaNumarasi"))
                    : faturaNo(ilkId);
            String tarih = g.get("tarih") != null ? String.valueOf(g.get("tarih")) : null;
            long adet = ((Number) g.get("adet")).longValue();
            list.add(AnomaliDTO.builder()
                    .id(anahtar("MUKERRER_FATURA", ilkId))
                    .tur("MUKERRER_FATURA")
                    .seviye("YUKSEK")
                    .baslik("Mükerrer fatura şüphesi")
                    .aciklama(String.format(
                            "%s cari hesabı için aynı gün%s ve aynı tutarda (%s TL) %d adet kesilmiş fatura var.",
                            g.get("cariAd"),
                            tarih != null ? " (" + tarih + ")" : "",
                            g.get("tutar"),
                            adet))
                    .ilgiliKayitId(ilkId)
                    .ilgiliKayitNo(ilkNo)
                    .cariId(g.get("cariId") != null ? ((Number) g.get("cariId")).longValue() : null)
                    .cariAd(g.get("cariAd") != null ? String.valueOf(g.get("cariAd")) : null)
                    .tutar(bigDecimal(g.get("tutar")))
                    .oneri("Fatura numaralarını ve kalemlerini karşılaştırın; gerçek mükerrer kaydı iptal edin.")
                    .tespitTarihi(LocalDateTime.now())
                    .build());
        }
    }

    private void mukerrerHareketKontrol(Long sirketId, List<AnomaliDTO> list) {
        for (Map<String, Object> g : hareketRepository.mukerrerHareketGruplari(sirketId)) {
            Long ilkId = ((Number) g.get("ilkId")).longValue();
            Long faturaId = g.get("faturaId") != null
                    ? ((Number) g.get("faturaId")).longValue()
                    : null;
            String tarih = g.get("tarih") != null ? String.valueOf(g.get("tarih")) : null;
            long adet = ((Number) g.get("adet")).longValue();
            list.add(AnomaliDTO.builder()
                    .id(anahtar("MUKERRER_ODEME", ilkId))
                    .tur("MUKERRER_ODEME")
                    .seviye("YUKSEK")
                    .baslik("Mükerrer ödeme/tahsilat şüphesi")
                    .aciklama(String.format(
                            "%s cari hesabı için %s türünde, aynı gün%s ve aynı fatura/tutarda (%s TL) %d hareket var.",
                            g.get("cariAd"),
                            g.get("tur"),
                            tarih != null ? " (" + tarih + ")" : "",
                            g.get("tutar"),
                            adet))
                    .ilgiliKayitId(ilkId)
                    .ilgiliKayitNo(faturaNo(faturaId))
                    .cariId(g.get("cariId") != null ? ((Number) g.get("cariId")).longValue() : null)
                    .cariAd(g.get("cariAd") != null ? String.valueOf(g.get("cariAd")) : null)
                    .tutar(bigDecimal(g.get("tutar")))
                    .oneri("Fatura ve kasa/banka hareketini karşılaştırın; gerçek mükerrer tahsilatı düzeltin.")
                    .tespitTarihi(LocalDateTime.now())
                    .build());
        }
    }

    private void yuksekTutarKontrol(Long sirketId, BigDecimal esikOverride, List<AnomaliDTO> list) {
        BigDecimal esik = esikOverride != null
                ? esikOverride
                : kuralAyarService.yuksekTutarEsik(sirketId);
        for (Fatura f : faturaRepository.yuksekTutarliFaturalar(sirketId, esik)) {
            list.add(AnomaliDTO.builder()
                    .id(anahtar("YUKSEK_TUTAR", f.getId()))
                    .tur("YUKSEK_TUTAR")
                    .seviye("DUSUK")
                    .baslik("Yüksek tutarlı işlem (izleme)")
                    .aciklama(String.format(
                            "%s numaralı fatura %s TL ile izleme eşiğini (%s TL) aşıyor.",
                            f.getFaturaNumarasi(), f.getGenelToplam(), esik))
                    .ilgiliKayitId(f.getId())
                    .ilgiliKayitNo(f.getFaturaNumarasi())
                    .cariId(f.getCariHesap() != null ? f.getCariHesap().getId() : null)
                    .cariAd(f.getCariHesap() != null ? f.getCariHesap().getAd() : null)
                    .tutar(f.getGenelToplam())
                    .oneri("Faturanın onay ve ödeme durumunu kontrol edin; gerekirse iş akışına ekleyin.")
                    .tespitTarihi(LocalDateTime.now())
                    .build());
        }
    }

    private BigDecimal bigDecimal(Object deger) {
        if (deger == null) return null;
        if (deger instanceof BigDecimal b) return b;
        try {
            return new BigDecimal(String.valueOf(deger));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String faturaNo(Long faturaId) {
        if (faturaId == null) return null;
        return faturaRepository.findById(faturaId)
                .map(Fatura::getFaturaNumarasi)
                .orElse(null);
    }
}
