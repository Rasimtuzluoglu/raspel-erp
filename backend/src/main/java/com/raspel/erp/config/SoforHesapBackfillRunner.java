package com.raspel.erp.config;

import com.raspel.erp.service.ik.SoforHesapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Daha once kullanici hesabi baglanmadan kaydedilmis SOFOR personelleri icin
 * eksik DRIVER hesaplarini tamamlar. Boylece bu personeller sevk/fatura/siparis
 * ekranlarindaki sofor listelerinde gorunur.
 */
@Component
@Order(20)
@RequiredArgsConstructor
@Slf4j
public class SoforHesapBackfillRunner implements ApplicationRunner {

    private final SoforHesapService soforHesapService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int tamamlanan = soforHesapService.eksikSoforHesaplariniTamamla();
            if (tamamlanan > 0) {
                log.info("{} sofor personeli icin surucu hesabi olusturuldu", tamamlanan);
            }
        } catch (Exception e) {
            log.warn("Sofor hesaplari tamamlanamadi: {}", e.getMessage());
        }
    }
}
