package com.raspel.erp.service.sistem;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Saha konum kayitlarinin saklama suresi temizligi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class SahaKonumZamanlayici {

    private final SahaKonumService sahaKonumService;

    @Scheduled(cron = "${app.saha.konum-temizleme-cron:0 15 3 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "sahaKonumTemizligi", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void temizle() {
        try {
            int silinen = sahaKonumService.eskiKayitlariTemizle();
            if (silinen > 0) {
                log.info("Saha konum saklama suresi dolan {} kayit silindi", silinen);
            }
        } catch (Exception e) {
            log.warn("Saha konum temizligi basarisiz: {}", e.getMessage());
        }
    }
}
