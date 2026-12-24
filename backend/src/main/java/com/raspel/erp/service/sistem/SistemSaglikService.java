package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.ErisimKaydi;
import com.raspel.erp.entity.sistem.SaglikSnapshot;
import com.raspel.erp.repository.sistem.ErisimKaydiRepository;
import com.raspel.erp.repository.sistem.HataLogRepository;
import com.raspel.erp.repository.sistem.KullaniciOturumuRepository;
import com.raspel.erp.repository.sistem.SaglikSnapshotRepository;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.HealthComponent;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.SystemHealth;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SistemSaglikService {

    private final HealthEndpoint healthEndpoint;
    private final HataLogRepository hataLogRepository;
    private final SaglikSnapshotRepository snapshotRepository;
    private final KullaniciOturumuRepository oturumRepository;
    private final ErisimKaydiRepository erisimKaydiRepository;
    private final ObjectProvider<DataSource> dataSourceProvider;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    @Value("${app.version:}")
    private String surum;

    @Transactional(readOnly = true)
    public Map<String, Object> anlik(Long sirketId) {
        Map<String, Object> m = new LinkedHashMap<>();
        Runtime rt = Runtime.getRuntime();
        long heapUsed = rt.totalMemory() - rt.freeMemory();
        long heapMax = rt.maxMemory();
        BigDecimal heapYuzde = yuzde(heapUsed, heapMax);
        double cpu = 0, systemCpu = 0, load = 0;
        long ramUsed = 0, ramTotal = 0;
        try {
            java.lang.management.OperatingSystemMXBean osmx = ManagementFactory.getOperatingSystemMXBean();
            load = osmx.getSystemLoadAverage();
            if (osmx instanceof com.sun.management.OperatingSystemMXBean sun) {
                try { cpu = sun.getCpuLoad() * 100.0; } catch (Exception ignored) {}
                try { systemCpu = sun.getCpuLoad() * 100.0; } catch (Exception ignored) {}
                try { ramTotal = sun.getTotalMemorySize(); ramUsed = ramTotal - sun.getFreeMemorySize(); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        long diskTotal = 0, diskFree = 0;
        try {
            FileStore fs = Files.getFileStore(Paths.get(".").toAbsolutePath());
            diskTotal = fs.getTotalSpace(); diskFree = fs.getUsableSpace();
        } catch (Exception ignored) {}
        Map<String, Object> bellek = new LinkedHashMap<>();
        bellek.put("kullanilan", heapUsed); bellek.put("toplam", rt.totalMemory());
        bellek.put("max", heapMax); bellek.put("yuzde", scale(heapYuzde));
        Map<String, Object> sistemRam = new LinkedHashMap<>();
        sistemRam.put("kullanilan", ramUsed); sistemRam.put("toplam", ramTotal);
        sistemRam.put("yuzde", scale(yuzde(ramUsed, ramTotal)));
        Map<String, Object> disk = new LinkedHashMap<>();
        disk.put("toplam", diskTotal); disk.put("kullanilabilir", diskFree);
        disk.put("kullanilan", Math.max(0, diskTotal - diskFree));
        disk.put("yuzde", scale(yuzde(diskTotal - diskFree, diskTotal)));

        Map<String, Object> bilesenler = new LinkedHashMap<>();
        String genel = "UP";
        try {
            HealthComponent hc = healthEndpoint.health();
            if (hc != null && hc.getStatus() != null) genel = hc.getStatus().getCode();
            if (hc instanceof SystemHealth sh) {
                sh.getComponents().forEach((n, c) -> {
                    if (c != null && c.getStatus() != null) bilesenler.put(n, c.getStatus().getCode());
                });
            }
        } catch (Exception e) {
            genel = "BILINMIYOR";
        }
        String dbDurum = "DOWN";
        Integer poolAktif = null, poolBos = null, poolBekleyen = null;
        try {
            DataSource ds = dataSourceProvider.getIfAvailable();
            if (ds != null) {
                try (Connection c = ds.getConnection()) {
                    dbDurum = c.isValid(2) ? "UP" : "DOWN";
                }
                if (ds instanceof HikariDataSource hikari) {
                    var mx = hikari.getHikariPoolMXBean();
                    if (mx != null) {
                        poolAktif = mx.getActiveConnections();
                        poolBos = mx.getIdleConnections();
                        poolBekleyen = mx.getThreadsAwaitingConnection();
                    }
                }
            }
        } catch (Exception e) {
            dbDurum = "DOWN";
        }
        String redisDurum = "BILINMIYOR";
        try {
            StringRedisTemplate rt2 = redisTemplateProvider.getIfAvailable();
            if (rt2 != null) {
                String pong = rt2.execute((org.springframework.data.redis.core.RedisCallback<String>) conn -> conn.ping());
                redisDurum = pong != null ? "UP" : "DOWN";
            }
        } catch (Exception e) {
            redisDurum = "DOWN";
        }
        String rabbitDurum = String.valueOf(bilesenler.getOrDefault("rabbit", bilesenler.getOrDefault("rabbitMQ", "BILINMIYOR")));
        long hata24 = hataLogRepository.countByOlusturmaTarihiAfter(LocalDateTime.now().minusHours(24));
        long istek24 = erisimKaydiRepository.count(new Specification<ErisimKaydi>() {
            @Override
            public jakarta.persistence.criteria.Predicate toPredicate(jakarta.persistence.criteria.Root<ErisimKaydi> root,
                                                                      jakarta.persistence.criteria.CriteriaQuery<?> query,
                                                                      jakarta.persistence.criteria.CriteriaBuilder cb) {
                return cb.greaterThanOrEqualTo(root.get("tarih"), LocalDateTime.now().minusHours(24));
            }
        });
        BigDecimal hataOrani = istek24 > 0 ? BigDecimal.valueOf(hata24 * 100.0 / istek24).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        long aktifOturum = oturumRepository.countByAktifTrue();
        if (sirketId != null) {
            long sirketAktif = oturumRepository.findBySirketIdAndAktifTrueOrderBySonAktiviteDesc(sirketId).size();
            m.put("sirketAktifOturum", sirketAktif);
        }
        // Genel durum degerlendirmesi
        if ("DOWN".equals(dbDurum) || "DOWN".equals(redisDurum)) genel = "DOWN";
        else if (!"UP".equals(genel) || heapYuzde.doubleValue() > 90 || yuzde(diskTotal - diskFree, diskTotal).doubleValue() > 90) genel = "DEGRADED";
        else if (heapYuzde.doubleValue() > 75 || yuzde(diskTotal - diskFree, diskTotal).doubleValue() > 80 || hataOrani.doubleValue() > 5) genel = "DEGRADED";

        m.put("durum", genel);
        m.put("surum", surum);
        m.put("uptimeMs", ManagementFactory.getRuntimeMXBean().getUptime());
        m.put("bilesenler", bilesenler);
        m.put("cpu", Map.of("islemYuzde", scale(cpu), "sistemYuzde", scale(systemCpu),
                "loadOrtalama", BigDecimal.valueOf(Math.max(0, load)).setScale(2, RoundingMode.HALF_UP)));
        m.put("bellek", bellek);
        m.put("sistemRam", sistemRam);
        m.put("disk", disk);
        m.put("db", Map.of("durum", dbDurum, "poolAktif", poolAktif != null ? poolAktif : 0,
                "poolBos", poolBos != null ? poolBos : 0, "poolBekleyen", poolBekleyen != null ? poolBekleyen : 0));
        m.put("redis", Map.of("durum", redisDurum));
        m.put("rabbit", Map.of("durum", rabbitDurum));
        m.put("hata24Saat", hata24); m.put("istek24Saat", istek24); m.put("hataOrani", hataOrani);
        m.put("aktifOturum", aktifOturum);
        m.put("zaman", LocalDateTime.now());
        return m;
    }

    @Transactional
    public SaglikSnapshot snapshotAl() {
        Map<String, Object> a = anlik(null);
        @SuppressWarnings("unchecked") Map<String, Object> cpu = (Map<String, Object>) a.get("cpu");
        @SuppressWarnings("unchecked") Map<String, Object> bellek = (Map<String, Object>) a.get("bellek");
        @SuppressWarnings("unchecked") Map<String, Object> ram = (Map<String, Object>) a.get("sistemRam");
        @SuppressWarnings("unchecked") Map<String, Object> disk = (Map<String, Object>) a.get("disk");
        @SuppressWarnings("unchecked") Map<String, Object> db = (Map<String, Object>) a.get("db");
        SaglikSnapshot s = SaglikSnapshot.builder()
                .cpuYuzde(dec(cpu.get("islemYuzde"))).sistemCpu(dec(cpu.get("sistemYuzde")))
                .loadOrtalama(dec(cpu.get("loadOrtalama")))
                .heapKullanilan(((Number) bellek.get("kullanilan")).longValue())
                .heapMax(((Number) bellek.get("max")).longValue())
                .ramKullanilan(((Number) ram.get("kullanilan")).longValue())
                .ramToplam(((Number) ram.get("toplam")).longValue())
                .diskKullanilan(((Number) disk.get("kullanilan")).longValue())
                .diskToplam(((Number) disk.get("toplam")).longValue())
                .dbDurum(String.valueOf(db.get("durum")))
                .dbPoolAktif(((Number) db.get("poolAktif")).intValue())
                .dbPoolBos(((Number) db.get("poolBos")).intValue())
                .dbPoolBekleyen(((Number) db.get("poolBekleyen")).intValue())
                .redisDurum(String.valueOf(((Map<?, ?>) a.get("redis")).get("durum")))
                .rabbitDurum(String.valueOf(((Map<?, ?>) a.get("rabbit")).get("durum")))
                .hataOrani(dec(a.get("hataOrani")))
                .aktifOturum(((Number) a.get("aktifOturum")).intValue())
                .durum(String.valueOf(a.get("durum")))
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        return snapshotRepository.save(s);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gecmis(int saat) {
        int h = Math.max(1, Math.min(saat, 24 * 30));
        return snapshotRepository.findByOlusturmaTarihiAfterOrderByOlusturmaTarihiAsc(LocalDateTime.now().minusHours(h))
                .stream().map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", s.getId()); m.put("cpuYuzde", s.getCpuYuzde()); m.put("sistemCpu", s.getSistemCpu());
                    m.put("loadOrtalama", s.getLoadOrtalama()); m.put("heapKullanilan", s.getHeapKullanilan());
                    m.put("heapMax", s.getHeapMax()); m.put("ramKullanilan", s.getRamKullanilan());
                    m.put("ramToplam", s.getRamToplam()); m.put("diskKullanilan", s.getDiskKullanilan());
                    m.put("diskToplam", s.getDiskToplam()); m.put("dbDurum", s.getDbDurum());
                    m.put("dbPoolAktif", s.getDbPoolAktif()); m.put("dbPoolBos", s.getDbPoolBos());
                    m.put("dbPoolBekleyen", s.getDbPoolBekleyen()); m.put("redisDurum", s.getRedisDurum());
                    m.put("rabbitDurum", s.getRabbitDurum()); m.put("hataOrani", s.getHataOrani());
                    m.put("aktifOturum", s.getAktifOturum()); m.put("durum", s.getDurum());
                    m.put("olusturmaTarihi", s.getOlusturmaTarihi());
                    return m;
                }).toList();
    }

    @Transactional
    public long eskiKayitlariTemizle(int gun) {
        return snapshotRepository.deleteByOlusturmaTarihiBefore(LocalDateTime.now().minusDays(gun));
    }

    private static BigDecimal yuzde(long pay, long payda) {
        if (payda <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(pay * 100.0 / payda).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale(BigDecimal v) {
        if (v == null) return BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal scale(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return BigDecimal.ZERO;
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal dec(Object v) {
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        try { return new BigDecimal(String.valueOf(v)); } catch (Exception e) { return null; }
    }
}
