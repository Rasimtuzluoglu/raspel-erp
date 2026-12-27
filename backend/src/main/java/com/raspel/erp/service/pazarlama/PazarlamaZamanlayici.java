package com.raspel.erp.service.pazarlama;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/** Pazarlama zamanlayicisi: zamanlanmis kampanyalari gonderir ve aktif otomasyonlari calistirir. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PazarlamaZamanlayici {

    private final PazarlamaService pazarlamaService;
    private final SirketRepository sirketRepository;

    @Scheduled(cron = "${app.pazarlama.cron:0 */10 * * * *}")
    @SchedulerLock(name = "pazarlamaZamanlayici", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void zamanlananlariTara() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                pazarlamaService.zamanlananlariGonder(s.getId());
            } catch (Exception e) {
                log.warn("Pazarlama zamanlayicisi basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
