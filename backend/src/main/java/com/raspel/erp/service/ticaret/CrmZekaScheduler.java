package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Gecelik CRM musteri zekasi isi: musteri metrik snapshot'lari, kisisel ritme
 * dayali risk sinyalleri, yalniz YUKSEK riskte gorev + bildirim, urun birliktelik
 * iliskileri ve dogum gunu/ozel gun ic hatirlatmasi.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrmZekaScheduler {

    private final SirketRepository sirketRepository;
    private final CrmAnalitikService analitikService;

    @Scheduled(cron = "${app.crm.zeka-cron:0 15 6 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "crmZekaGunlukAnaliz", lockAtMostFor = "PT25M", lockAtLeastFor = "PT1M")
    public void gunlukAnaliz() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                analitikService.yenile(s.getId());
            } catch (Exception e) {
                log.warn("CRM zeka gunluk analizi basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
