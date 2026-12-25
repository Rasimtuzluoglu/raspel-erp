package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Is sureclerinden gelen anlik olaylari istisna adayina cevirip vaka merkezine iletir.
 * Hata burada yutulur; istisna kaydi ana is akisini bozmaz.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaOlayYayinlayici {

    private final IstisnaVakaService vakaService;
    private final IstisnaKuralService kuralService;
    private final YuksekIskontoTespitci yuksekIskontoTespitci;
    private final TeslimatGecikmesiTespitci teslimatGecikmesiTespitci;
    private final SenkronizasyonHataTespitci senkronizasyonHataTespitci;
    private final FaturaRepository faturaRepo;
    private final TeslimatRepository teslimatRepo;
    private final ObjectMapper objectMapper;

    /**
     * Kredi limiti asimi olayi. Engellenen fatura denemesi rollback olacagi icin
     * bu cagri engelleme hatasindan ONCE yapilir (vaka ayri transaction'da acilir).
     */
    public void krediLimitiAsimi(Long sirketId, Long cariId, String cariAd, BigDecimal borc,
                                 BigDecimal limit, BigDecimal asimTutar, BigDecimal projekteBorc,
                                 String kaynakTuru, Long kaynakId, String kaynakNo,
                                 String olay, Long kullaniciId) {
        if (sirketId == null || cariId == null) return;
        try {
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("cariId", cariId);
            kanit.put("cariAd", cariAd);
            kanit.put("guncelBorc", borc);
            kanit.put("krediLimiti", limit);
            kanit.put("asimTutar", asimTutar);
            kanit.put("projekteBorc", projekteBorc);
            kanit.put("olay", olay);
            kanit.put("kaynakTuru", kaynakTuru);
            kanit.put("kaynakId", kaynakId);
            kanit.put("kaynakNo", kaynakNo);
            kanit.put("tespitTarihi", java.time.LocalDateTime.now().toString());
            String ad = cariAd != null && !cariAd.isBlank() ? cariAd : ("Cari #" + cariId);
            IstisnaAdayi aday = IstisnaAdayi.builder()
                    .kuralKodu("KREDI_LIMITI_ASIMI")
                    .olayAnahtari("KREDI_LIMITI:CARI:" + cariId)
                    .baslik("Kredi limiti asildi: " + ad)
                    .aciklama("Cari borcu " + borc + " TL, kredi limiti " + limit + " TL; asim " + asimTutar
                            + " TL." + (olay != null ? " Olay: " + olay : ""))
                    .kaynakTuru(kaynakTuru != null ? kaynakTuru : "CARI")
                    .kaynakId(kaynakId != null ? kaynakId : cariId)
                    .kaynakNo(kaynakNo != null ? kaynakNo : ad)
                    .correlationId(mdcCorrelation())
                    .onem("YUKSEK")
                    .kanit(kanit).build();
            vakaService.ac(sirketId, aday, kullaniciId, "OTOMATIK");
        } catch (Exception e) {
            log.warn("Kredi limiti istisnasi olusturulamadi (cari={}): {}", cariId, e.getMessage());
        }
    }

    /** Fatura kaydedildikten sonra (commit sonrasi) iskonto esigi kontrolu. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void yuksekIskontoKontrol(Long sirketId, Long faturaId, Long kullaniciId) {
        if (sirketId == null || faturaId == null) return;
        try {
            IstisnaKurali kural = kuralService.kuralBul(sirketId, "YUKSEK_ISKONTO");
            if (kural == null || !Boolean.TRUE.equals(kural.getAktif())) return;
            Fatura f = faturaRepo.findById(faturaId).orElse(null);
            if (f == null || !sirketId.equals(f.getSirketId())) return;
            if (f.getDurum() == Fatura.FaturaDurum.IPTAL) return;
            if (f.getTur() != null && f.getTur() != Fatura.FaturaTur.SATIS) return;
            IstisnaAdayi aday = yuksekIskontoTespitci.adayOlustur(f, kural);
            if (aday != null) vakaService.ac(sirketId, aday, kullaniciId, "OTOMATIK");
        } catch (Exception e) {
            log.warn("Yuksek iskonto istisnasi degerlendirilemedi (fatura={}): {}", faturaId, e.getMessage());
        }
    }

    /** Teslimat gecikmesi olayi (TeslimatGecikmeUyarisiService tarafindan tetiklenir). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void teslimatGecikmesi(Long sirketId, Long teslimatId) {
        if (sirketId == null || teslimatId == null) return;
        try {
            IstisnaKurali kural = kuralService.kuralBul(sirketId, "TESLIMAT_GECIKMESI");
            if (kural == null || !Boolean.TRUE.equals(kural.getAktif())) return;
            Teslimat t = teslimatRepo.findById(teslimatId).orElse(null);
            if (t == null || !sirketId.equals(t.getSirketId())) return;
            IstisnaAdayi aday = teslimatGecikmesiTespitci.adayOlustur(t);
            if (aday != null) vakaService.ac(sirketId, aday, null, "OTOMATIK");
        } catch (Exception e) {
            log.warn("Teslimat gecikmesi istisnasi olusturulamadi (teslimat={}): {}", teslimatId, e.getMessage());
        }
    }

    /** Entegrasyon/senkronizasyon hata olayi (entegrasyon adi bazinda tek vaka). */
    public void senkronizasyonHatasi(Long sirketId, String entegrasyon, String mesaj,
                                     String endpoint, String correlationId, Long kullaniciId) {
        if (sirketId == null) return;
        try {
            IstisnaAdayi aday = senkronizasyonHataTespitci.adayOlustur(
                    entegrasyon, mesaj, endpoint,
                    correlationId != null ? correlationId : mdcCorrelation(), null);
            vakaService.ac(sirketId, aday, kullaniciId, "OTOMATIK");
        } catch (Exception e) {
            log.warn("Senkronizasyon istisnasi olusturulamadi ({}): {}", entegrasyon, e.getMessage());
        }
    }

    /** Basarili senkronizasyon: ilgili entegrasyonun acik hatasi kaynak duzeldi olarak isaretlenir. */
    public void senkronizasyonBasarili(Long sirketId, String entegrasyon) {
        if (sirketId == null) return;
        try {
            String ent = IstisnaSabitleri.sanitize(IstisnaSabitleri.normalize(entegrasyon));
            if (ent.isBlank()) ent = "GENEL";
            vakaService.kaynakDuzeldiByKey(sirketId, "SENKRONIZASYON:" + ent, null);
        } catch (Exception e) {
            log.warn("Senkronizasyon basari isareti islenemedi ({}): {}", entegrasyon, e.getMessage());
        }
    }

    /**
     * Hata Merkezi'ne dusen kayitlardan senkronizasyon/entegrasyon hatalarini
     * istisna merkezine aktarir. Diger hata turleri etkilenmez.
     */
    public void senkronizasyonHatasiIfApplicable(String kaynak, String tur, String endpoint,
                                                 String mesaj, Long sirketId, String correlationId,
                                                 Long kullaniciId) {
        if (sirketId == null) return;
        String k = IstisnaSabitleri.normalize(kaynak);
        String t = IstisnaSabitleri.normalize(tur);
        boolean uygun = "ENTEGRASYON".equals(k) || "JOB".equals(k)
                || t.contains("SENKRON") || t.contains("ENTEGRASYON");
        if (!uygun) return;
        String ent = IstisnaSabitleri.entegrasyonAdi(kaynak, tur, endpoint);
        senkronizasyonHatasi(sirketId, ent, mesaj, endpoint, correlationId, kullaniciId);
    }

    private static String mdcCorrelation() {
        String c = MDC.get("correlationId");
        if (c == null) c = MDC.get("traceId");
        return c;
    }

    @SuppressWarnings("unused")
    private static String upper(String s) {
        return s == null ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
