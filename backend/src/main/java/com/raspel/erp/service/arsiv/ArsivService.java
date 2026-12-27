package com.raspel.erp.service.arsiv;

import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.entity.arsiv.*;
import com.raspel.erp.entity.calisma.Departman;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.muhasebe.Irsaliye;
import com.raspel.erp.entity.sistem.Belge;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.OnayKarar;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.entity.ticaret.Teklif;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.arsiv.*;
import com.raspel.erp.repository.calisma.DepartmanRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.BelgeRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.OnayKararRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeklifRepository;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArsivService {

    private final BelgeRepository belgeRepository;
    private final ArsivKlasorRepository klasorRepository;
    private final ArsivEtiketRepository etiketRepository;
    private final ArsivBelgeEtiketRepository belgeEtiketRepository;
    private final ArsivBelgeSurumRepository surumRepository;
    private final ArsivBelgeBaglantiRepository baglantiRepository;
    private final ArsivBelgeYetkiRepository yetkiRepository;
    private final ArsivBelgeNotRepository notRepository;
    private final ArsivBelgeOnayRepository onayRepository;
    private final ArsivBelgeIndirmeRepository indirmeRepository;
    private final ArsivButunlukKontrolRepository butunlukRepository;
    private final ArsivBelgeHatirlatmaRepository hatirlatmaRepository;
    private final ArsivBelgeMetinRepository metinRepository;
    private final KullaniciRepository kullaniciRepository;
    private final DepartmanRepository departmanRepository;
    private final OnayKararRepository onayKararRepository;
    private final DosyaDepolamaService dosyaDepolamaService;
    private final BildirimService bildirimService;
    private final YetkiKontrol yetkiKontrol;
    private final FaturaRepository faturaRepository;
    private final TeklifRepository teklifRepository;
    private final SiparisRepository siparisRepository;
    private final IrsaliyeRepository irsaliyeRepository;
    private final CariHesapRepository cariHesapRepository;
    private final StokRepository stokRepository;
    private final PersonelRepository personelRepository;
    private final MasrafRepository masrafRepository;
    private final ArsivBelgeOcrRepository ocrRepository;

    private static final long MAKS_BOYUT = 50L * 1024 * 1024;
    private static final Set<String> IZINLI_UZANTILAR = Set.of(
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".csv", ".ppt", ".pptx",
            ".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".txt", ".rtf", ".zip");
    private static final Set<String> TURLER = Set.of(
            "DIGER", "SOZLESME", "FATURA", "DEKONT", "TEKLIF", "IRSALIYE", "KIMLIK", "RUHSAT", "RAPOR", "YAZISMA");
    private static final Set<String> GIZLILIKLER = Set.of("NORMAL", "GIZLI", "COK_GIZLI");
    private static final Set<String> YETKILER = Set.of("OKUMA", "YAZMA", "ONAY", "YONETIM");
    private static final Set<String> VARLIK_TURLERI = Set.of(
            "FATURA", "TEKLIF", "SIPARIS", "IRSALIYE", "CARI_HESAP", "STOK", "PERSONEL", "PROJE", "GOREV", "KASA_HAREKETI", "BANKA_HAREKETI", "MASRAF");
    private static final Map<String, Integer> YETKI_SEVIYE = Map.of(
            "OKUMA", 1, "YAZMA", 2, "ONAY", 3, "YONETIM", 4);

    // ==================================================================
    // Kullanici / departman / yetki yardimcilari
    // ==================================================================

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
        try { return yetkiKontrol.kullaniciYetkisiVar(k.getId(), kod); } catch (Exception e) { return false; }
    }

    private boolean arsivAdminMi(Kullanici k) {
        return adminMi(k) || yetkiVar(k, "ARSIV_ADMIN");
    }

    private boolean yazmaYetkisiVar(Kullanici k) {
        return adminMi(k) || yetkiVar(k, "ARSIV_WRITE") || yetkiVar(k, "ARSIV_ADMIN");
    }

    private boolean aclEslesir(ArsivBelgeYetki y, Kullanici k) {
        if (y == null || k == null) return false;
        String ozne = y.getOzneTur() == null ? "" : y.getOzneTur().toUpperCase(Locale.ROOT);
        return switch (ozne) {
            case "KULLANICI" -> k.getId() != null && k.getId().equals(y.getOzneId());
            case "DEPARTMAN" -> k.getDepartmanId() != null && k.getDepartmanId().equals(y.getOzneId());
            case "ROL" -> k.getRole() != null && y.getOzneRol() != null && k.getRole().equalsIgnoreCase(y.getOzneRol());
            default -> false;
        };
    }

    private boolean aclListesindeVar(List<ArsivBelgeYetki> entries, Kullanici k, String gerekli) {
        int seviye = YETKI_SEVIYE.getOrDefault(gerekli, 1);
        boolean izinVar = false;
        for (ArsivBelgeYetki y : entries) {
            if (!aclEslesir(y, k)) continue;
            int ySeviye = YETKI_SEVIYE.getOrDefault(y.getYetki(), 1);
            if ("YASAK".equalsIgnoreCase(y.getEtki())) {
                if (ySeviye >= seviye || ("OKUMA".equalsIgnoreCase(y.getYetki()) && seviye >= 1)) {
                    // OKUMA yasagi tum erisimi; seviye yasagi o ve uzerini kapatir.
                    if (ySeviye >= seviye || "OKUMA".equalsIgnoreCase(y.getYetki())) return false;
                }
            } else if (ySeviye >= seviye) {
                izinVar = true;
            }
        }
        return izinVar;
    }

    private List<Long> klasorZinciri(Long sirketId, Long klasorId) {
        List<Long> zincir = new ArrayList<>();
        Long cur = klasorId;
        int guvenlik = 0;
        while (cur != null && guvenlik++ < 50) {
            ArsivKlasor k = klasorRepository.findByIdAndSirketId(cur, sirketId).orElse(null);
            if (k == null) break;
            zincir.add(k.getId());
            cur = k.getUstKlasorId();
        }
        return zincir;
    }

    private boolean klasorGorunurMu(Long sirketId, Kullanici k, ArsivKlasor klasor) {
        if (klasor == null) return true;
        if (arsivAdminMi(k)) return true;
        if (k.getId().equals(klasor.getOlusturanKullaniciId())) return true;
        if (Boolean.TRUE.equals(klasor.getHerkeseAcik())) return true;
        for (Long id : klasorZinciri(sirketId, klasor.getId())) {
            List<ArsivBelgeYetki> entries = yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, "KLASOR", id);
            if (!entries.isEmpty()) {
                // Zincirde en yakin klasor degerlendirmesi: yasak once, sonra izin.
                boolean yasak = false, izin = false;
                for (ArsivBelgeYetki y : entries) {
                    if (!aclEslesir(y, k)) continue;
                    if ("YASAK".equalsIgnoreCase(y.getEtki())) { yasak = true; break; }
                    if (YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= 1) izin = true;
                }
                if (yasak) return false;
                if (izin) return true;
            }
        }
        return false;
    }

    private boolean klasorYetkisiVar(Long sirketId, Kullanici k, Long klasorId, String gerekli) {
        if (arsivAdminMi(k)) return true;
        if (klasorId == null) return true;
        ArsivKlasor klasor = klasorRepository.findByIdAndSirketId(klasorId, sirketId).orElse(null);
        if (klasor == null) return false;
        if (k.getId().equals(klasor.getOlusturanKullaniciId())) return true;
        List<Long> zincir = klasorZinciri(sirketId, klasorId);
        for (Long id : zincir) {
            List<ArsivBelgeYetki> entries = yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, "KLASOR", id);
            if (entries.isEmpty()) continue;
            boolean yasak = entries.stream().anyMatch(y -> aclEslesir(y, k) && "YASAK".equalsIgnoreCase(y.getEtki())
                    && (YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1)
                    || "OKUMA".equalsIgnoreCase(y.getYetki())));
            if (yasak) return false;
            boolean izin = entries.stream().anyMatch(y -> aclEslesir(y, k) && !"YASAK".equalsIgnoreCase(y.getEtki())
                    && YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1));
            if (izin) return true;
        }
        return "OKUMA".equals(gerekli) && Boolean.TRUE.equals(klasor.getHerkeseAcik());
    }

    private boolean belgeYetkisiVar(Long sirketId, Kullanici k, Belge b, String gerekli) {
        if (arsivAdminMi(k)) return true;
        if (b == null) return false;
        if (k.getId().equals(b.getOlusturanKullaniciId()) || k.getId().equals(b.getSorumluKullaniciId())) {
            if (!"SILME".equals(gerekli)) return true;
        }
        List<ArsivBelgeYetki> docEntries = yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, "BELGE", b.getId());
        if (!docEntries.isEmpty()) {
            boolean yasak = docEntries.stream().anyMatch(y -> aclEslesir(y, k) && "YASAK".equalsIgnoreCase(y.getEtki())
                    && (YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1)
                    || "OKUMA".equalsIgnoreCase(y.getYetki())));
            if (yasak) return false;
            if (docEntries.stream().anyMatch(y -> aclEslesir(y, k) && !"YASAK".equalsIgnoreCase(y.getEtki())
                    && YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1))) return true;
        }
        Long klasorId = b.getKlasorId();
        if (klasorId != null) {
            List<Long> zincir = klasorZinciri(sirketId, klasorId);
            for (Long id : zincir) {
                List<ArsivBelgeYetki> entries = yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, "KLASOR", id);
                if (entries.isEmpty()) continue;
                boolean yasak = entries.stream().anyMatch(y -> aclEslesir(y, k) && "YASAK".equalsIgnoreCase(y.getEtki())
                        && (YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1)
                        || "OKUMA".equalsIgnoreCase(y.getYetki())));
                if (yasak) return false;
                if (entries.stream().anyMatch(y -> aclEslesir(y, k) && !"YASAK".equalsIgnoreCase(y.getEtki())
                        && YETKI_SEVIYE.getOrDefault(y.getYetki(), 1) >= YETKI_SEVIYE.getOrDefault(gerekli, 1))) return true;
            }
        }
        if ("OKUMA".equals(gerekli) && "NORMAL".equalsIgnoreCase(b.getGizlilik())) {
            if (klasorId == null) return true;
            ArsivKlasor klasor = klasorRepository.findByIdAndSirketId(klasorId, sirketId).orElse(null);
            if (klasor != null && Boolean.TRUE.equals(klasor.getHerkeseAcik())) return true;
        }
        return false;
    }

    private Belge gorunurBelgeGetir(Long sirketId, Kullanici k, Long belgeId, String gerekli) {
        Belge b = belgeRepository.findByIdAndSirketId(belgeId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge", belgeId));
        if (!belgeYetkisiVar(sirketId, k, b, gerekli)) {
            throw new BusinessException("Bu belgeye erişim yetkiniz yok");
        }
        return b;
    }

    // ==================================================================
    // Klasorler
    // ==================================================================

    @Transactional
    public ArsivKlasor genelKlasor(Long sirketId, Long kullaniciId) {
        ArsivKlasor genel = klasorRepository.findFirstBySirketIdAndSistemKlasoruTrueAndAd(sirketId, "Genel").orElse(null);
        if (genel == null) {
            genel = klasorRepository.save(ArsivKlasor.builder()
                    .sirketId(sirketId).ad("Genel").aciklama("Varsayılan şirket arşivi")
                    .sistemKlasoru(true).herkeseAcik(true).olusturanKullaniciId(kullaniciId).build());
        }
        return genel;
    }

    @Transactional
    public Map<String, Object> ben(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId()); m.put("username", k.getUsername());
        m.put("displayName", k.getDisplayName() != null ? k.getDisplayName() : k.getUsername());
        m.put("role", k.getRole()); m.put("departmanId", k.getDepartmanId());
        m.put("admin", adminMi(k));
        m.put("arsivAdmin", arsivAdminMi(k));
        m.put("yazmaYetkisi", yazmaYetkisiVar(k));
        m.put("onayYetkisi", adminMi(k) || yetkiVar(k, "ARSIV_APPROVE") || yetkiVar(k, "ARSIV_ADMIN"));
        return m;
    }

    @Transactional
    public List<Map<String, Object>> kullanicilar(Long sirketId, Long kullaniciId) {
        kullaniciGetir(sirketId, kullaniciId);
        Map<Long, String> deptAd = departmanRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(Departman::getId, Departman::getAd, (a, b) -> a));
        return kullaniciRepository.findBySirketId(sirketId).stream()
                .filter(x -> !Boolean.FALSE.equals(x.getActive()))
                .sorted(Comparator.comparing(x -> x.getDisplayName() != null ? x.getDisplayName() : x.getUsername(), String.CASE_INSENSITIVE_ORDER))
                .map(x -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", x.getId()); m.put("username", x.getUsername());
                    m.put("displayName", x.getDisplayName() != null ? x.getDisplayName() : x.getUsername());
                    m.put("role", x.getRole()); m.put("departmanId", x.getDepartmanId());
                    m.put("departman", x.getDepartmanId() != null ? deptAd.get(x.getDepartmanId()) : null);
                    return m;
                }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> departmanlar(Long sirketId, Long kullaniciId) {
        kullaniciGetir(sirketId, kullaniciId);
        return departmanRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .filter(d -> Boolean.TRUE.equals(d.getAktif()))
                .map(d -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", d.getId()); m.put("ad", d.getAd()); m.put("kod", d.getKod());
                    return m;
                }).toList();
    }

    @Transactional
    public List<Map<String, Object>> klasorAgaci(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        genelKlasor(sirketId, kullaniciId);
        legacySenkronize(sirketId);
        List<ArsivKlasor> tum = klasorRepository.findBySirketIdOrderByAdAsc(sirketId);
        Map<Long, Long> sayim = new HashMap<>();
        for (Belge b : belgeRepository.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(b.getArsivlendi()) || b.getKlasorId() == null) continue;
            if (!belgeYetkisiVar(sirketId, k, b, "OKUMA")) continue;
            sayim.merge(b.getKlasorId(), 1L, Long::sum);
        }
        return tum.stream().filter(x -> klasorGorunurMu(sirketId, k, x)).map(x -> klasorMap(sirketId, k, x, sayim.getOrDefault(x.getId(), 0L))).toList();
    }

    private Map<String, Object> klasorMap(Long sirketId, Kullanici k, ArsivKlasor x, long belgeSayisi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", x.getId()); m.put("ad", x.getAd()); m.put("ustKlasorId", x.getUstKlasorId());
        m.put("aciklama", x.getAciklama()); m.put("renk", x.getRenk());
        m.put("sistemKlasoru", x.getSistemKlasoru()); m.put("herkeseAcik", x.getHerkeseAcik());
        m.put("olusturanKullaniciId", x.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", x.getOlusturmaTarihi());
        m.put("belgeSayisi", belgeSayisi);
        boolean yonetim = arsivAdminMi(k) || k.getId().equals(x.getOlusturanKullaniciId())
                || klasorYetkisiVar(sirketId, k, x.getId(), "YONETIM");
        m.put("duzenleyebilir", yonetim);
        m.put("silebilir", yonetim && !Boolean.TRUE.equals(x.getSistemKlasoru()));
        m.put("yazabilir", yazmaYetkisiVar(k) || yonetim || klasorYetkisiVar(sirketId, k, x.getId(), "YAZMA")
                || (Boolean.TRUE.equals(x.getHerkeseAcik()) && !klassorYasakVar(sirketId, k, x.getId())));
        return m;
    }

    private boolean klassorYasakVar(Long sirketId, Kullanici k, Long klasorId) {
        return klasorZinciri(sirketId, klasorId).stream()
                .flatMap(id -> yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, "KLASOR", id).stream())
                .anyMatch(y -> aclEslesir(y, k) && "YASAK".equalsIgnoreCase(y.getEtki()) && "OKUMA".equalsIgnoreCase(y.getYetki()));
    }

    @Transactional
    public Map<String, Object> klasorKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body, Long mevcutId) {
        if (body == null) throw new BusinessException("Klasör bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        ArsivKlasor klasor;
        if (mevcutId != null) {
            klasor = klasorRepository.findByIdAndSirketId(mevcutId, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Klasor", mevcutId));
            boolean yonetim = arsivAdminMi(k) || k.getId().equals(klasor.getOlusturanKullaniciId())
                    || klasorYetkisiVar(sirketId, k, klasor.getId(), "YONETIM");
            if (!yonetim) throw new BusinessException("Bu klasörü düzenleme yetkiniz yok");
        } else {
            Long ustId = longVal(body, "ustKlasorId");
            if (ustId != null) {
                ArsivKlasor ust = klasorRepository.findByIdAndSirketId(ustId, sirketId)
                        .orElseThrow(() -> new ResourceNotFoundException("Ust klasor", ustId));
                if (!Boolean.TRUE.equals(ust.getHerkeseAcik()) && !klasorYetkisiVar(sirketId, k, ustId, "YAZMA")
                        && !k.getId().equals(ust.getOlusturanKullaniciId()) && !arsivAdminMi(k)) {
                    throw new BusinessException("Bu klasöre alt klasör ekleme yetkiniz yok");
                }
            }
            klasor = ArsivKlasor.builder().sirketId(sirketId).olusturanKullaniciId(kullaniciId).build();
        }
        String ad = body.get("ad") != null ? String.valueOf(body.get("ad")).trim() : klasor.getAd();
        if (ad == null || ad.isBlank()) throw new BusinessException("Klasör adı zorunludur");
        if (ad.length() > 150) ad = ad.substring(0, 150);
        Long ustId = body.get("ustKlasorId") != null ? longVal(body, "ustKlasorId") : klasor.getUstKlasorId();
        if (mevcutId != null && body.get("ustKlasorId") != null && !Objects.equals(ustId, klasor.getUstKlasorId())) {
            if (arsivAdminMi(k) || k.getId().equals(klasor.getOlusturanKullaniciId())) {
                if (ustId != null && !klasorRepository.findByIdAndSirketId(ustId, sirketId).isPresent()) {
                    throw new BusinessException("Üst klasör bulunamadı");
                }
                if (ustId != null && klasorZinciri(sirketId, ustId).contains(klasor.getId())) {
                    throw new BusinessException("Klasör kendi alt klasörüne taşınamaz");
                }
                klasor.setUstKlasorId(ustId);
            }
        }
        if (klasor.getId() != null && Objects.equals(klasor.getUstKlasorId(), klasor.getId())) {
            throw new BusinessException("Klasör kendi üst klasörü olamaz");
        }
        final Long mevcutKlasorId = klasor.getId();
        final Long ustKlasorId = klasor.getUstKlasorId();
        final String yeniKlasorAd = ad;
        boolean ayniVar = klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .anyMatch(x -> !Objects.equals(x.getId(), mevcutKlasorId)
                        && Objects.equals(x.getUstKlasorId(), ustKlasorId)
                        && x.getAd().equalsIgnoreCase(yeniKlasorAd));
        if (ayniVar) throw new BusinessException("Aynı seviyede bu adla bir klasör zaten var: " + ad);
        klasor.setAd(ad);
        if (body.get("aciklama") != null) klasor.setAciklama(limit(String.valueOf(body.get("aciklama")), 500));
        if (body.get("renk") != null) klasor.setRenk(limit(String.valueOf(body.get("renk")), 20));
        if (body.get("herkeseAcik") != null) {
            boolean yeni = boolVal(body.get("herkeseAcik"));
            if (yeni && !arsivAdminMi(k)) {
                // Genel gorunurluk yalniz yonetici karariyla; kullanici kendi klasorunu ozel tutar.
                if (!Boolean.TRUE.equals(klasor.getHerkeseAcik())) yeni = false;
            }
            if (Boolean.TRUE.equals(klasor.getSistemKlasoru()) && !yeni) {
                throw new BusinessException("Genel klasörü herkese açık kalmalıdır");
            }
            klasor.setHerkeseAcik(yeni);
        }
        if (klasor.getHerkeseAcik() == null) klasor.setHerkeseAcik(false);
        if (klasor.getSistemKlasoru() == null) klasor.setSistemKlasoru(false);
        klasor.setGuncellemeTarihi(LocalDateTime.now());
        ArsivKlasor kaydedilen = klasorRepository.save(klasor);
        final Long kaydedilenId = kaydedilen.getId();
        return klasorMap(sirketId, k, kaydedilen, belgeRepository.findBySirketId(sirketId).stream()
                .filter(b -> kaydedilenId.equals(b.getKlasorId()) && !Boolean.TRUE.equals(b.getArsivlendi())).count());
    }

    @Transactional
    public void klasorSil(Long sirketId, Long kullaniciId, Long id) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        ArsivKlasor klasor = klasorRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Klasor", id));
        if (Boolean.TRUE.equals(klasor.getSistemKlasoru())) throw new BusinessException("Sistem klasörü silinemez");
        boolean yonetim = arsivAdminMi(k) || k.getId().equals(klasor.getOlusturanKullaniciId())
                || klasorYetkisiVar(sirketId, k, id, "YONETIM");
        if (!yonetim) throw new BusinessException("Bu klasörü silme yetkiniz yok");
        if (klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream().anyMatch(x -> id.equals(x.getUstKlasorId()))) {
            throw new BusinessException("Alt klasörleri olan klasör silinemez");
        }
        long belgeVar = belgeRepository.findBySirketId(sirketId).stream()
                .filter(b -> id.equals(b.getKlasorId()) && !Boolean.TRUE.equals(b.getArsivlendi())).count();
        if (belgeVar > 0) throw new BusinessException("Klasördeki belgeler taşınmadan klasör silinemez (" + belgeVar + " belge)");
        yetkiRepository.deleteBySirketIdAndHedefTurAndHedefId(sirketId, "KLASOR", id);
        klasorRepository.delete(klasor);
    }

    // ==================================================================
    // Etiketler
    // ==================================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> etiketler(Long sirketId, Long kullaniciId) {
        kullaniciGetir(sirketId, kullaniciId);
        return etiketRepository.findBySirketIdOrderByAdAsc(sirketId).stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId()); m.put("ad", e.getAd()); m.put("renk", e.getRenk());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> etiketKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        kullaniciGetir(sirketId, kullaniciId);
        if (body == null) throw new BusinessException("Etiket bilgisi zorunludur");
        Long id = longVal(body, "id");
        String ad = body.get("ad") != null ? String.valueOf(body.get("ad")).trim() : "";
        if (ad.isBlank()) throw new BusinessException("Etiket adı zorunludur");
        if (ad.length() > 80) ad = ad.substring(0, 80);
        ArsivEtiket etiket;
        final Long mevcutId = id;
        if (id != null) {
            etiket = etiketRepository.findByIdAndSirketId(id, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Etiket", id));
        } else {
            etiket = etiketRepository.findBySirketIdAndAdIgnoreCase(sirketId, ad).orElse(null);
            if (etiket != null) return etiketMap(etiket);
            etiket = ArsivEtiket.builder().sirketId(sirketId).build();
        }
        final String etiketAdi = ad;
        boolean ayni = etiketRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .anyMatch(e -> !Objects.equals(e.getId(), mevcutId) && e.getAd().equalsIgnoreCase(etiketAdi));
        if (ayni) throw new BusinessException("Bu etiket zaten var: " + ad);
        etiket.setAd(ad);
        if (body.get("renk") != null) etiket.setRenk(limit(String.valueOf(body.get("renk")), 20));
        etiket = etiketRepository.save(etiket);
        return etiketMap(etiket);
    }

    @Transactional
    public void etiketSil(Long sirketId, Long kullaniciId, Long id) {
        kullaniciGetir(sirketId, kullaniciId);
        ArsivEtiket e = etiketRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Etiket", id));
        for (ArsivBelgeEtiket be : belgeEtiketRepository.findAll()) {
            if (id.equals(be.getEtiketId())) belgeEtiketRepository.delete(be);
        }
        etiketRepository.delete(e);
    }

    private Map<String, Object> etiketMap(ArsivEtiket e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId()); m.put("ad", e.getAd()); m.put("renk", e.getRenk());
        return m;
    }

    // ==================================================================
    // Belge yukleme / surum / meta
    // ==================================================================

    public record DosyaCevap(byte[] icerik, String contentType, String dosyaAdi, boolean inline) {}

    private record YukleDosya(String orijinalAd, String uzanti, String mime, byte[] bytes, String sha256) {}

    private record EpostaMeta(String gonderen, String konu) {}

    @Transactional
    public Map<String, Object> belgeYukle(Long sirketId, Long kullaniciId, MultipartFile file,
                                          Map<String, String> params, Map<String, Object> body) {
        return belgeYukleIc(sirketId, kullaniciId, file, params, body, null);
    }

    /**
     * E-posta eki olarak gelen dosyayi arsive kaydeder. Normal yuklemeden farki
     * kaynak=EPOSTA ve gonderici/konu meta verisinin set edilmesidir; dosya
     * dogrulama, limit ve yetki akisi belgeYukle ile aynidir.
     */
    @Transactional
    public Map<String, Object> epostaEkiYukle(Long sirketId, Long kullaniciId, MultipartFile file,
                                              String gonderen, String konu, Long klasorId) {
        Map<String, String> p = new LinkedHashMap<>();
        if (klasorId != null) p.put("klasorId", String.valueOf(klasorId));
        p.put("tur", "DIGER");
        if (konu != null) p.put("aciklama", konu);
        Map<String, Object> body = new LinkedHashMap<>();
        if (konu != null) body.put("aciklama", konu);
        return belgeYukleIc(sirketId, kullaniciId, file, p, body,
                new EpostaMeta(gonderen, konu));
    }

    private Map<String, Object> belgeYukleIc(Long sirketId, Long kullaniciId, MultipartFile file,
                                             Map<String, String> params, Map<String, Object> body,
                                             EpostaMeta epostaMeta) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        YukleDosya yd = dosyayiHazirla(file);
        Map<String, Object> b = body != null ? body : new LinkedHashMap<>();
        if (params != null) {
            for (Map.Entry<String, String> e : params.entrySet()) {
                if (e.getValue() != null && !b.containsKey(e.getKey())) b.put(e.getKey(), e.getValue());
            }
        }
        Long klasorIdSecim = longVal(b, "klasorId");
        if (klasorIdSecim == null) klasorIdSecim = genelKlasor(sirketId, kullaniciId).getId();
        final Long klasorId = klasorIdSecim;
        ArsivKlasor klasor = klasorRepository.findByIdAndSirketId(klasorId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Klasor", klasorId));
        boolean genel = Boolean.TRUE.equals(klasor.getSistemKlasoru()) && Boolean.TRUE.equals(klasor.getHerkeseAcik());
        if (!genel && !klasorYetkisiVar(sirketId, k, klasorId, "YAZMA")
                && !k.getId().equals(klasor.getOlusturanKullaniciId())) {
            throw new BusinessException("Bu klasöre belge yükleme yetkiniz yok");
        }
        String tur = bodyStr(b, "tur", "DIGER").toUpperCase(Locale.ROOT);
        if (!TURLER.contains(tur)) throw new BusinessException("Geçersiz belge türü: " + tur);
        String gizlilik = bodyStr(b, "gizlilik", "NORMAL").toUpperCase(Locale.ROOT);
        if (!GIZLILIKLER.contains(gizlilik)) throw new BusinessException("Geçersiz gizlilik seviyesi");
        if (!"NORMAL".equals(gizlilik) && !yazmaYetkisiVar(k) && !arsivAdminMi(k) && !k.getId().equals(klasor.getOlusturanKullaniciId())) {
            // Normal kullanici gizli belge yukleyebilir; gorunurlugu sahibi + acik izinle sinirli kalir.
        }
        String depolamaKlasoru = "belgeler/s" + sirketId;
        String depolamaAdi = UUID.randomUUID().toString().replace("-", "") + yd.uzanti();
        dosyaDepolamaService.kaydetBytes(depolamaKlasoru, depolamaAdi, yd.bytes(), yd.mime());

        Belge belge = Belge.builder()
                .sirketId(sirketId)
                .entityAdi("ARSIV").entityId(0L)
                .dosyaAdi(yd.orijinalAd())
                .url("")
                .tur(tur).durum("AKTIF").klasorId(klasorId)
                .aciklama(bodyStr(b, "aciklama", null))
                .dahiliNot(bodyStr(b, "dahiliNot", null))
                .kaynak(epostaMeta != null ? "EPOSTA" : "MANUEL")
                .epostaGonderen(epostaMeta != null ? limit(epostaMeta.gonderen(), 255) : null)
                .epostaKonu(epostaMeta != null ? limit(epostaMeta.konu(), 500) : null)
                .mimeTipi(yd.mime()).boyut((long) yd.bytes().length).sha256(yd.sha256())
                .onayGerekli(boolVal(b.get("onayGerekli")) != null && boolVal(b.get("onayGerekli")))
                .onayDurumu("YOK").gizlilik(gizlilik)
                .sonKullanmaTarihi(dateVal(b, "sonKullanmaTarihi"))
                .sozlesmeBaslangic(dateVal(b, "sozlesmeBaslangic"))
                .sozlesmeBitis(dateVal(b, "sozlesmeBitis"))
                .hatirlatmaGunleri(bodyStr(b, "hatirlatmaGunleri", "30,15,7,1"))
                .hatirlatmaAktif(boolVal(b.get("hatirlatmaAktif")) == null || boolVal(b.get("hatirlatmaAktif")))
                .sorumluKullaniciId(longVal(b, "sorumluKullaniciId"))
                .sorumluDepartmanId(longVal(b, "sorumluDepartmanId"))
                .olusturanKullaniciId(kullaniciId)
                .guncelleyenKullaniciId(kullaniciId)
                .arsivlendi(false)
                .build();
        if (belge.getSorumluKullaniciId() != null) hedefKullanici(sirketId, belge.getSorumluKullaniciId());
        belge = belgeRepository.save(belge);
        belge.setArsivNo("ARS-" + LocalDate.now().getYear() + "-" + String.format("%06d", belge.getId()));
        belge.setUrl("/api/arsiv/belgeler/" + belge.getId() + "/onizleme");
        ArsivBelgeSurum surum = surumRepository.save(ArsivBelgeSurum.builder()
                .sirketId(sirketId).belgeId(belge.getId()).surumNo(1)
                .orijinalAd(yd.orijinalAd()).depolamaKlasoru(depolamaKlasoru).depolamaAdi(depolamaAdi)
                .mimeTipi(yd.mime()).boyut((long) yd.bytes().length).sha256(yd.sha256())
                .degisiklikNotu(bodyStr(b, "degisiklikNotu", "İlk sürüm"))
                .yukleyenKullaniciId(kullaniciId).aktif(true).onayDurumu("YOK").build());
        belge.setGuncelSurumId(surum.getId());
        belgeRepository.save(belge);
        // Etiketler
        etiketAta(sirketId, belge.getId(), b.get("etiketIdleri"));
        // Manuel baglantilar
        List<Map<String, Object>> baglantilar = mapList(b.get("baglantilar"));
        for (Map<String, Object> bb : baglantilar) {
            b(String.valueOf(bb.get("varlikTuru")), longVal(bb, "varlikId"));
            ekleBaglantiIc(sirketId, kullaniciId, belge, stringVal(bb.get("varlikTuru")), longVal(bb, "varlikId"), "MANUEL", 100, "ONAYLANDI");
        }
        // Metin cikarimi + otomatik iliskilendirme onerileri
        metinCikarVeOneriler(sirketId, kullaniciId, belge, surum, yd.bytes(), yd.orijinalAd());
        return belgeDetay(sirketId, kullaniciId, belge.getId());
    }

    private YukleDosya dosyayiHazirla(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException("Dosya boş olamaz");
        if (file.getSize() > MAKS_BOYUT) throw new BusinessException("Dosya boyutu en fazla 50 MB olabilir");
        String orijinal = file.getOriginalFilename() != null ? file.getOriginalFilename() : "dosya";
        orijinal = orijinal.replace("\\", "/");
        if (orijinal.contains("/")) orijinal = orijinal.substring(orijinal.lastIndexOf('/') + 1);
        orijinal = orijinal.trim();
        if (orijinal.length() > 255) orijinal = orijinal.substring(orijinal.length() - 255);
        if (orijinal.isBlank()) orijinal = "dosya";
        String uzanti = orijinal.contains(".") ? orijinal.substring(orijinal.lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
        if (!IZINLI_UZANTILAR.contains(uzanti)) {
            throw new BusinessException("Geçersiz dosya tipi. İzin verilenler: PDF, Office, resim, metin, ZIP");
        }
        byte[] bytes;
        try { bytes = file.getBytes(); } catch (IOException e) { throw new BusinessException("Dosya okunamadı"); }
        if (!icerikImzasiGecerliMi(bytes, uzanti)) {
            throw new BusinessException("Dosya içeriği uzantısıyla uyumlu değil");
        }
        return new YukleDosya(orijinal, uzanti, mimeFromUzanti(uzanti), bytes, sha256Hex(bytes));
    }

    private boolean icerikImzasiGecerliMi(byte[] b, String uzanti) {
        return switch (uzanti) {
            case ".pdf" -> baslar(b, 0x25, 0x50, 0x44, 0x46);
            case ".png" -> baslar(b, 0x89, 0x50, 0x4E, 0x47);
            case ".jpg", ".jpeg" -> baslar(b, 0xFF, 0xD8, 0xFF);
            case ".gif" -> baslar(b, 0x47, 0x49, 0x46, 0x38);
            case ".bmp" -> baslar(b, 0x42, 0x4D);
            case ".webp" -> b.length >= 12 && baslar(b, 0x52, 0x49, 0x46, 0x46)
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            case ".zip", ".docx", ".xlsx", ".pptx" -> baslar(b, 0x50, 0x4B, 0x03, 0x04)
                    || baslar(b, 0x50, 0x4B, 0x05, 0x06);
            case ".doc", ".xls", ".ppt" -> baslar(b, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
            case ".rtf" -> baslar(b, 0x7B, 0x5C, 0x72, 0x74, 0x66);
            default -> !nulBaytiVarMi(b);
        };
    }

    private boolean baslar(byte[] veri, int... imza) {
        if (veri == null || veri.length < imza.length) return false;
        for (int i = 0; i < imza.length; i++) if ((veri[i] & 0xFF) != imza[i]) return false;
        return true;
    }

    private boolean nulBaytiVarMi(byte[] veri) {
        if (veri == null) return true;
        for (byte b : veri) if (b == 0) return true;
        return false;
    }

    private String mimeFromUzanti(String uzanti) {
        return switch (uzanti) {
            case ".pdf" -> "application/pdf";
            case ".png" -> "image/png";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".gif" -> "image/gif";
            case ".webp" -> "image/webp";
            case ".bmp" -> "image/bmp";
            case ".txt" -> "text/plain";
            case ".csv" -> "text/csv";
            case ".rtf" -> "application/rtf";
            case ".doc" -> "application/msword";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".xls" -> "application/vnd.ms-excel";
            case ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case ".ppt" -> "application/vnd.ms-powerpoint";
            case ".pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case ".zip" -> "application/zip";
            default -> "application/octet-stream";
        };
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(bytes);
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte x : hash) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("Dosya özeti hesaplanamadı");
        }
    }

    private String norm(String s) {
        if (s == null) return "";
        return s.toLowerCase(new Locale("tr", "TR"))
                .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g')
                .replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
                .replaceAll("\\s+", " ").trim();
    }

    private void metinCikarVeOneriler(Long sirketId, Long kullaniciId, Belge belge, ArsivBelgeSurum surum,
                                       byte[] bytes, String orijinalAd) {
        String text = "";
        String pdfDurum = "YOK";
        if (bytes != null && bytes.length >= 4 && (bytes[0] & 0xFF) == 0x25 && (bytes[1] & 0xFF) == 0x50) {
            pdfDurum = "HATA";
            try (PDDocument doc = Loader.loadPDF(bytes)) {
                String extracted = new PDFTextStripper().getText(doc);
                if (extracted != null && !extracted.isBlank()) {
                    text = extracted.length() > 200_000 ? extracted.substring(0, 200_000) : extracted;
                    pdfDurum = "OK";
                } else {
                    pdfDurum = "BOS";
                }
            } catch (Throwable e) {
                log.warn("PDF metni çıkarılamadı (belge={}): {}", belge.getId(), e.getMessage());
                pdfDurum = "HATA";
            }
        }
        if (!"YOK".equals(pdfDurum)) {
            metinRepository.save(ArsivBelgeMetin.builder()
                    .sirketId(sirketId).belgeId(belge.getId()).surumId(surum.getId())
                    .icerik(text.isEmpty() ? null : text).aramaNorm(text.isEmpty() ? null : norm(text))
                    .durum(pdfDurum).build());
        }
        otomatikOneriler(sirketId, kullaniciId, belge, orijinalAd, text);
    }

    private void otomatikOneriler(Long sirketId, Long kullaniciId, Belge belge, String dosyaAdi, String metin) {
        String arama = norm((dosyaAdi != null ? dosyaAdi : "") + " " + (metin != null ? metin : ""));
        if (arama.isBlank()) return;
        Set<String> mevcut = new HashSet<>();
        for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndBelgeIdOrderByIdAsc(sirketId, belge.getId())) {
            mevcut.add(bl.getVarlikTuru() + ":" + bl.getVarlikId());
        }
        List<ArsivBelgeBaglanti> eklenecek = new ArrayList<>();
        Set<String> eklenen = new HashSet<>();
        // Fatura numaralari
        try {
            for (Fatura f : faturaRepository.findBySirketIdOrderByTarihDesc(sirketId)) {
                if (f.getFaturaNumarasi() == null || f.getFaturaNumarasi().isBlank()) continue;
                String no = norm(f.getFaturaNumarasi());
                if (no.length() >= 4 && arama.contains(no)) {
                    oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "FATURA", f.getId(), 95, "Fatura numarası eşleşmesi");
                    if (f.getCariHesap() != null && f.getCariHesap().getId() != null) {
                        oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "CARI_HESAP", f.getCariHesap().getId(), 85, "Fatura müşterisi");
                    }
                }
            }
        } catch (Exception e) { log.warn("Fatura önerileri üretilemedi: {}", e.getMessage()); }
        // Teklif / siparis / irsaliye numaralari
        try {
            for (Teklif t : teklifRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 1000)).getContent()) {
                if (t.getTeklifNo() == null) continue;
                String no = norm(t.getTeklifNo());
                if (no.length() >= 4 && arama.contains(no)) {
                    oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "TEKLIF", t.getId(), 95, "Teklif numarası eşleşmesi");
                    if (t.getCariHesapId() != null) oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "CARI_HESAP", t.getCariHesapId(), 80, "Teklif müşterisi");
                }
            }
        } catch (Exception e) { log.warn("Teklif önerileri üretilemedi: {}", e.getMessage()); }
        try {
            for (Siparis s : siparisRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 1000)).getContent()) {
                if (s.getSiparisNo() == null) continue;
                String no = norm(s.getSiparisNo());
                if (no.length() >= 4 && arama.contains(no)) {
                    oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "SIPARIS", s.getId(), 95, "Sipariş numarası eşleşmesi");
                    if (s.getCariHesapId() != null) oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "CARI_HESAP", s.getCariHesapId(), 80, "Sipariş müşterisi");
                }
            }
        } catch (Exception e) { log.warn("Sipariş önerileri üretilemedi: {}", e.getMessage()); }
        try {
            for (Irsaliye i : irsaliyeRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 1000)).getContent()) {
                if (i.getIrsaliyeNo() == null) continue;
                String no = norm(i.getIrsaliyeNo());
                if (no.length() >= 4 && arama.contains(no)) {
                    oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "IRSALIYE", i.getId(), 95, "İrsaliye numarası eşleşmesi");
                    if (i.getCariHesapId() != null) oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "CARI_HESAP", i.getCariHesapId(), 80, "İrsaliye müşterisi");
                }
            }
        } catch (Exception e) { log.warn("İrsaliye önerileri üretilemedi: {}", e.getMessage()); }
        // Cari hesap ad / vergi no / IBAN
        try {
            for (CariHesap c : cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId)) {
                int skor = 0; String neden = null;
                String ad = norm(c.getAd());
                if (ad.length() >= 4 && arama.contains(ad)) { skor = Math.max(skor, 70); neden = "Müşteri adı eşleşmesi"; }
                if (c.getVergiNumarasi() != null && c.getVergiNumarasi().replaceAll("\\s+", "").length() >= 6
                        && arama.replaceAll("\\s+", "").contains(c.getVergiNumarasi().replaceAll("\\s+", ""))) { skor = Math.max(skor, 95); neden = "Vergi numarası eşleşmesi"; }
                if (c.getIban() != null && c.getIban().replaceAll("\\s+", "").length() >= 10
                        && arama.replaceAll("\\s+", "").contains(c.getIban().replaceAll("\\s+", "").toLowerCase(Locale.ROOT))) { skor = Math.max(skor, 95); neden = "IBAN eşleşmesi"; }
                if (skor > 0) oneriEkle(eklenecek, eklenen, mevcut, sirketId, kullaniciId, belge.getId(), "CARI_HESAP", c.getId(), skor, neden);
            }
        } catch (Exception e) { log.warn("Cari önerileri üretilemedi: {}", e.getMessage()); }
        if (!eklenecek.isEmpty()) baglantiRepository.saveAll(eklenecek);
    }

    private void oneriEkle(List<ArsivBelgeBaglanti> liste, Set<String> eklenen, Set<String> mevcut,
                           Long sirketId, Long kullaniciId, Long belgeId, String tur, Long varlikId,
                           int skor, String aciklama) {
        if (varlikId == null) return;
        String key = tur + ":" + varlikId;
        if (mevcut.contains(key) || !eklenen.add(key)) return;
        liste.add(ArsivBelgeBaglanti.builder()
                .sirketId(sirketId).belgeId(belgeId).varlikTuru(tur).varlikId(varlikId)
                .kaynak("OTOMATIK").guvenSkoru(skor).durum("ONERI")
                .aciklama(limit(aciklama, 300)).olusturanKullaniciId(kullaniciId).build());
    }

    private void b(String varlikTuru, Long id) {
        if (id == null) throw new BusinessException("Bağlantı kaydı zorunludur");
        if (varlikTuru == null || varlikTuru.isBlank()) throw new BusinessException("Bağlantı türü zorunludur");
    }

    private void ekleBaglantiIc(Long sirketId, Long kullaniciId, Belge belge, String varlikTuru,
                                Long varlikId, String kaynak, int skor, String durum) {
        String tur = varlikTuru == null ? "" : varlikTuru.trim().toUpperCase(Locale.ROOT);
        if (!VARLIK_TURLERI.contains(tur)) throw new BusinessException("Geçersiz bağlantı türü: " + varlikTuru);
        if (!varlikGecerliMi(sirketId, tur, varlikId)) {
            throw new BusinessException("Bağlanacak kayıt bulunamadı veya bu şirkete ait değil");
        }
        if (baglantiRepository.existsByBelgeIdAndVarlikTuruAndVarlikId(belge.getId(), tur, varlikId)) return;
        baglantiRepository.save(ArsivBelgeBaglanti.builder()
                .sirketId(sirketId).belgeId(belge.getId()).varlikTuru(tur).varlikId(varlikId)
                .kaynak(kaynak).guvenSkoru(skor).durum(durum)
                .olusturanKullaniciId(kullaniciId).build());
        // Legacy alanlari ilk manuel baglanti ile senkron tut (eski /api/belgeler/kayit uclari icin).
        if (belge.getEntityAdi() == null || "ARSIV".equalsIgnoreCase(belge.getEntityAdi())) {
            belge.setEntityAdi(legacyEntityAdi(tur));
            belge.setEntityId(varlikId);
            belgeRepository.save(belge);
        }
    }

    private String legacyEntityAdi(String tur) {
        return switch (tur) {
            case "FATURA" -> "Fatura";
            case "SIPARIS" -> "Siparis";
            case "CARI_HESAP" -> "CariHesap";
            case "STOK" -> "Stok";
            case "PERSONEL" -> "Personel";
            case "TEKLIF" -> "Teklif";
            case "IRSALIYE" -> "Irsaliye";
            default -> "ARSIV";
        };
    }

    private boolean varlikGecerliMi(Long sirketId, String tur, Long id) {
        if (id == null) return false;
        return switch (tur) {
            case "FATURA" -> faturaRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "TEKLIF" -> teklifRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "SIPARIS" -> siparisRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "IRSALIYE" -> irsaliyeRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "CARI_HESAP" -> cariHesapRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "STOK" -> stokRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "PERSONEL" -> personelRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "MASRAF" -> masrafRepository.findById(id).map(x -> sirketId.equals(x.getSirketId())).orElse(false);
            case "PROJE", "GOREV", "KASA_HAREKETI", "BANKA_HAREKETI" -> true;
            default -> false;
        };
    }

    @Transactional
    public Map<String, Object> belgeGuncelle(Long sirketId, Long kullaniciId, Long belgeId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Güncelleme bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        if (body.get("baslik") != null || body.get("dosyaAdi") != null) {
            String ad = body.get("dosyaAdi") != null ? String.valueOf(body.get("dosyaAdi")) : String.valueOf(body.get("baslik"));
            if (!ad.isBlank()) b.setDosyaAdi(limit(ad.trim(), 255));
        }
        if (body.get("aciklama") != null) b.setAciklama(limit(String.valueOf(body.get("aciklama")), 2000));
        if (body.get("dahiliNot") != null) {
            if (!dahiliNotGorebilir(sirketId, k, b)) throw new BusinessException("Dahili not düzenleme yetkiniz yok");
            b.setDahiliNot(limit(String.valueOf(body.get("dahiliNot")), 4000));
        }
        if (body.get("tur") != null) {
            String tur = String.valueOf(body.get("tur")).trim().toUpperCase(Locale.ROOT);
            if (!TURLER.contains(tur)) throw new BusinessException("Geçersiz belge türü");
            b.setTur(tur);
        }
        if (body.get("gizlilik") != null) {
            String g = String.valueOf(body.get("gizlilik")).trim().toUpperCase(Locale.ROOT);
            if (!GIZLILIKLER.contains(g)) throw new BusinessException("Geçersiz gizlilik seviyesi");
            b.setGizlilik(g);
        }
        if (body.get("klasorId") != null) {
            Long yeniKlasor = longVal(body, "klasorId");
            ArsivKlasor hedef = klasorRepository.findByIdAndSirketId(yeniKlasor, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Klasor", yeniKlasor));
            boolean hedefYetki = Boolean.TRUE.equals(hedef.getHerkeseAcik()) || klasorYetkisiVar(sirketId, k, yeniKlasor, "YAZMA")
                    || k.getId().equals(hedef.getOlusturanKullaniciId()) || arsivAdminMi(k);
            if (!hedefYetki) throw new BusinessException("Hedef klasöre taşıma yetkiniz yok");
            b.setKlasorId(yeniKlasor);
        }
        if (body.get("sonKullanmaTarihi") != null) b.setSonKullanmaTarihi(dateVal(body, "sonKullanmaTarihi"));
        if (body.get("sozlesmeBaslangic") != null) b.setSozlesmeBaslangic(dateVal(body, "sozlesmeBaslangic"));
        if (body.get("sozlesmeBitis") != null) b.setSozlesmeBitis(dateVal(body, "sozlesmeBitis"));
        if (body.get("hatirlatmaGunleri") != null) b.setHatirlatmaGunleri(limit(String.valueOf(body.get("hatirlatmaGunleri")), 60));
        if (body.get("hatirlatmaAktif") != null) b.setHatirlatmaAktif(boolVal(body.get("hatirlatmaAktif")));
        if (body.get("sorumluKullaniciId") != null) {
            Long sid = longVal(body, "sorumluKullaniciId");
            if (sid != null) hedefKullanici(sirketId, sid);
            b.setSorumluKullaniciId(sid);
        }
        if (body.get("sorumluDepartmanId") != null) b.setSorumluDepartmanId(longVal(body, "sorumluDepartmanId"));
        if (body.get("onayGerekli") != null) {
            boolean yeni = boolVal(body.get("onayGerekli"));
            b.setOnayGerekli(yeni);
            if (!yeni) b.setOnayDurumu("YOK");
        }
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        b = belgeRepository.save(b);
        if (body.get("etiketIdleri") != null) etiketAta(sirketId, b.getId(), body.get("etiketIdleri"));
        return belgeDetay(sirketId, kullaniciId, b.getId());
    }

    private boolean dahiliNotGorebilir(Long sirketId, Kullanici k, Belge b) {
        return arsivAdminMi(k) || k.getId().equals(b.getOlusturanKullaniciId())
                || yetkiVar(k, "ARSIV_SHARE")
                || belgeYetkisiVar(sirketId, k, b, "YONETIM");
    }

    private void etiketAta(Long sirketId, Long belgeId, Object etiketIdleri) {
        List<Long> ids = longList(etiketIdleri);
        belgeEtiketRepository.deleteByBelgeId(belgeId);
        belgeEtiketRepository.flush();
        for (Long id : new LinkedHashSet<>(ids)) {
            if (etiketRepository.findByIdAndSirketId(id, sirketId).isPresent()) {
                belgeEtiketRepository.save(ArsivBelgeEtiket.builder().belgeId(belgeId).etiketId(id).build());
            }
        }
    }

    // ==================================================================
    // Surumler
    // ==================================================================

    @Transactional
    public Map<String, Object> surumYukle(Long sirketId, Long kullaniciId, Long belgeId,
                                          MultipartFile file, String degisiklikNotu) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        if (Boolean.TRUE.equals(b.getArsivlendi())) throw new BusinessException("Arşivlenmiş belgeye yeni sürüm eklenemez; önce geri alın");
        YukleDosya yd = dosyayiHazirla(file);
        String depolamaKlasoru = "belgeler/s" + sirketId;
        String depolamaAdi = UUID.randomUUID().toString().replace("-", "") + yd.uzanti();
        dosyaDepolamaService.kaydetBytes(depolamaKlasoru, depolamaAdi, yd.bytes(), yd.mime());
        ArsivBelgeSurum son = surumRepository.findFirstBySirketIdAndBelgeIdOrderBySurumNoDesc(sirketId, belgeId).orElse(null);
        int yeniNo = (son != null && son.getSurumNo() != null ? son.getSurumNo() : 0) + 1;
        if (son != null) { son.setAktif(false); surumRepository.save(son); }
        // Bekleyen onaylar yeni surumle gecersiz olur.
        List<ArsivBelgeOnay> bekleyenler = onayRepository.findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(sirketId, belgeId);
        for (ArsivBelgeOnay o : bekleyenler) {
            if ("BEKLIYOR".equals(o.getDurum())) { o.setDurum("IPTAL"); o.setKararTarihi(LocalDateTime.now()); onayRepository.save(o); }
        }
        ArsivBelgeSurum surum = surumRepository.save(ArsivBelgeSurum.builder()
                .sirketId(sirketId).belgeId(belgeId).surumNo(yeniNo)
                .orijinalAd(yd.orijinalAd()).depolamaKlasoru(depolamaKlasoru).depolamaAdi(depolamaAdi)
                .mimeTipi(yd.mime()).boyut((long) yd.bytes().length).sha256(yd.sha256())
                .degisiklikNotu(limit(degisiklikNotu, 1000))
                .yukleyenKullaniciId(kullaniciId).aktif(true).onayDurumu("YOK").build());
        b.setGuncelSurumId(surum.getId());
        b.setDosyaAdi(yd.orijinalAd());
        b.setMimeTipi(yd.mime());
        b.setBoyut((long) yd.bytes().length);
        b.setSha256(yd.sha256());
        b.setOnayDurumu("YOK");
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        b.setUrl("/api/arsiv/belgeler/" + b.getId() + "/onizleme");
        belgeRepository.save(b);
        if (b.getKlasorId() != null) { /* klasor degismez */ }
        metinCikarVeOneriler(sirketId, kullaniciId, b, surum, yd.bytes(), yd.orijinalAd());
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    @Transactional
    public Map<String, Object> surumGeriYukle(Long sirketId, Long kullaniciId, Long belgeId, Long surumId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        ArsivBelgeSurum eski = surumRepository.findByIdAndSirketId(surumId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge surumu", surumId));
        if (!belgeId.equals(eski.getBelgeId())) throw new BusinessException("Sürüm bu belgeye ait değil");
        DosyaDepolamaService.DepolananDosya dosya = dosyaDepolamaService.getir(eski.getDepolamaKlasoru(), eski.getDepolamaAdi());
        if (dosya == null) throw new ResourceNotFoundException("Sürüm dosyası bulunamadı");
        String depolamaKlasoru = "belgeler/s" + sirketId;
        String uzanti = eski.getOrijinalAd() != null && eski.getOrijinalAd().contains(".")
                ? eski.getOrijinalAd().substring(eski.getOrijinalAd().lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
        String depolamaAdi = UUID.randomUUID().toString().replace("-", "") + uzanti;
        String sha = sha256Hex(dosya.icerik());
        dosyaDepolamaService.kaydetBytes(depolamaKlasoru, depolamaAdi, dosya.icerik(), eski.getMimeTipi() != null ? eski.getMimeTipi() : dosya.contentType());
        ArsivBelgeSurum son = surumRepository.findFirstBySirketIdAndBelgeIdOrderBySurumNoDesc(sirketId, belgeId).orElse(null);
        int yeniNo = (son != null && son.getSurumNo() != null ? son.getSurumNo() : 0) + 1;
        if (son != null) { son.setAktif(false); surumRepository.save(son); }
        ArsivBelgeSurum yeni = surumRepository.save(ArsivBelgeSurum.builder()
                .sirketId(sirketId).belgeId(belgeId).surumNo(yeniNo)
                .orijinalAd(eski.getOrijinalAd()).depolamaKlasoru(depolamaKlasoru).depolamaAdi(depolamaAdi)
                .mimeTipi(eski.getMimeTipi()).boyut((long) dosya.icerik().length).sha256(sha)
                .degisiklikNotu("v" + eski.getSurumNo() + " geri yüklendi").yukleyenKullaniciId(kullaniciId)
                .aktif(true).onayDurumu("YOK").build());
        b.setGuncelSurumId(yeni.getId());
        b.setDosyaAdi(eski.getOrijinalAd());
        b.setMimeTipi(eski.getMimeTipi());
        b.setBoyut((long) dosya.icerik().length);
        b.setSha256(sha);
        b.setOnayDurumu("YOK");
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        belgeRepository.save(b);
        metinCikarVeOneriler(sirketId, kullaniciId, b, yeni, dosya.icerik(), eski.getOrijinalAd());
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    // ==================================================================
    // Indirme / onizleme
    // ==================================================================

    @Transactional
    public DosyaCevap dosyaGetir(Long sirketId, Long kullaniciId, Long belgeId, Long surumId,
                                 String islem, boolean inline, String ip, String userAgent) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "OKUMA");
        ArsivBelgeSurum surum = surumId != null
                ? surumRepository.findByIdAndSirketId(surumId, sirketId).orElseThrow(() -> new ResourceNotFoundException("Surum", surumId))
                : surumRepository.findByIdAndSirketId(b.getGuncelSurumId() != null ? b.getGuncelSurumId() : -1L, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge surumu", belgeId));
        if (!belgeId.equals(surum.getBelgeId())) throw new BusinessException("Sürüm bu belgeye ait değil");
        var sonKontrol = butunlukRepository.findFirstBySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(sirketId, belgeId);
        if (sonKontrol.isPresent() && "HATA".equals(sonKontrol.get().getDurum())
                && Objects.equals(sonKontrol.get().getSurumId(), surum.getId())) {
            indirmeLogla(sirketId, b, surum, kullaniciId, islem, false, ip, userAgent);
            throw new BusinessException("Dosya bütünlük hatası nedeniyle indirilemez; arşiv yöneticisine başvurun");
        }
        DosyaDepolamaService.DepolananDosya dosya = dosyaDepolamaService.getir(surum.getDepolamaKlasoru(), surum.getDepolamaAdi());
        if (dosya == null) {
            indirmeLogla(sirketId, b, surum, kullaniciId, islem, false, ip, userAgent);
            throw new ResourceNotFoundException("Belge dosyası bulunamadı");
        }
        indirmeLogla(sirketId, b, surum, kullaniciId, islem, true, ip, userAgent);
        String mime = surum.getMimeTipi() != null ? surum.getMimeTipi() : (dosya.contentType() != null ? dosya.contentType() : "application/octet-stream");
        return new DosyaCevap(dosya.icerik(), mime, surum.getOrijinalAd(), inline);
    }

    private void indirmeLogla(Long sirketId, Belge b, ArsivBelgeSurum s, Long kullaniciId,
                              String islem, boolean basarili, String ip, String ua) {
        try {
            indirmeRepository.save(ArsivBelgeIndirme.builder()
                    .sirketId(sirketId).belgeId(b.getId()).surumId(s != null ? s.getId() : null)
                    .kullaniciId(kullaniciId).islem(islem).basarili(basarili)
                    .ip(limit(ip, 64)).userAgent(limit(ua, 300)).build());
        } catch (Exception e) { log.warn("İndirme kaydı yazılamadı: {}", e.getMessage()); }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> indirmeGecmisi(Long sirketId, Long kullaniciId, Long belgeId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "OKUMA");
        if (!dahiliNotGorebilir(sirketId, k, b)) throw new BusinessException("İndirme geçmişini görme yetkiniz yok");
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        return indirmeRepository.findTop50BySirketIdAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(sirketId, belgeId).stream().map(x -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", x.getId()); m.put("belgeId", x.getBelgeId()); m.put("surumId", x.getSurumId());
            m.put("kullaniciId", x.getKullaniciId());
            m.put("kullaniciAd", x.getKullaniciId() != null ? adlar.get(x.getKullaniciId()) : "Sistem");
            m.put("islem", x.getIslem()); m.put("basarili", x.getBasarili());
            m.put("ip", x.getIp()); m.put("userAgent", x.getUserAgent());
            m.put("olusturmaTarihi", x.getOlusturmaTarihi());
            return m;
        }).toList();
    }

    // ==================================================================
    // Listeleme / arama / detay
    // ==================================================================

    @Transactional
    public void legacySenkronize(Long sirketId) {
        List<Belge> eskiler = belgeRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId).stream()
                .filter(b -> b.getGuncelSurumId() == null).toList();
        if (eskiler.isEmpty()) return;
        ArsivKlasor genel = genelKlasor(sirketId, null);
        for (Belge b : eskiler) {
            if (b.getKlasorId() == null) b.setKlasorId(genel.getId());
            if (b.getArsivNo() == null) b.setArsivNo("ARS-" + LocalDate.now().getYear() + "-" + String.format("%06d", b.getId()));
            String depolamaAdi = b.getUrl() != null && b.getUrl().contains("/")
                    ? b.getUrl().substring(b.getUrl().lastIndexOf('/') + 1) : b.getUrl();
            if (depolamaAdi != null && !depolamaAdi.isBlank()) {
                ArsivBelgeSurum s = surumRepository.save(ArsivBelgeSurum.builder()
                        .sirketId(sirketId).belgeId(b.getId()).surumNo(1)
                        .orijinalAd(b.getDosyaAdi()).depolamaKlasoru("belgeler").depolamaAdi(depolamaAdi)
                        .mimeTipi(b.getMimeTipi()).boyut(b.getBoyut()).sha256(b.getSha256())
                        .yukleyenKullaniciId(b.getOlusturanKullaniciId()).aktif(true).onayDurumu("YOK")
                        .olusturmaTarihi(b.getOlusturmaTarihi()).build());
                b.setGuncelSurumId(s.getId());
            }
            if (b.getEntityAdi() != null && b.getEntityId() != null && b.getEntityId() > 0
                    && !"ARSIV".equalsIgnoreCase(b.getEntityAdi())) {
                String tur = legacyTur(b.getEntityAdi());
                if (tur != null && !baglantiRepository.existsByBelgeIdAndVarlikTuruAndVarlikId(b.getId(), tur, b.getEntityId())) {
                    baglantiRepository.save(ArsivBelgeBaglanti.builder()
                            .sirketId(sirketId).belgeId(b.getId()).varlikTuru(tur).varlikId(b.getEntityId())
                            .kaynak("MANUEL").guvenSkoru(100).durum("ONAYLANDI")
                            .olusturanKullaniciId(b.getOlusturanKullaniciId()).build());
                }
            }
            belgeRepository.save(b);
        }
    }

    private String legacyTur(String entityAdi) {
        if (entityAdi == null) return null;
        return switch (entityAdi.trim().toLowerCase(Locale.ROOT)) {
            case "fatura" -> "FATURA";
            case "siparis", "sipariş" -> "SIPARIS";
            case "carihesap", "cari_hesap", "cari hesap" -> "CARI_HESAP";
            case "stok" -> "STOK";
            case "personel" -> "PERSONEL";
            case "teklif" -> "TEKLIF";
            case "irsaliye" -> "IRSALIYE";
            default -> null;
        };
    }

    @Transactional
    public List<Map<String, Object>> belgeler(Long sirketId, Long kullaniciId, Map<String, Object> filtre) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        legacySenkronize(sirketId);
        genelKlasor(sirketId, kullaniciId);
        Map<String, Object> f = filtre != null ? filtre : Map.of();
        Long klasorId = longVal(f, "klasorId");
        Set<Long> klasorKapsam = null;
        if (klasorId != null) {
            boolean altDahil = boolVal(f.get("altKlasorlerDahil")) == null || boolVal(f.get("altKlasorlerDahil"));
            List<ArsivKlasor> tumKlasor = klasorRepository.findBySirketIdOrderByAdAsc(sirketId);
            klasorKapsam = new HashSet<>();
            Deque<Long> kuyruk = new ArrayDeque<>();
            kuyruk.add(klasorId);
            while (!kuyruk.isEmpty()) {
                Long cur = kuyruk.poll();
                if (!klasorKapsam.add(cur)) continue;
                if (altDahil) {
                    for (ArsivKlasor c : tumKlasor) if (cur.equals(c.getUstKlasorId())) kuyruk.add(c.getId());
                }
            }
        }
        String tur = bodyStr(f, "tur", null);
        Long etiketId = longVal(f, "etiketId");
        String q = bodyStr(f, "q", null);
        String qNorm = q != null ? norm(q) : null;
        Boolean arsivli = boolVal(f.get("arsivli"));
        if (arsivli == null) arsivli = false;
        LocalDate bas = dateVal(f, "baslangic"), bit = dateVal(f, "bitis");
        LocalDate sonBas = dateVal(f, "sonKullanmaBaslangic"), sonBit = dateVal(f, "sonKullanmaBitis");
        String onayDurumu = bodyStr(f, "onayDurumu", null);
        Long sorumlu = longVal(f, "sorumluKullaniciId");
        Set<Long> etiketliBelgeler = null;
        if (etiketId != null) {
            etiketliBelgeler = belgeEtiketRepository.findAll().stream().filter(x -> etiketId.equals(x.getEtiketId()))
                    .map(ArsivBelgeEtiket::getBelgeId).collect(Collectors.toSet());
        }
        Map<Long, List<ArsivBelgeEtiket>> beMap = belgeEtiketRepository.findAll().stream()
                .collect(Collectors.groupingBy(ArsivBelgeEtiket::getBelgeId));
        List<Belge> adaylar = belgeRepository.findBySirketId(sirketId);
        Map<Long, String> klasorAd = klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivKlasor::getId, ArsivKlasor::getAd, (a, b) -> a));
        Map<Long, String> etiketAd = etiketRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivEtiket::getId, ArsivEtiket::getAd, (a, b) -> a));
        Map<Long, String> kullaniciAd = kullaniciAdMap(sirketId);
        Long son = arsivAdminMi(k) ? longVal(f, "limit") : null;
        int limit = son != null ? (int) Math.max(1, Math.min(1000, son)) : 500;
        List<Belge> sonuc = new ArrayList<>();
        for (Belge b : adaylar) {
            if (!Objects.equals(Boolean.TRUE.equals(b.getArsivlendi()), arsivli)) continue;
            if (!belgeYetkisiVar(sirketId, k, b, "OKUMA")) continue;
            if (klasorKapsam != null && (b.getKlasorId() == null || !klasorKapsam.contains(b.getKlasorId()))) continue;
            if (tur != null && !tur.equalsIgnoreCase(b.getTur())) continue;
            if (onayDurumu != null && !onayDurumu.equalsIgnoreCase(b.getOnayDurumu())) continue;
            if (sorumlu != null && !sorumlu.equals(b.getSorumluKullaniciId())) continue;
            if (etiketliBelgeler != null && !etiketliBelgeler.contains(b.getId())) continue;
            if (bas != null && (b.getOlusturmaTarihi() == null || b.getOlusturmaTarihi().toLocalDate().isBefore(bas))) continue;
            if (bit != null && (b.getOlusturmaTarihi() == null || b.getOlusturmaTarihi().toLocalDate().isAfter(bit))) continue;
            LocalDate sk = etkinSonKullanma(b);
            if (sonBas != null && (sk == null || sk.isBefore(sonBas))) continue;
            if (sonBit != null && (sk == null || sk.isAfter(sonBit))) continue;
            if (qNorm != null && !qNorm.isBlank() && !belgeEslesir(b, qNorm, etiketAd, beMap.getOrDefault(b.getId(), List.of()))) continue;
            sonuc.add(b);
        }
        sonuc.sort(Comparator.comparing(Belge::getOlusturmaTarihi, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Belge::getId, Comparator.reverseOrder()));
        if (sonuc.size() > limit) sonuc = sonuc.subList(0, limit);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Belge b : sonuc) {
            out.add(belgeOzetMap(sirketId, k, b, klasorAd, etiketAd, beMap.getOrDefault(b.getId(), List.of()), kullaniciAd));
        }
        return out;
    }

    private LocalDate etkinSonKullanma(Belge b) {
        return b.getSonKullanmaTarihi() != null ? b.getSonKullanmaTarihi() : b.getSozlesmeBitis();
    }

    private boolean belgeEslesir(Belge b, String qNorm, Map<Long, String> etiketAd, List<ArsivBelgeEtiket> be) {
        StringBuilder sb = new StringBuilder();
        sb.append(norm(b.getDosyaAdi())).append(' ').append(norm(b.getArsivNo())).append(' ')
                .append(norm(b.getAciklama())).append(' ').append(norm(b.getTur()));
        if (b.getGuncelSurumId() != null) {
            metinRepository.findBySurumId(b.getGuncelSurumId()).ifPresent(m -> {
                if (m.getAramaNorm() != null) sb.append(' ').append(m.getAramaNorm());
            });
        }
        for (ArsivBelgeEtiket x : be) {
            String ad = etiketAd.get(x.getEtiketId());
            if (ad != null) sb.append(' ').append(norm(ad));
        }
        return sb.toString().contains(qNorm);
    }

    private Map<String, Object> belgeOzetMap(Long sirketId, Kullanici k, Belge b, Map<Long, String> klasorAd,
                                             Map<Long, String> etiketAd, List<ArsivBelgeEtiket> be, Map<Long, String> kullaniciAd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId()); m.put("arsivNo", b.getArsivNo()); m.put("dosyaAdi", b.getDosyaAdi());
        m.put("tur", b.getTur()); m.put("durum", b.getDurum()); m.put("mimeTipi", b.getMimeTipi());
        m.put("boyut", b.getBoyut()); m.put("klasorId", b.getKlasorId());
        m.put("klasorAd", b.getKlasorId() != null ? klasorAd.get(b.getKlasorId()) : null);
        m.put("aciklama", b.getAciklama());
        m.put("kaynak", b.getKaynak() != null ? b.getKaynak() : "MANUEL");
        m.put("epostaGonderen", b.getEpostaGonderen());
        m.put("epostaKonu", b.getEpostaKonu());
        m.put("gizlilik", b.getGizlilik());
        m.put("onayGerekli", b.getOnayGerekli()); m.put("onayDurumu", b.getOnayDurumu());
        m.put("sonKullanmaTarihi", etkinSonKullanma(b));
        m.put("sozlesmeBaslangic", b.getSozlesmeBaslangic()); m.put("sozlesmeBitis", b.getSozlesmeBitis());
        m.put("sorumluKullaniciId", b.getSorumluKullaniciId());
        m.put("sorumluAd", b.getSorumluKullaniciId() != null ? kullaniciAd.get(b.getSorumluKullaniciId()) : null);
        m.put("olusturanKullaniciId", b.getOlusturanKullaniciId());
        m.put("olusturanAd", b.getOlusturanKullaniciId() != null ? kullaniciAd.get(b.getOlusturanKullaniciId()) : null);
        m.put("olusturmaTarihi", b.getOlusturmaTarihi()); m.put("guncellemeTarihi", b.getGuncellemeTarihi());
        m.put("arsivlendi", b.getArsivlendi());
        m.put("surumSayisi", b.getId() != null ? surumRepository.countByBelgeId(b.getId()) : 0);
        List<Map<String, Object>> etiketler = be.stream().filter(x -> etiketAd.containsKey(x.getEtiketId())).map(x -> {
            Map<String, Object> em = new LinkedHashMap<>();
            em.put("id", x.getEtiketId()); em.put("ad", etiketAd.get(x.getEtiketId()));
            return em;
        }).toList();
        m.put("etiketler", etiketler);
        boolean gecikti = etkinSonKullanma(b) != null && etkinSonKullanma(b).isBefore(LocalDate.now())
                && !Boolean.TRUE.equals(b.getArsivlendi())
                && !List.of("TAMAMLANDI", "ARSIVLENDI").contains(String.valueOf(b.getDurum()));
        m.put("suresiDoldu", gecikti);
        long gun = etkinSonKullanma(b) != null ? java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), etkinSonKullanma(b)) : 0;
        m.put("kalanGun", etkinSonKullanma(b) != null ? gun : null);
        var sonKontrol = butunlukRepository.findFirstBySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(sirketId, b.getId());
        m.put("butunlukDurumu", sonKontrol.map(ArsivButunlukKontrol::getDurum).orElse(null));
        m.put("yazabilir", belgeYetkisiVar(sirketId, k, b, "YAZMA"));
        m.put("yonetebilir", dahiliNotGorebilir(sirketId, k, b));
        return m;
    }

    @Transactional
    public Map<String, Object> belgeDetay(Long sirketId, Long kullaniciId, Long belgeId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        legacySenkronize(sirketId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "OKUMA");
        Map<Long, String> klasorAd = klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivKlasor::getId, ArsivKlasor::getAd, (a, c) -> a));
        Map<Long, String> etiketAd = etiketRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivEtiket::getId, ArsivEtiket::getAd, (a, c) -> a));
        Map<Long, String> kullaniciAd = kullaniciAdMap(sirketId);
        List<ArsivBelgeEtiket> be = belgeEtiketRepository.findByBelgeId(belgeId);
        Map<String, Object> m = belgeOzetMap(sirketId, k, b, klasorAd, etiketAd, be, kullaniciAd);
        boolean gizliNot = dahiliNotGorebilir(sirketId, k, b);
        if (gizliNot) m.put("dahiliNot", b.getDahiliNot());
        m.put("sha256", b.getSha256());
        m.put("hatirlatmaGunleri", b.getHatirlatmaGunleri()); m.put("hatirlatmaAktif", b.getHatirlatmaAktif());
        m.put("sorumluDepartmanId", b.getSorumluDepartmanId());
        m.put("guncelSurumId", b.getGuncelSurumId());
        // Surumler
        List<Map<String, Object>> surumler = new ArrayList<>();
        for (ArsivBelgeSurum s : surumRepository.findBySirketIdAndBelgeIdOrderBySurumNoDesc(sirketId, belgeId)) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", s.getId()); sm.put("surumNo", s.getSurumNo()); sm.put("orijinalAd", s.getOrijinalAd());
            sm.put("mimeTipi", s.getMimeTipi()); sm.put("boyut", s.getBoyut()); sm.put("sha256", s.getSha256());
            sm.put("degisiklikNotu", s.getDegisiklikNotu());
            sm.put("yukleyenKullaniciId", s.getYukleyenKullaniciId());
            sm.put("yukleyenAd", s.getYukleyenKullaniciId() != null ? kullaniciAd.get(s.getYukleyenKullaniciId()) : null);
            sm.put("aktif", s.getAktif()); sm.put("onayDurumu", s.getOnayDurumu());
            sm.put("olusturmaTarihi", s.getOlusturmaTarihi());
            sm.put("guncel", Objects.equals(s.getId(), b.getGuncelSurumId()));
            surumler.add(sm);
        }
        m.put("surumler", surumler);
        // Etkili yetkiler
        Map<String, Object> yet = new LinkedHashMap<>();
        yet.put("okuma", true);
        yet.put("yazma", belgeYetkisiVar(sirketId, k, b, "YAZMA"));
        yet.put("onay", belgeYetkisiVar(sirketId, k, b, "ONAY") || adminMi(k));
        yet.put("yonetim", dahiliNotGorebilir(sirketId, k, b));
        yet.put("silme", adminMi(k) || (yazmaYetkisiVar(k) && k.getId().equals(b.getOlusturanKullaniciId())));
        m.put("yetkiler", yet);
        // Baglantilar
        List<Map<String, Object>> baglantilar = new ArrayList<>();
        for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndBelgeIdOrderByIdAsc(sirketId, belgeId)) {
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("id", bl.getId()); bm.put("varlikTuru", bl.getVarlikTuru()); bm.put("varlikId", bl.getVarlikId());
            bm.put("kaynak", bl.getKaynak()); bm.put("guvenSkoru", bl.getGuvenSkoru());
            bm.put("durum", bl.getDurum()); bm.put("aciklama", bl.getAciklama());
            bm.put("etiket", varlikEtiketi(sirketId, bl.getVarlikTuru(), bl.getVarlikId()));
            bm.put("url", varlikUrl(bl.getVarlikTuru(), bl.getVarlikId()));
            bm.put("olusturmaTarihi", bl.getOlusturmaTarihi());
            baglantilar.add(bm);
        }
        m.put("baglantilar", baglantilar);
        // Notlar
        List<Map<String, Object>> notlar = new ArrayList<>();
        for (ArsivBelgeNot n : notRepository.findBySirketIdAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(sirketId, belgeId)) {
            if (Boolean.TRUE.equals(n.getDahili()) && !gizliNot) continue;
            Map<String, Object> nm = new LinkedHashMap<>();
            nm.put("id", n.getId()); nm.put("kullaniciId", n.getKullaniciId());
            nm.put("kullaniciAd", kullaniciAd.get(n.getKullaniciId()));
            nm.put("icerik", n.getIcerik()); nm.put("dahili", n.getDahili());
            nm.put("olusturmaTarihi", n.getOlusturmaTarihi()); nm.put("guncellemeTarihi", n.getGuncellemeTarihi());
            notlar.add(nm);
        }
        m.put("notlar", notlar);
        // Onaylar
        List<Map<String, Object>> onaylar = new ArrayList<>();
        for (ArsivBelgeOnay o : onayRepository.findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(sirketId, belgeId)) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.getId()); om.put("surumId", o.getSurumId()); om.put("adimNo", o.getAdimNo());
            om.put("toplamAdim", o.getToplamAdim()); om.put("onaylayiciKullaniciId", o.getOnaylayiciKullaniciId());
            om.put("onaylayiciAd", kullaniciAd.get(o.getOnaylayiciKullaniciId()));
            om.put("durum", o.getDurum()); om.put("gerekce", o.getGerekce());
            om.put("talepEdenKullaniciId", o.getTalepEdenKullaniciId());
            om.put("talepTarihi", o.getTalepTarihi()); om.put("kararTarihi", o.getKararTarihi());
            onaylar.add(om);
        }
        m.put("onaylar", onaylar);
        // Son butunluk kontrolleri
        List<Map<String, Object>> kontroller = new ArrayList<>();
        for (ArsivButunlukKontrol bc : butunlukRepository.findTop20BySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(sirketId, belgeId)) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", bc.getId()); cm.put("surumId", bc.getSurumId());
            cm.put("beklenenSha256", bc.getBeklenenSha256()); cm.put("bulunanSha256", bc.getBulunanSha256());
            cm.put("durum", bc.getDurum()); cm.put("hataMesaji", bc.getHataMesaji());
            cm.put("kontrolTarihi", bc.getKontrolTarihi());
            kontroller.add(cm);
        }
        m.put("butunlukKontrolleri", kontroller);
        // OCR sonucu (varsa)
        m.put("ocr", ocrRepository.findBySirketIdAndBelgeId(sirketId, belgeId)
                .map(this::ocrMap).orElse(null));
        return m;
    }

    private Map<String, Object> ocrMap(ArsivBelgeOcr o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", o.getDurum());
        m.put("faturaNo", o.getFaturaNo());
        m.put("tarih", o.getTarih());
        m.put("cari", o.getCariAdi());
        m.put("genelToplam", o.getGenelToplam());
        List<Map<String, Object>> kalemler = new ArrayList<>();
        if (o.getKalemlerJson() != null && !o.getKalemlerJson().isBlank()) {
            try {
                var node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(o.getKalemlerJson());
                if (node != null && node.isArray()) {
                    for (var n : node) {
                        Map<String, Object> km = new LinkedHashMap<>();
                        km.put("ad", n.hasNonNull("ad") ? n.get("ad").asText() : null);
                        km.put("adet", n.hasNonNull("adet") ? n.get("adet").decimalValue() : null);
                        km.put("birimFiyat", n.hasNonNull("birimFiyat") ? n.get("birimFiyat").decimalValue() : null);
                        km.put("kdv", n.hasNonNull("kdv") ? n.get("kdv").decimalValue() : null);
                        kalemler.add(km);
                    }
                }
            } catch (Exception ignored) { }
        }
        m.put("kalemler", kalemler);
        m.put("hataMesaji", o.getHataMesaji());
        m.put("guncellemeTarihi", o.getGuncellemeTarihi());
        return m;
    }

    private String varlikEtiketi(Long sirketId, String tur, Long id) {
        if (id == null || tur == null) return "Kayıt #" + id;
        try {
            return switch (tur) {
                case "FATURA" -> faturaRepository.findById(id).map(x -> "Fatura " + x.getFaturaNumarasi())
                        .filter(x -> true).orElse("Fatura #" + id);
                case "TEKLIF" -> teklifRepository.findById(id).map(x -> "Teklif " + x.getTeklifNo()).orElse("Teklif #" + id);
                case "SIPARIS" -> siparisRepository.findById(id).map(x -> "Sipariş " + x.getSiparisNo()).orElse("Sipariş #" + id);
                case "IRSALIYE" -> irsaliyeRepository.findById(id).map(x -> "İrsaliye " + x.getIrsaliyeNo()).orElse("İrsaliye #" + id);
                case "CARI_HESAP" -> cariHesapRepository.findById(id).map(x -> "Cari: " + x.getAd()).orElse("Cari #" + id);
                case "STOK" -> stokRepository.findById(id).map(x -> "Stok #" + id).orElse("Stok #" + id);
                case "PERSONEL" -> personelRepository.findById(id).map(x -> "Personel #" + id).orElse("Personel #" + id);
                case "MASRAF" -> "Masraf #" + id;
                default -> tur + " #" + id;
            };
        } catch (Exception e) {
            return tur + " #" + id;
        }
    }

    private String varlikUrl(String tur, Long id) {
        if (id == null) return null;
        return switch (tur) {
            case "FATURA" -> "/faturalar/" + id;
            case "TEKLIF" -> "/teklifler?teklifId=" + id;
            case "SIPARIS" -> "/siparisler?siparisId=" + id;
            case "IRSALIYE" -> "/irsaliyeler?irsaliyeId=" + id;
            case "CARI_HESAP" -> "/cari-hesaplar?cariId=" + id;
            case "STOK" -> "/stoklar";
            case "PERSONEL" -> "/personel";
            case "GOREV" -> "/calisma?gorevId=" + id;
            case "MASRAF" -> "/masraflar";
            default -> null;
        };
    }

    // ==================================================================
    // Baglantilar
    // ==================================================================

    @Transactional
    public Map<String, Object> baglantiEkle(Long sirketId, Long kullaniciId, Long belgeId, String varlikTuru, Long varlikId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        ekleBaglantiIc(sirketId, kullaniciId, b, varlikTuru, varlikId, "MANUEL", 100, "ONAYLANDI");
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    @Transactional
    public Map<String, Object> baglantiKarar(Long sirketId, Long kullaniciId, Long belgeId, Long baglantiId, boolean onay) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        ArsivBelgeBaglanti bl = baglantiRepository.findByIdAndSirketId(baglantiId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Baglanti", baglantiId));
        if (!belgeId.equals(bl.getBelgeId())) throw new BusinessException("Bağlantı bu belgeye ait değil");
        bl.setDurum(onay ? "ONAYLANDI" : "REDDEDILDI");
        baglantiRepository.save(bl);
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    @Transactional
    public Map<String, Object> baglantiSil(Long sirketId, Long kullaniciId, Long belgeId, Long baglantiId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        ArsivBelgeBaglanti bl = baglantiRepository.findByIdAndSirketId(baglantiId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Baglanti", baglantiId));
        if (!belgeId.equals(bl.getBelgeId())) throw new BusinessException("Bağlantı bu belgeye ait değil");
        baglantiRepository.delete(bl);
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    // ==================================================================
    // Notlar
    // ==================================================================

    @Transactional
    public Map<String, Object> notEkle(Long sirketId, Long kullaniciId, Long belgeId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Not bilgisi zorunludur");
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        String icerik = body.get("icerik") != null ? String.valueOf(body.get("icerik")).trim() : "";
        if (icerik.isBlank()) throw new BusinessException("Not içeriği zorunludur");
        boolean dahili = boolVal(body.get("dahili")) != null && boolVal(body.get("dahili"));
        if (dahili && !dahiliNotGorebilir(sirketId, k, b)) throw new BusinessException("Dahili not ekleme yetkiniz yok");
        ArsivBelgeNot not = notRepository.save(ArsivBelgeNot.builder()
                .sirketId(sirketId).belgeId(belgeId).kullaniciId(kullaniciId)
                .icerik(limit(icerik, 4000)).dahili(dahili).build());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", not.getId()); m.put("icerik", not.getIcerik()); m.put("dahili", not.getDahili());
        m.put("kullaniciId", not.getKullaniciId()); m.put("olusturmaTarihi", not.getOlusturmaTarihi());
        return m;
    }

    @Transactional
    public Map<String, Object> notGuncelle(Long sirketId, Long kullaniciId, Long belgeId, Long notId, Map<String, Object> body) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        ArsivBelgeNot not = notRepository.findByIdAndSirketId(notId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Not", notId));
        if (!belgeId.equals(not.getBelgeId())) throw new BusinessException("Not bu belgeye ait değil");
        if (!adminMi(k) && !k.getId().equals(not.getKullaniciId())) throw new BusinessException("Yalnızca kendi notunuzu düzenleyebilirsiniz");
        String icerik = body != null && body.get("icerik") != null ? String.valueOf(body.get("icerik")).trim() : "";
        if (icerik.isBlank()) throw new BusinessException("Not içeriği zorunludur");
        not.setIcerik(limit(icerik, 4000));
        not.setGuncellemeTarihi(LocalDateTime.now());
        notRepository.save(not);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", not.getId()); m.put("icerik", not.getIcerik()); m.put("dahili", not.getDahili());
        m.put("guncellemeTarihi", not.getGuncellemeTarihi());
        return m;
    }

    @Transactional
    public void notSil(Long sirketId, Long kullaniciId, Long belgeId, Long notId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "OKUMA");
        ArsivBelgeNot not = notRepository.findByIdAndSirketId(notId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Not", notId));
        if (!belgeId.equals(not.getBelgeId())) throw new BusinessException("Not bu belgeye ait değil");
        if (!adminMi(k) && !k.getId().equals(not.getKullaniciId())) throw new BusinessException("Yalnızca kendi notunuzu silebilirsiniz");
        notRepository.delete(not);
    }

    // ==================================================================
    // Izinler
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> yetkileriGetir(Long sirketId, Long kullaniciId, String hedefTur, Long hedefId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        String tur = hedefTur == null ? "" : hedefTur.trim().toUpperCase(Locale.ROOT);
        yetkiYonetimKontrol(sirketId, k, tur, hedefId);
        List<ArsivBelgeYetki> entries = yetkiRepository.findBySirketIdAndHedefTurAndHedefId(sirketId, tur, hedefId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hedefTur", tur); m.put("hedefId", hedefId);
        m.put("yetkiler", entries.stream().map(y -> {
            Map<String, Object> em = new LinkedHashMap<>();
            em.put("id", y.getId()); em.put("ozneTur", y.getOzneTur());
            em.put("ozneId", y.getOzneId()); em.put("ozneRol", y.getOzneRol());
            em.put("ozneAd", "KULLANICI".equals(y.getOzneTur()) ? adlar.get(y.getOzneId()) : (y.getOzneRol() != null ? y.getOzneRol() : "Departman #" + y.getOzneId()));
            em.put("yetki", y.getYetki()); em.put("etki", y.getEtki());
            return em;
        }).toList());
        return m;
    }

    @Transactional
    public Map<String, Object> yetkiKaydet(Long sirketId, Long kullaniciId, String hedefTur, Long hedefId, List<Map<String, Object>> yetkiler) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        String tur = hedefTur == null ? "" : hedefTur.trim().toUpperCase(Locale.ROOT);
        if (!List.of("KLASOR", "BELGE").contains(tur)) throw new BusinessException("Geçersiz yetki hedefi");
        yetkiYonetimKontrol(sirketId, k, tur, hedefId);
        if (yetkiler == null) yetkiler = List.of();
        yetkiRepository.deleteBySirketIdAndHedefTurAndHedefId(sirketId, tur, hedefId);
        yetkiRepository.flush();
        for (Map<String, Object> y : yetkiler) {
            String ozneTur = bodyStr(y, "ozneTur", "").toUpperCase(Locale.ROOT);
            if (!List.of("KULLANICI", "ROL", "DEPARTMAN").contains(ozneTur)) throw new BusinessException("Geçersiz izin öznesi");
            Long ozneId = longVal(y, "ozneId");
            String ozneRol = bodyStr(y, "ozneRol", null);
            if ("KULLANICI".equals(ozneTur)) hedefKullanici(sirketId, ozneId);
            else if ("DEPARTMAN".equals(ozneTur) && ozneId != null) {
                departmanRepository.findByIdAndSirketId(ozneId, sirketId)
                        .orElseThrow(() -> new ResourceNotFoundException("Departman", ozneId));
            } else if ("ROL".equals(ozneTur)) {
                if (ozneRol == null || ozneRol.isBlank()) throw new BusinessException("Rol adı zorunludur");
                ozneRol = ozneRol.trim().toUpperCase(Locale.ROOT);
            }
            String yetki = bodyStr(y, "yetki", "OKUMA").toUpperCase(Locale.ROOT);
            if (!YETKILER.contains(yetki)) throw new BusinessException("Geçersiz yetki: " + yetki);
            String etki = bodyStr(y, "etki", "IZIN").toUpperCase(Locale.ROOT);
            if (!List.of("IZIN", "YASAK").contains(etki)) throw new BusinessException("Geçersiz etki: " + etki);
            yetkiRepository.save(ArsivBelgeYetki.builder()
                    .sirketId(sirketId).hedefTur(tur).hedefId(hedefId)
                    .ozneTur(ozneTur).ozneId(ozneId).ozneRol(ozneRol)
                    .yetki(yetki).etki(etki).olusturanKullaniciId(kullaniciId).build());
        }
        return yetkileriGetir(sirketId, kullaniciId, tur, hedefId);
    }

    private void yetkiYonetimKontrol(Long sirketId, Kullanici k, String hedefTur, Long hedefId) {
        if (arsivAdminMi(k)) return;
        if ("BELGE".equals(hedefTur)) {
            Belge b = belgeRepository.findByIdAndSirketId(hedefId, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Belge", hedefId));
            if (!dahiliNotGorebilir(sirketId, k, b)) throw new BusinessException("Bu belgenin izinlerini yönetme yetkiniz yok");
            return;
        }
        ArsivKlasor kl = klasorRepository.findByIdAndSirketId(hedefId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Klasor", hedefId));
        boolean yonetim = k.getId().equals(kl.getOlusturanKullaniciId()) || klasorYetkisiVar(sirketId, k, hedefId, "YONETIM");
        if (!yonetim) throw new BusinessException("Bu klasörün izinlerini yönetme yetkiniz yok");
    }

    // ==================================================================
    // Onay akisi (cok kademeli)
    // ==================================================================

    @Transactional
    public Map<String, Object> onayaGonder(Long sirketId, Long kullaniciId, Long belgeId, Map<String, Object> body) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "YAZMA");
        if (Boolean.TRUE.equals(b.getArsivlendi())) throw new BusinessException("Arşivlenmiş belge onaya gönderilemez");
        List<Long> onaylayicilar = body != null ? longList(body.get("onaylayicilar")) : List.of();
        if (onaylayicilar.isEmpty() && body != null && body.get("onaylayiciId") != null) onaylayicilar = List.of(longVal(body, "onaylayiciId"));
        if (onaylayicilar.isEmpty()) throw new BusinessException("En az bir onaylayıcı seçilmelidir");
        if (onaylayicilar.size() > 10) throw new BusinessException("En fazla 10 onay kademesi tanımlanabilir");
        if (b.getGuncelSurumId() == null) throw new BusinessException("Belgenin güncel sürümü bulunamadı");
        ArsivBelgeSurum surum = surumRepository.findByIdAndSirketId(b.getGuncelSurumId(), sirketId).orElse(null);
        Set<Long> kullanilan = new HashSet<>();
        for (Long uid : onaylayicilar) {
            if (uid == null) throw new BusinessException("Onaylayıcı kimliği geçersiz");
            if (!kullanilan.add(uid)) throw new BusinessException("Aynı onaylayıcı birden fazla kademede olamaz");
            Kullanici onaylayici = hedefKullanici(sirketId, uid);
            if (uid.equals(kullaniciId)) throw new BusinessException("Kendi belgenizi onaylayıcı olarak seçemezsiniz (maker-checker)");
            if (surum != null && uid.equals(surum.getYukleyenKullaniciId())) {
                throw new BusinessException("Belgeyi yükleyen kullanıcı onaylayıcı olamaz (maker-checker)");
            }
        }
        // Onceki bekleyen adimlari iptal et; karar gecmisini koru.
        for (ArsivBelgeOnay eski : onayRepository.findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(sirketId, belgeId)) {
            if ("BEKLIYOR".equals(eski.getDurum())) {
                eski.setDurum("IPTAL"); eski.setKararTarihi(LocalDateTime.now()); eski.setGerekce("Yeni onay talebi oluşturuldu");
                onayRepository.save(eski);
            }
        }
        int toplam = onaylayicilar.size();
        List<ArsivBelgeOnay> adimlar = new ArrayList<>();
        for (int i = 0; i < toplam; i++) {
            adimlar.add(onayRepository.save(ArsivBelgeOnay.builder()
                    .sirketId(sirketId).belgeId(belgeId).surumId(surum != null ? surum.getId() : null)
                    .adimNo(i + 1).toplamAdim(toplam).onaylayiciKullaniciId(onaylayicilar.get(i))
                    .durum("BEKLIYOR").talepEdenKullaniciId(kullaniciId).build()));
        }
        b.setOnayGerekli(true);
        b.setOnayDurumu("BEKLIYOR");
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        belgeRepository.save(b);
        if (surum != null) { surum.setOnayDurumu("BEKLIYOR"); surumRepository.save(surum); }
        Long ilkId = onaylayicilar.get(0);
        bildir(sirketId, ilkId, "ARSIV_ONAY", "Belge onayı bekliyor",
                b.getDosyaAdi() + " belgesi için 1/" + toplam + " kademe onayınız bekleniyor.");
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    @Transactional
    public Map<String, Object> onayla(Long sirketId, Long kullaniciId, Long onayId, String gerekce) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        ArsivBelgeOnay adim = onayRepository.findByIdAndSirketId(onayId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge onayi", onayId));
        if (!"BEKLIYOR".equals(adim.getDurum())) throw new BusinessException("Bu onay adımı zaten sonuçlanmış");
        if (!kullaniciId.equals(adim.getOnaylayiciKullaniciId())) throw new BusinessException("Bu onay adımı size atanmamış");
        if (k.getId().equals(adim.getTalepEdenKullaniciId())) throw new BusinessException("Kendi talebinizi onaylayamazsınız");
        Belge b = belgeRepository.findByIdAndSirketId(adim.getBelgeId(), sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge", adim.getBelgeId()));
        List<ArsivBelgeOnay> tum = onayRepository.findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(sirketId, b.getId());
        ArsivBelgeOnay siradaki = tum.stream().filter(x -> "BEKLIYOR".equals(x.getDurum()))
                .min(Comparator.comparing(ArsivBelgeOnay::getAdimNo)).orElse(null);
        if (siradaki == null || !Objects.equals(siradaki.getId(), adim.getId())) {
            throw new BusinessException("Sıradaki onay adımı siz değilsiniz");
        }
        adim.setDurum("ONAYLANDI");
        adim.setGerekce(limit(gerekce, 500));
        adim.setKararTarihi(LocalDateTime.now());
        onayRepository.save(adim);
        onayKarariKaydet(sirketId, b, "ONAY", gerekce, k, "BEKLIYOR", "ONAYLANDI");
        ArsivBelgeOnay sonraki = tum.stream().filter(x -> "BEKLIYOR".equals(x.getDurum())
                && !Objects.equals(x.getId(), adim.getId())).min(Comparator.comparing(ArsivBelgeOnay::getAdimNo)).orElse(null);
        if (sonraki != null) {
            bildir(sirketId, sonraki.getOnaylayiciKullaniciId(), "ARSIV_ONAY", "Belge onayı bekliyor",
                    b.getDosyaAdi() + " belgesi için " + sonraki.getAdimNo() + "/" + sonraki.getToplamAdim() + " kademe onayınız bekleniyor.");
        } else {
            b.setOnayDurumu("ONAYLANDI");
            b.setGuncelleyenKullaniciId(kullaniciId);
            b.setGuncellemeTarihi(LocalDateTime.now());
            belgeRepository.save(b);
            ArsivBelgeSurum surum = adim.getSurumId() != null ? surumRepository.findByIdAndSirketId(adim.getSurumId(), sirketId).orElse(null) : null;
            if (surum != null) { surum.setOnayDurumu("ONAYLANDI"); surumRepository.save(surum); }
            Set<Long> bilgi = new LinkedHashSet<>();
            if (b.getOlusturanKullaniciId() != null) bilgi.add(b.getOlusturanKullaniciId());
            if (b.getSorumluKullaniciId() != null) bilgi.add(b.getSorumluKullaniciId());
            for (Long uid : bilgi) if (!uid.equals(kullaniciId)) {
                bildir(sirketId, uid, "ARSIV_ONAY", "Belge onaylandı", b.getDosyaAdi() + " belgesi onaylandı.");
            }
        }
        return belgeDetay(sirketId, kullaniciId, b.getId());
    }

    @Transactional
    public Map<String, Object> reddet(Long sirketId, Long kullaniciId, Long onayId, String gerekce) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        ArsivBelgeOnay adim = onayRepository.findByIdAndSirketId(onayId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge onayi", onayId));
        if (!"BEKLIYOR".equals(adim.getDurum())) throw new BusinessException("Bu onay adımı zaten sonuçlanmış");
        if (!kullaniciId.equals(adim.getOnaylayiciKullaniciId())) throw new BusinessException("Bu onay adımı size atanmamış");
        if (gerekce == null || gerekce.isBlank()) throw new BusinessException("Red gerekçesi zorunludur");
        if (k.getId().equals(adim.getTalepEdenKullaniciId())) throw new BusinessException("Kendi talebinizi reddedemezsiniz");
        Belge b = belgeRepository.findByIdAndSirketId(adim.getBelgeId(), sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge", adim.getBelgeId()));
        List<ArsivBelgeOnay> tum = onayRepository.findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(sirketId, b.getId());
        ArsivBelgeOnay siradaki = tum.stream().filter(x -> "BEKLIYOR".equals(x.getDurum()))
                .min(Comparator.comparing(ArsivBelgeOnay::getAdimNo)).orElse(null);
        if (siradaki == null || !Objects.equals(siradaki.getId(), adim.getId())) {
            throw new BusinessException("Sıradaki onay adımı siz değilsiniz");
        }
        adim.setDurum("REDDEDILDI");
        adim.setGerekce(limit(gerekce, 500));
        adim.setKararTarihi(LocalDateTime.now());
        onayRepository.save(adim);
        for (ArsivBelgeOnay x : tum) {
            if ("BEKLIYOR".equals(x.getDurum()) && !Objects.equals(x.getId(), adim.getId())) {
                x.setDurum("IPTAL"); x.setKararTarihi(LocalDateTime.now()); x.setGerekce("Önceki kademe reddetti");
                onayRepository.save(x);
            }
        }
        b.setOnayDurumu("REDDEDILDI");
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        belgeRepository.save(b);
        if (adim.getSurumId() != null) {
            ArsivBelgeSurum surum = surumRepository.findByIdAndSirketId(adim.getSurumId(), sirketId).orElse(null);
            if (surum != null) { surum.setOnayDurumu("REDDEDILDI"); surumRepository.save(surum); }
        }
        onayKarariKaydet(sirketId, b, "RED", gerekce, k, "BEKLIYOR", "REDDEDILDI");
        Set<Long> bilgi = new LinkedHashSet<>();
        if (adim.getTalepEdenKullaniciId() != null) bilgi.add(adim.getTalepEdenKullaniciId());
        if (b.getOlusturanKullaniciId() != null) bilgi.add(b.getOlusturanKullaniciId());
        for (Long uid : bilgi) if (!uid.equals(kullaniciId)) {
            bildir(sirketId, uid, "ARSIV_ONAY", "Belge onayı reddedildi", b.getDosyaAdi() + " onayı reddedildi: " + limit(gerekce, 200));
        }
        return belgeDetay(sirketId, kullaniciId, b.getId());
    }

    private void onayKarariKaydet(Long sirketId, Belge b, String karar, String gerekce, Kullanici k,
                                  String onceki, String yeni) {
        try {
            onayKararRepository.save(OnayKarar.builder()
                    .sirketId(sirketId).tur("BELGE_ONAY").kaynakId(b.getId())
                    .karar(karar).gerekce(limit(gerekce, 500)).oncekiDurum(onceki).yeniDurum(yeni)
                    .kararVerenId(k.getId()).kararVerenAd(k.getDisplayName() != null ? k.getDisplayName() : k.getUsername())
                    .build());
        } catch (Exception e) { log.warn("Belge onay kararı kaydedilemedi: {}", e.getMessage()); }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> onayBekleyenler(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Map<Long, String> adlar = kullaniciAdMap(sirketId);
        List<ArsivBelgeOnay> bekleyen = adminMi(k)
                ? onayRepository.findBySirketIdAndDurumOrderByTalepTarihiDescIdDesc(sirketId, "BEKLIYOR")
                : onayRepository.findBySirketIdAndOnaylayiciKullaniciIdAndDurumOrderByIdAsc(sirketId, kullaniciId, "BEKLIYOR");
        List<Map<String, Object>> sonuc = new ArrayList<>();
        Set<Long> islenenBelge = new HashSet<>();
        // Her belge icin yalnizca sirali ilk bekleyen adim gorunur.
        Map<Long, List<ArsivBelgeOnay>> belgeBekleyen = new HashMap<>();
        for (ArsivBelgeOnay o : bekleyen) {
            belgeBekleyen.computeIfAbsent(o.getBelgeId(), x -> new ArrayList<>()).add(o);
        }
        for (Map.Entry<Long, List<ArsivBelgeOnay>> e : belgeBekleyen.entrySet()) {
            Belge b = belgeRepository.findByIdAndSirketId(e.getKey(), sirketId).orElse(null);
            if (b == null || Boolean.TRUE.equals(b.getArsivlendi())) continue;
            ArsivBelgeOnay adim = e.getValue().stream().min(Comparator.comparing(ArsivBelgeOnay::getAdimNo)).orElse(null);
            if (adim == null) continue;
            if (!adminMi(k) && !k.getId().equals(adim.getOnaylayiciKullaniciId())) continue;
            if (!belgeYetkisiVar(sirketId, k, b, "ONAY") && !adminMi(k) && !k.getId().equals(adim.getOnaylayiciKullaniciId())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("onayId", adim.getId()); m.put("belgeId", b.getId()); m.put("dosyaAdi", b.getDosyaAdi());
            m.put("arsivNo", b.getArsivNo()); m.put("tur", b.getTur()); m.put("surumId", adim.getSurumId());
            m.put("adimNo", adim.getAdimNo()); m.put("toplamAdim", adim.getToplamAdim());
            m.put("talepEdenKullaniciId", adim.getTalepEdenKullaniciId());
            m.put("talepEdenAd", adim.getTalepEdenKullaniciId() != null ? adlar.get(adim.getTalepEdenKullaniciId()) : null);
            m.put("talepTarihi", adim.getTalepTarihi());
            m.put("onaylayiciKullaniciId", adim.getOnaylayiciKullaniciId());
            m.put("benimAdimim", k.getId().equals(adim.getOnaylayiciKullaniciId()));
            sonuc.add(m);
        }
        return sonuc;
    }

    // ==================================================================
    // Butunluk kontrolu
    // ==================================================================

    @Transactional
    public Map<String, Object> butunlukDogrula(Long sirketId, Long kullaniciId, Long belgeId, Long surumId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, "OKUMA");
        if (surumId == null) surumId = b.getGuncelSurumId();
        if (surumId == null) throw new BusinessException("Belgenin sürümü yok");
        final Long hedefSurumId = surumId;
        ArsivBelgeSurum surum = surumRepository.findByIdAndSirketId(hedefSurumId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Surum", hedefSurumId));
        if (!belgeId.equals(surum.getBelgeId())) throw new BusinessException("Sürüm bu belgeye ait değil");
        return butunlukKontrolEt(sirketId, b, surum, kullaniciId, true);
    }

    private Map<String, Object> butunlukKontrolEt(Long sirketId, Belge b, ArsivBelgeSurum s,
                                                   Long kullaniciId, boolean bildir) {
        String bulunan = null, hata = null, durum = "OK";
        byte[] icerik = null;
        try {
            DosyaDepolamaService.DepolananDosya dosya = dosyaDepolamaService.getir(s.getDepolamaKlasoru(), s.getDepolamaAdi());
            if (dosya == null) {
                durum = "HATA"; hata = "Dosya depolamada bulunamadı";
            } else {
                icerik = dosya.icerik();
                bulunan = sha256Hex(icerik);
                // Eski kayitlarda hash yoksa ilk dogrulamada doldur.
                if (s.getSha256() == null || s.getSha256().isBlank()) {
                    s.setSha256(bulunan); surumRepository.save(s);
                    b.setSha256(bulunan); belgeRepository.save(b);
                } else if (!s.getSha256().equalsIgnoreCase(bulunan)) {
                    durum = "HATA"; hata = "SHA-256 uyuşmazlığı";
                }
            }
        } catch (Exception e) {
            durum = "HATA"; hata = limit(e.getMessage(), 500);
        }
        ArsivButunlukKontrol kontrol = butunlukRepository.save(ArsivButunlukKontrol.builder()
                .sirketId(sirketId).belgeId(b.getId()).surumId(s.getId())
                .beklenenSha256(s.getSha256()).bulunanSha256(bulunan).durum(durum)
                .hataMesaji(hata).kontrolEdenKullaniciId(kullaniciId).build());
        if ("HATA".equals(durum) && bildir) {
            for (Kullanici admin : kullaniciRepository.findBySirketIdAndRole(sirketId, "ADMIN")) {
                bildir(sirketId, admin.getId(), "ARSIV_BUTUNLUK", "Belge bütünlük hatası",
                        b.getDosyaAdi() + " (v" + s.getSurumNo() + "): " + hata);
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", kontrol.getId()); m.put("belgeId", b.getId()); m.put("surumId", s.getId());
        m.put("surumNo", s.getSurumNo()); m.put("beklenenSha256", kontrol.getBeklenenSha256());
        m.put("bulunanSha256", kontrol.getBulunanSha256()); m.put("durum", kontrol.getDurum());
        m.put("hataMesaji", kontrol.getHataMesaji()); m.put("kontrolTarihi", kontrol.getKontrolTarihi());
        return m;
    }

    // ==================================================================
    // Cari 360 belge listesi
    // ==================================================================

    @Transactional
    public List<Map<String, Object>> cariBelgeler(Long sirketId, Long kullaniciId, Long cariId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        CariHesap cari = cariHesapRepository.findById(cariId).orElse(null);
        if (cari == null) throw new ResourceNotFoundException("CariHesap", cariId);
        if (!sirketId.equals(cari.getSirketId())) throw new BusinessException("Bu müşteriye erişim yetkiniz yok");
        legacySenkronize(sirketId);
        Map<Long, String> faturalar = new HashMap<>();
        for (Fatura f : faturaRepository.findBySirketIdOrderByTarihDesc(sirketId)) {
            if (f.getCariHesap() != null && cariId.equals(f.getCariHesap().getId())) faturalar.put(f.getId(), f.getFaturaNumarasi());
        }
        Set<Long> teklifler = new HashSet<>();
        for (Teklif t : teklifRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 2000)).getContent()) {
            if (cariId.equals(t.getCariHesapId())) teklifler.add(t.getId());
        }
        Set<Long> siparisler = new HashSet<>();
        for (Siparis s : siparisRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 2000)).getContent()) {
            if (cariId.equals(s.getCariHesapId())) siparisler.add(s.getId());
        }
        Set<Long> irsaliyeler = new HashSet<>();
        for (Irsaliye i : irsaliyeRepository.findBySirketIdOrderByTarihDesc(sirketId, PageRequest.of(0, 2000)).getContent()) {
            if (cariId.equals(i.getCariHesapId())) irsaliyeler.add(i.getId());
        }
        Map<Long, String> iliski = new LinkedHashMap<>();
        for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
                sirketId, "CARI_HESAP", List.of(cariId), "ONAYLANDI")) {
            iliski.putIfAbsent(bl.getBelgeId(), "Cari Hesap");
        }
        for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
                sirketId, "FATURA", faturalar.keySet(), "ONAYLANDI")) {
            iliski.putIfAbsent(bl.getBelgeId(), "Fatura " + faturalar.get(bl.getVarlikId()));
        }
        if (!teklifler.isEmpty()) for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
                sirketId, "TEKLIF", teklifler, "ONAYLANDI")) iliski.putIfAbsent(bl.getBelgeId(), "Teklif");
        if (!siparisler.isEmpty()) for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
                sirketId, "SIPARIS", siparisler, "ONAYLANDI")) iliski.putIfAbsent(bl.getBelgeId(), "Sipariş");
        if (!irsaliyeler.isEmpty()) for (ArsivBelgeBaglanti bl : baglantiRepository.findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
                sirketId, "IRSALIYE", irsaliyeler, "ONAYLANDI")) iliski.putIfAbsent(bl.getBelgeId(), "İrsaliye");
        List<Map<String, Object>> sonuc = new ArrayList<>();
        Map<Long, List<ArsivBelgeEtiket>> beMap = belgeEtiketRepository.findAll().stream()
                .collect(Collectors.groupingBy(ArsivBelgeEtiket::getBelgeId));
        Map<Long, String> klasorAd = klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivKlasor::getId, ArsivKlasor::getAd, (a, b) -> a));
        Map<Long, String> etiketAd = etiketRepository.findBySirketIdOrderByAdAsc(sirketId).stream()
                .collect(Collectors.toMap(ArsivEtiket::getId, ArsivEtiket::getAd, (a, b) -> a));
        Map<Long, String> kullaniciAd = kullaniciAdMap(sirketId);
        for (Map.Entry<Long, String> e : iliski.entrySet()) {
            Belge b = belgeRepository.findByIdAndSirketId(e.getKey(), sirketId).orElse(null);
            if (b == null || Boolean.TRUE.equals(b.getArsivlendi())) continue;
            if (!belgeYetkisiVar(sirketId, k, b, "OKUMA")) continue;
            Map<String, Object> m = belgeOzetMap(sirketId, k, b, klasorAd, etiketAd, beMap.getOrDefault(b.getId(), List.of()), kullaniciAd);
            m.put("iliski", e.getValue());
            sonuc.add(m);
        }
        sonuc.sort(Comparator.comparing(m -> (LocalDateTime) m.get("olusturmaTarihi"), Comparator.nullsLast(Comparator.reverseOrder())));
        return sonuc;
    }

    // ==================================================================
    // Ozet, hatirlatmalar, butunluk raporu
    // ==================================================================

    @Transactional
    public Map<String, Object> ozet(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        legacySenkronize(sirketId);
        genelKlasor(sirketId, kullaniciId);
        LocalDate bugun = LocalDate.now();
        LocalDate yakin = bugun.plusDays(30);
        long aktif = 0, arsivli = 0, onayBekleyen = 0, suresiYaklasan = 0, suresiDolmus = 0, butunlukHata = 0;
        for (Belge b : belgeRepository.findBySirketId(sirketId)) {
            if (!belgeYetkisiVar(sirketId, k, b, "OKUMA")) continue;
            if (Boolean.TRUE.equals(b.getArsivlendi())) { arsivli++; continue; }
            aktif++;
            if ("BEKLIYOR".equals(b.getOnayDurumu())) onayBekleyen++;
            LocalDate sk = etkinSonKullanma(b);
            if (sk != null) {
                if (sk.isBefore(bugun) && !"TAMAMLANDI".equals(b.getDurum())) suresiDolmus++;
                else if (!sk.isAfter(yakin)) suresiYaklasan++;
            }
            var sonKontrol = butunlukRepository.findFirstBySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(sirketId, b.getId());
            if (sonKontrol.isPresent() && "HATA".equals(sonKontrol.get().getDurum())) butunlukHata++;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplam", aktif + arsivli); m.put("aktif", aktif); m.put("arsivli", arsivli);
        m.put("onayBekleyen", onayBekleyen); m.put("suresiYaklasan", suresiYaklasan);
        m.put("suresiDolmus", suresiDolmus); m.put("butunlukHata", butunlukHata);
        m.put("bekleyenOnayim", onayBekleyenler(sirketId, kullaniciId).size());
        m.put("klasorSayisi", klasorRepository.findBySirketIdOrderByAdAsc(sirketId).stream().filter(x -> klasorGorunurMu(sirketId, k, x)).count());
        m.put("etiketSayisi", etiketRepository.findBySirketIdOrderByAdAsc(sirketId).size());
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> suresiYaklasanlar(Long sirketId, Long kullaniciId, Integer gun) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        int gunSayisi = gun == null || gun < 0 ? 30 : Math.min(gun, 365);
        LocalDate bugun = LocalDate.now();
        LocalDate sinir = bugun.plusDays(gunSayisi);
        List<Belge> liste = belgeRepository.findBySirketId(sirketId).stream()
                .filter(b -> !Boolean.TRUE.equals(b.getArsivlendi()))
                .filter(b -> belgeYetkisiVar(sirketId, k, b, "OKUMA"))
                .filter(b -> {
                    LocalDate sk = etkinSonKullanma(b);
                    return sk != null && !sk.isAfter(sinir) && !"TAMAMLANDI".equals(b.getDurum());
                })
                .sorted(Comparator.comparing(this::etkinSonKullanma))
                .toList();
        Map<Long, String> kullaniciAd = kullaniciAdMap(sirketId);
        return liste.stream().map(b -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId()); m.put("dosyaAdi", b.getDosyaAdi()); m.put("arsivNo", b.getArsivNo());
            m.put("tur", b.getTur()); m.put("sonKullanmaTarihi", etkinSonKullanma(b));
            m.put("kalanGun", java.time.temporal.ChronoUnit.DAYS.between(bugun, etkinSonKullanma(b)));
            m.put("sorumluKullaniciId", b.getSorumluKullaniciId());
            m.put("sorumluAd", b.getSorumluKullaniciId() != null ? kullaniciAd.get(b.getSorumluKullaniciId()) : null);
            m.put("onayDurumu", b.getOnayDurumu());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> butunlukRaporu(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        if (!arsivAdminMi(k)) throw new BusinessException("Bütünlük raporu görüntüleme yetkiniz yok");
        List<Map<String, Object>> hatalar = butunlukRepository.findTop50BySirketIdAndDurumOrderByKontrolTarihiDescIdDesc(sirketId, "HATA").stream().map(x -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", x.getId()); m.put("belgeId", x.getBelgeId()); m.put("surumId", x.getSurumId());
            m.put("beklenenSha256", x.getBeklenenSha256()); m.put("bulunanSha256", x.getBulunanSha256());
            m.put("hataMesaji", x.getHataMesaji()); m.put("kontrolTarihi", x.getKontrolTarihi());
            mapBelgeAdi(sirketId, x.getBelgeId(), m);
            return m;
        }).toList();
        long toplam = belgeRepository.findBySirketId(sirketId).stream().filter(b -> !Boolean.TRUE.equals(b.getArsivlendi())).count();
        long hataliBelge = hatalar.stream().map(x -> (Long) x.get("belgeId")).distinct().count();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplamBelge", toplam); m.put("hataliBelge", hataliBelge); m.put("hatalar", hatalar);
        return m;
    }

    private void mapBelgeAdi(Long sirketId, Long belgeId, Map<String, Object> m) {
        belgeRepository.findByIdAndSirketId(belgeId, sirketId).ifPresent(b -> {
            m.put("dosyaAdi", b.getDosyaAdi()); m.put("arsivNo", b.getArsivNo());
        });
    }

    @Transactional
    public void gunlukBakim(Long sirketId) {
        LocalDate bugun = LocalDate.now();
        for (Belge b : belgeRepository.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(b.getArsivlendi()) || Boolean.FALSE.equals(b.getHatirlatmaAktif())) continue;
            List<Integer> gunler = parseHatirlatmaGunleri(b.getHatirlatmaGunleri());
            List<String[]> hedefler = new ArrayList<>(); // tur, date
            LocalDate sk = b.getSonKullanmaTarihi();
            LocalDate sb = b.getSozlesmeBitis();
            if (sb != null) hedefler.add(new String[]{"SOZLESME_BITIS", sb.toString()});
            if (sk != null && !Objects.equals(sk, sb)) hedefler.add(new String[]{"SON_KULLANMA", sk.toString()});
            else if (sk != null && sb == null) hedefler.add(new String[]{"SON_KULLANMA", sk.toString()});
            for (String[] h : hedefler) {
                LocalDate hedef = LocalDate.parse(h[1]);
                for (int g : gunler) {
                    if (!hedef.minusDays(g).equals(bugun)) continue;
                    if (hatirlatmaRepository.existsByBelgeIdAndTurAndGunOnceAndHedefTarih(b.getId(), h[0], g, hedef)) continue;
                    Long hedefKullanici = b.getSorumluKullaniciId() != null ? b.getSorumluKullaniciId() : b.getOlusturanKullaniciId();
                    hatirlatmaRepository.save(ArsivBelgeHatirlatma.builder()
                            .sirketId(sirketId).belgeId(b.getId()).tur(h[0]).gunOnce(g).hedefTarih(hedef)
                            .kullaniciId(hedefKullanici).build());
                    if (hedefKullanici != null) {
                        String mesaj = b.getDosyaAdi() + " için " + ("SOZLESME_BITIS".equals(h[0]) ? "sözleşme bitiş" : "son kullanma")
                                + " tarihine " + g + " gün kaldı (" + hedef + ").";
                        bildir(sirketId, hedefKullanici, "ARSIV_HATIRLATMA", "Belge tarihi yaklaşıyor", mesaj);
                    }
                }
            }
        }
        // Aktif belgelerin guncel surumlerini periyodik dogrula.
        for (Belge b : belgeRepository.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(b.getArsivlendi()) || b.getGuncelSurumId() == null) continue;
            ArsivBelgeSurum s = surumRepository.findByIdAndSirketId(b.getGuncelSurumId(), sirketId).orElse(null);
            if (s == null) continue;
            var onceki = butunlukRepository.findFirstBySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(sirketId, b.getId());
            boolean oncedenHata = onceki.isPresent() && "HATA".equals(onceki.get().getDurum())
                    && Objects.equals(onceki.get().getSurumId(), s.getId());
            Map<String, Object> sonuc = butunlukKontrolEt(sirketId, b, s, null, !oncedenHata);
            if (!"OK".equals(sonuc.get("durum")) && !oncedenHata) {
                // bildir butunlukKontrolEt icinde yapildi
            }
        }
    }

    private List<Integer> parseHatirlatmaGunleri(String s) {
        List<Integer> list = new ArrayList<>();
        if (s == null || s.isBlank()) return List.of(30, 15, 7, 1);
        for (String p : s.split(",")) {
            try { int g = Integer.parseInt(p.trim()); if (g >= 0 && g <= 3650) list.add(g); } catch (Exception ignored) {}
        }
        return list;
    }

    // ==================================================================
    // Arşivleme / silme
    // ==================================================================

    @Transactional
    public Map<String, Object> arsivle(Long sirketId, Long kullaniciId, Long belgeId, boolean arsivle) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        Belge b = gorunurBelgeGetir(sirketId, k, belgeId, arsivle ? "YAZMA" : "YONETIM");
        if (arsivle) {
            b.setArsivlendi(true); b.setArsivlenmeTarihi(LocalDateTime.now()); b.setDurum("ARSIVLENDI");
        } else {
            if (!dahiliNotGorebilir(sirketId, k, b)) throw new BusinessException("Arşivden geri alma yetkiniz yok");
            b.setArsivlendi(false); b.setArsivlenmeTarihi(null); b.setDurum("AKTIF");
        }
        b.setGuncelleyenKullaniciId(kullaniciId);
        b.setGuncellemeTarihi(LocalDateTime.now());
        belgeRepository.save(b);
        return belgeDetay(sirketId, kullaniciId, belgeId);
    }

    @Transactional
    public void kaliciSil(Long sirketId, Long kullaniciId, Long belgeId) {
        Kullanici k = kullaniciGetir(sirketId, kullaniciId);
        if (!arsivAdminMi(k)) throw new BusinessException("Kalıcı silme yalnızca arşiv yöneticisine açıktır");
        Belge b = belgeRepository.findByIdAndSirketId(belgeId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge", belgeId));
        if (!Boolean.TRUE.equals(b.getArsivlendi())) {
            throw new BusinessException("Kalıcı silme için belge önce arşivlenmelidir");
        }
        for (ArsivBelgeSurum s : surumRepository.findBySirketIdAndBelgeIdOrderBySurumNoDesc(sirketId, belgeId)) {
            try { dosyaDepolamaService.sil(s.getDepolamaKlasoru(), s.getDepolamaAdi()); } catch (Exception ignored) {}
        }
        surumRepository.deleteByBelgeId(belgeId);
        belgeEtiketRepository.deleteByBelgeId(belgeId);
        baglantiRepository.deleteByBelgeId(belgeId);
        notRepository.deleteByBelgeId(belgeId);
        onayRepository.deleteByBelgeId(belgeId);
        indirmeRepository.deleteByBelgeId(belgeId);
        butunlukRepository.deleteByBelgeId(belgeId);
        hatirlatmaRepository.deleteByBelgeId(belgeId);
        metinRepository.deleteByBelgeId(belgeId);
        ocrRepository.deleteByBelgeId(belgeId);
        yetkiRepository.deleteBySirketIdAndHedefTurAndHedefId(sirketId, "BELGE", belgeId);
        belgeRepository.delete(b);
    }

    // ==================================================================
    // Yardimcilar
    // ==================================================================

    private Kullanici hedefKullanici(Long sirketId, Long kullaniciId) {
        if (kullaniciId == null) throw new BusinessException("Kullanıcı belirtilmedi");
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        boolean ayni = sirketId.equals(k.getSirketId())
                || (k.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
        if (!ayni) throw new BusinessException("Kullanıcı bu şirkete ait değil");
        if (Boolean.FALSE.equals(k.getActive())) throw new BusinessException("Pasif kullanıcı seçilemez");
        return k;
    }

    private Map<Long, String> kullaniciAdMap(Long sirketId) {
        Map<Long, String> m = new LinkedHashMap<>();
        for (Kullanici k : kullaniciRepository.findBySirketId(sirketId)) {
            m.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank() ? k.getDisplayName() : k.getUsername());
        }
        return m;
    }

    private void bildir(Long sirketId, Long kullaniciId, String tur, String baslik, String mesaj) {
        if (kullaniciId == null) return;
        try {
            Kullanici hedef = kullaniciRepository.findById(kullaniciId).orElse(null);
            if (hedef == null || !Objects.equals(hedef.getSirketId(), sirketId)) return;
            bildirimService.bildirimGonder(sirketId, tur, baslik, mesaj, hedef.getUsername(), hedef.getId());
        } catch (Exception e) { log.warn("Arşiv bildirimi gönderilemedi: {}", e.getMessage()); }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String bodyStr(Map<String, Object> map, String key, String varsayilan) {
        if (map == null) return varsayilan;
        Object v = map.get(key);
        if (v == null) return varsayilan;
        String s = String.valueOf(v).trim();
        return s.isEmpty() || "null".equals(s) ? varsayilan : s;
    }

    private static String stringVal(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static Long longVal(Map<String, Object> map, String key) {
        if (map == null) return null;
        Object v = map.get(key);
        if (v == null || String.valueOf(v).isBlank() || "null".equals(String.valueOf(v))) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return null; }
    }

    private static Boolean boolVal(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) return null;
        if (List.of("true", "1", "evet").contains(s.toLowerCase(Locale.ROOT))) return true;
        if (List.of("false", "0", "hayir", "hayır").contains(s.toLowerCase(Locale.ROOT))) return false;
        return null;
    }

    private static LocalDate dateVal(Map<String, Object> map, String key) {
        if (map == null) return null;
        Object v = map.get(key);
        if (v == null || String.valueOf(v).isBlank() || "null".equals(String.valueOf(v))) return null;
        try { return LocalDate.parse(String.valueOf(v).trim().substring(0, 10)); } catch (Exception e) { return null; }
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

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> mapList(Object v) {
        if (v instanceof List<?> l) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Object o : l) if (o instanceof Map<?, ?> m) out.add((Map<String, Object>) m);
            return out;
        }
        return List.of();
    }
}
