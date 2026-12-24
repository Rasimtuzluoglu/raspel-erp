package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.Cihaz;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.KullaniciOturumu;
import com.raspel.erp.entity.sistem.Rol;
import com.raspel.erp.entity.sistem.Yetki;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.CihazRepository;
import com.raspel.erp.repository.sistem.KullaniciOturumuRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.RolRepository;
import com.raspel.erp.repository.sistem.YetkiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SistemGuvenlikService {

    private final KullaniciRepository kullaniciRepository;
    private final KullaniciOturumuRepository oturumRepository;
    private final CihazRepository cihazRepository;
    private final ErisimKayitService erisimKayitService;
    private final AktifOturumService aktifOturumService;
    private final OturumCihazService oturumCihazService;
    private final RolRepository rolRepository;
    private final YetkiRepository yetkiRepository;
    private final AuditLogService auditLogService;

    private Map<Long, String> kullaniciAdlari(Long sirketId) {
        Map<Long, String> m = new LinkedHashMap<>();
        for (Kullanici k : kullaniciRepository.findBySirketId(sirketId)) {
            m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank() ? k.getDisplayName() : k.getUsername());
        }
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> oturumlar(Long sirketId, Boolean aktif, Long kullaniciFiltre, Integer limit) {
        Map<Long, String> adlar = kullaniciAdlari(sirketId);
        Map<Long, Cihaz> cihazlar = new HashMap<>();
        for (Cihaz c : cihazRepository.findBySirketIdOrderBySonGorulmeDesc(sirketId)) cihazlar.put(c.getId(), c);
        List<KullaniciOturumu> liste;
        if (Boolean.TRUE.equals(aktif)) {
            liste = oturumRepository.findBySirketIdAndAktifTrueOrderBySonAktiviteDesc(sirketId);
        } else if (kullaniciFiltre != null) {
            liste = oturumRepository.findTop200BySirketIdAndKullaniciIdOrderByGirisTarihiDesc(sirketId, kullaniciFiltre);
        } else {
            liste = oturumRepository.findTop200BySirketIdOrderByGirisTarihiDesc(sirketId);
        }
        int boyut = limit == null || limit <= 0 ? 200 : Math.min(limit, 500);
        return liste.stream()
                .filter(x -> kullaniciFiltre == null || kullaniciFiltre.equals(x.getKullaniciId()))
                .limit(boyut)
                .map(x -> oturumMap(x, adlar, cihazlar.get(x.getCihazId())))
                .toList();
    }

    private Map<String, Object> oturumMap(KullaniciOturumu x, Map<Long, String> adlar, Cihaz cihaz) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId()); m.put("jti", x.getJti());
        m.put("kullaniciId", x.getKullaniciId());
        m.put("kullaniciAd", x.getKullaniciId() != null ? adlar.get(x.getKullaniciId()) : null);
        m.put("cihazId", x.getCihazId());
        m.put("cihazAd", cihaz != null ? cihaz.getAd() : null);
        m.put("cihazKimlik", cihaz != null ? cihaz.getCihazKimlik() : null);
        m.put("ip", x.getIp()); m.put("userAgent", x.getUserAgent());
        m.put("girisTarihi", x.getGirisTarihi()); m.put("sonAktivite", x.getSonAktivite());
        m.put("cikisTarihi", x.getCikisTarihi()); m.put("bitisTarihi", x.getBitisTarihi());
        m.put("sonlanmaNedeni", x.getSonlanmaNedeni()); m.put("aktif", x.getAktif());
        boolean expired = Boolean.TRUE.equals(x.getAktif()) && x.getBitisTarihi() != null
                && x.getBitisTarihi().isBefore(LocalDateTime.now());
        m.put("suresiDoldu", expired);
        return m;
    }

    @Transactional
    public void oturumSonlandir(Long sirketId, Long islemYapanId, String jti) {
        KullaniciOturumu o = oturumRepository.findByJti(jti).orElse(null);
        if (o != null && !Objects.equals(sirketId, o.getSirketId())) {
            throw new BusinessException("Bu oturuma erişim yetkiniz yok");
        }
        if (o == null) throw new ResourceNotFoundException("Oturum", 0L);
        aktifOturumService.oturumIptal(jti);
        oturumCihazService.oturumSonlandir(jti, "ADMIN_IPTAL");
        auditLogService.logBasit(islemYapanId, sirketId, "OTURUM_SONLANDIR", "KullaniciOturumu", o.getKullaniciId(),
                "Oturum sonlandırıldı: " + jti, null, null, jti, null, "Sistem", 55);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cihazlar(Long sirketId, Long kullaniciId, boolean admin) {
        Map<Long, String> adlar = kullaniciAdlari(sirketId);
        List<Cihaz> liste = admin ? cihazRepository.findBySirketIdOrderBySonGorulmeDesc(sirketId)
                : cihazRepository.findBySirketIdAndKullaniciIdOrderBySonGorulmeDesc(sirketId, kullaniciId);
        return liste.stream().map(c -> cihazMap(c, adlar)).toList();
    }

    private Map<String, Object> cihazMap(Cihaz c, Map<Long, String> adlar) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId()); m.put("kullaniciId", c.getKullaniciId());
        m.put("kullaniciAd", c.getKullaniciId() != null ? adlar.get(c.getKullaniciId()) : null);
        m.put("cihazKimlik", c.getCihazKimlik()); m.put("ad", c.getAd());
        m.put("platform", c.getPlatform()); m.put("tarayici", c.getTarayici());
        m.put("isletimSistemi", c.getIsletimSistemi()); m.put("userAgent", c.getUserAgent());
        m.put("ilkGorulme", c.getIlkGorulme()); m.put("sonGorulme", c.getSonGorulme());
        m.put("sonIp", c.getSonIp()); m.put("guvenilir", c.getGuvenilir());
        m.put("durum", c.getDurum()); m.put("engellemeNedeni", c.getEngellemeNedeni());
        m.put("engellemeTarihi", c.getEngellemeTarihi());
        return m;
    }

    @Transactional
    public Map<String, Object> cihazGuncelle(Long sirketId, Long islemYapanId, Long cihazId, Map<String, Object> body) {
        Cihaz c = cihazRepository.findByIdAndSirketId(cihazId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Cihaz", cihazId));
        if (body != null) {
            if (body.get("guvenilir") != null) c.setGuvenilir(Boolean.parseBoolean(String.valueOf(body.get("guvenilir"))));
            if (body.get("ad") != null) c.setAd(limit(String.valueOf(body.get("ad")), 200));
            if (body.get("durum") != null) {
                String durum = String.valueOf(body.get("durum")).trim().toUpperCase(Locale.ROOT);
                if (!List.of("AKTIF", "ENGELLENDI").contains(durum)) throw new BusinessException("Geçersiz cihaz durumu");
                if ("ENGELLENDI".equals(durum) && !"ENGELLENDI".equals(c.getDurum())) {
                    c.setDurum("ENGELLENDI");
                    c.setEngellemeNedeni(limit(body.get("neden") != null ? String.valueOf(body.get("neden")) : "Yönetici tarafından engellendi", 300));
                    c.setEngelleyenKullaniciId(islemYapanId);
                    c.setEngellemeTarihi(LocalDateTime.now());
                    List<KullaniciOturumu> aktifler = oturumRepository.findBySirketIdAndCihazIdAndAktifTrue(sirketId, c.getId());
                    for (KullaniciOturumu o : aktifler) {
                        aktifOturumService.oturumIptal(o.getJti());
                        oturumCihazService.oturumSonlandir(o.getJti(), "CIHAZ_ENGELLENDI");
                    }
                    auditLogService.logBasit(islemYapanId, sirketId, "CIHAZ_ENGELLENDI", "Cihaz", c.getId(),
                            "Cihaz engellendi: " + c.getAd(), null, c.getSonIp(), null, c.getCihazKimlik(), "Sistem", 80);
                } else if ("AKTIF".equals(durum)) {
                    c.setDurum("AKTIF");
                    c.setEngellemeNedeni(null);
                    c.setEngellemeTarihi(null);
                    auditLogService.logBasit(islemYapanId, sirketId, "CIHAZ_AKTIF", "Cihaz", c.getId(),
                            "Cihaz engeli kaldırıldı: " + c.getAd(), null, null, null, c.getCihazKimlik(), "Sistem", 35);
                }
            }
        }
        c = cihazRepository.save(c);
        return cihazMap(c, kullaniciAdlari(sirketId));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ipGecmisi(Long sirketId, Long kullaniciId, String ip, String path, Integer durumKodu,
                                               LocalDate baslangic, LocalDate bitis, int limit) {
        var liste = erisimKayitService.ara(sirketId, kullaniciId, ip, path, durumKodu, baslangic, bitis, limit);
        Map<Long, String> adlar = kullaniciAdlari(sirketId);
        for (Map<String, Object> m : liste) {
            Object uid = m.get("kullaniciId");
            if (uid instanceof Number n) m.put("kullaniciAd", adlar.get(n.longValue()));
        }
        return liste;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> yetkiSimulasyonu(Long sirketId, Long hedefKullaniciId, String rolAdi) {
        Kullanici hedef = null;
        String rol = rolAdi;
        if (hedefKullaniciId != null) {
            hedef = kullaniciRepository.findById(hedefKullaniciId)
                    .orElseThrow(() -> new ResourceNotFoundException("Kullanici", hedefKullaniciId));
            boolean ayni = Objects.equals(sirketId, hedef.getSirketId())
                    || (hedef.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(hedef.getUsername(), sirketId));
            if (!ayni) throw new BusinessException("Kullanıcı bu şirkete ait değil");
            if (rol == null || rol.isBlank()) rol = hedef.getRole();
        }
        if (rol == null || rol.isBlank()) rol = "USER";
        String rolNormal = rol.trim().toUpperCase(Locale.ROOT);
        boolean admin = "ADMIN".equals(rolNormal);
        Set<String> kodlar = new LinkedHashSet<>();
        List<Map<String, Object>> detay = new ArrayList<>();
        if (admin) {
            for (Yetki y : yetkiRepository.findAll()) {
                kodlar.add(y.getKod());
                detay.add(Map.of("kod", y.getKod(), "modul", y.getModul() != null ? y.getModul() : "Genel",
                        "aciklama", y.getAciklama() != null ? y.getAciklama() : y.getKod()));
            }
            kodlar.add("*");
            detay.add(Map.of("kod", "*", "modul", "Tümü", "aciklama", "ADMIN tüm yetkilere sahiptir"));
        } else {
            Rol rolEntity = rolRepository.findByAdAndSirketId(rolNormal, sirketId)
                    .orElseGet(() -> rolRepository.findByAdAndSirketIdIsNull(rolNormal).orElse(null));
            if (rolEntity != null && rolEntity.getYetkiler() != null) {
                for (Yetki y : rolEntity.getYetkiler()) {
                    kodlar.add(y.getKod());
                    detay.add(Map.of("kod", y.getKod(), "modul", y.getModul() != null ? y.getModul() : "Genel",
                            "aciklama", y.getAciklama() != null ? y.getAciklama() : y.getKod()));
                }
            }
        }
        Map<String, List<String>> moduller = new LinkedHashMap<>();
        for (Map<String, Object> d : detay) moduller.computeIfAbsent(String.valueOf(d.get("modul")), x -> new ArrayList<>()).add(String.valueOf(d.get("kod")));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rol", rolNormal);
        m.put("kullaniciId", hedef != null ? hedef.getId() : null);
        m.put("kullaniciAd", hedef != null ? (hedef.getDisplayName() != null ? hedef.getDisplayName() : hedef.getUsername()) : null);
        m.put("departmanId", hedef != null ? hedef.getDepartmanId() : null);
        m.put("admin", admin);
        m.put("yetkiSayisi", kodlar.size());
        m.put("yetkiler", detay);
        m.put("kodlar", new ArrayList<>(kodlar));
        m.put("moduller", moduller);
        m.put("not", "Bu sonuç rol/yetki tanımına göre hesaplanır; sahiplik, departman yöneticiliği ve belge/çalışma ACL kuralları işlem anında ayrıca değerlendirilir.");
        return m;
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
