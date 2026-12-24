package com.raspel.erp.service.sistem;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.sistem.AuditLog;
import com.raspel.erp.entity.sistem.ErisimKaydi;
import com.raspel.erp.entity.sistem.HataLog;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.VeriDegisikligi;
import com.raspel.erp.repository.sistem.AuditLogRepository;
import com.raspel.erp.repository.sistem.ErisimKaydiRepository;
import com.raspel.erp.repository.sistem.HataLogRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.VeriDegisikligiRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditExplorerService {

    private final AuditLogRepository auditLogRepository;
    private final VeriDegisikligiRepository veriDegisikligiRepository;
    private final HataLogRepository hataLogRepository;
    private final ErisimKaydiRepository erisimKaydiRepository;
    private final KullaniciRepository kullaniciRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public record Filtre(Long kullaniciId, String islem, String entityAdi, Long entityId, String correlationId,
                         String modul, String kaynak, Boolean basarili, Boolean riskli, String q,
                         LocalDate baslangic, LocalDate bitis, Integer minRisk) {}

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> ara(Long sirketId, Filtre f, Pageable pageable) {
        Pageable sayfa = pageable != null && pageable.isPaged() ? pageable
                : PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "tarih", "id"));
        Specification<AuditLog> spec = spec(sirketId, f);
        Page<AuditLog> sonuc = auditLogRepository.findAll(spec, sayfa);
        Map<Long, String> adlar = kullaniciAdlari(sonuc.getContent().stream().map(AuditLog::getKullaniciId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        return sonuc.map(a -> map(a, adlar));
    }

    private Specification<AuditLog> spec(Long sirketId, Filtre f) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("sirketId"), sirketId));
            if (f != null) {
                if (f.kullaniciId() != null) ps.add(cb.equal(root.get("kullaniciId"), f.kullaniciId()));
                if (bosDegil(f.islem())) ps.add(cb.equal(root.get("islem"), f.islem().toUpperCase(Locale.ROOT)));
                if (bosDegil(f.entityAdi())) ps.add(cb.equal(root.get("entityAdi"), f.entityAdi()));
                if (f.entityId() != null) ps.add(cb.equal(root.get("entityId"), f.entityId()));
                if (bosDegil(f.correlationId())) ps.add(cb.equal(root.get("correlationId"), f.correlationId()));
                if (bosDegil(f.modul())) ps.add(cb.equal(root.get("modul"), f.modul()));
                if (bosDegil(f.kaynak())) ps.add(cb.equal(root.get("kaynak"), f.kaynak().toUpperCase(Locale.ROOT)));
                if (f.basarili() != null) ps.add(cb.equal(root.get("basarili"), f.basarili()));
                if (Boolean.TRUE.equals(f.riskli())) ps.add(cb.greaterThanOrEqualTo(root.get("riskSkoru"), 60));
                if (f.minRisk() != null) ps.add(cb.greaterThanOrEqualTo(root.get("riskSkoru"), f.minRisk()));
                if (bosDegil(f.q())) {
                    String kalip = "%" + f.q().trim().toLowerCase(Locale.ROOT).replace("%", "\\%").replace("_", "\\_") + "%";
                    ps.add(cb.or(
                            cb.like(cb.lower(cb.coalesce(root.get("aciklama"), "")), kalip, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.get("entityAdi"), "")), kalip, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.get("ipAdresi"), "")), kalip, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.get("httpPath"), "")), kalip, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.get("correlationId"), "")), kalip, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.get("aciklama"), "")), kalip, '\\')
                    ));
                }
                if (f.baslangic() != null) ps.add(cb.greaterThanOrEqualTo(root.get("tarih"), f.baslangic().atStartOfDay()));
                if (f.bitis() != null) ps.add(cb.lessThanOrEqualTo(root.get("tarih"), f.bitis().atTime(LocalTime.MAX)));
            }
            return cb.and(ps.toArray(Predicate[]::new));
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> olay(Long sirketId, Long id) {
        AuditLog a = auditLogRepository.findById(id).orElse(null);
        if (a == null || !Objects.equals(sirketId, a.getSirketId())) return null;
        Map<Long, String> adlar = kullaniciAdlari(Set.of(a.getKullaniciId() != null ? a.getKullaniciId() : -1L));
        Map<String, Object> m = map(a, adlar);
        String corr = a.getCorrelationId();
        if (corr != null) {
            m.put("degisiklikler", degisiklikListesi(veriDegisikligiRepository
                    .findBySirketIdAndCorrelationIdOrderByOlusturmaTarihiAscIdAsc(sirketId, corr)));
            m.put("ilgiliHatalar", hataLogRepository.findAll().stream()
                    .filter(h -> sirketId.equals(h.getSirketId()) && corr.equals(h.getCorrelationId()))
                    .limit(20).map(this::hataMap).toList());
        }
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> iz(Long sirketId, String correlationId) {
        List<AuditLog> auditler = auditLogRepository.findBySirketIdAndCorrelationIdOrderByTarihAscIdAsc(sirketId, correlationId);
        List<VeriDegisikligi> degisiklikler = veriDegisikligiRepository
                .findBySirketIdAndCorrelationIdOrderByOlusturmaTarihiAscIdAsc(sirketId, correlationId);
        List<ErisimKaydi> erisimler = erisimKaydiRepository
                .findBySirketIdAndCorrelationIdOrderByTarihAscIdAsc(sirketId, correlationId);
        Map<Long, String> adlar = kullaniciAdlari(auditler.stream().map(AuditLog::getKullaniciId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("correlationId", correlationId);
        m.put("olaylar", auditler.stream().map(a -> map(a, adlar)).toList());
        m.put("degisiklikler", degisiklikListesi(degisiklikler));
        m.put("erisimler", erisimler.stream().map(this::erisimMap).toList());
        m.put("ilgiliHatalar", hataLogRepository.findAll().stream()
                .filter(h -> sirketId.equals(h.getSirketId()) && correlationId.equals(h.getCorrelationId()))
                .limit(20).map(this::hataMap).toList());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> kayitGecmisi(Long sirketId, String varlikTuru, String varlikId) {
        List<VeriDegisikligi> degisiklikler = veriDegisikligiRepository
                .findBySirketIdAndVarlikTuruAndVarlikIdOrderByOlusturmaTarihiDescIdDesc(sirketId, varlikTuru, varlikId);
        Long numericId = null;
        try { numericId = Long.parseLong(varlikId); } catch (Exception ignored) {}
        final Long eid = numericId;
        List<AuditLog> auditler = (eid == null ? List.<AuditLog>of()
                : auditLogRepository.findTop200BySirketIdAndEntityAdiAndEntityIdOrderByTarihDescIdDesc(sirketId, varlikTuru, eid));
        Map<Long, String> adlar = kullaniciAdlari(auditler.stream().map(AuditLog::getKullaniciId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("varlikTuru", varlikTuru);
        m.put("varlikId", varlikId);
        m.put("degisiklikler", degisiklikListesi(degisiklikler));
        m.put("olaylar", auditler.stream().map(a -> map(a, adlar)).toList());
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> degisiklikler(Long sirketId, String varlikTuru, String varlikId,
                                                  String correlationId, Long kullaniciId, String q,
                                                  LocalDate baslangic, LocalDate bitis, int limit) {
        Specification<VeriDegisikligi> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("sirketId"), sirketId));
            if (bosDegil(varlikTuru)) ps.add(cb.equal(root.get("varlikTuru"), varlikTuru));
            if (bosDegil(varlikId)) ps.add(cb.equal(root.get("varlikId"), varlikId));
            if (bosDegil(correlationId)) ps.add(cb.equal(root.get("correlationId"), correlationId));
            if (kullaniciId != null) ps.add(cb.equal(root.get("kullaniciId"), kullaniciId));
            if (bosDegil(q)) {
                String kalip = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                ps.add(cb.or(cb.like(cb.lower(cb.coalesce(root.get("varlikTuru"), "")), kalip),
                        cb.like(cb.lower(cb.coalesce(root.get("eskiDeger"), "")), kalip),
                        cb.like(cb.lower(cb.coalesce(root.get("yeniDeger"), "")), kalip)));
            }
            if (baslangic != null) ps.add(cb.greaterThanOrEqualTo(root.get("olusturmaTarihi"), baslangic.atStartOfDay()));
            if (bitis != null) ps.add(cb.lessThanOrEqualTo(root.get("olusturmaTarihi"), bitis.atTime(LocalTime.MAX)));
            return cb.and(ps.toArray(Predicate[]::new));
        };
        int boyut = Math.max(1, Math.min(limit, 500));
        return degisiklikListesi(veriDegisikligiRepository.findAll(spec,
                PageRequest.of(0, boyut, Sort.by(Sort.Direction.DESC, "olusturmaTarihi", "id"))).getContent());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kullaniciOzet(Long sirketId, Long kullaniciId) {
        List<AuditLog> liste = auditLogRepository.findTop200BySirketIdOrderByTarihDescIdDesc(sirketId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AuditLog a : liste) {
            if (kullaniciId == null || kullaniciId.equals(a.getKullaniciId())) out.add(map(a, Map.of()));
        }
        return out;
    }

    public Map<String, Object> zincirDogrula(Long sirketId) {
        return auditLogService.zincirDogrula(sirketId);
    }

    private Map<String, Object> map(AuditLog a, Map<Long, String> adlar) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("kullaniciId", a.getKullaniciId());
        m.put("kullaniciAd", a.getKullaniciId() != null ? adlar.get(a.getKullaniciId()) : null);
        m.put("islem", a.getIslem());
        m.put("entityAdi", a.getEntityAdi());
        m.put("entityId", a.getEntityId());
        m.put("aciklama", a.getAciklama());
        m.put("detay", a.getDetay());
        m.put("ipAdresi", a.getIpAdresi());
        m.put("tarih", a.getTarih());
        m.put("correlationId", a.getCorrelationId());
        m.put("oturumId", a.getOturumId());
        m.put("cihazId", a.getCihazId());
        m.put("httpMethod", a.getHttpMethod());
        m.put("httpPath", a.getHttpPath());
        m.put("httpStatus", a.getHttpStatus());
        m.put("sureMs", a.getSureMs());
        m.put("userAgent", a.getUserAgent());
        m.put("kaynak", a.getKaynak());
        m.put("modul", a.getModul());
        m.put("riskSkoru", a.getRiskSkoru());
        m.put("basarili", a.getBasarili());
        m.put("uygulamaSurumu", a.getUygulamaSurumu());
        m.put("oncekiHash", a.getOncekiHash());
        m.put("kayitHash", a.getKayitHash());
        m.put("zincirSira", a.getZincirSira());
        return m;
    }

    private List<Map<String, Object>> degisiklikListesi(List<VeriDegisikligi> liste) {
        return liste.stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("sirketId", d.getSirketId());
            m.put("kullaniciId", d.getKullaniciId());
            m.put("correlationId", d.getCorrelationId());
            m.put("varlikTuru", d.getVarlikTuru());
            m.put("varlikId", d.getVarlikId());
            m.put("tabloAdi", d.getTabloAdi());
            m.put("islem", d.getIslem());
            m.put("eskiDeger", jsonParse(d.getEskiDeger()));
            m.put("yeniDeger", jsonParse(d.getYeniDeger()));
            m.put("degisenAlanlar", jsonParse(d.getDegisenAlanlar()));
            m.put("kaynak", d.getKaynak());
            m.put("olusturmaTarihi", d.getOlusturmaTarihi());
            return m;
        }).toList();
    }

    private Object jsonParse(String s) {
        if (s == null || s.isBlank()) return null;
        try { return objectMapper.readValue(s, Object.class); } catch (Exception e) { return s; }
    }

    private Map<String, Object> hataMap(HataLog h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId()); m.put("kaynak", h.getKaynak()); m.put("seviye", h.getSeviye());
        m.put("tur", h.getTur()); m.put("mesaj", h.getMesaj()); m.put("endpoint", h.getEndpoint());
        m.put("correlationId", h.getCorrelationId()); m.put("olusturmaTarihi", h.getOlusturmaTarihi());
        return m;
    }

    private Map<String, Object> erisimMap(ErisimKaydi k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("kullaniciId", k.getKullaniciId()); m.put("ip", k.getIp());
        m.put("method", k.getHttpMethod()); m.put("path", k.getPath()); m.put("durumKodu", k.getDurumKodu());
        m.put("sureMs", k.getSureMs()); m.put("tarih", k.getTarih());
        return m;
    }

    private Map<Long, String> kullaniciAdlari(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<Long, String> m = new LinkedHashMap<>();
        for (Kullanici k : kullaniciRepository.findAllById(ids)) {
            m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank() ? k.getDisplayName() : k.getUsername());
        }
        return m;
    }

    private static boolean bosDegil(String s) { return s != null && !s.isBlank(); }
}
