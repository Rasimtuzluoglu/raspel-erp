package com.raspel.erp.service.calisma;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Gunluk calisma yonetimi bakimi: tekrarlayan gorev uretimi, teslim
 * hatirlatmalari ve gecikme bildirimleri. ShedLock ile tek dugumde calisir.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CalismaZamanlayici {

    private final SirketRepository sirketRepository;
    private final CalismaService calismaService;

    @Scheduled(cron = "${app.calisma.cron:0 5 7 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "calismaGunlukBakim", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void gunlukBakim() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                calismaService.gunlukBakim(s.getId());
            } catch (Exception e) {
                log.warn("Calisma gunluk bakim basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
