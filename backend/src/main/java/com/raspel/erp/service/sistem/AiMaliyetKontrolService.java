package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AiKullanimOzetDTO;
import com.raspel.erp.entity.sistem.AiKullanim;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.sistem.AiKullanimRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI maliyet/kontrol katmanı.
 *
 * <p>Maliyetli LLM çağrıları öncesi şirket bazlı günlük sorgu limiti ve aylık
 * tahmini maliyet bütçesi uygulanır; her çağrı (başarılı/başarısız) kaydedilir
 * ve Prometheus metrikleriyle izlenir. Bütçe aşılırsa LLM çağrısı yapılmaz;
 * çağıran katman deterministik kural tabanlı yanıta düşebilir.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AiMaliyetKontrolService {

    private final AiKullanimRepository aiKullanimRepository;

    @Value("${app.ai.gunluk-sorgu-limiti:50}")
    private int gunlukSorguLimiti;

    @Value("${app.ai.aylik-maliyet-butcesi:50.00}")
    private BigDecimal aylikMaliyetButcesi;

    /** Tahmini 1000 token maliyeti (TL); token = (istem + yanıt) / 4. */
    @Value("${app.ai.token-maliyet-tl:0.001}")
    private BigDecimal tokenMaliyeti;

    @Autowired(required = false)
    private MeterRegistry meterRegistry;

    private final ConcurrentHashMap<Long, AtomicReference<Double>> butceOranlari = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public void kontrolEt(Long sirketId, Long kullaniciId, String tur) {
        if (sirketId == null) throw new BusinessException("AI şirket bağlamı bulunamadı");
        LocalDateTime gunBas = LocalDate.now().atStartOfDay();
        long gunluk = aiKullanimRepository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(sirketId, gunBas);
        if (gunluk >= gunlukSorguLimiti) {
            throw new BusinessException("AI_GUNLUK_LIMIT",
                    "Günlük AI sorgu limitine ulaşıldı (" + gunlukSorguLimiti + "). Yarın tekrar deneyin.");
        }
        LocalDateTime ayBas = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        BigDecimal aylik = aiKullanimRepository.toplamMaliyet(sirketId, ayBas);
        if (aylik != null && aylikMaliyetButcesi != null && aylik.compareTo(aylikMaliyetButcesi) >= 0) {
            throw new BusinessException("AI_AYLIK_BUTCE",
                    "Aylık AI maliyet bütçesi tükendi (" + aylikMaliyetButcesi.stripTrailingZeros().toPlainString()
                            + " TL). Kural tabanlı yanıt kullanılıyor.");
        }
    }

    /**
     * Çağrı kaydını yazar, tahmini maliyeti döndürür ve metrikleri günceller.
     * Istem ve yanıt metni kaydedilmez; yalnızca tahmini token/maliyet tutulur.
     */
    public BigDecimal kaydet(Long sirketId, Long kullaniciId, String tur, String model,
                             String istem, String yanit, boolean basarili, String aciklama) {
        int uzunluk = (istem == null ? 0 : istem.length()) + (yanit == null ? 0 : yanit.length());
        int tahminiToken = (int) Math.ceil(uzunluk / 4.0);
        BigDecimal birim = tokenMaliyeti != null ? tokenMaliyeti : BigDecimal.ZERO;
        BigDecimal maliyet = birim.multiply(BigDecimal.valueOf(tahminiToken)).setScale(4, RoundingMode.HALF_UP);
        if (sirketId != null) {
            aiKullanimRepository.save(AiKullanim.builder()
                    .sirketId(sirketId)
                    .kullaniciId(kullaniciId)
                    .tur(tur != null ? tur : "SORGU")
                    .model(model)
                    .tokenTahmini(tahminiToken)
                    .maliyetTahmini(maliyet)
                    .basarili(basarili)
                    .aciklama(aciklama != null && aciklama.length() > 300 ? aciklama.substring(0, 300) : aciklama)
                    .olusturmaTarihi(LocalDateTime.now())
                    .build());
            metrikGuncelle(sirketId, tur != null ? tur : "SORGU", basarili, maliyet);
        }
        return maliyet;
    }

    @Transactional(readOnly = true)
    public AiKullanimOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return AiKullanimOzetDTO.builder()
                    .gunlukKullanim(0L).gunlukLimit(gunlukSorguLimiti)
                    .aylikMaliyet(BigDecimal.ZERO).aylikButce(aylikMaliyetButcesi)
                    .butceKullanimOrani(BigDecimal.ZERO).kalanButce(aylikMaliyetButcesi)
                    .limitAsildi(false).build();
        }
        LocalDateTime gunBas = LocalDate.now().atStartOfDay();
        LocalDateTime ayBas = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        long gunluk = aiKullanimRepository.countBySirketIdAndOlusturmaTarihiGreaterThanEqual(sirketId, gunBas);
        BigDecimal aylik = aiKullanimRepository.toplamMaliyet(sirketId, ayBas);
        if (aylik == null) aylik = BigDecimal.ZERO;
        BigDecimal butce = aylikMaliyetButcesi != null ? aylikMaliyetButcesi : BigDecimal.ZERO;
        BigDecimal oran = butce.signum() > 0
                ? aylik.divide(butce, 4, RoundingMode.HALF_UP).min(BigDecimal.ONE)
                : BigDecimal.ZERO;
        boolean asildi = gunluk >= gunlukSorguLimiti || (butce.signum() > 0 && aylik.compareTo(butce) >= 0);
        return AiKullanimOzetDTO.builder()
                .gunlukKullanim(gunluk)
                .gunlukLimit(gunlukSorguLimiti)
                .aylikMaliyet(aylik.setScale(4, RoundingMode.HALF_UP))
                .aylikButce(butce.setScale(2, RoundingMode.HALF_UP))
                .butceKullanimOrani(oran)
                .kalanButce(butce.subtract(aylik).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP))
                .limitAsildi(asildi)
                .sonKullanim(aiKullanimRepository.sonKullanim(sirketId))
                .build();
    }

    private void metrikGuncelle(Long sirketId, String tur, boolean basarili, BigDecimal maliyet) {
        MeterRegistry registry = meterRegistry;
        if (registry == null) return;
        try {
            registry.counter("raspel.ai.kullanim", "tur", tur, "sonuc", basarili ? "basarili" : "hata").increment();
            if (maliyet != null && maliyet.signum() > 0) {
                registry.counter("raspel.ai.maliyet", "tur", tur).increment(maliyet.doubleValue());
            }
            AiKullanimOzetDTO ozet = ozet(sirketId);
            AtomicReference<Double> ref = butceOranlari.computeIfAbsent(sirketId, id -> {
                AtomicReference<Double> r = new AtomicReference<>(0.0);
                Gauge.builder("raspel.ai.butce.orani", r, AtomicReference::get)
                        .tags(Tags.of("sirket", String.valueOf(id)))
                        .description("AI aylik maliyet butcesi kullanim orani")
                        .register(registry);
                return r;
            });
            ref.set(ozet.getButceKullanimOrani() != null ? ozet.getButceKullanimOrani().doubleValue() : 0.0);
        } catch (Exception e) {
            log.debug("AI metrik guncellenemedi: {}", e.getMessage());
        }
    }
}
