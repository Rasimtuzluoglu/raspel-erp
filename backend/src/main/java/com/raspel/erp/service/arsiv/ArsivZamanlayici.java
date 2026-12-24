package com.raspel.erp.service.arsiv;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Belge arsivi gunluk bakimi: son kullanma / sozlesme bitis hatirlatmalari ve
 * guncel belge surumlerinin periyodik SHA-256 butunluk dogrulamasi.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ArsivZamanlayici {

    private final SirketRepository sirketRepository;
    private final ArsivService arsivService;

    @Scheduled(cron = "${app.arsiv.cron:0 20 7 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "arsivGunlukBakim", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void gunlukBakim() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                arsivService.gunlukBakim(s.getId());
            } catch (Exception e) {
                log.warn("Arsiv gunluk bakim basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
