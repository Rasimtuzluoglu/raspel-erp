package com.raspel.erp.service.destek;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/** Destek SLA zamanlayicisi: acik taleplerin geciken ilk yanit/cozum hedeflerini tarar. */
@Service
@RequiredArgsConstructor
@Slf4j
public class DestekSlaZamanlayici {

    private final DestekSlaService slaService;
    private final SirketRepository sirketRepository;

    @Scheduled(cron = "${app.destek.sla-cron:0 */10 * * * *}")
    @SchedulerLock(name = "destekSlaKontrol", lockAtMostFor = "PT15M", lockAtLeastFor = "PT1M")
    public void slaKontrol() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                slaService.slaKontrolEt(s.getId());
            } catch (Exception e) {
                log.warn("Destek SLA kontrolu basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
