package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.SurumGecmisi;
import com.raspel.erp.repository.sistem.SurumGecmisiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SurumGecmisiService {

    private final SurumGecmisiRepository repository;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.version:}")
    private String surum;
    @Value("${app.build.commit:${BUILD_COMMIT:${GIT_COMMIT:}}}")
    private String commit;
    @Value("${spring.profiles.active:default}")
    private String ortam;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void baslangictaKaydet() {
        try { kaydetBaslangic(); } catch (Exception e) { log.debug("Sürüm geçmişi kaydedilemedi: {}", e.getMessage()); }
    }

    @Transactional
    public void kaydetBaslangic() {
        String surumDegeri = surum == null || surum.isBlank() ? "bilinmiyor" : surum;
        String commitDegeri = commit == null || commit.isBlank() ? null : commit;
        String migrationlar = migrationOzet();
        SurumGecmisi son = repository.findTop100ByOrderByYayinTarihiDescIdDesc().stream().findFirst().orElse(null);
        if (son != null && surumDegeri.equals(son.getSurum())
                && java.util.Objects.equals(commitDegeri, son.getCommitSha())
                && java.util.Objects.equals(migrationlar, son.getMigrationlar())) {
            return;
        }
        repository.save(SurumGecmisi.builder()
                .surum(surumDegeri).commitSha(commitDegeri).yayinTarihi(LocalDateTime.now())
                .ortam(ortam).dagitimTuru("BASLANGIC").uygulayan("sistem")
                .migrationlar(migrationlar).durum("BASARILI").saglikKontrolu("UP")
                .notlar("Uygulama başlangıcında otomatik kayıt").build());
    }

    private String migrationOzet() {
        try {
            List<Map<String, Object>> satirlar = jdbcTemplate.queryForList(
                    "SELECT version, description, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank");
            List<String> parcalar = new ArrayList<>();
            for (Map<String, Object> s : satirlar) {
                parcalar.add("V" + s.get("version") + ":" + s.get("description"));
            }
            String json = String.join(", ", parcalar);
            return json.length() > 3000 ? json.substring(json.length() - 3000) : json;
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> liste() {
        return repository.findTop100ByOrderByYayinTarihiDescIdDesc().stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId()); m.put("surum", s.getSurum()); m.put("commitSha", s.getCommitSha());
            m.put("yayinTarihi", s.getYayinTarihi()); m.put("ortam", s.getOrtam());
            m.put("dagitimTuru", s.getDagitimTuru()); m.put("uygulayan", s.getUygulayan());
            m.put("migrationlar", s.getMigrationlar()); m.put("durum", s.getDurum());
            m.put("saglikKontrolu", s.getSaglikKontrolu()); m.put("notlar", s.getNotlar());
            return m;
        }).toList();
    }
}
