package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Anomali tespit sonuçlarını otomatik olarak bildirir (e-posta ve/veya Slack).
 * Günlük tarama yapar; veriye dayalı gerçek anomalilerde yöneticiyi uyarır.
 * Simülasyon amaçlı "güvenlik" anomalileri bildirime dahil edilmez.
 *
 * <p>Bildirim yalnızca <strong>açık</strong> kayıtları kapsar: kullanıcı bir
 * anomaliyi inceledi, yok saydı veya ertelediyse günlük digest'e tekrar girmez.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnomaliBildirimService {

    private static final Set<String> BILDIRILECEK_TURLER = Set.of(
            "MUKERRER_FATURA", "MUKERRER_ODEME", "YUKSEK_TUTAR"
    );

    /** Seviye sırası: kritik olan digest'in başında görünür. */
    private static final Map<String, Integer> SEVIYE_SIRASI = Map.of(
            "KRITIK", 4, "YUKSEK", 3, "ORTA", 2, "DUSUK", 1
    );

    /** Tek e-postada gösterilecek en fazla anomali satırı. */
    private static final int DIGEST_MAKS_KAYIT = 20;

    private final AnomaliGelenKutusuService anomaliGelenKutusuService;
    private final SirketRepository sirketRepository;
    private final EmailService emailService;
    private final RestTemplate restTemplate;

    @Value("${app.alert.email:}")
    private String alertEmail;

    @Value("${app.alert.slack-webhook:}")
    private String slackWebhook;

    @Scheduled(cron = "0 0 6 * * *")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(name = "anomaliTarama", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void gunlukAnomaliTarama() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        for (Sirket s : sirketler) {
            try {
                List<AnomaliDTO> anomaliler = anomaliGelenKutusuService.tumAnomaliler(s.getId());
                List<AnomaliDTO> bildirilecek = anomaliler.stream()
                        .filter(a -> BILDIRILECEK_TURLER.contains(a.getTur()))
                        .filter(a -> "ACIK".equals(anomaliGelenKutusuService.etkinDurum(a)))
                        .sorted(Comparator.comparingInt(
                                (AnomaliDTO a) -> SEVIYE_SIRASI.getOrDefault(a.getSeviye(), 0)).reversed())
                        .collect(Collectors.toList());
                if (!bildirilecek.isEmpty()) {
                    anomaliBildir(s, bildirilecek);
                }
            } catch (Exception e) {
                log.warn("Anomali taraması başarısız ({}): {}", s.getAd(), e.getMessage());
            }
        }
    }

    public void anomaliBildir(Sirket sirket, List<AnomaliDTO> anomaliler) {
        if (anomaliler == null || anomaliler.isEmpty()) return;

        String ozet = digestOlustur(anomaliler);
        emailGonder(sirket, anomaliler.size(), ozet);
        slackGonder(sirket, anomaliler.size(), ozet);
    }

    private String digestOlustur(List<AnomaliDTO> anomaliler) {
        String satirlar = anomaliler.stream()
                .limit(DIGEST_MAKS_KAYIT)
                .map(a -> String.format("- [%s] %s: %s", a.getSeviye(), a.getBaslik(), a.getAciklama()))
                .collect(Collectors.joining("\n"));
        int kalan = anomaliler.size() - DIGEST_MAKS_KAYIT;
        return kalan > 0
                ? satirlar + String.format("%n... +%d anomali daha", kalan)
                : satirlar;
    }

    private void emailGonder(Sirket sirket, int adet, String ozet) {
        String adres = alertEmail != null && !alertEmail.isBlank() ? alertEmail.trim() : null;
        if (adres == null && sirket != null) {
            adres = sirket.getEmail();
        }
        if (adres == null || adres.isBlank()) {
            log.info("Anomali bildirimi için alıcı e-posta bulunamadı (sirket={})", sirket != null ? sirket.getAd() : "?");
            return;
        }
        try {
            String konu = String.format("RasPel ERP - %d adet anomali tespit edildi", adet);
            String icerik = "Aşağıdaki şüpheli durumlar tespit edildi:\n\n" + ozet
                    + "\n\nDetaylar için Anomaliler ekranına bakın.";
            emailService.emailGonder(adres, konu, icerik);
            log.info("Anomali uyarısı e-postası gönderildi -> {}", adres);
        } catch (Exception e) {
            log.warn("Anomali uyarısı e-postası gönderilemedi: {}", e.getMessage());
        }
    }

    private void slackGonder(Sirket sirket, int adet, String ozet) {
        if (slackWebhook == null || slackWebhook.isBlank()) return;
        try {
            String text = String.format("*RasPel ERP — %d anomali tespit edildi*\n%s", adet, ozet);
            String payload = "{\"text\":\"" + escapeJson(text) + "\"}";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate.postForEntity(slackWebhook, new HttpEntity<>(payload, headers), String.class);
            log.info("Anomali uyarısı Slack'e gönderildi");
        } catch (Exception e) {
            log.warn("Anomali uyarısı Slack'e gönderilemedi: {}", e.getMessage());
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
