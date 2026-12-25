package com.raspel.erp.service.istisna;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/** Istisna Merkezi zamanlanmis gorevleri: periyodik tespit taramasi ve eskalasyon degerlendirmesi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaZamanlayici {

    private final IstisnaTespitServisi tespitServisi;
    private final IstisnaEskalasyonService eskalasyonService;
    private final SirketRepository sirketRepository;

    @Scheduled(cron = "${app.istisna.tespit-cron:0 */5 * * * *}")
    @SchedulerLock(name = "istisnaTespitTarama", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void tespitTara() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                tespitServisi.tara(s.getId(), null);
            } catch (Exception e) {
                log.warn("Istisna tespit taramasi basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }

    @Scheduled(cron = "${app.istisna.eskalasyon-cron:0 */5 * * * *}")
    @SchedulerLock(name = "istisnaEskalasyon", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public void eskalasyonDegerlendir() {
        List<Sirket> sirketler = sirketRepository.findByAktifTrue();
        if (sirketler == null) return;
        for (Sirket s : sirketler) {
            try {
                eskalasyonService.degerlendir(s.getId());
            } catch (Exception e) {
                log.warn("Istisna eskalasyon degerlendirmesi basarisiz (sirket={}): {}", s.getId(), e.getMessage());
            }
        }
    }
}
