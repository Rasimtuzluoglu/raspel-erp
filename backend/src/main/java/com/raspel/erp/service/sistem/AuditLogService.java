package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.AuditLog;
import com.raspel.erp.repository.sistem.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final com.raspel.erp.repository.sistem.KullaniciRepository kullaniciRepository;

    public void log(Long kullaniciId, Long sirketId, String islem, String entityAdi, Long entityId, String aciklama, String ipAdresi) {
        log(kullaniciId, sirketId, islem, entityAdi, entityId, aciklama, ipAdresi, null);
    }

    public void log(Long kullaniciId, Long sirketId, String islem, String entityAdi, Long entityId, String aciklama, String ipAdresi, String detay) {
        logRequest(kullaniciId, sirketId, islem, entityAdi, entityId, aciklama, detay, ipAdresi,
                org.slf4j.MDC.get("correlationId") != null ? org.slf4j.MDC.get("correlationId") : org.slf4j.MDC.get("traceId"),
                null, null, null, null, null, null, null, null, null, null, null, true);
    }

    public void logBasit(Long kullaniciId, Long sirketId, String islem, String entityAdi, Long entityId,
                         String aciklama, String detay, String ip, String oturumId, String cihazId,
                         String modul, int riskSkoru) {
        String corr = org.slf4j.MDC.get("correlationId");
        if (corr == null) corr = org.slf4j.MDC.get("traceId");
        logRequest(kullaniciId, sirketId, islem, entityAdi, entityId, aciklama, detay, ip, corr,
                oturumId, cihazId, null, null, null, null, null, "API", modul, null, riskSkoru, true);
    }

    public void logRequest(Long kullaniciId, Long sirketId, String islem, String entityAdi, Long entityId,
                           String aciklama, String detay, String ipAdresi, String correlationId, String oturumId,
                           String cihazId, String httpMethod, String httpPath, Integer httpStatus, Long sureMs,
                           String userAgent, String kaynak, String modul, String uygulamaSurumu, Integer riskSkoru,
                           boolean basarili) {
        synchronized (this) {
            try {
                LocalDateTime simdi = LocalDateTime.now().withNano(0);
                int risk = riskSkoru != null ? riskSkoru : varsayilanRisk(islem, basarili);
                String oncekiHash = null;
                Long zincirSira = null;
                if (sirketId != null) {
                    AuditLog son = auditLogRepository
                            .findTopBySirketIdAndKayitHashIsNotNullOrderByZincirSiraDescIdDesc(sirketId).orElse(null);
                    if (son != null) {
                        oncekiHash = son.getKayitHash();
                        zincirSira = (son.getZincirSira() != null ? son.getZincirSira() : 0L) + 1L;
                    } else {
                        zincirSira = 1L;
                    }
                }
                AuditLog kayit = AuditLog.builder()
                        .kullaniciId(kullaniciId).sirketId(sirketId).islem(islem).entityAdi(entityAdi)
                        .entityId(entityId).aciklama(aciklama).detay(detay).ipAdresi(ipAdresi)
                        .correlationId(correlationId).oturumId(oturumId).cihazId(cihazId)
                        .httpMethod(httpMethod).httpPath(httpPath).httpStatus(httpStatus).sureMs(sureMs)
                        .userAgent(limit(userAgent, 500)).kaynak(kaynak != null ? kaynak : "API")
                        .modul(modul).riskSkoru(risk).basarili(basarili)
                        .uygulamaSurumu(uygulamaSurumu).tarih(simdi)
                        .oncekiHash(oncekiHash)
                        .zincirSira(zincirSira)
                        .build();
                if (sirketId != null) {
                    kayit.setKayitHash(hashHesapla(kayit, oncekiHash));
                }
                auditLogRepository.save(kayit);
            } catch (Exception e) {
                log.warn("Denetim kaydı yazılamadı: {}", e.getMessage());
            }
        }
    }

    private int varsayilanRisk(String islem, boolean basarili) {
        if (!basarili) return 70;
        if (islem == null) return 10;
        return switch (islem.toUpperCase(java.util.Locale.ROOT)) {
            case "SIL" -> 60;
            case "HATA" -> 70;
            case "ARSIVLE", "ARSIVLE_GERI_AL" -> 35;
            case "GUNCELLE" -> 25;
            default -> 10;
        };
    }

    private String hashHesapla(AuditLog a, String oncekiHash) {
        try {
            String ham = String.join("|",
                    String.valueOf(a.getSirketId()), String.valueOf(a.getKullaniciId()),
                    String.valueOf(a.getIslem()), String.valueOf(a.getEntityAdi()), String.valueOf(a.getEntityId()),
                    String.valueOf(a.getTarih()), String.valueOf(a.getCorrelationId()),
                    String.valueOf(a.getAciklama()), String.valueOf(a.getDetay()), String.valueOf(oncekiHash));
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(ham.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> zincirDogrula(Long sirketId) {
        List<AuditLog> liste = auditLogRepository.findBySirketIdAndKayitHashIsNotNullOrderByZincirSiraAscIdAsc(sirketId);
        AuditLog ilk = liste == null || liste.isEmpty() ? null : liste.get(0);
        // Saklama süresi dolan kayıtlar zincirin başından silinebilir. Bu durumda
        // doğrulama ilk KALAN kaydın sırası/hash bağlantısı üzerinden devam eder;
        // aradaki bir kaydın silinmesi hâlâ kopukluk olarak yakalanır.
        long beklenenSira = ilk != null && ilk.getZincirSira() != null ? ilk.getZincirSira() : 1L;
        String beklenenOnceki = ilk != null ? ilk.getOncekiHash() : null;
        long baslangicSira = beklenenSira;
        long kontrolEdilen = 0;
        AuditLog ilkHata = null;
        String neden = null;
        if (ilk != null && beklenenSira == 1L && ilk.getOncekiHash() != null) {
            ilkHata = ilk;
            neden = "Zincir başlangıç kaydının önceki hash'i boş olmalı";
        }
        if (ilkHata == null) {
            for (AuditLog a : liste) {
                kontrolEdilen++;
                if (a.getZincirSira() == null || a.getZincirSira() != beklenenSira) {
                    ilkHata = a; neden = "Zincir sıra kopukluğu (beklenen " + beklenenSira + ", bulunan " + a.getZincirSira() + ")"; break;
                }
                if (!java.util.Objects.equals(beklenenOnceki, a.getOncekiHash())) {
                    ilkHata = a; neden = "Önceki hash uyuşmuyor"; break;
                }
                String hesaplanan = hashHesapla(a, a.getOncekiHash());
                if (hesaplanan == null || !hesaplanan.equals(a.getKayitHash())) {
                    ilkHata = a; neden = "Kayıt hash'i uyuşmuyor"; break;
                }
                beklenenOnceki = a.getKayitHash();
                beklenenSira++;
            }
        }
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("sirketId", sirketId);
        m.put("baslangicSira", baslangicSira);
        m.put("kontrolEdilen", kontrolEdilen);
        m.put("gecerli", ilkHata == null);
        m.put("bozukKayitId", ilkHata != null ? ilkHata.getId() : null);
        m.put("neden", neden);
        return m;
    }

/**
 * Finansal kayıt silmelerinde zengin denetim izi bırakır: silinen tutar/tür/cari gibi
 * detaylar AOP kaydının yanı sıra aciklama alanına yazılır (Denetim ekranında görünür).
 *
 * <p><b>Transaction izolasyonu:</b> {@code REQUIRES_NEW} ile ayrı transaction'da
 * yazılır. Bu metot, kaydı silen iş transaction'ının İÇİNDEN çağrılıyor
 * (CariHesapService, MuhasebeService, KasaService, HareketService). Varsayılan
 * propagation ile denetim kaydı iş transaction'ına katılırdı; işlem rollback
 * olursa "bu kaydı silme denemesi" izi de geri alınırdı — yani denetim izinde
 * silme girişimi hiç görünmezdi. Finansal denetim izi iş başarısından bağımsız
 * olmalıdır.
 */
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void finansalSilmeLog(String entityAdi, Long entityId, String detay) {
        try {
            HttpServletRequest req = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            Long kullaniciId = (Long) req.getAttribute("kullaniciId");
            Long sirketId = (Long) req.getAttribute("sirketId");
            log(kullaniciId, sirketId, "SIL", entityAdi, entityId, detay,
                    com.raspel.erp.util.IstekYardimci.istemciIp(req));
        } catch (IllegalStateException e) {
            // Request context yok (scheduler/dahili çağrı) — kayıt yine de yazılır,
            // yalnızca aktör bilgisi boş kalır.
            log.warn("Finansal silme denetimi request bağlamı olmadan yazıldı ({}:{}): {}",
                    entityAdi, entityId, e.getMessage());
            log(null, null, "SIL", entityAdi, entityId, detay, null);
        } catch (Exception e) {
            // Denetim yazımı asla sessizce yutulmaz; en azından ERROR seviyesinde iz bırak.
            log.error("Finansal silme denetim kaydı yazılamadı ({}:{})", entityAdi, entityId, e);
        }
    }

    public Page<AuditLog> filtreliGetir(Long sirketId, Long kullaniciId, String islem, String entityAdi,
                                         Long entityId, Boolean riskli, String q,
                                         LocalDate baslangicTarih, LocalDate bitisTarih, Pageable pageable) {
        // Tenant baglami yoksa tum sirketlerin denetim kayitlari donmez (fail-closed).
        if (sirketId == null) {
            log.warn("Denetim kaydi sorgusu sirket baglami olmadan yapildi; bos sonuc donuldu.");
            return Page.empty(pageable);
        }
        LocalDateTime baslangic = baslangicTarih != null ? baslangicTarih.atStartOfDay() : null;
        LocalDateTime bitis = bitisTarih != null ? bitisTarih.atTime(LocalTime.MAX) : null;
        return auditLogRepository.filtreliGetir(sirketId, kullaniciId, islem, entityAdi, entityId,
                Boolean.TRUE.equals(riskli), com.raspel.erp.util.AramaTemizleyici.like(q),
                baslangic, bitis, pageable);
    }

    /** Denetim kayıtlarını kullanıcı adıyla zenginleştirerek DTO döndürür. */
    public Page<com.raspel.erp.dto.sistem.AuditLogDTO> filtreliGetirDTO(Long sirketId, Long kullaniciId, String islem,
                                                                        String entityAdi, Long entityId, Boolean riskli,
                                                                        String q, LocalDate baslangicTarih,
                                                                        LocalDate bitisTarih, Pageable pageable) {
        Page<AuditLog> sayfa = filtreliGetir(sirketId, kullaniciId, islem, entityAdi, entityId, riskli, q,
                baslangicTarih, bitisTarih, pageable);
        // Görünen adları tek sorguda çöz.
        java.util.Set<Long> idler = sayfa.getContent().stream()
                .map(AuditLog::getKullaniciId).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Map<Long, String> adlar = idler.isEmpty() ? java.util.Map.of()
                : kullaniciRepository.findAllById(idler).stream()
                    .collect(java.util.stream.Collectors.toMap(
                            com.raspel.erp.entity.sistem.Kullanici::getId,
                            u -> u.getDisplayName() != null && !u.getDisplayName().isBlank()
                                    ? u.getDisplayName() : u.getUsername()));
        return sayfa.map(a -> com.raspel.erp.dto.sistem.AuditLogDTO.builder()
                .id(a.getId()).kullaniciId(a.getKullaniciId())
                .kullaniciAdi(a.getKullaniciId() != null ? adlar.get(a.getKullaniciId()) : null)
                .sirketId(a.getSirketId()).islem(a.getIslem()).entityAdi(a.getEntityAdi())
                .entityId(a.getEntityId()).aciklama(a.getAciklama()).detay(a.getDetay())
                .ipAdresi(a.getIpAdresi()).tarih(a.getTarih()).build());
    }

    /**
     * Filtreli KPI özeti: işlem tipine göre sayımlar ve toplam. {@code islem}
     * filtresi dağılımı gösterebilmek için uygulanmaz.
     */
    public com.raspel.erp.dto.sistem.AuditLogOzetDTO ozet(Long sirketId, Long kullaniciId, String entityAdi,
                                                          Long entityId, String q,
                                                          LocalDate baslangicTarih, LocalDate bitisTarih) {
        if (sirketId == null) {
            return com.raspel.erp.dto.sistem.AuditLogOzetDTO.builder()
                    .toplam(0).islemBazli(java.util.Map.of()).build();
        }
        LocalDateTime baslangic = baslangicTarih != null ? baslangicTarih.atStartOfDay() : null;
        LocalDateTime bitis = bitisTarih != null ? bitisTarih.atTime(LocalTime.MAX) : null;
        List<Object[]> satirlar = auditLogRepository.ozetIslem(sirketId, kullaniciId, entityAdi, entityId,
                com.raspel.erp.util.AramaTemizleyici.like(q), baslangic, bitis);
        java.util.Map<String, Long> islemBazli = new java.util.LinkedHashMap<>();
        long toplam = 0;
        for (Object[] s : satirlar) {
            long adet = ((Number) s[1]).longValue();
            islemBazli.put((String) s[0], adet);
            toplam += adet;
        }
        return com.raspel.erp.dto.sistem.AuditLogOzetDTO.builder()
                .toplam(toplam).islemBazli(islemBazli).build();
    }

    public List<String> islemTipleri(Long sirketId) {
        if (sirketId == null) return List.of();
        return auditLogRepository.findDistinctIslem(sirketId);
    }

    public List<String> entityListesi(Long sirketId) {
        if (sirketId == null) return List.of();
        return auditLogRepository.findDistinctEntityAdi(sirketId);
    }
}
