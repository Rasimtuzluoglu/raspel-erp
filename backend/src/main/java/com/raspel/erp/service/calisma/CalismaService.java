package com.raspel.erp.service.calisma;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.dto.sistem.SohbetOdaDTO;
import com.raspel.erp.entity.calisma.*;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.OnayKarar;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.entity.sistem.SohbetOda;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.calisma.*;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.OnayKararRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetOdaRepository;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.service.sistem.SohbetBaglamService;
import com.raspel.erp.service.sistem.SohbetErisimService;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CalismaService {

    private final DepartmanRepository departmanRepository;
    private final CalismaGorevRepository gorevRepository;
    private final GorevAtananRepository atananRepository;
    private final GorevKontrolMaddesiRepository kontrolRepository;
    private final GorevBagimliligiRepository bagimlilikRepository;
    private final GorevYorumRepository yorumRepository;
    private final GorevEkRepository ekRepository;
    private final GorevGecmisRepository gecmisRepository;
    private final KullaniciRepository kullaniciRepository;
    private final OnayKararRepository onayKararRepository;
    private final DosyaDepolamaService dosyaDepolamaService;
    private final BildirimService bildirimService;
    private final YetkiKontrol yetkiKontrol;
    private final SohbetMesajRepository sohbetMesajRepository;
    private final SohbetOdaRepository sohbetOdaRepository;
    private final SohbetErisimService sohbetErisimService;
    private final SohbetBaglamService sohbetBaglamService;

    public static final List<String> DURUMLAR = List.of(
            "YAPILACAK", "DEVAM_EDIYOR", "BEKLEMEDE", "ONAY_BEKLIYOR", "TAMAMLANDI", "IPTAL");
    public static final List<String> ACIK_DURUMLAR = List.of(
            "YAPILACAK", "DEVAM_EDIYOR", "BEKLEMEDE", "ONAY_BEKLIYOR");
    public static final List<String> ONCELIKLER = List.of("DUSUK", "ORTA", "YUKSEK", "ACIL");
    public static final List<String> GORUNURLUKLER = List.of("DEPARTMAN", "KISISEL", "SIRKET");
    public static final List<String> TEKRAR_TIPLERI = List.of("YOK", "GUNLUK", "HAFTALIK", "AYLIK", "YILLIK", "ISGUNU");
    private static final Map<String, Integer> ONCELIK_AGIRLIK = Map.of(
            "DUSUK", 1, "ORTA", 2, "YUKSEK", 3, "ACIL", 4);

    // ==================================================================
    // Kimlik / yetki yardimcilari
    // ==================================================================

    public Map<String, Object> ben(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        List<Long> yonettigi = yonetilenDepartmanIdleri(sirketId, kullaniciId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("username", k.getUsername());
        m.put("displayName", k.getDisplayName());
        m.put("role", k.getRole());
        m.put("departmanId", k.getDepartmanId());
        m.put("departman", k.getDepartman());
        m.put("admin", adminMi(k));
        m.put("yoneticiDepartmanIdleri", yonettigi);
        m.put("atamaYetkisi", adminMi(k) || !yonettigi.isEmpty() || yetkiVar(k, "CALISMA_ASSIGN"));
        m.put("onayYetkisi", adminMi(k) || !yonettigi.isEmpty() || yetkiVar(k, "CALISMA_APPROVE"));
        m.put("raporYetkisi", adminMi(k) || !yonettigi.isEmpty() || yetkiVar(k, "CALISMA_REPORT"));
        return m;
    }

    public List<Map<String, Object>> kullanicilar(Long sirketId, Long kullaniciId) {
        kullaniciGetir(sirketId, kullaniciId);
        Map<Long, String> deptAdlari = departmanAdMap(sirketId);
        return kullaniciRepository.findBySirketId(sirketId).stream()
                .filter(k -> !Boolean.FALSE.equals(k.getActive()))
                .sorted(Comparator.comparing(k -> k.getDisplayName() != null ? k.getDisplayName() : k.getUsername(),
                        String.CASE_INSENSITIVE_ORDER))
                .map(k -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", k.getId());
                    m.put("username", k.getUsername());
                    m.put("displayName", k.getDisplayName() != null ? k.getDisplayName() : k.getUsername());
                    m.put("role", k.getRole());
                    m.put("departmanId", k.getDepartmanId());
                    m.put("departman", k.getDepartmanId() != null ? deptAdlari.get(k.getDepartmanId()) : k.getDepartman());
                    return m;
                }).toList();
    }

    private Kullanici kullaniciGetir(Long sirketId, Long kullaniciId) {
        if (sirketId == null || kullaniciId == null) throw new BusinessException("Oturum bilgisi eksik");
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        boolean ayni = sirketId.equals(k.getSirketId())
                || (k.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
        if (!ayni) throw new BusinessException("Bu şirkete erişim yetkiniz yok");
        return k;
    }

    private boolean adminMi(Kullanici k) {
        return k != null && "ADMIN".equalsIgnoreCase(k.getRole());
    }

    private boolean yetkiVar(Kullanici k, String kod) {
        if (k == null) return false;
        if (adminMi(k)) return true;
        try {
            return yetkiKontrol.kullaniciYetkisiVar(k.getId(), kod);
        } catch (Exception e) {
            return false;
        }
    }

    private List<Long> yonetilenDepartmanIdleri(Long sirketId, Long kullaniciId) {
        if (kullaniciId == null) return List.of();
        return departmanRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .filter(d -> Boolean.TRUE.equals(d.getAktif()) && kullaniciId.equals(d.getYoneticiKullaniciId()))
                .map(Departman::getId).toList();
    }

    private Departman departmanGetir(Long sirketId, Long id) {
        if (id == null) return null;
        return departmanRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Departman", id));
    }

    private boolean departmanYoneticisiMi(Long sirketId, Long kullaniciId, Long departmanId) {
        if (departmanId == null || kullaniciId == null) return false;
        Departman d = departmanRepository.findByIdAndSirketId(departmanId, sirketId).orElse(null);
        return d != null && kullaniciId.equals(d.getYoneticiKullaniciId());
    }

    private Kullanici hedefKullanici(Long sirketId, Long kullaniciId) {
        if (kullaniciId == null) throw new BusinessException("Kullanıcı belirtilmedi");
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        boolean ayni = sirketId.equals(k.getSirketId())
                || (k.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
        if (!ayni) throw new BusinessException("Kullanıcı bu şirkete ait değil");
        if (Boolean.FALSE.equals(k.getActive())) throw new BusinessException("Pasif kullanıcıya görev atanamaz");
        return k;
    }

    private boolean atamaYetkisiVar(Long sirketId, Kullanici k, Long departmanId) {
        if (adminMi(k)) return true;
        if (yetkiVar(k, "CALISMA_ASSIGN")) return true;
        return departmanYoneticisiMi(sirketId, k.getId(), departmanId);
    }

    private boolean onaylayabilir(Long sirketId, Kullanici k, CalismaGorev g) {
        if (adminMi(k)) return true;
        if (g.getSorumluKullaniciId() != null && g.getSorumluKullaniciId().equals(k.getId())) return false;
        if (yetkiVar(k, "CALISMA_APPROVE")) return true;
        return departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId());
    }

    private List<Long> atananKullaniciIdleri(Long sirketId, Long gorevId) {
        return atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(sirketId, gorevId).stream()
                .map(GorevAtanan::getKullaniciId).toList();
    }

    private boolean gorevGorunurMu(Long sirketId, Kullanici k, CalismaGorev g) {
        if (adminMi(k)) return true;
        if (k.getId().equals(g.getOlusturanKullaniciId())) return true;
        if (k.getId().equals(g.getSorumluKullaniciId())) return true;
        if (atananRepository.existsByGorevIdAndKullaniciId(g.getId(), k.getId())) return true;
        if (departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId())) return true;
        if ("SIRKET".equals(g.getGorunurluk())) return true;
        if ("DEPARTMAN".equals(g.getGorunurluk()) && g.getDepartmanId() != null) {
            if (g.getDepartmanId().equals(k.getDepartmanId())) return true;
        }
        return false;
    }

    private CalismaGorev gorevGetir(Long sirketId, Long id) {
        if (id == null) throw new BusinessException("Görev belirtilmedi");
        CalismaGorev g = gorevRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Gorev", id));
        return g;
    }

    private CalismaGorev gorunurGorevGetir(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorevGetir(sirketId, id);
        if (!gorevGorunurMu(sirketId, k, g)) throw new BusinessException("Bu göreve erişim yetkiniz yok");
        return g;
    }

    private boolean duzenlemeYetkisiVar(Long sirketId, Kullanici k, CalismaGorev g) {
        if (adminMi(k)) return true;
        if (k.getId().equals(g.getOlusturanKullaniciId())) return true;
        if (k.getId().equals(g.getSorumluKullaniciId())) return true;
        if (atananRepository.existsByGorevIdAndKullaniciId(g.getId(), k.getId())) return true;
        return departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId());
    }

    // ==================================================================
    // Departmanlar
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> departmanlar(Long sirketId, Long kullaniciId) {
        kullaniciGetir(sirketId, kullaniciId);
        List<CalismaGorev> aciklar = gorevRepository.findBySirketIdAndDurumInOrderBySonTeslimTarihiAscIdDesc(sirketId, ACIK_DURUMLAR);
        Map<Long, Long> acikSayilari = aciklar.stream().filter(g -> g.getDepartmanId() != null)
                .collect(Collectors.groupingBy(CalismaGorev::getDepartmanId, Collectors.counting()));
        Map<Long, Long> kullaniciSayilari = kullaniciRepository.findBySirketId(sirketId).stream()
                .filter(k -> k.getDepartmanId() != null)
                .collect(Collectors.groupingBy(Kullanici::getDepartmanId, Collectors.counting()));
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return departmanRepository.findBySirketIdOrderByAdAsc(sirketId).stream().map(d -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId()); m.put("ad", d.getAd()); m.put("kod", d.getKod());
            m.put("aciklama", d.getAciklama()); m.put("renk", d.getRenk()); m.put("aktif", d.getAktif());
            m.put("yoneticiKullaniciId", d.getYoneticiKullaniciId());
            m.put("yoneticiAd", d.getYoneticiKullaniciId() != null ? adlar.get(d.getYoneticiKullaniciId()) : null);
            m.put("kullaniciSayisi", kullaniciSayilari.getOrDefault(d.getId(), 0L));
            m.put("acikGorevSayisi", acikSayilari.getOrDefault(d.getId(), 0L));
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> departmanKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        if (!adminMi(k) && !yetkiVar(k, "CALISMA_ADMIN")) throw new BusinessException("Departman yönetimi yetkiniz yok");
        if (body == null) throw new BusinessException("Departman bilgisi zorunludur");
        Long id = longVal(body, "id");
        Departman d = id != null ? departmanGetir(sirketId, id) : Departman.builder().sirketId(sirketId).build();
        final Long mevcutDepartmanId = d.getId();
        String ad = body.get("ad") != null ? String.valueOf(body.get("ad")).trim() : d.getAd();
        if (ad == null || ad.isBlank()) throw new BusinessException("Departman adı zorunludur");
        if (ad.length() > 150) ad = ad.substring(0, 150);
        final String yeniAd = ad;
        boolean ayniAdVar = departmanRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .anyMatch(x -> !Objects.equals(x.getId(), mevcutDepartmanId) && x.getAd().equalsIgnoreCase(yeniAd));
        if (ayniAdVar) throw new BusinessException("Bu departman adı zaten kayıtlı: " + ad);
        d.setAd(ad);
        d.setKod(body.get("kod") != null ? String.valueOf(body.get("kod")).trim().toUpperCase(Locale.ROOT) : d.getKod());
        if (d.getKod() == null || d.getKod().isBlank()) d.setKod(ad.toUpperCase(Locale.ROOT));
        if (d.getKod().length() > 40) d.setKod(d.getKod().substring(0, 40));
        if (body.get("aciklama") != null) d.setAciklama(limit(String.valueOf(body.get("aciklama")), 500));
        if (body.get("renk") != null) d.setRenk(limit(String.valueOf(body.get("renk")), 20));
        if (body.get("aktif") != null) d.setAktif(boolVal(body.get("aktif")));
        if (body.get("yoneticiKullaniciId") != null) {
            Object v = body.get("yoneticiKullaniciId");
            if (String.valueOf(v).isBlank() || "null".equals(String.valueOf(v))) {
                d.setYoneticiKullaniciId(null);
            } else {
                Long yoneticiId = longVal(body, "yoneticiKullaniciId");
                hedefKullanici(sirketId, yoneticiId);
                d.setYoneticiKullaniciId(yoneticiId);
            }
        }
        if (d.getAktif() == null) d.setAktif(true);
        if (d.getId() != null && d.getAktif() == false) {
            final Long deptId = d.getId();
            boolean acikVar = gorevRepository.findBySirketIdAndDurumInOrderBySonTeslimTarihiAscIdDesc(sirketId, ACIK_DURUMLAR)
                    .stream().anyMatch(g -> deptId.equals(g.getDepartmanId()));
            if (acikVar) throw new BusinessException("Açık görevleri olan departman pasif yapılamaz");
        }
        d = departmanRepository.save(d);
        return departmanMap(d, kullaniciAdMap(sirketId), 0L, 0L);
    }

    @Transactional
    public void departmanSil(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        if (!adminMi(k) && !yetkiVar(k, "CALISMA_ADMIN")) throw new BusinessException("Departman yönetimi yetkiniz yok");
        Departman d = departmanGetir(sirketId, id);
        boolean gorevVar = gorevRepository.findBySirketId(sirketId).stream().anyMatch(g -> id.equals(g.getDepartmanId()));
        boolean kullaniciVar = kullaniciRepository.findBySirketId(sirketId).stream().anyMatch(x -> id.equals(x.getDepartmanId()));
        if (gorevVar || kullaniciVar) {
            d.setAktif(false);
            departmanRepository.save(d);
            return;
        }
        departmanRepository.delete(d);
    }

    private Map<String, Object> departmanMap(Departman d, Map<Long, String> adlar, long kullaniciSayisi, long acikSayisi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId()); m.put("ad", d.getAd()); m.put("kod", d.getKod());
        m.put("aciklama", d.getAciklama()); m.put("renk", d.getRenk()); m.put("aktif", d.getAktif());
        m.put("yoneticiKullaniciId", d.getYoneticiKullaniciId());
        m.put("yoneticiAd", d.getYoneticiKullaniciId() != null ? adlar.get(d.getYoneticiKullaniciId()) : null);
        m.put("kullaniciSayisi", kullaniciSayisi); m.put("acikGorevSayisi", acikSayisi);
        return m;
    }

    // ==================================================================
    // Gorev CRUD
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gorevler(Long sirketId, Long kullaniciId, String durum, String oncelik,
                                              Long departmanId, Long sorumluKullaniciId, Long atananKullaniciId,
                                              String q, LocalDate baslangic, LocalDate bitis,
                                              Boolean benim, Boolean geciken, Boolean sadeceAcik) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Specification<CalismaGorev> spec = gorunurlukSpec(sirketId, k)
                .and(filtreSpec(sirketId, k, durum, oncelik, departmanId, sorumluKullaniciId,
                        atananKullaniciId, q, baslangic, bitis, benim, geciken, sadeceAcik));
        List<CalismaGorev> liste = new ArrayList<>(gorevRepository.findAll(spec));
        liste.sort(Comparator.comparing(CalismaGorev::getSonTeslimTarihi, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(CalismaGorev::getId, Comparator.reverseOrder()));
        return gorevListeMap(sirketId, liste, k);
    }

    private Specification<CalismaGorev> gorunurlukSpec(Long sirketId, Kullanici k) {
        return (root, query, cb) -> {
            Predicate tenant = cb.equal(root.get("sirketId"), sirketId);
            if (adminMi(k)) return tenant;
            List<Long> deptIds = new ArrayList<>();
            if (k.getDepartmanId() != null) deptIds.add(k.getDepartmanId());
            deptIds.addAll(yonetilenDepartmanIdleri(sirketId, k.getId()));
            if (deptIds.isEmpty()) deptIds.add(-1L);
            Subquery<Long> atamaSub = query.subquery(Long.class);
            Root<GorevAtanan> a = atamaSub.from(GorevAtanan.class);
            atamaSub.select(a.get("gorevId"))
                    .where(cb.equal(a.get("sirketId"), sirketId), cb.equal(a.get("kullaniciId"), k.getId()));
            Predicate gorunur = cb.or(
                    cb.equal(root.get("gorunurluk"), "SIRKET"),
                    cb.equal(root.get("olusturanKullaniciId"), k.getId()),
                    cb.equal(root.get("sorumluKullaniciId"), k.getId()),
                    cb.in(root.get("id")).value(atamaSub),
                    cb.and(cb.equal(root.get("gorunurluk"), "DEPARTMAN"), root.get("departmanId").in(deptIds))
            );
            return cb.and(tenant, gorunur);
        };
    }

    private Specification<CalismaGorev> filtreSpec(Long sirketId, Kullanici k, String durum, String oncelik,
                                                   Long departmanId, Long sorumluKullaniciId, Long atananKullaniciId,
                                                   String q, LocalDate baslangic, LocalDate bitis,
                                                   Boolean benim, Boolean geciken, Boolean sadeceAcik) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (durum != null && !durum.isBlank()) {
                String d = durum.trim().toUpperCase(Locale.ROOT);
                if ("ACIK".equals(d)) ps.add(root.get("durum").in(ACIK_DURUMLAR));
                else ps.add(cb.equal(root.get("durum"), d));
            }
            if (Boolean.TRUE.equals(sadeceAcik)) ps.add(root.get("durum").in(ACIK_DURUMLAR));
            if (oncelik != null && !oncelik.isBlank()) ps.add(cb.equal(root.get("oncelik"), oncelik.trim().toUpperCase(Locale.ROOT)));
            if (departmanId != null) ps.add(cb.equal(root.get("departmanId"), departmanId));
            if (sorumluKullaniciId != null) ps.add(cb.equal(root.get("sorumluKullaniciId"), sorumluKullaniciId));
            if (atananKullaniciId != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<GorevAtanan> a = sub.from(GorevAtanan.class);
                sub.select(a.get("gorevId")).where(cb.equal(a.get("sirketId"), sirketId),
                        cb.equal(a.get("kullaniciId"), atananKullaniciId));
                ps.add(cb.in(root.get("id")).value(sub));
            }
            if (Boolean.TRUE.equals(benim)) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<GorevAtanan> a = sub.from(GorevAtanan.class);
                sub.select(a.get("gorevId")).where(cb.equal(a.get("sirketId"), sirketId),
                        cb.equal(a.get("kullaniciId"), k.getId()));
                ps.add(cb.or(cb.equal(root.get("sorumluKullaniciId"), k.getId()),
                        cb.in(root.get("id")).value(sub)));
            }
            if (q != null && !q.isBlank()) {
                String kalip = "%" + q.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("baslik")), kalip, '\\'),
                        cb.like(cb.lower(root.get("aciklama")), kalip, '\\')));
            }
            if (baslangic != null) ps.add(cb.or(cb.isNull(root.get("sonTeslimTarihi")),
                    cb.greaterThanOrEqualTo(root.get("sonTeslimTarihi"), baslangic)));
            if (bitis != null) ps.add(cb.or(cb.isNull(root.get("baslangicTarihi")),
                    cb.lessThanOrEqualTo(root.get("baslangicTarihi"), bitis)));
            if (Boolean.TRUE.equals(geciken)) {
                ps.add(cb.lessThan(root.get("sonTeslimTarihi"), LocalDate.now()));
                ps.add(cb.not(root.get("durum").in(List.of("TAMAMLANDI", "IPTAL"))));
            }
            return cb.and(ps.toArray(Predicate[]::new));
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> gorevDetay(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        Map<Long, String> deptAdlari = departmanAdMap(sirketId);
        Map<String, Object> m = gorevMap(sirketId, g, adlar, deptAdlari, k);
        List<GorevKontrolMaddesi> maddeler = kontrolRepository.findBySirketIdAndGorevIdOrderBySiraAscIdAsc(sirketId, id);
        m.put("kontrolMaddeleri", maddeler.stream().map(x -> {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", x.getId()); cm.put("sira", x.getSira()); cm.put("baslik", x.getBaslik());
            cm.put("tamamlandi", x.getTamamlandi());
            cm.put("tamamlayanKullaniciId", x.getTamamlayanKullaniciId());
            cm.put("tamamlayanAd", x.getTamamlayanKullaniciId() != null ? adlar.get(x.getTamamlayanKullaniciId()) : null);
            cm.put("tamamlanmaTarihi", x.getTamamlanmaTarihi());
            return cm;
        }).toList());
        List<CalismaGorev> altlar = gorevRepository.findBySirketIdAndUstGorevIdOrderByIdAsc(sirketId, id);
        m.put("altGorevler", gorevListeMap(sirketId, altlar, k));
        List<Map<String, Object>> bagimliliklar = new ArrayList<>();
        for (GorevBagimliligi b : bagimlilikRepository.findBySirketIdAndGorevId(sirketId, id)) {
            CalismaGorev once = gorevRepository.findByIdAndSirketId(b.getOncesiGorevId(), sirketId).orElse(null);
            if (once != null) {
                Map<String, Object> bm = new LinkedHashMap<>();
                bm.put("bagimlilikId", b.getId()); bm.put("gorevId", once.getId());
                bm.put("baslik", once.getBaslik()); bm.put("durum", once.getDurum());
                bagimliliklar.add(bm);
            }
        }
        m.put("bagimliliklar", bagimliliklar);
        List<Map<String, Object>> ardillar = new ArrayList<>();
        for (GorevBagimliligi b : bagimlilikRepository.findBySirketIdAndOncesiGorevId(sirketId, id)) {
            CalismaGorev sonra = gorevRepository.findByIdAndSirketId(b.getGorevId(), sirketId).orElse(null);
            if (sonra != null) {
                Map<String, Object> bm = new LinkedHashMap<>();
                bm.put("bagimlilikId", b.getId()); bm.put("gorevId", sonra.getId());
                bm.put("baslik", sonra.getBaslik()); bm.put("durum", sonra.getDurum());
                ardillar.add(bm);
            }
        }
        m.put("ardillar", ardillar);
        Map<String, Object> yetkiler = new LinkedHashMap<>();
        boolean duzenle = duzenlemeYetkisiVar(sirketId, k, g);
        yetkiler.put("duzenle", duzenle);
        yetkiler.put("atama", atamaYetkisiVar(sirketId, k, g.getDepartmanId()));
        yetkiler.put("onayla", onaylayabilir(sirketId, k, g));
        yetkiler.put("sil", adminMi(k) || k.getId().equals(g.getOlusturanKullaniciId()) || departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId()));
        yetkiler.put("durumDegistir", duzenle);
        m.put("yetkiler", yetkiler);
        return m;
    }

    @Transactional
    public Map<String, Object> gorevOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        return gorevOlusturIc(sirketId, kullaniciId, body, null);
    }

    @Transactional
    public Map<String, Object> altGorevOlustur(Long sirketId, Long kullaniciId, Long ustGorevId, Map<String, Object> body) {
        CalismaGorev ust = gorunurGorevGetir(sirketId, kullaniciId, ustGorevId);
        if (ust.getUstGorevId() != null) throw new BusinessException("Alt görev altına yeni alt görev eklenemez");
        if ("TAMAMLANDI".equals(ust.getDurum()) || "IPTAL".equals(ust.getDurum())) {
            throw new BusinessException("Tamamlanmış/iptal edilmiş göreve alt görev eklenemez");
        }
        return gorevOlusturIc(sirketId, kullaniciId, body, ust);
    }

    private Map<String, Object> gorevOlusturIc(Long sirketId, Long kullaniciId, Map<String, Object> body, CalismaGorev ust) {
        if (body == null) throw new BusinessException("Görev bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        String baslik = body.get("baslik") != null ? String.valueOf(body.get("baslik")).trim() : "";
        if (baslik.isBlank()) throw new BusinessException("Görev başlığı zorunludur");
        if (baslik.length() > 250) throw new BusinessException("Başlık en fazla 250 karakter olabilir");
        String aciklama = body.get("aciklama") != null ? limit(String.valueOf(body.get("aciklama")), 4000) : null;

        Long departmanId = longVal(body, "departmanId");
        if (ust != null && departmanId == null) departmanId = ust.getDepartmanId();
        if (departmanId == null) departmanId = k.getDepartmanId();
        if (departmanId != null) {
            departmanGetir(sirketId, departmanId);
            if (!adminMi(k) && !atamaYetkisiVar(sirketId, k, departmanId)
                    && !departmanId.equals(k.getDepartmanId())) {
                throw new BusinessException("Bu departmana görev oluşturma yetkiniz yok");
            }
        }
        Long bodyUstId = ust == null ? longVal(body, "ustGorevId") : null;
        if (bodyUstId != null) {
            CalismaGorev ustGov = gorunurGorevGetir(sirketId, kullaniciId, bodyUstId);
            if (ustGov.getUstGorevId() != null) throw new BusinessException("Alt görev altına yeni alt görev eklenemez");
            if ("TAMAMLANDI".equals(ustGov.getDurum()) || "IPTAL".equals(ustGov.getDurum())) {
                throw new BusinessException("Tamamlanmış/iptal edilmiş göreve alt görev eklenemez");
            }
            if (departmanId == null) departmanId = ustGov.getDepartmanId();
            ust = ustGov;
        }

        Long projeId = longVal(body, "projeId");
        Long sorumluId = longVal(body, "sorumluKullaniciId");
        if (sorumluId == null && body.get("sorumluKullaniciId") == null && ust == null) sorumluId = kullaniciId;
        List<Long> ekAtananlar = longList(body.get("atananKullaniciIdleri"));
        Set<Long> tumAtananlar = new LinkedHashSet<>();
        if (sorumluId != null) tumAtananlar.add(sorumluId);
        tumAtananlar.addAll(ekAtananlar);
        boolean sadeceKendisi = tumAtananlar.stream().allMatch(id -> id.equals(kullaniciId));
        if (!tumAtananlar.isEmpty() && !sadeceKendisi && !atamaYetkisiVar(sirketId, k, departmanId)) {
            throw new BusinessException("Başka kullanıcılara görev atama yetkiniz yok");
        }
        if (sorumluId != null) hedefKullanici(sirketId, sorumluId);
        for (Long id : ekAtananlar) hedefKullanici(sirketId, id);

        String oncelik = body.get("oncelik") != null ? String.valueOf(body.get("oncelik")).trim().toUpperCase(Locale.ROOT) : "ORTA";
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Geçersiz öncelik: " + oncelik);
        LocalDate baslangic = dateVal(body, "baslangicTarihi");
        LocalDate sonTeslim = dateVal(body, "sonTeslimTarihi");
        if (baslangic == null) baslangic = LocalDate.now();
        if (sonTeslim != null && sonTeslim.isBefore(baslangic)) throw new BusinessException("Son teslim tarihi başlangıçtan önce olamaz");

        String gorunurluk = body.get("gorunurluk") != null
                ? String.valueOf(body.get("gorunurluk")).trim().toUpperCase(Locale.ROOT)
                : (ust != null ? ust.getGorunurluk() : (departmanId != null ? "DEPARTMAN" : "KISISEL"));
        if (!GORUNURLUKLER.contains(gorunurluk)) throw new BusinessException("Geçersiz görünürlük: " + gorunurluk);

        String durum = body.get("durum") != null ? String.valueOf(body.get("durum")).trim().toUpperCase(Locale.ROOT) : "YAPILACAK";
        if (!List.of("YAPILACAK", "DEVAM_EDIYOR", "BEKLEMEDE").contains(durum)) {
            throw new BusinessException("Görev yeni durumla oluşturulamaz: " + durum);
        }

        String tekrarTip = body.get("tekrarTip") != null
                ? String.valueOf(body.get("tekrarTip")).trim().toUpperCase(Locale.ROOT) : "YOK";
        if (!TEKRAR_TIPLERI.contains(tekrarTip)) throw new BusinessException("Geçersiz tekrar tipi: " + tekrarTip);
        int tekrarAralik = intVal(body, "tekrarAralik") != null ? Math.max(1, Math.min(intVal(body, "tekrarAralik"), 365)) : 1;
        String tekrarHaftaGunleri = body.get("tekrarHaftaGunleri") != null ? limit(String.valueOf(body.get("tekrarHaftaGunleri")), 30) : null;
        LocalDate tekrarBitis = dateVal(body, "tekrarBitisTarihi");
        if (tekrarTip.equals("YOK")) { tekrarHaftaGunleri = null; tekrarBitis = null; }
        else if (tekrarBitis != null && tekrarBitis.isBefore(LocalDate.now())) throw new BusinessException("Tekrar bitiş tarihi geçmiş olamaz");

        CalismaGorev g = CalismaGorev.builder()
                .sirketId(sirketId)
                .departmanId(departmanId)
                .projeId(projeId)
                .ustGorevId(ust != null ? ust.getId() : (longVal(body, "ustGorevId") != null ? longVal(body, "ustGorevId") : null))
                .baslik(baslik)
                .aciklama(aciklama)
                .durum(durum)
                .oncelik(oncelik)
                .ilerlemeYuzde(0)
                .sorumluKullaniciId(sorumluId)
                .olusturanKullaniciId(kullaniciId)
                .baslangicTarihi(baslangic)
                .sonTeslimTarihi(sonTeslim)
                .onayGerekli(boolVal(body.get("onayGerekli")) != null && boolVal(body.get("onayGerekli")))
                .onayDurumu("YOK")
                .kaynakTur(body.get("kaynakTur") != null ? limit(String.valueOf(body.get("kaynakTur")).trim().toUpperCase(Locale.ROOT), 30) : null)
                .kaynakId(longVal(body, "kaynakId"))
                .gorunurluk(gorunurluk)
                .tekrarTip(tekrarTip)
                .tekrarAralik(tekrarAralik)
                .tekrarHaftaGunleri(tekrarHaftaGunleri)
                .tekrarBitisTarihi(tekrarBitis)
                .tekrarKok(!tekrarTip.equals("YOK"))
                .tekrarSira(0)
                .build();
        if (ust != null) {
            g.setUstGorevId(ust.getId());
            if (g.getKaynakTur() == null) { g.setKaynakTur(ust.getKaynakTur()); g.setKaynakId(ust.getKaynakId()); }
        }
        if (!"YOK".equals(tekrarTip)) {
            LocalDate baz = sonTeslim != null ? sonTeslim : baslangic;
            g.setTekrarSonrakiTarih(hesaplaSonrakiTekrar(g, baz));
        }
        g = gorevRepository.save(g);
        // Atananlar
        for (Long uid : tumAtananlar) {
            String rol = uid.equals(sorumluId) ? "SORUMLU" : "UYE";
            atananRepository.save(GorevAtanan.builder()
                    .sirketId(sirketId).gorevId(g.getId()).kullaniciId(uid).rol(rol).build());
        }
        // Kontrol maddeleri (varsa)
        if (body.get("kontrolMaddeleri") instanceof List<?> liste) {
            int sira = 1;
            for (Object o : liste) {
                String maddeBaslik = o instanceof Map<?, ?> mm && mm.get("baslik") != null
                        ? String.valueOf(mm.get("baslik")).trim()
                        : (o != null ? String.valueOf(o).trim() : "");
                if (maddeBaslik.isBlank()) continue;
                kontrolRepository.save(GorevKontrolMaddesi.builder()
                        .sirketId(sirketId).gorevId(g.getId()).sira(sira++)
                        .baslik(limit(maddeBaslik, 300)).tamamlandi(false).build());
            }
        }
        ilerlemeHesapla(g);
        g = gorevRepository.save(g);
        if (ust != null) ustGorevIlerlemeGuncelle(sirketId, ust.getId());
        gecmisKaydet(sirketId, g.getId(), kullaniciId, "OLUSTURULDU", null, g.getDurum(),
                "Görev oluşturuldu: " + g.getBaslik());
        // Sorumlu/atananlara bildirim
        for (Long uid : tumAtananlar) {
            if (!uid.equals(kullaniciId)) {
                bildir(sirketId, uid, "CALISMA_GOREV", "Yeni görev atandı",
                        g.getBaslik() + " size atandı.");
            }
        }
        return gorevDetay(sirketId, kullaniciId, g.getId());
    }

    @Transactional
    public Map<String, Object> topluGorevOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Görev bilgisi zorunludur");
        List<?> altlar = body.get("altGorevler") instanceof List<?> l ? l : List.of();
        if (altlar.isEmpty()) throw new BusinessException("En az bir alt görev başlığı girin");
        Map<String, Object> anaBody = new LinkedHashMap<>(body);
        anaBody.remove("altGorevler");
        Map<String, Object> ana = gorevOlustur(sirketId, kullaniciId, anaBody);
        Long anaId = (Long) ana.get("id");
        int sira = 1;
        for (Object o : altlar) {
            Map<String, Object> altBody = new LinkedHashMap<>();
            if (o instanceof Map<?, ?> mm) {
                mm.forEach((key, val) -> { if (key != null) altBody.put(String.valueOf(key), val); });
            } else if (o != null) {
                altBody.put("baslik", String.valueOf(o));
            }
            if (altBody.get("baslik") == null || String.valueOf(altBody.get("baslik")).isBlank()) {
                altBody.put("baslik", (ana.get("baslik") != null ? ana.get("baslik") : "Görev") + " #" + sira);
            }
            if (altBody.get("sorumluKullaniciId") == null) altBody.put("sorumluKullaniciId", body.get("sorumluKullaniciId"));
            if (altBody.get("sonTeslimTarihi") == null && body.get("sonTeslimTarihi") != null) {
                altBody.put("sonTeslimTarihi", body.get("sonTeslimTarihi"));
            }
            if (altBody.get("oncelik") == null && body.get("oncelik") != null) altBody.put("oncelik", body.get("oncelik"));
            altBody.put("gorunurluk", body.getOrDefault("gorunurluk", "DEPARTMAN"));
            altGorevOlustur(sirketId, kullaniciId, anaId, altBody);
            sira++;
        }
        ustGorevIlerlemeGuncelle(sirketId, anaId);
        return gorevDetay(sirketId, kullaniciId, anaId);
    }

    @Transactional
    public Map<String, Object> gorevGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Güncelleme bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu görevi düzenleme yetkiniz yok");
        if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) {
            throw new BusinessException("Tamamlanmış/iptal edilmiş görev düzenlenemez; önce yeniden açın");
        }
        if (body.get("baslik") != null) {
            String yeni = String.valueOf(body.get("baslik")).trim();
            if (yeni.isBlank() || yeni.length() > 250) throw new BusinessException("Başlık 1-250 karakter olmalıdır");
            if (!yeni.equals(g.getBaslik())) {
                gecmisKaydet(sirketId, g.getId(), kullaniciId, "BASLIK_DEGISTI", g.getBaslik(), yeni, null);
                g.setBaslik(yeni);
            }
        }
        if (body.get("aciklama") != null) g.setAciklama(limit(String.valueOf(body.get("aciklama")), 4000));
        if (body.get("oncelik") != null) {
            String yeni = String.valueOf(body.get("oncelik")).trim().toUpperCase(Locale.ROOT);
            if (!ONCELIKLER.contains(yeni)) throw new BusinessException("Geçersiz öncelik: " + yeni);
            if (!yeni.equals(g.getOncelik())) {
                gecmisKaydet(sirketId, g.getId(), kullaniciId, "ONCELIK_DEGISTI", g.getOncelik(), yeni, null);
                g.setOncelik(yeni);
            }
        }
        if (body.get("departmanId") != null) {
            Long yeni = longVal(body, "departmanId");
            if (yeni != null) departmanGetir(sirketId, yeni);
            if (!Objects.equals(yeni, g.getDepartmanId())) {
                if (!atamaYetkisiVar(sirketId, k, g.getDepartmanId()) && !adminMi(k)) {
                    throw new BusinessException("Departman değiştirme yetkiniz yok");
                }
                gecmisKaydet(sirketId, g.getId(), kullaniciId, "DEPARTMAN_DEGISTI",
                        String.valueOf(g.getDepartmanId()), String.valueOf(yeni), null);
                g.setDepartmanId(yeni);
            }
        }
        if (body.get("projeId") != null) g.setProjeId(longVal(body, "projeId"));
        LocalDate yeniBaslangic = body.get("baslangicTarihi") != null ? dateVal(body, "baslangicTarihi") : g.getBaslangicTarihi();
        LocalDate yeniTeslim = body.get("sonTeslimTarihi") != null ? dateVal(body, "sonTeslimTarihi") : g.getSonTeslimTarihi();
        if (yeniTeslim != null && yeniBaslangic != null && yeniTeslim.isBefore(yeniBaslangic)) {
            throw new BusinessException("Son teslim tarihi başlangıçtan önce olamaz");
        }
        if (!Objects.equals(yeniBaslangic, g.getBaslangicTarihi()) || !Objects.equals(yeniTeslim, g.getSonTeslimTarihi())) {
            gecmisKaydet(sirketId, g.getId(), kullaniciId, "TARIH_DEGISTI",
                    g.getBaslangicTarihi() + " / " + g.getSonTeslimTarihi(),
                    yeniBaslangic + " / " + yeniTeslim, null);
            g.setBaslangicTarihi(yeniBaslangic);
            g.setSonTeslimTarihi(yeniTeslim);
            if (Boolean.TRUE.equals(g.getTekrarKok()) && !"YOK".equals(g.getTekrarTip())) {
                g.setTekrarSonrakiTarih(hesaplaSonrakiTekrar(g, yeniTeslim != null ? yeniTeslim : LocalDate.now()));
            }
        }
        if (body.get("gorunurluk") != null) {
            String yeni = String.valueOf(body.get("gorunurluk")).trim().toUpperCase(Locale.ROOT);
            if (!GORUNURLUKLER.contains(yeni)) throw new BusinessException("Geçersiz görünürlük: " + yeni);
            g.setGorunurluk(yeni);
        }
        if (body.get("onayGerekli") != null) {
            boolean yeni = boolVal(body.get("onayGerekli"));
            if (yeni != Boolean.TRUE.equals(g.getOnayGerekli())) {
                gecmisKaydet(sirketId, g.getId(), kullaniciId, "ONAY_AYARI_DEGISTI",
                        String.valueOf(g.getOnayGerekli()), String.valueOf(yeni), null);
            }
            g.setOnayGerekli(yeni);
        }
        if (body.get("tekrarTip") != null && !"TAMAMLANDI".equals(g.getDurum())) {
            String tip = String.valueOf(body.get("tekrarTip")).trim().toUpperCase(Locale.ROOT);
            if (!TEKRAR_TIPLERI.contains(tip)) throw new BusinessException("Geçersiz tekrar tipi: " + tip);
            g.setTekrarTip(tip);
            g.setTekrarKok(!tip.equals("YOK") && g.getTekrarKokId() == null);
            if (body.get("tekrarAralik") != null) g.setTekrarAralik(Math.max(1, intVal(body, "tekrarAralik")));
            if (body.get("tekrarHaftaGunleri") != null) g.setTekrarHaftaGunleri(limit(String.valueOf(body.get("tekrarHaftaGunleri")), 30));
            if (body.get("tekrarBitisTarihi") != null) g.setTekrarBitisTarihi(dateVal(body, "tekrarBitisTarihi"));
            if (tip.equals("YOK")) { g.setTekrarKok(false); g.setTekrarSonrakiTarih(null); g.setTekrarHaftaGunleri(null); g.setTekrarBitisTarihi(null); }
            else g.setTekrarSonrakiTarih(hesaplaSonrakiTekrar(g, g.getSonTeslimTarihi() != null ? g.getSonTeslimTarihi() : LocalDate.now()));
            gecmisKaydet(sirketId, g.getId(), kullaniciId, "TEKRAR_DEGISTI", null, tip, null);
        }
        g = gorevRepository.save(g);
        ilerlemeHesapla(g);
        g = gorevRepository.save(g);
        if (g.getUstGorevId() != null) ustGorevIlerlemeGuncelle(sirketId, g.getUstGorevId());
        return gorevDetay(sirketId, kullaniciId, g.getId());
    }

    @Transactional
    public void gorevSil(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        boolean yetkili = adminMi(k) || k.getId().equals(g.getOlusturanKullaniciId())
                || departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId());
        if (!yetkili) throw new BusinessException("Bu görevi silme yetkiniz yok");
        if (gorevRepository.countBySirketIdAndUstGorevId(sirketId, id) > 0) {
            throw new BusinessException("Alt görevleri olan görev silinemez; önce alt görevleri silin");
        }
        if (Boolean.TRUE.equals(g.getTekrarKok())) {
            for (CalismaGorev o : gorevRepository.findBySirketId(sirketId)) {
                if (id.equals(o.getTekrarKokId())) {
                    o.setTekrarKokId(null);
                    o.setTekrarTip("YOK");
                    o.setTekrarKok(false);
                    gorevRepository.save(o);
                }
            }
        }
        for (GorevEk ek : ekRepository.findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(sirketId, id)) {
            try { dosyaDepolamaService.sil(ekKlasoru(sirketId), ek.getDepolamaAdi()); } catch (Exception ignored) {}
        }
        ekRepository.deleteBySirketIdAndGorevId(sirketId, id);
        yorumRepository.deleteBySirketIdAndGorevId(sirketId, id);
        kontrolRepository.deleteBySirketIdAndGorevId(sirketId, id);
        atananRepository.deleteBySirketIdAndGorevId(sirketId, id);
        bagimlilikRepository.deleteBySirketIdAndGorevId(sirketId, id);
        bagimlilikRepository.deleteBySirketIdAndOncesiGorevId(sirketId, id);
        gorevRepository.delete(g);
        if (g.getUstGorevId() != null) ustGorevIlerlemeGuncelle(sirketId, g.getUstGorevId());
    }

    // ==================================================================
    // Durum / onay / yeniden acma
    // ==================================================================

    @Transactional
    public Map<String, Object> durumGuncelle(Long sirketId, Long kullaniciId, Long id, String yeniDurum) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu görevin durumunu değiştirme yetkiniz yok");
        String hedef = yeniDurum == null ? "" : yeniDurum.trim().toUpperCase(Locale.ROOT);
        if (!DURUMLAR.contains(hedef)) throw new BusinessException("Geçersiz durum: " + yeniDurum);
        if (hedef.equals(g.getDurum())) return gorevDetay(sirketId, kullaniciId, id);
        if ("IPTAL".equals(g.getDurum())) throw new BusinessException("İptal edilmiş görev değiştirilemez");
        if ("TAMAMLANDI".equals(g.getDurum())) throw new BusinessException("Tamamlanmış görevi değiştirmek için yeniden açın");
        if ("ONAY_BEKLIYOR".equals(g.getDurum()) || "ONAY_BEKLIYOR".equals(hedef)) {
            if ("TAMAMLANDI".equals(hedef)) {
                return onayaGonder(sirketId, kullaniciId, id);
            }
            throw new BusinessException("Onay bekleyen görev onay veya red ile sonuçlandırılır");
        }
        if (!"IPTAL".equals(hedef)) {
            if (List.of("DEVAM_EDIYOR", "TAMAMLANDI").contains(hedef)) baslatmaKontrol(sirketId, g);
        }
        if ("TAMAMLANDI".equals(hedef)) {
            tamamlamaKontrol(sirketId, g);
            if (Boolean.TRUE.equals(g.getOnayGerekli()) && !"ONAYLANDI".equals(g.getOnayDurumu())) {
                return onayaGonder(sirketId, kullaniciId, id);
            }
        }
        String eski = g.getDurum();
        g.setDurum(hedef);
        if ("TAMAMLANDI".equals(hedef)) {
            g.setTamamlanmaTarihi(LocalDate.now());
            g.setIlerlemeYuzde(100);
            g.setOnayDurumu(Boolean.TRUE.equals(g.getOnayGerekli()) ? "ONAYLANDI" : "YOK");
            g.setRedGerekcesi(null);
        }
        g = gorevRepository.save(g);
        ilerlemeHesapla(g);
        g = gorevRepository.save(g);
        gecmisKaydet(sirketId, g.getId(), kullaniciId, "DURUM_DEGISTI", eski, hedef, null);
        if ("TAMAMLANDI".equals(hedef)) {
            if (g.getUstGorevId() != null) ustGorevIlerlemeGuncelle(sirketId, g.getUstGorevId());
            bildirimAtananlara(sirketId, g, kullaniciId, "Görev tamamlandı", g.getBaslik() + " tamamlandı.");
            bagimlilikArdillariniBilgilendir(sirketId, g, kullaniciId);
        }
        return gorevDetay(sirketId, kullaniciId, id);
    }

    @Transactional
    public Map<String, Object> onayaGonder(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu görevi tamamlamaya gönderme yetkiniz yok");
        if (!"ONAY_BEKLIYOR".equals(g.getDurum())) {
            if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) throw new BusinessException("Görev zaten kapanmış");
            if ("ONAYLANDI".equals(g.getOnayDurumu())) throw new BusinessException("Bu görev için onay zaten alınmış");
            baslatmaKontrol(sirketId, g);
            tamamlamaKontrol(sirketId, g);
            String eski = g.getDurum();
            g.setDurum("ONAY_BEKLIYOR");
            g.setOnayDurumu("BEKLIYOR");
            g.setRedGerekcesi(null);
            g = gorevRepository.save(g);
            gecmisKaydet(sirketId, g.getId(), kullaniciId, "ONAYA_GONDERILDI", eski, "ONAY_BEKLIYOR", null);
            onayBildir(sirketId, g, kullaniciId);
        }
        return gorevDetay(sirketId, kullaniciId, id);
    }

    @Transactional
    public Map<String, Object> onayla(Long sirketId, Long kullaniciId, Long id, String gerekce) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if (!"ONAY_BEKLIYOR".equals(g.getDurum()) && !"BEKLIYOR".equals(g.getOnayDurumu())) {
            throw new BusinessException("Bu görev onay beklemiyor");
        }
        if (!onaylayabilir(sirketId, k, g)) throw new BusinessException("Bu görevi onaylama yetkiniz yok");
        g.setDurum("TAMAMLANDI");
        g.setOnayDurumu("ONAYLANDI");
        g.setOnaylayanKullaniciId(k.getId());
        g.setOnayTarihi(LocalDateTime.now());
        g.setTamamlanmaTarihi(LocalDate.now());
        g.setIlerlemeYuzde(100);
        g.setRedGerekcesi(null);
        g = gorevRepository.save(g);
        gecmisKaydet(sirketId, g.getId(), kullaniciId, "ONAYLANDI", "ONAY_BEKLIYOR", "TAMAMLANDI", gerekce);
        onayKarariKaydet(sirketId, g, "ONAY", gerekce, k, "ONAY_BEKLIYOR", "TAMAMLANDI");
        if (g.getUstGorevId() != null) ustGorevIlerlemeGuncelle(sirketId, g.getUstGorevId());
        bildirimAtananlara(sirketId, g, kullaniciId, "Görev onaylandı", g.getBaslik() + " onaylandı ve tamamlandı.");
        bagimlilikArdillariniBilgilendir(sirketId, g, kullaniciId);
        return gorevDetay(sirketId, kullaniciId, id);
    }

    @Transactional
    public Map<String, Object> reddet(Long sirketId, Long kullaniciId, Long id, String gerekce) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if (!"ONAY_BEKLIYOR".equals(g.getDurum()) && !"BEKLIYOR".equals(g.getOnayDurumu())) {
            throw new BusinessException("Bu görev onay beklemiyor");
        }
        if (!onaylayabilir(sirketId, k, g)) throw new BusinessException("Bu görevi reddetme yetkiniz yok");
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("Red gerekçesi zorunludur");
        g.setDurum("DEVAM_EDIYOR");
        g.setOnayDurumu("REDDEDILDI");
        g.setOnaylayanKullaniciId(k.getId());
        g.setOnayTarihi(LocalDateTime.now());
        g.setRedGerekcesi(limit(gerekce, 500));
        g = gorevRepository.save(g);
        gecmisKaydet(sirketId, g.getId(), kullaniciId, "REDDEDILDI", "ONAY_BEKLIYOR", "DEVAM_EDIYOR", gerekce);
        onayKarariKaydet(sirketId, g, "RED", gerekce, k, "ONAY_BEKLIYOR", "DEVAM_EDIYOR");
        bildirimAtananlara(sirketId, g, kullaniciId, "Görev onayı reddedildi",
                g.getBaslik() + " onayı reddedildi: " + gerekce);
        return gorevDetay(sirketId, kullaniciId, id);
    }

    @Transactional
    public Map<String, Object> yenidenAc(Long sirketId, Long kullaniciId, Long id, String gerekce) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        boolean yetkili = adminMi(k) || departmanYoneticisiMi(sirketId, k.getId(), g.getDepartmanId())
                || k.getId().equals(g.getOlusturanKullaniciId());
        if (!yetkili) throw new BusinessException("Bu görevi yeniden açma yetkiniz yok");
        if (!List.of("TAMAMLANDI", "IPTAL").contains(g.getDurum())) throw new BusinessException("Yalnızca tamamlanmış/iptal görev yeniden açılabilir");
        String eski = g.getDurum();
        g.setDurum("DEVAM_EDIYOR");
        g.setTamamlanmaTarihi(null);
        g.setOnayDurumu("YOK");
        g.setOnaylayanKullaniciId(null);
        g.setOnayTarihi(null);
        g.setRedGerekcesi(null);
        g = gorevRepository.save(g);
        ilerlemeHesapla(g);
        g = gorevRepository.save(g);
        gecmisKaydet(sirketId, g.getId(), kullaniciId, "YENIDEN_ACILDI", eski, "DEVAM_EDIYOR", gerekce);
        return gorevDetay(sirketId, kullaniciId, id);
    }

    private void baslatmaKontrol(Long sirketId, CalismaGorev g) {
        for (GorevBagimliligi b : bagimlilikRepository.findBySirketIdAndGorevId(sirketId, g.getId())) {
            CalismaGorev once = gorevRepository.findByIdAndSirketId(b.getOncesiGorevId(), sirketId).orElse(null);
            if (once != null && !List.of("TAMAMLANDI", "IPTAL").contains(once.getDurum())) {
                throw new BusinessException("Bağımlı görev tamamlanmadan başlanamaz: " + once.getBaslik());
            }
        }
    }

    private void tamamlamaKontrol(Long sirketId, CalismaGorev g) {
        List<CalismaGorev> altlar = gorevRepository.findBySirketIdAndUstGorevIdOrderByIdAsc(sirketId, g.getId());
        for (CalismaGorev alt : altlar) {
            if (!"TAMAMLANDI".equals(alt.getDurum())) {
                throw new BusinessException("Alt görevler tamamlanmadan ana görev kapatılamaz: " + alt.getBaslik());
            }
        }
        long kontrolSayisi = kontrolRepository.countBySirketIdAndGorevId(sirketId, g.getId());
        if (kontrolSayisi > 0) {
            long tamam = kontrolRepository.countBySirketIdAndGorevIdAndTamamlandiTrue(sirketId, g.getId());
            if (tamam < kontrolSayisi) {
                throw new BusinessException("Kontrol maddeleri tamamlanmadan görev kapatılamaz (" + tamam + "/" + kontrolSayisi + ")");
            }
        }
    }

    private void onayKarariKaydet(Long sirketId, CalismaGorev g, String karar, String gerekce,
                                  Kullanici k, String oncekiDurum, String yeniDurum) {
        try {
            onayKararRepository.save(OnayKarar.builder()
                    .sirketId(sirketId).tur("GOREV_TAMAMLAMA").kaynakId(g.getId())
                    .karar(karar).gerekce(limit(gerekce, 500))
                    .oncekiDurum(oncekiDurum).yeniDurum(yeniDurum)
                    .kararVerenId(k.getId())
                    .kararVerenAd(k.getDisplayName() != null ? k.getDisplayName() : k.getUsername())
                    .build());
        } catch (Exception e) {
            log.warn("Görev onay kararı kaydedilemedi: {}", e.getMessage());
        }
    }

    private void onayBildir(Long sirketId, CalismaGorev g, Long aktorId) {
        Set<Long> hedefler = new LinkedHashSet<>();
        if (g.getDepartmanId() != null) {
            departmanRepository.findByIdAndSirketId(g.getDepartmanId(), sirketId)
                    .map(Departman::getYoneticiKullaniciId).ifPresent(hedefler::add);
        }
        // Onay yetkisi olan diğer kullanıcılar için departman yöneticisi yeterlidir; admin her zaman görür.
        if (hedefler.isEmpty()) {
            kullaniciRepository.findBySirketIdAndRole(sirketId, "ADMIN").forEach(a -> hedefler.add(a.getId()));
        }
        for (Long uid : hedefler) {
            if (!uid.equals(aktorId)) {
                bildir(sirketId, uid, "CALISMA_ONAY", "Görev onayı bekliyor",
                        g.getBaslik() + " tamamlandı olarak onaya gönderildi.");
            }
        }
    }

    // ==================================================================
    // Atama
    // ==================================================================

    @Transactional
    public Map<String, Object> atamaGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Atama bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, id);
        if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) throw new BusinessException("Kapanmış göreve atama yapılamaz");
        if (!atamaYetkisiVar(sirketId, k, g.getDepartmanId())) throw new BusinessException("Görev atama yetkiniz yok");
        Long sorumluId = body.get("sorumluKullaniciId") != null ? longVal(body, "sorumluKullaniciId") : g.getSorumluKullaniciId();
        if (sorumluId != null) hedefKullanici(sirketId, sorumluId);
        List<Long> ekler = body.get("atananKullaniciIdleri") != null ? longList(body.get("atananKullaniciIdleri")) : List.of();
        Set<Long> yeniAtanan = new LinkedHashSet<>();
        if (sorumluId != null) yeniAtanan.add(sorumluId);
        yeniAtanan.addAll(ekler);
        for (Long uid : yeniAtanan) hedefKullanici(sirketId, uid);
        Set<Long> eskiAtanan = new LinkedHashSet<>(atananKullaniciIdleri(sirketId, id));
        if (!Objects.equals(sorumluId, g.getSorumluKullaniciId()) || !eskiAtanan.equals(yeniAtanan)) {
            atananRepository.deleteBySirketIdAndGorevId(sirketId, id);
            atananRepository.flush();
            for (Long uid : yeniAtanan) {
                atananRepository.save(GorevAtanan.builder().sirketId(sirketId).gorevId(id).kullaniciId(uid)
                        .rol(uid.equals(sorumluId) ? "SORUMLU" : "UYE").build());
            }
            g.setSorumluKullaniciId(sorumluId);
            g = gorevRepository.save(g);
            gecmisKaydet(sirketId, id, kullaniciId, "ATAMA_DEGISTI",
                    eskiAtanan.toString(), yeniAtanan.toString(), null);
            for (Long uid : yeniAtanan) {
                if (!eskiAtanan.contains(uid) && !uid.equals(kullaniciId)) {
                    bildir(sirketId, uid, "CALISMA_GOREV", "Görev atandı", g.getBaslik() + " size atandı.");
                }
            }
        }
        return gorevDetay(sirketId, kullaniciId, id);
    }

    // ==================================================================
    // Kontrol maddeleri
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kontrolMaddeleri(Long sirketId, Long kullaniciId, Long gorevId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return kontrolRepository.findBySirketIdAndGorevIdOrderBySiraAscIdAsc(sirketId, gorevId).stream().map(x -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", x.getId()); m.put("sira", x.getSira()); m.put("baslik", x.getBaslik());
            m.put("tamamlandi", x.getTamamlandi());
            m.put("tamamlayanKullaniciId", x.getTamamlayanKullaniciId());
            m.put("tamamlayanAd", x.getTamamlayanKullaniciId() != null ? adlar.get(x.getTamamlayanKullaniciId()) : null);
            m.put("tamamlanmaTarihi", x.getTamamlanmaTarihi());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> kontrolEkle(Long sirketId, Long kullaniciId, Long gorevId, Map<String, Object> body) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu göreve kontrol maddesi ekleme yetkiniz yok");
        if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) throw new BusinessException("Kapanmış göreve madde eklenemez");
        String baslik = body != null && body.get("baslik") != null ? String.valueOf(body.get("baslik")).trim() : "";
        if (baslik.isBlank()) throw new BusinessException("Madde başlığı zorunludur");
        int sira = intVal(body, "sira") != null ? intVal(body, "sira")
                : (int) kontrolRepository.countBySirketIdAndGorevId(sirketId, gorevId) + 1;
        GorevKontrolMaddesi madde = kontrolRepository.save(GorevKontrolMaddesi.builder()
                .sirketId(sirketId).gorevId(gorevId).sira(sira).baslik(limit(baslik, 300)).tamamlandi(false).build());
        ilerlemeHesapla(g); gorevRepository.save(g);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "KONTROL_EKLENDI", null, madde.getBaslik(), null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", madde.getId()); m.put("sira", madde.getSira()); m.put("baslik", madde.getBaslik()); m.put("tamamlandi", false);
        return m;
    }

    @Transactional
    public Map<String, Object> kontrolGuncelle(Long sirketId, Long kullaniciId, Long gorevId, Long maddeId, Map<String, Object> body) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu görevi güncelleme yetkiniz yok");
        if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) throw new BusinessException("Kapanmış görevin maddeleri değiştirilemez");
        GorevKontrolMaddesi madde = kontrolRepository.findByIdAndSirketId(maddeId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kontrol maddesi", maddeId));
        if (!gorevId.equals(madde.getGorevId())) throw new BusinessException("Madde bu göreve ait değil");
        if (body != null && body.get("baslik") != null) {
            String yeni = String.valueOf(body.get("baslik")).trim();
            if (yeni.isBlank()) throw new BusinessException("Madde başlığı boş olamaz");
            madde.setBaslik(limit(yeni, 300));
        }
        if (body != null && body.get("tamamlandi") != null) {
            boolean yeni = boolVal(body.get("tamamlandi"));
            if (yeni != Boolean.TRUE.equals(madde.getTamamlandi())) {
                madde.setTamamlandi(yeni);
                madde.setTamamlayanKullaniciId(yeni ? kullaniciId : null);
                madde.setTamamlanmaTarihi(yeni ? LocalDateTime.now() : null);
                gecmisKaydet(sirketId, gorevId, kullaniciId, "KONTROL_GUNCELLENDI",
                        !yeni ? "TAMAMLANDI" : "TAMAMLANMADI", yeni ? "TAMAMLANDI" : "TAMAMLANMADI", madde.getBaslik());
            }
        }
        madde = kontrolRepository.save(madde);
        ilerlemeHesapla(g);
        gorevRepository.save(g);
        if (g.getUstGorevId() != null) ustGorevIlerlemeGuncelle(sirketId, g.getUstGorevId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", madde.getId()); m.put("sira", madde.getSira()); m.put("baslik", madde.getBaslik());
        m.put("tamamlandi", madde.getTamamlandi());
        m.put("tamamlayanKullaniciId", madde.getTamamlayanKullaniciId());
        m.put("tamamlanmaTarihi", madde.getTamamlanmaTarihi());
        return m;
    }

    @Transactional
    public void kontrolSil(Long sirketId, Long kullaniciId, Long gorevId, Long maddeId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu görevi güncelleme yetkiniz yok");
        if ("TAMAMLANDI".equals(g.getDurum()) || "IPTAL".equals(g.getDurum())) throw new BusinessException("Kapanmış görevin maddeleri değiştirilemez");
        GorevKontrolMaddesi madde = kontrolRepository.findByIdAndSirketId(maddeId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kontrol maddesi", maddeId));
        if (!gorevId.equals(madde.getGorevId())) throw new BusinessException("Madde bu göreve ait değil");
        kontrolRepository.delete(madde);
        ilerlemeHesapla(g); gorevRepository.save(g);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "KONTROL_SILINDI", madde.getBaslik(), null, null);
    }

    // ==================================================================
    // Bagimliliklar
    // ==================================================================

    @Transactional
    public Map<String, Object> bagimlilikEkle(Long sirketId, Long kullaniciId, Long gorevId, Long oncesiGorevId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bağımlılık ekleme yetkiniz yok");
        if (oncesiGorevId == null) throw new BusinessException("Önceki görev belirtilmedi");
        if (gorevId.equals(oncesiGorevId)) throw new BusinessException("Görev kendisine bağımlı olamaz");
        CalismaGorev once = gorunurGorevGetir(sirketId, kullaniciId, oncesiGorevId);
        if (bagimlilikRepository.existsBySirketIdAndGorevIdAndOncesiGorevId(sirketId, gorevId, oncesiGorevId)) {
            throw new BusinessException("Bu bağımlılık zaten kayıtlı");
        }
        if (donguVarMi(sirketId, gorevId, oncesiGorevId)) throw new BusinessException("Bağımlılık döngüsü oluştu");
        GorevBagimliligi b = bagimlilikRepository.save(GorevBagimliligi.builder()
                .sirketId(sirketId).gorevId(gorevId).oncesiGorevId(oncesiGorevId).build());
        gecmisKaydet(sirketId, gorevId, kullaniciId, "BAGIMLILIK_EKLENDI", null, once.getBaslik(), null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId()); m.put("gorevId", gorevId); m.put("oncesiGorevId", oncesiGorevId);
        m.put("oncesiBaslik", once.getBaslik()); m.put("oncesiDurum", once.getDurum());
        return m;
    }

    private boolean donguVarMi(Long sirketId, Long gorevId, Long oncesiGorevId) {
        // Yeni kenar: gorevId -> oncesiGorevId (gorev, oncesi'ne bagli).
        // oncesiGorevId'nin bagimlilik zincirinde gorevId var mi?
        Deque<Long> kuyruk = new ArrayDeque<>();
        Set<Long> gorulen = new HashSet<>();
        kuyruk.add(oncesiGorevId);
        while (!kuyruk.isEmpty()) {
            Long cur = kuyruk.poll();
            if (!gorulen.add(cur)) continue;
            if (cur.equals(gorevId)) return true;
            for (GorevBagimliligi b : bagimlilikRepository.findBySirketIdAndGorevId(sirketId, cur)) {
                kuyruk.add(b.getOncesiGorevId());
            }
        }
        return false;
    }

    @Transactional
    public void bagimlilikSil(Long sirketId, Long kullaniciId, Long gorevId, Long bagimlilikId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bağımlılık silme yetkiniz yok");
        GorevBagimliligi b = bagimlilikRepository.findById(bagimlilikId)
                .orElseThrow(() -> new ResourceNotFoundException("Bagimlilik", bagimlilikId));
        if (!sirketId.equals(b.getSirketId()) || !gorevId.equals(b.getGorevId())) throw new BusinessException("Bağımlılık bu göreve ait değil");
        bagimlilikRepository.delete(b);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "BAGIMLILIK_SILINDI", String.valueOf(b.getOncesiGorevId()), null, null);
    }

    // ==================================================================
    // Yorumlar
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> yorumlar(Long sirketId, Long kullaniciId, Long gorevId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return yorumRepository.findBySirketIdAndGorevIdOrderByOlusturmaTarihiAscIdAsc(sirketId, gorevId).stream()
                .map(y -> yorumMap(y, adlar)).toList();
    }

    @Transactional
    public Map<String, Object> yorumEkle(Long sirketId, Long kullaniciId, Long gorevId, String icerik) {
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Yorum içeriği zorunludur");
        if (icerik.length() > 2000) throw new BusinessException("Yorum en fazla 2000 karakter olabilir");
        GorevYorum y = yorumRepository.save(GorevYorum.builder()
                .sirketId(sirketId).gorevId(gorevId).kullaniciId(kullaniciId).icerik(icerik.trim())
                .duzenlendi(false).build());
        gecmisKaydet(sirketId, gorevId, kullaniciId, "YORUM_EKLENDI", null, limit(icerik.trim(), 200), null);
        bildirimIlgililere(sirketId, g, kullaniciId, "Yeni görev yorumu", g.getBaslik() + " görevine yorum yapıldı.");
        return yorumMap(y, kullaniciAdMap(sirketId));
    }

    @Transactional
    public Map<String, Object> yorumGuncelle(Long sirketId, Long kullaniciId, Long gorevId, Long yorumId, String icerik) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        GorevYorum y = yorumRepository.findByIdAndSirketId(yorumId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Yorum", yorumId));
        if (!gorevId.equals(y.getGorevId())) throw new BusinessException("Yorum bu göreve ait değil");
        if (!adminMi(k) && !kullaniciId.equals(y.getKullaniciId())) throw new BusinessException("Yalnızca kendi yorumunuzu düzenleyebilirsiniz");
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Yorum içeriği zorunludur");
        y.setIcerik(limit(icerik.trim(), 2000));
        y.setDuzenlendi(true);
        y.setGuncellemeTarihi(LocalDateTime.now());
        y = yorumRepository.save(y);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "YORUM_DUZENLENDI", null, null, null);
        return yorumMap(y, kullaniciAdMap(sirketId));
    }

    @Transactional
    public void yorumSil(Long sirketId, Long kullaniciId, Long gorevId, Long yorumId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        GorevYorum y = yorumRepository.findByIdAndSirketId(yorumId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Yorum", yorumId));
        if (!gorevId.equals(y.getGorevId())) throw new BusinessException("Yorum bu göreve ait değil");
        if (!adminMi(k) && !kullaniciId.equals(y.getKullaniciId())) throw new BusinessException("Yalnızca kendi yorumunuzu silebilirsiniz");
        yorumRepository.delete(y);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "YORUM_SILINDI", null, null, null);
    }

    private Map<String, Object> yorumMap(GorevYorum y, Map<Long, String> adlar) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", y.getId()); m.put("gorevId", y.getGorevId()); m.put("kullaniciId", y.getKullaniciId());
        m.put("kullaniciAd", adlar.get(y.getKullaniciId()));
        m.put("icerik", y.getIcerik()); m.put("duzenlendi", y.getDuzenlendi());
        m.put("olusturmaTarihi", y.getOlusturmaTarihi()); m.put("guncellemeTarihi", y.getGuncellemeTarihi());
        return m;
    }

    // ==================================================================
    // Ekler
    // ==================================================================

    private String ekKlasoru(Long sirketId) {
        return "gorev-ekleri/s" + sirketId;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> ekler(Long sirketId, Long kullaniciId, Long gorevId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return ekRepository.findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(sirketId, gorevId).stream()
                .map(x -> ekMap(x, adlar, gorevId)).toList();
    }

    @Transactional
    public Map<String, Object> ekYukle(Long sirketId, Long kullaniciId, Long gorevId, MultipartFile file) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        if (!duzenlemeYetkisiVar(sirketId, k, g)) throw new BusinessException("Bu göreve dosya ekleme yetkiniz yok");
        if (file == null || file.isEmpty()) throw new BusinessException("Dosya boş olamaz");
        if (file.getSize() > 20L * 1024 * 1024) throw new BusinessException("Dosya boyutu en fazla 20 MB olabilir");
        String orjinal = file.getOriginalFilename() != null ? file.getOriginalFilename() : "dosya";
        orjinal = orjinal.replace("\\", "/");
        if (orjinal.contains("/")) orjinal = orjinal.substring(orjinal.lastIndexOf('/') + 1);
        orjinal = limit(orjinal.trim(), 255);
        if (orjinal.isBlank()) orjinal = "dosya";
        String uzanti = orjinal.contains(".") ? orjinal.substring(orjinal.lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
        if (List.of(".exe", ".bat", ".cmd", ".com", ".scr", ".msi", ".dll", ".sh", ".ps1", ".js", ".jar").contains(uzanti)) {
            throw new BusinessException("Bu dosya türü eklenemez");
        }
        String depolamaAdi;
        try {
            depolamaAdi = dosyaDepolamaService.kaydet(ekKlasoru(sirketId), file);
        } catch (IOException e) {
            throw new BusinessException("Dosya kaydedilemedi: " + e.getMessage());
        }
        GorevEk ek = ekRepository.save(GorevEk.builder()
                .sirketId(sirketId).gorevId(gorevId).yukleyenKullaniciId(kullaniciId)
                .dosyaAdi(orjinal).depolamaAdi(depolamaAdi)
                .mimeTipi(limit(file.getContentType(), 150)).boyut(file.getSize()).build());
        gecmisKaydet(sirketId, gorevId, kullaniciId, "EK_YUKLENDI", null, orjinal, null);
        return ekMap(ek, kullaniciAdMap(sirketId), gorevId);
    }

    public record EkDosya(byte[] icerik, String contentType, String dosyaAdi) {}

    @Transactional(readOnly = true)
    public EkDosya ekIndir(Long sirketId, Long kullaniciId, Long gorevId, Long ekId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        GorevEk ek = ekRepository.findByIdAndSirketId(ekId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Gorev eki", ekId));
        if (!gorevId.equals(ek.getGorevId())) throw new BusinessException("Ek bu göreve ait değil");
        var dosya = dosyaDepolamaService.getir(ekKlasoru(sirketId), ek.getDepolamaAdi());
        if (dosya == null) throw new ResourceNotFoundException("Ek dosyası bulunamadı");
        return new EkDosya(dosya.icerik(), dosya.contentType(), ek.getDosyaAdi());
    }

    @Transactional
    public void ekSil(Long sirketId, Long kullaniciId, Long gorevId, Long ekId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CalismaGorev g = gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        GorevEk ek = ekRepository.findByIdAndSirketId(ekId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Gorev eki", ekId));
        if (!gorevId.equals(ek.getGorevId())) throw new BusinessException("Ek bu göreve ait değil");
        boolean yetkili = adminMi(k) || duzenlemeYetkisiVar(sirketId, k, g)
                || (ek.getYukleyenKullaniciId() != null && ek.getYukleyenKullaniciId().equals(kullaniciId));
        if (!yetkili) throw new BusinessException("Bu eki silme yetkiniz yok");
        try { dosyaDepolamaService.sil(ekKlasoru(sirketId), ek.getDepolamaAdi()); } catch (Exception ignored) {}
        ekRepository.delete(ek);
        gecmisKaydet(sirketId, gorevId, kullaniciId, "EK_SILINDI", ek.getDosyaAdi(), null, null);
    }

    private Map<String, Object> ekMap(GorevEk x, Map<Long, String> adlar, Long gorevId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId()); m.put("gorevId", x.getGorevId()); m.put("dosyaAdi", x.getDosyaAdi());
        m.put("mimeTipi", x.getMimeTipi()); m.put("boyut", x.getBoyut());
        m.put("yukleyenKullaniciId", x.getYukleyenKullaniciId());
        m.put("yukleyenAd", x.getYukleyenKullaniciId() != null ? adlar.get(x.getYukleyenKullaniciId()) : null);
        m.put("olusturmaTarihi", x.getOlusturmaTarihi());
        m.put("indirmeUrl", "/api/calisma/gorevler/" + gorevId + "/ekler/" + x.getId() + "/indir");
        return m;
    }

    // ==================================================================
    // Gecmis
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gecmis(Long sirketId, Long kullaniciId, Long gorevId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return gecmisRepository.findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(sirketId, gorevId).stream().map(h -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId()); m.put("gorevId", h.getGorevId()); m.put("kullaniciId", h.getKullaniciId());
            m.put("kullaniciAd", h.getKullaniciId() != null ? adlar.get(h.getKullaniciId()) : null);
            m.put("olay", h.getOlay()); m.put("eskiDeger", h.getEskiDeger()); m.put("yeniDeger", h.getYeniDeger());
            m.put("aciklama", h.getAciklama()); m.put("olusturmaTarihi", h.getOlusturmaTarihi());
            return m;
        }).toList();
    }

    private void gecmisKaydet(Long sirketId, Long gorevId, Long kullaniciId, String olay,
                              String eski, String yeni, String aciklama) {
        try {
            gecmisRepository.save(GorevGecmis.builder()
                    .sirketId(sirketId).gorevId(gorevId).kullaniciId(kullaniciId).olay(olay)
                    .eskiDeger(limit(eski, 1000)).yeniDeger(limit(yeni, 1000))
                    .aciklama(limit(aciklama, 500)).build());
        } catch (Exception e) {
            log.warn("Görev geçmişi yazılamadı: {}", e.getMessage());
        }
    }

    // ==================================================================
    // Gorunumler: ozet, kanban, takvim, gantt, is yuku, performans, onaylar
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        List<CalismaGorev> gorunen = gorevRepository.findAll(gorunurlukSpec(sirketId, k));
        LocalDate bugun = LocalDate.now();
        Map<String, Long> durumDagilimi = new LinkedHashMap<>();
        for (String d : DURUMLAR) durumDagilimi.put(d, 0L);
        Map<String, Long> oncelikDagilimi = new LinkedHashMap<>();
        for (String p : ONCELIKLER) oncelikDagilimi.put(p, 0L);
        long acik = 0, geciken = 0, bugunBitecek = 0, benim = 0, onayBekleyen = 0, tamamlananBuAy = 0;
        LocalDate ayBas = bugun.withDayOfMonth(1);
        for (CalismaGorev g : gorunen) {
            durumDagilimi.merge(g.getDurum(), 1L, Long::sum);
            oncelikDagilimi.merge(g.getOncelik(), 1L, Long::sum);
            if (ACIK_DURUMLAR.contains(g.getDurum())) {
                acik++;
                if (g.getSonTeslimTarihi() != null && g.getSonTeslimTarihi().isBefore(bugun)) geciken++;
                if (bugun.equals(g.getSonTeslimTarihi())) bugunBitecek++;
            }
            if (k.getId().equals(g.getSorumluKullaniciId())) benim++;
            if ("ONAY_BEKLIYOR".equals(g.getDurum())) onayBekleyen++;
            if ("TAMAMLANDI".equals(g.getDurum()) && g.getTamamlanmaTarihi() != null && !g.getTamamlanmaTarihi().isBefore(ayBas)) tamamlananBuAy++;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplam", gorunen.size());
        m.put("acik", acik); m.put("geciken", geciken); m.put("bugunBitecek", bugunBitecek);
        m.put("benim", benim); m.put("onayBekleyen", onayBekleyen);
        m.put("tamamlananBuAy", tamamlananBuAy);
        m.put("durumDagilimi", durumDagilimi);
        m.put("oncelikDagilimi", oncelikDagilimi);
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> kanban(Long sirketId, Long kullaniciId, Map<String, Object> filtre) {
        List<Map<String, Object>> liste = gorevler(sirketId, kullaniciId,
                str(filtre, "durum"), str(filtre, "oncelik"), longVal(filtre, "departmanId"),
                longVal(filtre, "sorumluKullaniciId"), longVal(filtre, "atananKullaniciId"),
                str(filtre, "q"), dateVal(filtre, "baslangic"), dateVal(filtre, "bitis"),
                boolVal(filtre.get("benim")), boolVal(filtre.get("geciken")), true);
        Map<String, List<Map<String, Object>>> kolonlar = new LinkedHashMap<>();
        for (String d : List.of("YAPILACAK", "DEVAM_EDIYOR", "BEKLEMEDE", "ONAY_BEKLIYOR", "TAMAMLANDI")) {
            kolonlar.put(d, new ArrayList<>());
        }
        for (Map<String, Object> g : liste) {
            String d = String.valueOf(g.get("durum"));
            kolonlar.computeIfAbsent(d, x -> new ArrayList<>()).add(g);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kolonlar", kolonlar);
        m.put("toplam", liste.size());
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> takvim(Long sirketId, Long kullaniciId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now().withDayOfMonth(1);
        LocalDate bit = bitis != null ? bitis : bas.plusMonths(1).withDayOfMonth(1).minusDays(1);
        return gorevler(sirketId, kullaniciId, null, null, null, null, null, null,
                bas, bit, null, null, null);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gantt(Long sirketId, Long kullaniciId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bas = baslangic != null ? baslangic : LocalDate.now().minusDays(7);
        LocalDate bit = bitis != null ? bitis : LocalDate.now().plusDays(45);
        return gorevler(sirketId, kullaniciId, null, null, null, null, null, null,
                bas, bit, null, null, null);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> isYuku(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        List<CalismaGorev> kapsam = isYukuKapsamGorevleri(sirketId, k);
        LocalDate bugun = LocalDate.now();
        LocalDate haftaSonu = bugun.plusDays(7);
        Map<Long, List<CalismaGorev>> kullaniciGorevleri = new HashMap<>();
        for (CalismaGorev g : kapsam) {
            if (g.getSorumluKullaniciId() != null) {
                kullaniciGorevleri.computeIfAbsent(g.getSorumluKullaniciId(), x -> new ArrayList<>()).add(g);
            }
        }
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        List<Map<String, Object>> satirlar = new ArrayList<>();
        Set<Long> kullanicilar = new LinkedHashSet<>(kullaniciGorevleri.keySet());
        if (adminMi(k)) {
            kullaniciRepository.findBySirketId(sirketId).stream()
                    .filter(x -> !Boolean.FALSE.equals(x.getActive())).forEach(x -> kullanicilar.add(x.getId()));
        }
        for (Long uid : kullanicilar) {
            List<CalismaGorev> liste = kullaniciGorevleri.getOrDefault(uid, List.of());
            long acik = 0, agirlik = 0, geciken = 0, buHafta = 0, devam = 0, onayBekleyen = 0, tamamlanan = 0;
            for (CalismaGorev g : liste) {
                if ("TAMAMLANDI".equals(g.getDurum())) {
                    if (g.getTamamlanmaTarihi() != null && !g.getTamamlanmaTarihi().isBefore(bugun.minusDays(30))) tamamlanan++;
                    continue;
                }
                if ("IPTAL".equals(g.getDurum())) continue;
                acik++;
                agirlik += ONCELIK_AGIRLIK.getOrDefault(g.getOncelik(), 2);
                if (g.getSonTeslimTarihi() != null) {
                    if (g.getSonTeslimTarihi().isBefore(bugun)) geciken++;
                    else if (!g.getSonTeslimTarihi().isAfter(haftaSonu)) buHafta++;
                }
                if ("DEVAM_EDIYOR".equals(g.getDurum())) devam++;
                if ("ONAY_BEKLIYOR".equals(g.getDurum())) onayBekleyen++;
            }
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("kullaniciId", uid); sm.put("ad", adlar.getOrDefault(uid, "Kullanıcı #" + uid));
            sm.put("acikGorev", acik); sm.put("agirlikliYuk", agirlik);
            sm.put("geciken", geciken); sm.put("buHaftaBitecek", buHafta);
            sm.put("devamEden", devam); sm.put("onayBekleyen", onayBekleyen);
            sm.put("son30Tamamlanan", tamamlanan);
            satirlar.add(sm);
        }
        satirlar.sort(Comparator.comparingLong(m -> -((Number) m.get("agirlikliYuk")).longValue()));
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("satirlar", satirlar);
        sonuc.put("toplamAcik", satirlar.stream().mapToLong(m -> ((Number) m.get("acikGorev")).longValue()).sum());
        sonuc.put("toplamAgirlik", satirlar.stream().mapToLong(m -> ((Number) m.get("agirlikliYuk")).longValue()).sum());
        return sonuc;
    }

    private List<CalismaGorev> isYukuKapsamGorevleri(Long sirketId, Kullanici k) {
        if (adminMi(k) || yetkiVar(k, "CALISMA_REPORT")) {
            return gorevRepository.findBySirketId(sirketId);
        }
        Set<Long> deptIds = new LinkedHashSet<>(yonetilenDepartmanIdleri(sirketId, k.getId()));
        if (k.getDepartmanId() != null) deptIds.add(k.getDepartmanId());
        if (deptIds.isEmpty()) {
            return gorevRepository.findBySirketId(sirketId).stream()
                    .filter(g -> k.getId().equals(g.getSorumluKullaniciId())).toList();
        }
        return gorevRepository.findBySirketId(sirketId).stream()
                .filter(g -> g.getDepartmanId() != null && deptIds.contains(g.getDepartmanId())).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> performans(Long sirketId, Long kullaniciId, LocalDate baslangic, LocalDate bitis, Long departmanId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        List<Long> yonettigi = yonetilenDepartmanIdleri(sirketId, k.getId());
        boolean raporYetkisi = adminMi(k) || yetkiVar(k, "CALISMA_REPORT");
        if (!raporYetkisi && yonettigi.isEmpty()) throw new BusinessException("Performans raporu görüntüleme yetkiniz yok");
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bugun.minusDays(30);
        LocalDate bit = bitis != null ? bitis : bugun;
        if (bit.isBefore(bas)) throw new BusinessException("Bitiş tarihi başlangıçtan önce olamaz");
        if (departmanId != null) departmanGetir(sirketId, departmanId);
        List<CalismaGorev> tum = raporYetkisi ? gorevRepository.findBySirketId(sirketId)
                : gorevRepository.findBySirketId(sirketId).stream()
                .filter(g -> g.getDepartmanId() != null && yonettigi.contains(g.getDepartmanId())).toList();
        if (departmanId != null) {
            Long dept = departmanId;
            tum = tum.stream().filter(g -> dept.equals(g.getDepartmanId())).toList();
        }
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        Map<Long, long[]> sayac = new LinkedHashMap<>(); // 0 tamamlanan,1 zamaninda,2 gecikenAcik,3 devamEden,4 toplamAcik,5 toplamGun
        for (CalismaGorev g : tum) {
            Long uid = g.getSorumluKullaniciId();
            if (uid == null) continue;
            long[] c = sayac.computeIfAbsent(uid, x -> new long[6]);
            if ("TAMAMLANDI".equals(g.getDurum())) {
                if (g.getTamamlanmaTarihi() != null && !g.getTamamlanmaTarihi().isBefore(bas) && !g.getTamamlanmaTarihi().isAfter(bit)) {
                    c[0]++;
                    if (g.getSonTeslimTarihi() == null || !g.getTamamlanmaTarihi().isAfter(g.getSonTeslimTarihi())) c[1]++;
                    if (g.getOlusturmaTarihi() != null && g.getTamamlanmaTarihi() != null) {
                        long gun = Math.max(0, ChronoUnit.DAYS.between(g.getOlusturmaTarihi().toLocalDate(), g.getTamamlanmaTarihi()));
                        c[5] += gun;
                    }
                }
            } else if (ACIK_DURUMLAR.contains(g.getDurum())) {
                c[4]++;
                if (g.getSonTeslimTarihi() != null && g.getSonTeslimTarihi().isBefore(bugun)) c[2]++;
                if ("DEVAM_EDIYOR".equals(g.getDurum())) c[3]++;
            }
        }
        List<Map<String, Object>> satirlar = new ArrayList<>();
        long toplamTamam = 0, toplamZamaninda = 0, toplamGeciken = 0, toplamAcik = 0;
        for (Map.Entry<Long, long[]> e : sayac.entrySet()) {
            long[] c = e.getValue();
            if (c[0] == 0 && c[4] == 0) continue;
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("kullaniciId", e.getKey());
            sm.put("ad", adlar.getOrDefault(e.getKey(), "Kullanıcı #" + e.getKey()));
            sm.put("tamamlanan", c[0]);
            sm.put("zamanindaTamamlanan", c[1]);
            sm.put("zamanindaYuzde", c[0] > 0 ? Math.round(c[1] * 100.0 / c[0] * 10) / 10.0 : null);
            sm.put("gecikenAcik", c[2]);
            sm.put("devamEden", c[3]);
            sm.put("toplamAcik", c[4]);
            sm.put("ortalamaTamamlamaGun", c[0] > 0 ? Math.round(c[5] * 10.0 / c[0]) / 10.0 : null);
            sm.put("tamamlanmaOrani", (c[0] + c[2] + c[4] - c[2]) > 0 ? null : null);
            satirlar.add(sm);
            toplamTamam += c[0]; toplamZamaninda += c[1]; toplamGeciken += c[2]; toplamAcik += c[4];
        }
        satirlar.sort(Comparator.comparingLong(m -> -((Number) m.get("tamamlanan")).longValue()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("baslangic", bas); m.put("bitis", bit);
        m.put("toplamTamamlanan", toplamTamam);
        m.put("toplamZamaninda", toplamZamaninda);
        m.put("zamanindaYuzde", toplamTamam > 0 ? Math.round(toplamZamaninda * 100.0 / toplamTamam * 10) / 10.0 : null);
        m.put("toplamGecikenAcik", toplamGeciken);
        m.put("toplamAcik", toplamAcik);
        m.put("satirlar", satirlar);
        return m;
    }

    private List<Map<String, Object>> onayBekleyenlerListe(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        List<CalismaGorev> bekleyen = gorevRepository.findBySirketIdAndOnayDurumuOrderBySonTeslimTarihiAscIdDesc(sirketId, "BEKLIYOR");
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        Map<Long, String> deptAdlari = departmanAdMap(sirketId);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (CalismaGorev g : bekleyen) {
            if (!onaylayabilir(sirketId, k, g)) continue;
            Map<String, Object> m = gorevMap(sirketId, g, adlar, deptAdlari, k);
            m.put("onaylayabilir", true);
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> onayBekleyenler(Long sirketId, Long kullaniciId) {
        return onayBekleyenlerListe(sirketId, kullaniciId);
    }

    // ==================================================================
    // Sohbet entegrasyonu
    // ==================================================================

    @Transactional
    public Map<String, Object> sohbettenGorev(Long sirketId, Long kullaniciId, Long mesajId, Map<String, Object> body) {
        if (mesajId == null) throw new BusinessException("Mesaj belirtilmedi");
        SohbetMesaj mesaj = sohbetMesajRepository.findById(mesajId)
                .orElseThrow(() -> new ResourceNotFoundException("Sohbet mesaji", mesajId));
        if (!sirketId.equals(mesaj.getSirketId())) throw new BusinessException("Bu mesaja erişim yetkiniz yok");
        if (mesaj.getOdaId() != null) {
            SohbetOda oda = sohbetOdaRepository.findById(mesaj.getOdaId()).orElse(null);
            if (oda == null || !sirketId.equals(oda.getSirketId()) || !sohbetErisimService.odaErisimiVar(oda, kullaniciId)) {
                throw new BusinessException("Bu mesaja erişim yetkiniz yok");
            }
        }
        Map<String, Object> istek = body != null ? new LinkedHashMap<>(body) : new LinkedHashMap<>();
        String mesajMetni = mesaj.getMesaj() != null ? mesaj.getMesaj().trim() : "";
        if (istek.get("baslik") == null || String.valueOf(istek.get("baslik")).isBlank()) {
            String baslik = mesajMetni.isEmpty() ? "Sohbet görevi" : mesajMetni;
            if (baslik.length() > 200) baslik = baslik.substring(0, 197) + "...";
            istek.put("baslik", baslik);
        }
        if (istek.get("aciklama") == null) {
            istek.put("aciklama", limit(mesajMetni, 4000));
        }
        istek.putIfAbsent("kaynakTur", "SOHBET");
        istek.putIfAbsent("kaynakId", mesajId);
        if (istek.get("sorumluKullaniciId") == null) istek.put("sorumluKullaniciId", kullaniciId);
        if (istek.get("gorunurluk") == null) istek.put("gorunurluk", "KISISEL");
        return gorevOlustur(sirketId, kullaniciId, istek);
    }

    @Transactional
    public SohbetOdaDTO gorevSohbetOdasi(Long sirketId, Long kullaniciId, Long gorevId) {
        gorunurGorevGetir(sirketId, kullaniciId, gorevId);
        return sohbetBaglamService.konuOdasiOlusturVeyaBul("GOREV", gorevId, sirketId, kullaniciId);
    }

    // ==================================================================
    // Zamanlanmis isler
    // ==================================================================

    @Transactional
    public void gunlukBakim(Long sirketId) {
        LocalDate bugun = LocalDate.now();
        List<CalismaGorev> kokler = gorevRepository
                .findBySirketIdAndTekrarKokTrueAndTekrarTipNotAndTekrarSonrakiTarihLessThanEqual(sirketId, "YOK", bugun);
        for (CalismaGorev kok : kokler) {
            try {
                tekrarUret(sirketId, kok, bugun);
            } catch (Exception e) {
                log.warn("Tekrarlayan görev üretilemedi (görev={}): {}", kok.getId(), e.getMessage());
            }
        }
        List<CalismaGorev> hatirlatilacak = gorevRepository
                .findBySirketIdAndDurumNotInAndSonTeslimTarihiLessThanEqual(sirketId, List.of("TAMAMLANDI", "IPTAL"), bugun);
        for (CalismaGorev g : hatirlatilacak) {
            if (bugun.equals(g.getSonHatirlatmaTarihi())) continue;
            boolean gecikmis = g.getSonTeslimTarihi() != null && g.getSonTeslimTarihi().isBefore(bugun);
            String baslik = gecikmis ? "Görev gecikti" : "Görev bugün teslim";
            String mesaj = g.getBaslik() + " (" + (gecikmis ? "teslim: " + g.getSonTeslimTarihi() : "bugün") + ")";
            if (g.getSorumluKullaniciId() != null) {
                bildir(sirketId, g.getSorumluKullaniciId(), "CALISMA_HATIRLATMA", baslik, mesaj);
            }
            g.setSonHatirlatmaTarihi(bugun);
            gorevRepository.save(g);
        }
    }

    private void tekrarUret(Long sirketId, CalismaGorev kok, LocalDate bugun) {
        int guvenlik = 0;
        while (kok.getTekrarSonrakiTarih() != null && !kok.getTekrarSonrakiTarih().isAfter(bugun) && guvenlik++ < 100) {
            LocalDate uretimTarihi = kok.getTekrarSonrakiTarih();
            long sira = gorevRepository.countBySirketIdAndTekrarKokId(sirketId, kok.getId()) + 1;
            if (!gorevRepository.existsBySirketIdAndTekrarKokIdAndTekrarSira(sirketId, kok.getId(), (int) sira)) {
                long sureGun = 0;
                if (kok.getBaslangicTarihi() != null && kok.getSonTeslimTarihi() != null
                        && !kok.getSonTeslimTarihi().isBefore(kok.getBaslangicTarihi())) {
                    sureGun = ChronoUnit.DAYS.between(kok.getBaslangicTarihi(), kok.getSonTeslimTarihi());
                }
                CalismaGorev yeni = CalismaGorev.builder()
                        .sirketId(sirketId)
                        .departmanId(kok.getDepartmanId())
                        .projeId(kok.getProjeId())
                        .baslik(kok.getBaslik())
                        .aciklama(kok.getAciklama())
                        .durum("YAPILACAK")
                        .oncelik(kok.getOncelik())
                        .ilerlemeYuzde(0)
                        .sorumluKullaniciId(kok.getSorumluKullaniciId())
                        .olusturanKullaniciId(kok.getOlusturanKullaniciId())
                        .baslangicTarihi(uretimTarihi)
                        .sonTeslimTarihi(uretimTarihi.plusDays(sureGun))
                        .onayGerekli(Boolean.TRUE.equals(kok.getOnayGerekli()))
                        .onayDurumu("YOK")
                        .kaynakTur(kok.getKaynakTur())
                        .kaynakId(kok.getKaynakId())
                        .gorunurluk(kok.getGorunurluk())
                        .tekrarKok(false)
                        .tekrarKokId(kok.getId())
                        .tekrarTip(kok.getTekrarTip())
                        .tekrarAralik(kok.getTekrarAralik())
                        .tekrarHaftaGunleri(kok.getTekrarHaftaGunleri())
                        .tekrarBitisTarihi(kok.getTekrarBitisTarihi())
                        .tekrarSira((int) sira)
                        .build();
                yeni = gorevRepository.save(yeni);
                for (GorevAtanan a : atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(sirketId, kok.getId())) {
                    atananRepository.save(GorevAtanan.builder()
                            .sirketId(sirketId).gorevId(yeni.getId()).kullaniciId(a.getKullaniciId()).rol(a.getRol()).build());
                }
                for (GorevKontrolMaddesi k : kontrolRepository.findBySirketIdAndGorevIdOrderBySiraAscIdAsc(sirketId, kok.getId())) {
                    kontrolRepository.save(GorevKontrolMaddesi.builder()
                            .sirketId(sirketId).gorevId(yeni.getId()).sira(k.getSira())
                            .baslik(k.getBaslik()).tamamlandi(false).build());
                }
                gecmisKaydet(sirketId, yeni.getId(), null, "TEKRAR_URETILDI", null, kok.getBaslik(),
                        "Tekrarlayan seriden üretildi (kök #" + kok.getId() + ")");
                if (yeni.getSorumluKullaniciId() != null) {
                    bildir(sirketId, yeni.getSorumluKullaniciId(), "CALISMA_GOREV", "Tekrarlayan görev oluşturuldu",
                            yeni.getBaslik() + " için yeni dönem görevi açıldı.");
                }
            }
            LocalDate sonraki = hesaplaSonrakiTekrar(kok, uretimTarihi);
            kok.setTekrarSonrakiTarih(sonraki);
            gorevRepository.save(kok);
            if (sonraki == null) break;
        }
    }

    private LocalDate hesaplaSonrakiTekrar(CalismaGorev g, LocalDate baz) {
        String tip = g.getTekrarTip();
        if (tip == null || "YOK".equals(tip)) return null;
        LocalDate bazTarih = baz != null ? baz : LocalDate.now();
        int aralik = g.getTekrarAralik() != null && g.getTekrarAralik() > 0 ? g.getTekrarAralik() : 1;
        LocalDate sonraki = switch (tip) {
            case "GUNLUK" -> bazTarih.plusDays(aralik);
            case "ISGUNU" -> {
                LocalDate d = bazTarih;
                int kalan = aralik;
                while (kalan > 0) {
                    d = d.plusDays(1);
                    if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) kalan--;
                }
                yield d;
            }
            case "HAFTALIK" -> {
                Set<Integer> gunler = new HashSet<>();
                if (g.getTekrarHaftaGunleri() != null) {
                    for (String parca : g.getTekrarHaftaGunleri().split("[,\\s]+")) {
                        try { gunler.add(Integer.parseInt(parca.trim())); } catch (Exception ignored) {}
                    }
                }
                if (gunler.isEmpty()) yield bazTarih.plusWeeks(aralik);
                LocalDate d = bazTarih.plusDays(1);
                int limit = 7 * aralik + 7;
                while (limit-- > 0 && !gunler.contains(d.getDayOfWeek().getValue())) d = d.plusDays(1);
                yield d;
            }
            case "AYLIK" -> bazTarih.plusMonths(aralik);
            case "YILLIK" -> bazTarih.plusYears(aralik);
            default -> null;
        };
        if (sonraki == null) return null;
        if (g.getTekrarBitisTarihi() != null && sonraki.isAfter(g.getTekrarBitisTarihi())) return null;
        return sonraki;
    }

    // ==================================================================
    // Yardimcilar
    // ==================================================================

    private void ilerlemeHesapla(CalismaGorev g) {
        if ("TAMAMLANDI".equals(g.getDurum())) { g.setIlerlemeYuzde(100); return; }
        if ("IPTAL".equals(g.getDurum())) return;
        long kontrol = kontrolRepository.countBySirketIdAndGorevId(g.getSirketId(), g.getId());
        if (kontrol > 0) {
            long tamam = kontrolRepository.countBySirketIdAndGorevIdAndTamamlandiTrue(g.getSirketId(), g.getId());
            g.setIlerlemeYuzde((int) Math.round(tamam * 100.0 / kontrol));
            return;
        }
        List<CalismaGorev> altlar = gorevRepository.findBySirketIdAndUstGorevIdOrderByIdAsc(g.getSirketId(), g.getId());
        if (!altlar.isEmpty()) {
            long tamam = altlar.stream().filter(x -> "TAMAMLANDI".equals(x.getDurum()) || "IPTAL".equals(x.getDurum())).count();
            g.setIlerlemeYuzde((int) Math.round(tamam * 100.0 / altlar.size()));
            return;
        }
        if ("ONAY_BEKLIYOR".equals(g.getDurum())) {
            g.setIlerlemeYuzde(100);
        } else if (g.getIlerlemeYuzde() == null) {
            g.setIlerlemeYuzde(0);
        }
    }

    private void ustGorevIlerlemeGuncelle(Long sirketId, Long ustId) {
        CalismaGorev ust = gorevRepository.findByIdAndSirketId(ustId, sirketId).orElse(null);
        if (ust == null) return;
        ilerlemeHesapla(ust);
        gorevRepository.save(ust);
    }

    private Map<String, Object> gorevMap(Long sirketId, CalismaGorev g, Map<Long, String> adlar,
                                         Map<Long, String> deptAdlari, Kullanici bakan) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("baslik", g.getBaslik());
        m.put("aciklama", g.getAciklama());
        m.put("durum", g.getDurum());
        m.put("oncelik", g.getOncelik());
        m.put("ilerlemeYuzde", g.getIlerlemeYuzde() != null ? g.getIlerlemeYuzde() : 0);
        m.put("departmanId", g.getDepartmanId());
        m.put("departmanAd", g.getDepartmanId() != null ? deptAdlari.get(g.getDepartmanId()) : null);
        m.put("projeId", g.getProjeId());
        m.put("ustGorevId", g.getUstGorevId());
        m.put("sorumluKullaniciId", g.getSorumluKullaniciId());
        m.put("sorumluAd", g.getSorumluKullaniciId() != null ? adlar.get(g.getSorumluKullaniciId()) : null);
        m.put("olusturanKullaniciId", g.getOlusturanKullaniciId());
        m.put("olusturanAd", g.getOlusturanKullaniciId() != null ? adlar.get(g.getOlusturanKullaniciId()) : null);
        m.put("baslangicTarihi", g.getBaslangicTarihi());
        m.put("sonTeslimTarihi", g.getSonTeslimTarihi());
        m.put("tamamlanmaTarihi", g.getTamamlanmaTarihi());
        m.put("onayGerekli", g.getOnayGerekli());
        m.put("onayDurumu", g.getOnayDurumu());
        m.put("onaylayanKullaniciId", g.getOnaylayanKullaniciId());
        m.put("onaylayanAd", g.getOnaylayanKullaniciId() != null ? adlar.get(g.getOnaylayanKullaniciId()) : null);
        m.put("onayTarihi", g.getOnayTarihi());
        m.put("redGerekcesi", g.getRedGerekcesi());
        m.put("kaynakTur", g.getKaynakTur());
        m.put("kaynakId", g.getKaynakId());
        m.put("gorunurluk", g.getGorunurluk());
        m.put("tekrarTip", g.getTekrarTip());
        m.put("tekrarAralik", g.getTekrarAralik());
        m.put("tekrarHaftaGunleri", g.getTekrarHaftaGunleri());
        m.put("tekrarBitisTarihi", g.getTekrarBitisTarihi());
        m.put("tekrarKokId", g.getTekrarKokId());
        m.put("tekrarKok", g.getTekrarKok());
        m.put("tekrarSonrakiTarih", g.getTekrarSonrakiTarih());
        m.put("olusturmaTarihi", g.getOlusturmaTarihi());
        m.put("guncellemeTarihi", g.getGuncellemeTarihi());
        LocalDate bugun = LocalDate.now();
        boolean gecikti = g.getSonTeslimTarihi() != null && g.getSonTeslimTarihi().isBefore(bugun)
                && ACIK_DURUMLAR.contains(g.getDurum());
        m.put("gecikti", gecikti);
        long gecikmeGun = gecikti ? ChronoUnit.DAYS.between(g.getSonTeslimTarihi(), bugun) : 0;
        m.put("gecikmeGun", gecikmeGun);
        List<GorevAtanan> atananlar = atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(sirketId, g.getId());
        m.put("atananlar", atananlar.stream().map(a -> {
            Map<String, Object> am = new LinkedHashMap<>();
            am.put("kullaniciId", a.getKullaniciId());
            am.put("ad", adlar.get(a.getKullaniciId()));
            am.put("rol", a.getRol());
            return am;
        }).toList());
        long kontrolToplam = kontrolRepository.countBySirketIdAndGorevId(sirketId, g.getId());
        long kontrolTamam = kontrolRepository.countBySirketIdAndGorevIdAndTamamlandiTrue(sirketId, g.getId());
        m.put("kontrolToplam", kontrolToplam);
        m.put("kontrolTamam", kontrolTamam);
        m.put("altGorevSayisi", gorevRepository.countBySirketIdAndUstGorevId(sirketId, g.getId()));
        if (bakan != null) {
            m.put("sorumluMu", bakan.getId().equals(g.getSorumluKullaniciId()));
            m.put("atananMi", atananlar.stream().anyMatch(a -> bakan.getId().equals(a.getKullaniciId())));
        }
        return m;
    }

    private List<Map<String, Object>> gorevListeMap(Long sirketId, List<CalismaGorev> liste, Kullanici bakan) {
        if (liste.isEmpty()) return List.of();
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        Map<Long, String> deptAdlari = departmanAdMap(sirketId);
        return liste.stream().map(g -> gorevMap(sirketId, g, adlar, deptAdlari, bakan)).toList();
    }

    private Map<Long, String> kullaniciAdMap(Long sirketId) {
        Map<Long, String> m = new LinkedHashMap<>();
        for (Kullanici k : kullaniciRepository.findBySirketId(sirketId)) {
            m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank()
                    ? k.getDisplayName() : k.getUsername());
        }
        return m;
    }

    private Map<Long, String> departmanAdMap(Long sirketId) {
        Map<Long, String> m = new LinkedHashMap<>();
        for (Departman d : departmanRepository.findBySirketIdOrderByAdAsc(sirketId)) m.put(d.getId(), d.getAd());
        return m;
    }

    private void bildir(Long sirketId, Long kullaniciId, String tur, String baslik, String mesaj) {
        if (kullaniciId == null) return;
        try {
            Kullanici hedef = kullaniciRepository.findById(kullaniciId).orElse(null);
            if (hedef == null || !sirketId.equals(hedef.getSirketId())) return;
            bildirimService.bildirimGonder(sirketId, tur, baslik, mesaj,
                    hedef.getUsername(), hedef.getId());
        } catch (Exception e) {
            log.warn("Görev bildirimi gönderilemedi (kullanıcı={}): {}", kullaniciId, e.getMessage());
        }
    }

    private void bildirimAtananlara(Long sirketId, CalismaGorev g, Long aktorId, String baslik, String mesaj) {
        Set<Long> hedefler = new LinkedHashSet<>();
        if (g.getSorumluKullaniciId() != null) hedefler.add(g.getSorumluKullaniciId());
        for (GorevAtanan a : atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(sirketId, g.getId())) hedefler.add(a.getKullaniciId());
        for (Long uid : hedefler) if (!uid.equals(aktorId)) bildir(sirketId, uid, "CALISMA_GOREV", baslik, mesaj);
    }

    private void bildirimIlgililere(Long sirketId, CalismaGorev g, Long aktorId, String baslik, String mesaj) {
        Set<Long> hedefler = new LinkedHashSet<>();
        if (g.getSorumluKullaniciId() != null) hedefler.add(g.getSorumluKullaniciId());
        if (g.getOlusturanKullaniciId() != null) hedefler.add(g.getOlusturanKullaniciId());
        for (GorevAtanan a : atananRepository.findBySirketIdAndGorevIdOrderByIdAsc(sirketId, g.getId())) hedefler.add(a.getKullaniciId());
        for (Long uid : hedefler) if (!uid.equals(aktorId)) bildir(sirketId, uid, "CALISMA_YORUM", baslik, mesaj);
    }

    private void bagimlilikArdillariniBilgilendir(Long sirketId, CalismaGorev g, Long aktorId) {
        for (GorevBagimliligi b : bagimlilikRepository.findBySirketIdAndOncesiGorevId(sirketId, g.getId())) {
            CalismaGorev sonra = gorevRepository.findByIdAndSirketId(b.getGorevId(), sirketId).orElse(null);
            if (sonra == null) continue;
            if (sonra.getSorumluKullaniciId() != null && !sonra.getSorumluKullaniciId().equals(aktorId)) {
                bildir(sirketId, sonra.getSorumluKullaniciId(), "CALISMA_BAGIMLILIK",
                        "Bağımlı görev tamamlandı",
                        g.getBaslik() + " tamamlandı; " + sonra.getBaslik() + " görevine devam edebilirsiniz.");
            }
        }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String str(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    private static Long longVal(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null || String.valueOf(v).isBlank() || "null".equals(String.valueOf(v))) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static Integer intVal(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null || String.valueOf(v).isBlank()) return null;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static Boolean boolVal(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        if ("true".equalsIgnoreCase(s) || "1".equals(s) || "evet".equalsIgnoreCase(s)) return true;
        if ("false".equalsIgnoreCase(s) || "0".equals(s) || "hayir".equalsIgnoreCase(s)) return false;
        return null;
    }

    private static LocalDate dateVal(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null || String.valueOf(v).isBlank() || "null".equals(String.valueOf(v))) return null;
        try { return LocalDate.parse(String.valueOf(v).trim().substring(0, 10)); } catch (Exception e) { return null; }
    }

    private static List<Long> longList(Object v) {
        List<Long> sonuc = new ArrayList<>();
        if (v instanceof Collection<?> c) {
            for (Object o : c) {
                if (o instanceof Number n) sonuc.add(n.longValue());
                else if (o != null && !String.valueOf(o).isBlank()) {
                    try { sonuc.add(Long.parseLong(String.valueOf(o).trim())); } catch (Exception ignored) {}
                }
            }
        } else if (v != null && !String.valueOf(v).isBlank()) {
            for (String p : String.valueOf(v).split(",")) {
                try { sonuc.add(Long.parseLong(p.trim())); } catch (Exception ignored) {}
            }
        }
        return sonuc;
    }
}
