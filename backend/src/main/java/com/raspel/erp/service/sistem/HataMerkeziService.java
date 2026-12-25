package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.HataGrubu;
import com.raspel.erp.entity.sistem.HataLog;
import com.raspel.erp.repository.sistem.HataGrubuRepository;
import com.raspel.erp.repository.sistem.HataLogRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class HataMerkeziService {

    private final HataLogRepository hataLogRepository;
    private final HataGrubuRepository hataGrubuRepository;
    private final org.springframework.beans.factory.ObjectProvider<com.raspel.erp.service.istisna.IstisnaOlayYayinlayici>
            istisnaOlayYayinlayiciProvider;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public HataLog kaydet(String kaynak, Long sirketId, Long kullaniciId, String seviye, String tur,
                          String mesaj, String endpoint, String stackTrace, String correlationId,
                          String surum, String userAgent, String httpMethod, String path, Integer httpStatus) {
        String k = kaynak == null || kaynak.isBlank() ? "BACKEND" : kaynak.trim().toUpperCase(Locale.ROOT);
        String sev = seviye == null || seviye.isBlank() ? "ERROR" : seviye.trim().toUpperCase(Locale.ROOT);
        String guvenliMesaj = limit(com.raspel.erp.util.HataMesajiMaskeleyici.maskele(tur, mesaj), 2000);
        String guvenliTur = limit(tur, 200);
        String ep = limit(endpoint != null ? endpoint : (httpMethod != null && path != null ? httpMethod + " " + path : path), 500);
        String parmak = parmakIzi(k, guvenliTur, endpointKisa(ep), guvenliMesaj);
        long sirketKey = sirketId != null ? sirketId : 0L;
        HataGrubu grup = hataGrubuRepository.findFirstBySirketIdAndParmakIzi(sirketKey, parmak)
                .orElseGet(() -> HataGrubu.builder()
                        .sirketId(sirketKey).parmakIzi(parmak).kaynak(k).seviye(sev)
                        .tur(guvenliTur).mesaj(guvenliMesaj).endpoint(ep).modul(modulCoz(path, ep))
                        .sonSurum(surum).build());
        LocalDateTime now = LocalDateTime.now();
        grup.setSonGorulme(now);
        grup.setTekrarSayisi((grup.getTekrarSayisi() == null ? 0 : grup.getTekrarSayisi()) + 1);
        if (surum != null) grup.setSonSurum(surum);
        if (grup.getId() == null) grup.setIlkGorulme(now);
        grup = hataGrubuRepository.save(grup);
        HataLog kayit = HataLog.builder()
                .sirketId(sirketId).tur(guvenliTur).mesaj(guvenliMesaj).endpoint(ep)
                .grupId(grup.getId()).kaynak(k).seviye(sev).stackTrace(limit(stackTrace, 8000))
                .correlationId(limit(correlationId, 80)).kullaniciId(kullaniciId).surum(limit(surum, 40))
                .userAgent(limit(userAgent, 500)).path(limit(path, 500)).httpMethod(limit(httpMethod, 10))
                .httpStatus(httpStatus).olusturmaTarihi(now).build();
        HataLog kaydedilen = hataLogRepository.save(kayit);
        try {
            var istisnaYayinlayici = istisnaOlayYayinlayiciProvider.getIfAvailable();
            if (istisnaYayinlayici != null) {
                istisnaYayinlayici.senkronizasyonHatasiIfApplicable(k, guvenliTur, ep, guvenliMesaj,
                        sirketId, kayit.getCorrelationId(), kullaniciId);
            }
        } catch (Exception e) {
            log.warn("Hata merkezi istisna yayini basarisiz: {}", e.getMessage());
        }
        return kaydedilen;
    }

    private String endpointKisa(String endpoint) {
        if (endpoint == null) return "";
        String e = endpoint;
        int q = e.indexOf('?');
        if (q >= 0) e = e.substring(0, q);
        return limit(e, 200);
    }

    private String modulCoz(String path, String endpoint) {
        String p = path != null ? path : endpoint;
        if (p == null) return "Genel";
        String[] parts = p.split("/");
        for (String s : parts) {
            if (s.isBlank() || "api".equalsIgnoreCase(s)) continue;
            return limit(s, 80);
        }
        return "Genel";
    }

    private String parmakIzi(String kaynak, String tur, String endpoint, String mesaj) {
        try {
            String ham = kaynak + "|" + (tur != null ? tur : "") + "|" + (endpoint != null ? endpoint : "")
                    + "|" + (mesaj != null ? mesaj.substring(0, Math.min(mesaj.length(), 180)) : "");
            byte[] h = MessageDigest.getInstance("SHA-256").digest(ham.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> gruplar(Long sirketId, String kaynak, String durum, String seviye, String q,
                                             LocalDate baslangic, LocalDate bitis, Pageable pageable) {
        Specification<HataGrubu> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("sirketId"), sirketId));
            if (bosDegil(kaynak)) ps.add(cb.equal(root.get("kaynak"), kaynak.toUpperCase(Locale.ROOT)));
            if (bosDegil(durum)) ps.add(cb.equal(root.get("durum"), durum.toUpperCase(Locale.ROOT)));
            if (bosDegil(seviye)) ps.add(cb.equal(root.get("seviye"), seviye.toUpperCase(Locale.ROOT)));
            if (bosDegil(q)) {
                String kalip = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                ps.add(cb.or(cb.like(cb.lower(cb.coalesce(root.get("mesaj"), "")), kalip),
                        cb.like(cb.lower(cb.coalesce(root.get("tur"), "")), kalip),
                        cb.like(cb.lower(cb.coalesce(root.get("endpoint"), "")), kalip),
                        cb.like(cb.lower(cb.coalesce(root.get("modul"), "")), kalip)));
            }
            if (baslangic != null) ps.add(cb.greaterThanOrEqualTo(root.get("sonGorulme"), baslangic.atStartOfDay()));
            if (bitis != null) ps.add(cb.lessThanOrEqualTo(root.get("sonGorulme"), bitis.atTime(LocalTime.MAX)));
            return cb.and(ps.toArray(Predicate[]::new));
        };
        Pageable sayfa = pageable != null && pageable.isPaged() ? pageable
                : PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "sonGorulme"));
        return hataGrubuRepository.findAll(spec, sayfa).map(this::grupMap);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> grupDetay(Long sirketId, Long id) {
        HataGrubu g = hataGrubuRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new com.raspel.erp.exception.ResourceNotFoundException("Hata grubu", id));
        Map<String, Object> m = grupMap(g);
        m.put("olaylar", hataLogRepository.findTop50ByGrupIdOrderByOlusturmaTarihiDescIdDesc(id).stream()
                .map(this::olayMap).toList());
        return m;
    }

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long id, Map<String, Object> body) {
        HataGrubu g = hataGrubuRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new com.raspel.erp.exception.ResourceNotFoundException("Hata grubu", id));
        if (body != null) {
            if (body.get("durum") != null) {
                String d = String.valueOf(body.get("durum")).trim().toUpperCase(Locale.ROOT);
                if (!List.of("YENI", "INCELENIYOR", "COZULDU", "YOK_SAYILDI").contains(d)) {
                    throw new com.raspel.erp.exception.BusinessException("Geçersiz hata durumu");
                }
                g.setDurum(d);
            }
            if (body.get("atananKullaniciId") != null) {
                Object v = body.get("atananKullaniciId");
                g.setAtananKullaniciId(v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v)));
            }
            if (body.get("cozumNotu") != null) g.setCozumNotu(limit(String.valueOf(body.get("cozumNotu")), 1000));
            hataGrubuRepository.save(g);
        }
        return grupMap(g);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        List<HataGrubu> liste = hataGrubuRepository.findAll().stream()
                .filter(g -> Objects.equals(g.getSirketId(), sirketId)).toList();
        Map<String, Long> durum = new LinkedHashMap<>();
        Map<String, Long> kaynak = new LinkedHashMap<>();
        for (String d : List.of("YENI", "INCELENIYOR", "COZULDU", "YOK_SAYILDI")) durum.put(d, 0L);
        for (String k : List.of("BACKEND", "FRONTEND", "JOB")) kaynak.put(k, 0L);
        long toplamTekrar = 0;
        for (HataGrubu g : liste) {
            durum.merge(g.getDurum(), 1L, Long::sum);
            kaynak.merge(g.getKaynak(), 1L, Long::sum);
            toplamTekrar += g.getTekrarSayisi() != null ? g.getTekrarSayisi() : 0;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplamGrup", liste.size());
        m.put("toplamOlay", toplamTekrar);
        m.put("durumDagilimi", durum);
        m.put("kaynakDagilimi", kaynak);
        m.put("son24Saat", hataLogRepository.countByOlusturmaTarihiAfter(LocalDateTime.now().minusHours(24)));
        return m;
    }

    private Map<String, Object> grupMap(HataGrubu g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId()); m.put("parmakIzi", g.getParmakIzi()); m.put("kaynak", g.getKaynak());
        m.put("modul", g.getModul()); m.put("seviye", g.getSeviye()); m.put("tur", g.getTur());
        m.put("mesaj", g.getMesaj()); m.put("endpoint", g.getEndpoint());
        m.put("ilkGorulme", g.getIlkGorulme()); m.put("sonGorulme", g.getSonGorulme());
        m.put("tekrarSayisi", g.getTekrarSayisi()); m.put("durum", g.getDurum());
        m.put("atananKullaniciId", g.getAtananKullaniciId()); m.put("cozumNotu", g.getCozumNotu());
        m.put("sonSurum", g.getSonSurum());
        return m;
    }

    private Map<String, Object> olayMap(HataLog h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId()); m.put("kaynak", h.getKaynak()); m.put("seviye", h.getSeviye());
        m.put("tur", h.getTur()); m.put("mesaj", h.getMesaj()); m.put("endpoint", h.getEndpoint());
        m.put("stackTrace", h.getStackTrace()); m.put("correlationId", h.getCorrelationId());
        m.put("kullaniciId", h.getKullaniciId()); m.put("surum", h.getSurum());
        m.put("userAgent", h.getUserAgent()); m.put("path", h.getPath());
        m.put("httpMethod", h.getHttpMethod()); m.put("httpStatus", h.getHttpStatus());
        m.put("olusturmaTarihi", h.getOlusturmaTarihi());
        return m;
    }

    private static boolean bosDegil(String s) { return s != null && !s.isBlank(); }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
