package com.raspel.erp.service.sistem;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Bulut dosya yedegi zamanlayicisi.
 *
 * <p>Her bes dakikada ayarin "gunlukSaat" degerini kontrol eder; saat geldiyse
 * ve bugun henuz otomatik calismadiysa arka planda yedegi baslatir. Boylece
 * tam saatte uygulama kapaliysa acildiktan sonra telafi eder.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DosyaYedekZamanlayici {

    private final DosyaYedekService dosyaYedekService;

    @Scheduled(cron = "${app.dosya-yedek.kontrol-cron:0 */5 * * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "dosyaYedekZamanlayici", lockAtMostFor = "PT10M", lockAtLeastFor = "PT30S")
    public void kontrolEt() {
        try {
            if (dosyaYedekService.zamanliCalistir()) {
                log.info("Zamanlanmis bulut dosya yedegi baslatildi");
            }
        } catch (Exception e) {
            log.warn("Dosya yedegi zamanlayicisi hata verdi: {}", e.getMessage());
        }
    }
}
