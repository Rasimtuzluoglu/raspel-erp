package com.raspel.erp.service.sistem;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.sistem.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiskService {

    private final RiskKuraliRepository kuralRepository;
    private final RiskUyarisiRepository uyariRepository;
    private final AuditLogRepository auditLogRepository;
    private final VeriDegisikligiRepository veriRepository;
    private final ErisimKaydiRepository erisimRepository;
    private final KullaniciRepository kullaniciRepository;
    private final ObjectMapper objectMapper;

    private static final List<String> VARSAYILAN_KURALLAR = List.of(
            "COK_SILME", "MESAI_DISI_KRITIK", "KAYNAKSIZ_BAKIYE_DEGISIMI", "COK_BASARISIZ_GIRIS", "YETKI_DEGISIKLIGI");

    @Transactional
    public List<RiskKurali> kurallariHazirla(Long sirketId) {
        List<RiskKurali> mevcut = kuralRepository.findBySirketIdOrderByKodAsc(sirketId);
        if (!mevcut.isEmpty()) return mevcut;
        kuralRepository.save(RiskKurali.builder().sirketId(sirketId).kod("COK_SILME").ad("Kısa sürede çok silme")
                .aciklama("Pencere içinde eşikten fazla silme işlemi").seviye("ORTA").esikSayi(10).pencereDakika(15).build());
        kuralRepository.save(RiskKurali.builder().sirketId(sirketId).kod("MESAI_DISI_KRITIK").ad("Mesai dışı kritik işlem")
                .aciklama("23:00-06:00 arasında silme/güncelleme").seviye("YUKSEK").esikSayi(1).pencereDakika(60).build());
        kuralRepository.save(RiskKurali.builder().sirketId(sirketId).kod("KAYNAKSIZ_BAKIYE_DEGISIMI").ad("Kaynaksız bakiye değişimi")
                .aciklama("Cari bakiyesi değişti ancak aynı işlem izinde hareket/fatura kaydı yok").seviye("YUKSEK").esikSayi(1).pencereDakika(60).build());
        kuralRepository.save(RiskKurali.builder().sirketId(sirketId).kod("COK_BASARISIZ_GIRIS").ad("Çoklu başarısız giriş")
                .aciklama("Aynı IP'den kısa sürede çok başarısız giriş denemesi").seviye("ORTA").esikSayi(5).pencereDakika(15).build());
        kuralRepository.save(RiskKurali.builder().sirketId(sirketId).kod("YETKI_DEGISIKLIGI").ad("Yetki/rol değişikliği")
                .aciklama("Kullanıcı, rol veya yetki tanımı değiştirildi").seviye("YUKSEK").esikSayi(1).pencereDakika(15).build());
        return kuralRepository.findBySirketIdOrderByKodAsc(sirketId);
    }

    @Transactional
    public List<Map<String, Object>> kurallar(Long sirketId) {
        return kurallariHazirla(sirketId).stream().map(this::kuralMap).toList();
    }

    @Transactional
    public Map<String, Object> kuralKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null || body.get("kod") == null || String.valueOf(body.get("kod")).isBlank()) {
            throw new BusinessException("Kural kodu zorunludur");
        }
        String kod = String.valueOf(body.get("kod")).trim().toUpperCase(Locale.ROOT);
        RiskKurali k = kuralRepository.findBySirketIdAndKod(sirketId, kod)
                .orElseGet(() -> RiskKurali.builder().sirketId(sirketId).kod(kod).build());
        if (body.get("ad") != null) k.setAd(limit(String.valueOf(body.get("ad")), 200));
        if (k.getAd() == null || k.getAd().isBlank()) k.setAd(kod);
        if (body.get("aciklama") != null) k.setAciklama(limit(String.valueOf(body.get("aciklama")), 500));
        if (body.get("seviye") != null) k.setSeviye(String.valueOf(body.get("seviye")).trim().toUpperCase(Locale.ROOT));
        if (body.get("esikSayi") != null) k.setEsikSayi(intVal(body.get("esikSayi")));
        if (body.get("esikTutar") != null) {
            try { k.setEsikTutar(new BigDecimal(String.valueOf(body.get("esikTutar")).replace(',', '.'))); } catch (Exception ignored) {}
        }
        if (body.get("pencereDakika") != null) k.setPencereDakika(Math.max(1, intVal(body.get("pencereDakika"))));
        if (body.get("aktif") != null) k.setAktif(Boolean.parseBoolean(String.valueOf(body.get("aktif"))));
        return kuralMap(kuralRepository.save(k));
    }

    @Transactional
    public Map<String, Object> tara(Long sirketId, Long tetikleyenId) {
        List<RiskKurali> kurallar = kurallariHazirla(sirketId);
        for (RiskKurali k : kurallar) {
            if (!Boolean.TRUE.equals(k.getAktif())) continue;
            try {
                switch (k.getKod()) {
                    case "COK_SILME" -> cokSilme(sirketId, k);
                    case "MESAI_DISI_KRITIK" -> mesaiDisi(sirketId, k);
                    case "KAYNAKSIZ_BAKIYE_DEGISIMI" -> kaynaksizBakiye(sirketId, k);
                    case "COK_BASARISIZ_GIRIS" -> cokBasarisizGiris(sirketId, k);
                    case "YETKI_DEGISIKLIGI" -> yetkiDegisikligi(sirketId, k);
                    default -> { }
                }
            } catch (Exception e) {
                log.warn("Risk kuralı çalıştırılamadı ({}): {}", k.getKod(), e.getMessage());
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tarananKural", kurallar.size());
        m.put("uyarilar", uyarilar(sirketId, null));
        return m;
    }

    private void cokSilme(Long sirketId, RiskKurali k) {
        int esik = k.getEsikSayi() != null ? k.getEsikSayi() : 10;
        LocalDateTime esikZaman = LocalDateTime.now().minusDays(7);
        Map<Long, List<AuditLog>> byUser = new HashMap<>();
        for (AuditLog a : auditLogRepository.findTop200BySirketIdOrderByTarihDescIdDesc(sirketId)) {
            if (a.getTarih() == null || a.getTarih().isBefore(esikZaman)) continue;
            if (!"SIL".equalsIgnoreCase(a.getIslem())) continue;
            byUser.computeIfAbsent(a.getKullaniciId() != null ? a.getKullaniciId() : -1L, x -> new ArrayList<>()).add(a);
        }
        for (Map.Entry<Long, List<AuditLog>> e : byUser.entrySet()) {
            List<AuditLog> liste = e.getValue().stream().sorted(Comparator.comparing(AuditLog::getTarih)).toList();
            for (int i = 0; i < liste.size(); i++) {
                LocalDateTime basla = liste.get(i).getTarih();
                LocalDateTime bitis = basla.plusMinutes(k.getPencereDakika() != null ? k.getPencereDakika() : 15);
                long adet = liste.stream().filter(x -> !x.getTarih().isBefore(basla) && !x.getTarih().isAfter(bitis)).count();
                if (adet > esik) {
                    String kid = e.getKey() + ":" + liste.get(i).getTarih().toLocalDate();
                    uyariOlustur(sirketId, k, "Kullanıcı kısa sürede " + adet + " kayıt sildi",
                            "Silme eşiği aşıldı (eşik " + esik + ")", e.getKey() == -1L ? null : e.getKey(),
                            "KULLANICI", kid, liste.get(i).getCorrelationId(),
                            Map.of("adet", adet, "ilkKayit", liste.get(i).getId()), 60);
                    break;
                }
            }
        }
    }

    private void mesaiDisi(Long sirketId, RiskKurali k) {
        for (AuditLog a : auditLogRepository.findTop200BySirketIdOrderByTarihDescIdDesc(sirketId)) {
            if (a.getTarih() == null) continue;
            if (a.getTarih().isBefore(LocalDateTime.now().minusDays(1))) continue;
            int saat = a.getTarih().getHour();
            boolean mesaiDisi = saat < 6 || saat >= 23;
            if (!mesaiDisi) continue;
            if (!List.of("SIL", "GUNCELLE", "SIL", "ONAY", "OLUSTUR").contains(String.valueOf(a.getIslem()).toUpperCase(Locale.ROOT))) continue;
            String kid = a.getId() + "";
            uyariOlustur(sirketId, k, "Mesai dışı işlem: " + a.getIslem(),
                    a.getEntityAdi() + " üzerinde " + a.getTarih(), a.getKullaniciId(),
                    "AUDIT", kid, a.getCorrelationId(), Map.of("auditId", a.getId(), "saat", saat), 65);
        }
    }

    private void kaynaksizBakiye(Long sirketId, RiskKurali k) {
        LocalDateTime esik = LocalDateTime.now().minusDays(7);
        List<VeriDegisikligi> son = veriRepository.findBySirketIdAndOlusturmaTarihiAfterOrderByOlusturmaTarihiDescIdDesc(sirketId, esik);
        Map<String, List<VeriDegisikligi>> byCorr = new HashMap<>();
        for (VeriDegisikligi d : son) {
            if (d.getCorrelationId() != null) byCorr.computeIfAbsent(d.getCorrelationId(), x -> new ArrayList<>()).add(d);
        }
        for (VeriDegisikligi d : son) {
            if (!"CariHesap".equals(d.getVarlikTuru()) || !"UPDATE".equals(d.getIslem())) continue;
            if (d.getDegisenAlanlar() == null || !d.getDegisenAlanlar().toLowerCase(Locale.ROOT).contains("bakiye")) continue;
            List<VeriDegisikligi> ayniIz = d.getCorrelationId() != null ? byCorr.getOrDefault(d.getCorrelationId(), List.of()) : List.of();
            boolean kaynakVar = ayniIz.stream().anyMatch(x -> !Objects.equals(x.getId(), d.getId())
                    && List.of("Hareket", "Fatura", "Iade", "Tahsilat", "BankaHareketi", "KasaHareket").contains(x.getVarlikTuru()));
            if (!kaynakVar) {
                String kid = d.getId() + "";
                uyariOlustur(sirketId, k, "Cari bakiye kaynaksız değişti: CariHesap#" + d.getVarlikId(),
                        "Bakiye değişikliğiyle aynı işlem izinde hareket/fatura kaydı bulunamadı",
                        d.getKullaniciId(), "DEGISIKLIK", kid, d.getCorrelationId(),
                        Map.of("degisiklikId", d.getId(), "varlikId", d.getVarlikId(), "degisen", d.getDegisenAlanlar()), 85);
            }
        }
    }

    private void cokBasarisizGiris(Long sirketId, RiskKurali k) {
        int esik = k.getEsikSayi() != null ? k.getEsikSayi() : 5;
        LocalDateTime bas = LocalDateTime.now().minusMinutes(k.getPencereDakika() != null ? k.getPencereDakika() : 15);
        List<ErisimKaydi> liste = erisimRepository.findAll().stream()
                .filter(x -> Objects.equals(x.getSirketId(), sirketId) && x.getTarih() != null && !x.getTarih().isBefore(bas))
                .filter(x -> x.getDurumKodu() != null && (x.getDurumKodu() == 401 || x.getDurumKodu() == 429))
                .toList();
        Map<String, Long> byIp = new HashMap<>();
        for (ErisimKaydi e : liste) byIp.merge(e.getIp() != null ? e.getIp() : "bilinmeyen", 1L, Long::sum);
        for (Map.Entry<String, Long> e : byIp.entrySet()) {
            if (e.getValue() > esik) {
                String kid = e.getKey() + ":" + LocalDate.now();
                uyariOlustur(sirketId, k, "Çoklu başarısız giriş: " + e.getKey(),
                        e.getValue() + " başarısız deneme (eşik " + esik + ")", null, "IP", kid, null,
                        Map.of("ip", e.getKey(), "adet", e.getValue()), 55);
            }
        }
    }

    private void yetkiDegisikligi(Long sirketId, RiskKurali k) {
        for (AuditLog a : auditLogRepository.findTop200BySirketIdOrderByTarihDescIdDesc(sirketId)) {
            if (a.getTarih() == null || a.getTarih().isBefore(LocalDateTime.now().minusDays(1))) continue;
            if (a.getEntityAdi() == null) continue;
            if (!List.of("Rol", "Yetki", "RolYetki", "Kullanici").contains(a.getEntityAdi())) continue;
            if (!List.of("OLUSTUR", "GUNCELLE", "SIL").contains(String.valueOf(a.getIslem()).toUpperCase(Locale.ROOT))) continue;
            uyariOlustur(sirketId, k, "Yetki/rol değişikliği: " + a.getEntityAdi(),
                    "İşlem: " + a.getIslem() + " / " + a.getAciklama(), a.getKullaniciId(), "AUDIT", String.valueOf(a.getId()),
                    a.getCorrelationId(), Map.of("auditId", a.getId()), 70);
        }
    }

    private void uyariOlustur(Long sirketId, RiskKurali k, String baslik, String aciklama, Long kullaniciId,
                              String kaynakTur, String kaynakId, String correlationId, Map<String, Object> kanit, int skor) {
        if (kaynakId != null && uyariRepository.existsBySirketIdAndKuralKoduAndKaynakTurAndKaynakId(
                sirketId, k.getKod(), kaynakTur, kaynakId)) return;
        String kanitJson = null;
        try { kanitJson = objectMapper.writeValueAsString(kanit); } catch (Exception ignored) {}
        uyariRepository.save(RiskUyarisi.builder()
                .sirketId(sirketId).kuralKodu(k.getKod()).baslik(limit(baslik, 250))
                .aciklama(limit(aciklama, 1000)).seviye(k.getSeviye() != null ? k.getSeviye() : "ORTA")
                .riskSkoru(Math.max(0, Math.min(100, skor))).kullaniciId(kullaniciId)
                .kaynakTur(kaynakTur).kaynakId(kaynakId).correlationId(correlationId).kanit(kanitJson)
                .durum("YENI").build());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> uyarilar(Long sirketId, String durum) {
        List<RiskUyarisi> liste = durum != null && !durum.isBlank()
                ? uyariRepository.findTop200BySirketIdAndDurumOrderByOlusturmaTarihiDescIdDesc(sirketId, durum.toUpperCase(Locale.ROOT))
                : uyariRepository.findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId);
        Map<Long, String> adlar = new LinkedHashMap<>();
        kullaniciRepository.findBySirketId(sirketId).forEach(u -> adlar.put(u.getId(),
                u.getDisplayName() != null && !u.getDisplayName().isBlank() ? u.getDisplayName() : u.getUsername()));
        return liste.stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId()); m.put("kuralKodu", u.getKuralKodu()); m.put("baslik", u.getBaslik());
            m.put("aciklama", u.getAciklama()); m.put("seviye", u.getSeviye()); m.put("riskSkoru", u.getRiskSkoru());
            m.put("kullaniciId", u.getKullaniciId());
            m.put("kullaniciAd", u.getKullaniciId() != null ? adlar.get(u.getKullaniciId()) : null);
            m.put("kaynakTur", u.getKaynakTur()); m.put("kaynakId", u.getKaynakId());
            m.put("correlationId", u.getCorrelationId());
            Object kanit = u.getKanit();
            try { if (u.getKanit() != null) kanit = objectMapper.readValue(u.getKanit(), Object.class); } catch (Exception ignored) {}
            m.put("kanit", kanit);
            m.put("durum", u.getDurum()); m.put("atananKullaniciId", u.getAtananKullaniciId());
            m.put("cozumNotu", u.getCozumNotu()); m.put("olusturmaTarihi", u.getOlusturmaTarihi());
            m.put("guncellemeTarihi", u.getGuncellemeTarihi());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> uyariGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        RiskUyarisi u = uyariRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Risk uyarisi", id));
        if (body != null) {
            if (body.get("durum") != null) {
                String d = String.valueOf(body.get("durum")).trim().toUpperCase(Locale.ROOT);
                if (!List.of("YENI", "INCELENIYOR", "ONAYLANDI", "YOK_SAYILDI", "COZULDU").contains(d)) {
                    throw new BusinessException("Geçersiz uyarı durumu");
                }
                u.setDurum(d);
            }
            if (body.get("atananKullaniciId") != null) u.setAtananKullaniciId(longVal(body.get("atananKullaniciId")));
            if (body.get("cozumNotu") != null) u.setCozumNotu(limit(String.valueOf(body.get("cozumNotu")), 1000));
            u.setGuncellemeTarihi(LocalDateTime.now());
            uyariRepository.save(u);
        }
        List<Map<String, Object>> list = uyarilar(sirketId, null);
        return list.stream().filter(x -> id.equals(x.get("id"))).findFirst().orElse(Map.of("id", id));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> riskOzeti(Long sirketId) {
        long acik = uyariRepository.countBySirketIdAndDurum(sirketId, "YENI")
                + uyariRepository.countBySirketIdAndDurum(sirketId, "INCELENIYOR");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("acikUyari", acik);
        m.put("toplamUyari", uyariRepository.findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId).size());
        return m;
    }

    private Map<String, Object> kuralMap(RiskKurali k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("kod", k.getKod()); m.put("ad", k.getAd());
        m.put("aciklama", k.getAciklama()); m.put("seviye", k.getSeviye());
        m.put("esikSayi", k.getEsikSayi()); m.put("esikTutar", k.getEsikTutar());
        m.put("pencereDakika", k.getPencereDakika()); m.put("aktif", k.getAktif());
        return m;
    }

    private static Integer intVal(Object v) {
        if (v == null) return null;
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static Long longVal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
