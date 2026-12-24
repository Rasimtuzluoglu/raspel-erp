package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class IslemOnayService {

    private final IslemOnayPolitikasiRepository politikaRepository;
    private final IslemOnayTalebiRepository talepRepository;
    private final IslemOnayAdimiRepository adimRepository;
    private final KullaniciRepository kullaniciRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public List<IslemOnayPolitikasi> politikalar(Long sirketId) {
        List<IslemOnayPolitikasi> liste = politikaRepository.findBySirketIdOrderByAdAsc(sirketId);
        if (!liste.isEmpty()) return liste;
        String[] varsayilan = {"BELGE_KALICI_SIL", "YEDEK_GERI_YUKLE", "YETKI_DEGISTIR", "TOPLU_FIYAT_GUNCELLE",
                "MANUEL_BAKIYE_DUZELTME", "DONEM_KILIT_AC", "TOPLU_ICEAKTARMA", "BORDRO_ONAY"};
        for (String kod : varsayilan) {
            String ad = switch (kod) {
                case "BELGE_KALICI_SIL" -> "Belge kalıcı silme";
                case "YEDEK_GERI_YUKLE" -> "Yedekten geri yükleme";
                case "YETKI_DEGISTIR" -> "Yetki / rol değişikliği";
                case "TOPLU_FIYAT_GUNCELLE" -> "Toplu fiyat güncelleme";
                case "MANUEL_BAKIYE_DUZELTME" -> "Manuel bakiye düzeltme";
                case "DONEM_KILIT_AC" -> "Dönem kilidi açma";
                case "TOPLU_ICEAKTARMA" -> "Toplu veri içe aktarma";
                default -> "Bordro onayı";
            };
            politikaRepository.save(IslemOnayPolitikasi.builder()
                    .sirketId(sirketId).islemKodu(kod).ad(ad).modul(modulAdi(kod)).aktif(false)
                    .gerekenOnay(1).onaylayiciRoller("ADMIN").gecerlilikDakika(120).uygulamaModu("BLOK").build());
        }
        return politikaRepository.findBySirketIdOrderByAdAsc(sirketId);
    }

    private String modulAdi(String kod) {
        if (kod.startsWith("BELGE")) return "Belge Arşivi";
        if (kod.startsWith("YEDEK")) return "Yedekleme";
        if (kod.startsWith("YETKI")) return "Yetki";
        if (kod.startsWith("BORDRO")) return "İK";
        return "Finans";
    }

    @Transactional
    public Map<String, Object> politikaKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null || body.get("islemKodu") == null || String.valueOf(body.get("islemKodu")).isBlank()) {
            throw new BusinessException("İşlem kodu zorunludur");
        }
        String kod = String.valueOf(body.get("islemKodu")).trim().toUpperCase(Locale.ROOT);
        IslemOnayPolitikasi p = politikaRepository.findBySirketIdAndIslemKodu(sirketId, kod)
                .orElseGet(() -> IslemOnayPolitikasi.builder().sirketId(sirketId).islemKodu(kod).build());
        if (body.get("ad") != null) p.setAd(limit(String.valueOf(body.get("ad")), 200));
        if (p.getAd() == null || p.getAd().isBlank()) p.setAd(kod);
        if (body.get("aciklama") != null) p.setAciklama(limit(String.valueOf(body.get("aciklama")), 500));
        if (body.get("modul") != null) p.setModul(limit(String.valueOf(body.get("modul")), 80));
        if (body.get("aktif") != null) p.setAktif(Boolean.parseBoolean(String.valueOf(body.get("aktif"))));
        if (body.get("gerekenOnay") != null) p.setGerekenOnay(Math.max(1, Math.min(10, intVal(body.get("gerekenOnay"), 1))));
        if (body.get("onaylayiciRoller") != null) p.setOnaylayiciRoller(limit(String.valueOf(body.get("onaylayiciRoller")).toUpperCase(Locale.ROOT), 300));
        if (body.get("gecerlilikDakika") != null) p.setGecerlilikDakika(Math.max(5, intVal(body.get("gecerlilikDakika"), 120)));
        if (body.get("uygulamaModu") != null) p.setUygulamaModu(String.valueOf(body.get("uygulamaModu")).toUpperCase(Locale.ROOT));
        p.setOlusturanKullaniciId(kullaniciId);
        p = politikaRepository.save(p);
        return politikaMap(p);
    }

    @Transactional
    public void politikaSil(Long sirketId, Long id) {
        IslemOnayPolitikasi p = politikaRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Islem onay politikasi", id));
        politikaRepository.delete(p);
    }

    @Transactional
    public Map<String, Object> talepOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Onay talebi bilgisi zorunludur");
        String kod = body.get("islemKodu") != null ? String.valueOf(body.get("islemKodu")).trim().toUpperCase(Locale.ROOT) : "";
        if (kod.isBlank()) throw new BusinessException("İşlem kodu zorunludur");
        IslemOnayPolitikasi p = politikaRepository.findBySirketIdAndIslemKodu(sirketId, kod)
                .orElseThrow(() -> new BusinessException("Bu işlem için onay politikası tanımlı değil: " + kod));
        if (!Boolean.TRUE.equals(p.getAktif())) throw new BusinessException("Bu işlem için onay politikası aktif değil");
        String baslik = body.get("baslik") != null ? String.valueOf(body.get("baslik")).trim() : p.getAd();
        if (baslik.isBlank()) baslik = p.getAd();
        String payload = body.get("payload") != null ? String.valueOf(body.get("payload")) : null;
        List<Long> onaylayicilar = longList(body.get("onaylayicilar"));
        if (onaylayicilar.isEmpty()) {
            String roller = p.getOnaylayiciRoller() != null ? p.getOnaylayiciRoller() : "ADMIN";
            List<Long> adaylar = new ArrayList<>();
            for (Kullanici u : kullaniciRepository.findBySirketId(sirketId)) {
                if (Boolean.FALSE.equals(u.getActive()) || u.getId().equals(kullaniciId)) continue;
                if (roller.contains(String.valueOf(u.getRole()).toUpperCase(Locale.ROOT))) adaylar.add(u.getId());
            }
            onaylayicilar = adaylar;
        }
        Set<Long> tekil = new LinkedHashSet<>();
        for (Long uid : onaylayicilar) {
            if (uid == null) continue;
            if (uid.equals(kullaniciId)) throw new BusinessException("Kendi işlem talebinizi onaylayıcı seçemezsiniz (maker-checker)");
            Kullanici u = kullaniciRepository.findById(uid).orElseThrow(() -> new ResourceNotFoundException("Kullanici", uid));
            boolean ayni = Objects.equals(sirketId, u.getSirketId())
                    || (u.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(u.getUsername(), sirketId));
            if (!ayni) throw new BusinessException("Onaylayıcı bu şirkete ait değil");
            if (Boolean.FALSE.equals(u.getActive())) throw new BusinessException("Pasif kullanıcı onaylayıcı olamaz");
            tekil.add(uid);
        }
        int gereken = p.getGerekenOnay() != null ? p.getGerekenOnay() : 1;
        if (tekil.size() < gereken) {
            throw new BusinessException("En az " + gereken + " onaylayıcı gerekli");
        }
        LocalDateTime now = LocalDateTime.now();
        IslemOnayTalebi talep = talepRepository.save(IslemOnayTalebi.builder()
                .sirketId(sirketId).politikaId(p.getId()).islemKodu(kod)
                .baslik(limit(baslik, 250)).aciklama(limit(body.get("aciklama") != null ? String.valueOf(body.get("aciklama")) : null, 1000))
                .payload(payload).payloadHash(payload != null ? sha256(payload) : null)
                .durum("BEKLIYOR").talepEdenKullaniciId(kullaniciId).olusturmaTarihi(now)
                .sonGecerlilik(now.plusMinutes(p.getGecerlilikDakika() != null ? p.getGecerlilikDakika() : 120))
                .build());
        int sira = 1;
        for (Long uid : tekil) {
            Kullanici u = kullaniciRepository.findById(uid).orElse(null);
            adimRepository.save(IslemOnayAdimi.builder()
                    .talepId(talep.getId()).adimNo(sira++).onaylayiciKullaniciId(uid)
                    .onaylayiciRol(u != null ? u.getRole() : null).durum("BEKLIYOR").build());
        }
        auditLogService.logBasit(kullaniciId, sirketId, "ISLEM_ONAY_TALEBI", "IslemOnayTalebi", talep.getId(),
                "Kritik işlem onay talebi: " + kod, null, null, null, null, "Sistem", 45);
        return talepMap(talep);
    }

    @Transactional
    public Map<String, Object> onayla(Long sirketId, Long kullaniciId, Long talepId, String gerekce) {
        IslemOnayTalebi t = talepRepository.findByIdAndSirketId(talepId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Islem onay talebi", talepId));
        if (!"BEKLIYOR".equals(t.getDurum())) throw new BusinessException("Bu talep artık onay beklemiyor");
        if (t.getSonGecerlilik() != null && t.getSonGecerlilik().isBefore(LocalDateTime.now())) {
            t.setDurum("SURESI_DOLDU"); talepRepository.save(t);
            throw new BusinessException("Onay talebinin süresi doldu");
        }
        List<IslemOnayAdimi> adimlar = adimRepository.findByTalepIdOrderByAdimNoAscIdAsc(talepId);
        IslemOnayAdimi adim = adimlar.stream()
                .filter(x -> "BEKLIYOR".equals(x.getDurum()) && Objects.equals(x.getOnaylayiciKullaniciId(), kullaniciId))
                .findFirst().orElseThrow(() -> new BusinessException("Bu onay adımı size atanmamış"));
        adim.setDurum("ONAYLANDI");
        adim.setGerekce(limit(gerekce, 500));
        adim.setKararTarihi(LocalDateTime.now());
        adimRepository.save(adim);
        boolean kalanVar = adimlar.stream().anyMatch(x -> "BEKLIYOR".equals(x.getDurum()) && !Objects.equals(x.getId(), adim.getId()));
        if (!kalanVar) t.setDurum("ONAYLANDI");
        talepRepository.save(t);
        auditLogService.logBasit(kullaniciId, sirketId, "ISLEM_ONAYI", "IslemOnayTalebi", t.getId(),
                "Kritik işlem onaylandı: " + t.getIslemKodu(), gerekce, null, null, null, "Sistem", 30);
        return talepMap(t);
    }

    @Transactional
    public Map<String, Object> reddet(Long sirketId, Long kullaniciId, Long talepId, String gerekce) {
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("Red gerekçesi zorunludur");
        IslemOnayTalebi t = talepRepository.findByIdAndSirketId(talepId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Islem onay talebi", talepId));
        if (!"BEKLIYOR".equals(t.getDurum())) throw new BusinessException("Bu talep artık onay beklemiyor");
        List<IslemOnayAdimi> adimlar = adimRepository.findByTalepIdOrderByAdimNoAscIdAsc(talepId);
        IslemOnayAdimi adim = adimlar.stream()
                .filter(x -> "BEKLIYOR".equals(x.getDurum()) && Objects.equals(x.getOnaylayiciKullaniciId(), kullaniciId))
                .findFirst().orElseThrow(() -> new BusinessException("Bu onay adımı size atanmamış"));
        adim.setDurum("REDDEDILDI"); adim.setGerekce(limit(gerekce, 500)); adim.setKararTarihi(LocalDateTime.now());
        adimRepository.save(adim);
        for (IslemOnayAdimi x : adimlar) {
            if ("BEKLIYOR".equals(x.getDurum()) && !Objects.equals(x.getId(), adim.getId())) {
                x.setDurum("IPTAL"); x.setKararTarihi(LocalDateTime.now()); adimRepository.save(x);
            }
        }
        t.setDurum("REDDEDILDI"); talepRepository.save(t);
        auditLogService.logBasit(kullaniciId, sirketId, "ISLEM_ONAY_RED", "IslemOnayTalebi", t.getId(),
                "Kritik işlem reddedildi: " + t.getIslemKodu(), gerekce, null, null, null, "Sistem", 50);
        return talepMap(t);
    }

    @Transactional
    public Map<String, Object> iptal(Long sirketId, Long kullaniciId, Long talepId) {
        IslemOnayTalebi t = talepRepository.findByIdAndSirketId(talepId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Islem onay talebi", talepId));
        if (!"BEKLIYOR".equals(t.getDurum())) throw new BusinessException("Yalnızca bekleyen talep iptal edilebilir");
        Kullanici k = kullaniciRepository.findById(kullaniciId).orElse(null);
        boolean yetkili = Objects.equals(kullaniciId, t.getTalepEdenKullaniciId())
                || (k != null && "ADMIN".equalsIgnoreCase(k.getRole()));
        if (!yetkili) throw new BusinessException("Bu talebi iptal etme yetkiniz yok");
        t.setDurum("IPTAL"); talepRepository.save(t);
        for (IslemOnayAdimi x : adimRepository.findByTalepIdOrderByAdimNoAscIdAsc(talepId)) {
            if ("BEKLIYOR".equals(x.getDurum())) { x.setDurum("IPTAL"); x.setKararTarihi(LocalDateTime.now()); adimRepository.save(x); }
        }
        return talepMap(t);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> talepler(Long sirketId, String durum) {
        List<IslemOnayTalebi> liste = durum != null && !durum.isBlank()
                ? talepRepository.findTop200BySirketIdAndDurumOrderByOlusturmaTarihiDescIdDesc(sirketId, durum.toUpperCase(Locale.ROOT))
                : talepRepository.findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId);
        return liste.stream().map(this::talepMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> benimBekleyenler(Long sirketId, Long kullaniciId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (IslemOnayTalebi t : talepRepository.findTop200BySirketIdAndDurumOrderByOlusturmaTarihiDescIdDesc(sirketId, "BEKLIYOR")) {
            List<IslemOnayAdimi> adimlar = adimRepository.findByTalepIdOrderByAdimNoAscIdAsc(t.getId());
            boolean benim = adimlar.stream().anyMatch(x -> "BEKLIYOR".equals(x.getDurum()) && Objects.equals(x.getOnaylayiciKullaniciId(), kullaniciId));
            if (benim) out.add(talepMap(t));
        }
        return out;
    }

    @Transactional
    public boolean politikaAktifMi(Long sirketId, String islemKodu) {
        return politikaRepository.findBySirketIdAndIslemKodu(sirketId, islemKodu.toUpperCase(Locale.ROOT))
                .map(p -> Boolean.TRUE.equals(p.getAktif())).orElse(false);
    }

    @Transactional
    public boolean talepOnayliMi(Long sirketId, Long talepId, String islemKodu, String payload) {
        if (talepId == null) return false;
        IslemOnayTalebi t = talepRepository.findByIdAndSirketId(talepId, sirketId).orElse(null);
        if (t == null || !"ONAYLANDI".equals(t.getDurum())) return false;
        if (!t.getIslemKodu().equalsIgnoreCase(islemKodu)) return false;
        if (t.getSonGecerlilik() != null && t.getSonGecerlilik().isBefore(LocalDateTime.now())) return false;
        if (payload != null && t.getPayloadHash() != null) {
            return t.getPayloadHash().equals(sha256(payload));
        }
        return true;
    }

    @Transactional
    public void talepUygulandi(Long sirketId, Long talepId, String sonuc) {
        if (talepId == null) return;
        talepRepository.findByIdAndSirketId(talepId, sirketId).ifPresent(t -> {
            t.setUygulamaTarihi(LocalDateTime.now());
            t.setUygulamaSonucu(limit(sonuc, 500));
            talepRepository.save(t);
        });
    }

    private Map<String, Object> talepMap(IslemOnayTalebi t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId()); m.put("politikaId", t.getPolitikaId());
        m.put("islemKodu", t.getIslemKodu()); m.put("baslik", t.getBaslik());
        m.put("aciklama", t.getAciklama()); m.put("payload", t.getPayload());
        m.put("payloadHash", t.getPayloadHash()); m.put("durum", t.getDurum());
        m.put("talepEdenKullaniciId", t.getTalepEdenKullaniciId());
        m.put("olusturmaTarihi", t.getOlusturmaTarihi()); m.put("sonGecerlilik", t.getSonGecerlilik());
        m.put("uygulamaTarihi", t.getUygulamaTarihi()); m.put("uygulamaSonucu", t.getUygulamaSonucu());
        List<IslemOnayAdimi> adimlar = adimRepository.findByTalepIdOrderByAdimNoAscIdAsc(t.getId());
        List<Map<String, Object>> adm = new ArrayList<>();
        for (IslemOnayAdimi a : adimlar) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", a.getId()); x.put("adimNo", a.getAdimNo());
            x.put("onaylayiciKullaniciId", a.getOnaylayiciKullaniciId());
            x.put("onaylayiciRol", a.getOnaylayiciRol()); x.put("durum", a.getDurum());
            x.put("gerekce", a.getGerekce()); x.put("kararTarihi", a.getKararTarihi());
            adm.add(x);
        }
        m.put("adimlar", adm);
        return m;
    }

    private Map<String, Object> politikaMap(IslemOnayPolitikasi p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId()); m.put("islemKodu", p.getIslemKodu()); m.put("ad", p.getAd());
        m.put("aciklama", p.getAciklama()); m.put("modul", p.getModul()); m.put("aktif", p.getAktif());
        m.put("gerekenOnay", p.getGerekenOnay()); m.put("onaylayiciRoller", p.getOnaylayiciRoller());
        m.put("gecerlilikDakika", p.getGecerlilikDakika()); m.put("uygulamaModu", p.getUygulamaModu());
        return m;
    }

    private static String sha256(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return null; }
    }

    private static List<Long> longList(Object v) {
        List<Long> out = new ArrayList<>();
        if (v instanceof Collection<?> c) {
            for (Object o : c) {
                if (o instanceof Number n) out.add(n.longValue());
                else if (o != null && !String.valueOf(o).isBlank()) {
                    try { out.add(Long.parseLong(String.valueOf(o).trim())); } catch (Exception ignored) {}
                }
            }
        } else if (v != null && !String.valueOf(v).isBlank()) {
            for (String p : String.valueOf(v).split(",")) {
                try { out.add(Long.parseLong(p.trim())); } catch (Exception ignored) {}
            }
        }
        return out;
    }

    private static int intVal(Object v, int varsayilan) {
        if (v == null) return varsayilan;
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return varsayilan; }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
