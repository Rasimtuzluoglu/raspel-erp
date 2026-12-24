package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/** Sistem Merkezi periyodik işleri: sağlık snapshot, risk taraması, saklama temizliği. */
@Service
@RequiredArgsConstructor
@Slf4j
public class SistemZamanlayici {

    private final SistemSaglikService saglikService;
    private final RiskService riskService;
    private final OturumCihazService oturumCihazService;
    private final ErisimKayitService erisimKayitService;
    private final SirketRepository sirketRepository;

    @Scheduled(fixedDelayString = "${app.sistem.saglik-aralik-ms:300000}", initialDelay = 60000)
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "sistemSaglikSnapshot", lockAtMostFor = "PT4M", lockAtLeastFor = "PT1M")
    public void saglikSnapshot() {
        try {
            saglikService.snapshotAl();
            saglikService.eskiKayitlariTemizle(30);
        } catch (Exception e) {
            log.debug("Sağlık snapshot alınamadı: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "${app.sistem.risk-cron:0 */15 * * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "sistemRiskTarama", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void riskTarama() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                riskService.tara(s.getId(), null);
            } catch (Exception e) {
                log.warn("Risk taraması başarısız (şirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }

    @Scheduled(cron = "${app.sistem.temizlik-cron:0 30 4 * * *}")
    @net.javacrumbs.shedlock.spring.annotation.SchedulerLock(
            name = "sistemMerkeziTemizlik", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void gunlukTemizlik() {
        try {
            oturumCihazService.suresiDolanlariKapat();
            oturumCihazService.eskiKayitlariTemizle(365);
            erisimKayitService.eskiKayitlariTemizle(90);
        } catch (Exception e) {
            log.warn("Sistem merkezi temizlik hatası: {}", e.getMessage());
        }
    }
}
