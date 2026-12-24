package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.ErisimKaydi;
import com.raspel.erp.repository.sistem.ErisimKaydiRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ErisimKayitService {

    private final ErisimKaydiRepository erisimKaydiRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void kaydet(HttpServletRequest req, HttpServletResponse resp, long sureMs, String correlationId) {
        try {
            Object sirket = req.getAttribute("sirketId");
            Object kullanici = req.getAttribute("kullaniciId");
            Object jti = req.getAttribute("jti");
            ErisimKaydi k = ErisimKaydi.builder()
                    .sirketId(sirket instanceof Number n ? n.longValue() : null)
                    .kullaniciId(kullanici instanceof Number n ? n.longValue() : null)
                    .oturumId(jti != null ? String.valueOf(jti) : null)
                    .cihazId(req.getHeader("X-Device-Id"))
                    .ip(com.raspel.erp.util.IstekYardimci.istemciIp(req))
                    .httpMethod(req.getMethod())
                    .path(limit(req.getRequestURI(), 500))
                    .durumKodu(resp != null ? resp.getStatus() : null)
                    .sureMs(sureMs)
                    .userAgent(limit(req.getHeader("User-Agent"), 500))
                    .correlationId(correlationId)
                    .tarih(LocalDateTime.now())
                    .build();
            erisimKaydiRepository.save(k);
        } catch (Exception e) {
            log.debug("Erişim kaydı yazılamadı: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ara(Long sirketId, Long kullaniciId, String ip, String path, Integer durumKodu,
                                         LocalDate baslangic, LocalDate bitis, int limit) {
        LocalDateTime bas = baslangic != null ? baslangic.atStartOfDay() : LocalDateTime.now().minusDays(7);
        LocalDateTime bit = bitis != null ? bitis.atTime(23, 59, 59) : LocalDateTime.now().plusDays(1);
        Specification<ErisimKaydi> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("sirketId"), sirketId));
            if (kullaniciId != null) ps.add(cb.equal(root.get("kullaniciId"), kullaniciId));
            if (ip != null && !ip.isBlank()) ps.add(cb.like(root.get("ip"), "%" + ip.trim() + "%"));
            if (path != null && !path.isBlank()) ps.add(cb.like(cb.lower(root.get("path")), "%" + path.trim().toLowerCase() + "%"));
            if (durumKodu != null) ps.add(cb.equal(root.get("durumKodu"), durumKodu));
            ps.add(cb.greaterThanOrEqualTo(root.get("tarih"), bas));
            ps.add(cb.lessThanOrEqualTo(root.get("tarih"), bit));
            return cb.and(ps.toArray(Predicate[]::new));
        };
        int boyut = Math.max(1, Math.min(limit, 500));
        return erisimKaydiRepository.findAll(spec,
                        PageRequest.of(0, boyut, Sort.by(Sort.Direction.DESC, "tarih")))
                .getContent().stream().map(this::map).toList();
    }

    private Map<String, Object> map(ErisimKaydi k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("kullaniciId", k.getKullaniciId()); m.put("oturumId", k.getOturumId());
        m.put("cihazId", k.getCihazId()); m.put("ip", k.getIp());
        m.put("method", k.getHttpMethod()); m.put("path", k.getPath());
        m.put("durumKodu", k.getDurumKodu()); m.put("sureMs", k.getSureMs());
        m.put("userAgent", k.getUserAgent()); m.put("correlationId", k.getCorrelationId());
        m.put("tarih", k.getTarih());
        return m;
    }

    @Transactional
    public long eskiKayitlariTemizle(int gun) {
        return erisimKaydiRepository.deleteByTarihBefore(LocalDateTime.now().minusDays(gun));
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
