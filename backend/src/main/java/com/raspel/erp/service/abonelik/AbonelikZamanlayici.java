package com.raspel.erp.service.abonelik;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/** Abonelik zamanlayicisi: vadesi gelen abonelikler icin otomatik fatura uretir. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AbonelikZamanlayici {

    private final AbonelikService abonelikService;
    private final SirketRepository sirketRepository;

    @Scheduled(cron = "${app.abonelik.cron:0 30 6 * * *}")
    @SchedulerLock(name = "abonelikVadesiGelenler", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void vadesiGelenleriTara() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                abonelikService.vadesiGelenleriIsle(s.getId());
            } catch (Exception e) {
                log.warn("Abonelik taramasi basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
