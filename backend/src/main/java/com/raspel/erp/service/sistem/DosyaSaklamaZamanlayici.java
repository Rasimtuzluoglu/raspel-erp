package com.raspel.erp.service.sistem;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Gunluk dosya saklama temizligi (sohbet 24 ay, kapanmis gorev 36 ay). */
@Service
@RequiredArgsConstructor
@Slf4j
public class DosyaSaklamaZamanlayici {

    private final DosyaSaklamaService dosyaSaklamaService;

    @Scheduled(cron = "${app.saklama.cron:0 45 4 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "dosyaSaklamaTemizligi", lockAtMostFor = "PT45M", lockAtLeastFor = "PT1M")
    public void temizle() {
        try {
            dosyaSaklamaService.temizle();
        } catch (Exception e) {
            log.warn("Dosya saklama temizligi basarisiz: {}", e.getMessage());
        }
    }
}
