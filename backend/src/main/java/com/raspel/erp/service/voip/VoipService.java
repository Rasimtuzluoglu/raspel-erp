package com.raspel.erp.service.voip;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.voip.VoipAyar;
import com.raspel.erp.entity.voip.VoipCagri;
import com.raspel.erp.entity.voip.VoipOlay;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.voip.VoipAyarRepository;
import com.raspel.erp.repository.voip.VoipCagriRepository;
import com.raspel.erp.repository.voip.VoipOlayRepository;
import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** VoIP/CTI: saglayici ayari, tikla-ara, gelen arama webhook'u ve cagri kayitlari. */
@Service
@RequiredArgsConstructor
@Slf4j
public class VoipService {

    public static final Set<String> SAGLAYICILAR = Set.of("OZEL", "TWILIO", "VONAGE", "NETGSM", "BULUT_SANTRAL");
    public static final Set<String> OLAYLAR = Set.of("GELEN_ARAMA", "CEVAPLANDI", "TAMAMLANDI",
            "CEVAPSIZ", "MESGUL", "BASARISIZ");
    public static final Set<String> DURUMLAR = Set.of("BASLATILDI", "CALIYOR", "CEVAPLANDI", "TAMAMLANDI",
            "CEVAPSIZ", "MESGUL", "BASARISIZ", "IPTAL");
    private static final Pattern TELEFON_REGEX = Pattern.compile("^[0-9+()\\-\\s]{7,30}$");
    private static final Map<String, Set<String>> GECISLER = Map.of(
            "BASLATILDI", Set.of("CALIYOR", "CEVAPLANDI", "IPTAL", "BASARISIZ"),
            "CALIYOR", Set.of("CEVAPLANDI", "CEVAPSIZ", "MESGUL", "IPTAL", "BASARISIZ"),
            "CEVAPLANDI", Set.of("TAMAMLANDI", "IPTAL"));

    private final VoipAyarRepository ayarRepo;
    private final VoipCagriRepository cagriRepo;
    private final VoipOlayRepository olayRepo;
    private final CariHesapRepository cariRepo;
    private final KullaniciRepository kullaniciRepo;
    private final VoipAdapter voipAdapter;
    private final EntegrasyonHazirlikService entegrasyonHazirlikService;
    private final SeriNoServisi seriNoServisi;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- ayar

    @Transactional(readOnly = true)
    public Map<String, Object> ayarGet(Long sirketId) {
        sirketZorunlu(sirketId);
        return ayarMap(ayarRepo.findBySirketId(sirketId).orElse(null));
    }

    @Transactional
    public Map<String, Object> ayarKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        Map<String, Object> b = body != null ? body : new LinkedHashMap<>();
        VoipAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        boolean yeni = ayar == null;
        LocalDateTime now = LocalDateTime.now();
        if (yeni) {
            ayar = VoipAyar.builder()
                    .sirketId(sirketId)
                    .saglayici("OZEL")
                    .aramaYetkisi(true)
                    .aktif(true)
                    .gelenWebhookAnahtari(UUID.randomUUID().toString())
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .version(0L)
                    .build();
        }
        if (b.containsKey("saglayici")) {
            String saglayici = str(b.get("saglayici"));
            if (dolu(saglayici)) {
                saglayici = saglayici.toUpperCase(Locale.ROOT);
                if (!SAGLAYICILAR.contains(saglayici)) throw new BusinessException("Gecersiz saglayici: " + saglayici);
                ayar.setSaglayici(saglayici);
            } else if (yeni) {
                ayar.setSaglayici("OZEL");
            }
        }
        if (b.containsKey("apiUrl")) {
            ayar.setApiUrl(apiUrlDogrula(str(b.get("apiUrl"))));
        }
        String yeniAnahtar = str(b.get("apiAnahtar"));
        if (dolu(yeniAnahtar)) {
            if (yeniAnahtar.length() > 500) {
                throw new BusinessException("API anahtari en fazla 500 karakter olabilir");
            }
            ayar.setApiAnahtar(yeniAnahtar);
        } else if (Boolean.TRUE.equals(boolDeger(b.get("apiAnahtarTemizle")))) {
            ayar.setApiAnahtar(null);
        }
        if (b.containsKey("dahiliNo")) {
            String dahili = str(b.get("dahiliNo"));
            if (dahili != null && dahili.length() > 40) {
                throw new BusinessException("Dahili no en fazla 40 karakter olabilir");
            }
            ayar.setDahiliNo(dahili);
        }
        if (b.containsKey("aramaYetkisi") && b.get("aramaYetkisi") != null) {
            Boolean yetki = boolDeger(b.get("aramaYetkisi"));
            if (yetki != null) ayar.setAramaYetkisi(yetki);
        }
        if (b.containsKey("aktif") && b.get("aktif") != null) {
            Boolean aktif = boolDeger(b.get("aktif"));
            if (aktif != null) ayar.setAktif(aktif);
        }
        if (!yeni) ayar.setGuncellemeTarihi(now);
        ayar = ayarRepo.save(ayar);
        return ayarMap(ayar);
    }

    private Map<String, Object> ayarMap(VoipAyar ayar) {
        boolean uygulamaTanimli = dolu(entegrasyonHazirlikService.getVoipUrl());
        Map<String, Object> m = new LinkedHashMap<>();
        if (ayar == null) {
            m.put("saglayici", "OZEL");
            m.put("apiUrl", null);
            m.put("apiAnahtarTanimli", false);
            m.put("apiAnahtarMaskeli", null);
            m.put("dahiliNo", null);
            m.put("aramaYetkisi", true);
            m.put("gelenWebhookAnahtari", null);
            m.put("webhookYolu", null);
            m.put("aktif", true);
            m.put("saglayiciTanimli", uygulamaTanimli);
            m.put("uygulamaUrlTanimli", uygulamaTanimli);
            m.put("guncellemeTarihi", null);
            return m;
        }
        boolean anahtarVar = dolu(ayar.getApiAnahtar());
        String webhookKey = ayar.getGelenWebhookAnahtari();
        m.put("saglayici", dolu(ayar.getSaglayici()) ? ayar.getSaglayici() : "OZEL");
        m.put("apiUrl", ayar.getApiUrl());
        m.put("apiAnahtarTanimli", anahtarVar);
        m.put("apiAnahtarMaskeli", anahtarVar ? maskele(ayar.getApiAnahtar()) : null);
        m.put("dahiliNo", ayar.getDahiliNo());
        m.put("aramaYetkisi", ayar.getAramaYetkisi() == null || ayar.getAramaYetkisi());
        m.put("gelenWebhookAnahtari", webhookKey);
        m.put("webhookYolu", dolu(webhookKey) ? "/api/voip/webhook/" + webhookKey : null);
        m.put("aktif", ayar.getAktif() == null || ayar.getAktif());
        m.put("saglayiciTanimli", voipAdapter.saglayiciTanimliMi(ayar));
        m.put("uygulamaUrlTanimli", uygulamaTanimli);
        m.put("guncellemeTarihi", ayar.getGuncellemeTarihi());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        VoipAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        Long toplamSure = cagriRepo.toplamSureSn(sirketId);
        Double ortalama = cagriRepo.ortalamaSureSn(sirketId);
        LocalDateTime bugunBas = LocalDate.now().atStartOfDay();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplamCagri", cagriRepo.countBySirketId(sirketId));
        m.put("gelenCagri", cagriRepo.countBySirketIdAndYon(sirketId, "GELEN"));
        m.put("gidenCagri", cagriRepo.countBySirketIdAndYon(sirketId, "GIDEN"));
        m.put("cevaplanan", cagriRepo.countCevaplanan(sirketId));
        m.put("cevapsiz", cagriRepo.countBySirketIdAndDurum(sirketId, "CEVAPSIZ"));
        m.put("mesgul", cagriRepo.countBySirketIdAndDurum(sirketId, "MESGUL"));
        m.put("basarisiz", cagriRepo.countBySirketIdAndDurum(sirketId, "BASARISIZ"));
        m.put("toplamSureSn", toplamSure != null ? toplamSure : 0L);
        m.put("ortalamaSureSn", ortalama != null ? (int) Math.round(ortalama) : null);
        m.put("bugunCagri", cagriRepo.countBaslangicAraligi(sirketId, bugunBas, bugunBas.plusDays(1)));
        m.put("saglayiciTanimli", voipAdapter.saglayiciTanimliMi(ayar));
        return m;
    }

    // ---------------------------------------------------------------- tikla-ara

    @Transactional
    public Map<String, Object> aramaBaslat(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Telefon numarasi zorunludur");
        String telefon = str(body.get("telefon"));
        if (telefon == null) throw new BusinessException("Telefon numarasi zorunludur");
        if (telefon.length() < 7 || !TELEFON_REGEX.matcher(telefon).matches()) {
            throw new BusinessException("Gecersiz telefon numarasi: " + telefon);
        }
        VoipAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        if (ayar != null && Boolean.FALSE.equals(ayar.getAramaYetkisi())) {
            throw new BusinessException("Arama yetkisi kapali");
        }
        Long musteriCariId = tamsayiLong(body.get("musteriCariId"));
        if (musteriCariId != null) {
            CariHesap cari = cariRepo.findById(musteriCariId).orElse(null);
            if (cari == null || !sirketId.equals(cari.getSirketId())) {
                throw new BusinessException("Cari hesap bulunamadi");
            }
        }
        Long govdeKullaniciId = tamsayiLong(body.get("kullaniciId"));
        Long cagriKullaniciId = govdeKullaniciId != null ? govdeKullaniciId : kullaniciId;
        String karsiAd = limit(str(body.get("karsiAd")), 200);
        String dahiliNo = ayar != null ? ayar.getDahiliNo() : null;
        String istekId = UUID.randomUUID().toString();
        Map<String, Object> adapterSonuc;
        try {
            adapterSonuc = voipAdapter.aramaBaslat(ayar, telefon, dahiliNo, istekId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            String mesaj = e.getMessage() != null && !e.getMessage().isBlank()
                    ? e.getMessage() : "bilinmeyen hata";
            throw new BusinessException("Arama baslatilamadi: " + mesaj);
        }
        String saglayiciCagriId = adapterSonuc != null && adapterSonuc.get("saglayiciCagriId") != null
                ? limit(String.valueOf(adapterSonuc.get("saglayiciCagriId")), 120) : null;
        String hamYanit = adapterSonuc != null && adapterSonuc.get("hamYanit") != null
                ? limit(String.valueOf(adapterSonuc.get("hamYanit")), 4000) : null;
        LocalDateTime now = LocalDateTime.now();
        String saglayici = ayar != null && dolu(ayar.getSaglayici()) ? ayar.getSaglayici() : "UYGULAMA";
        String cagriNo = seriNoServisi.cagriNoUret(sirketId);
        VoipCagri cagri = cagriRepo.save(VoipCagri.builder()
                .sirketId(sirketId)
                .cagriNo(cagriNo)
                .yon("GIDEN")
                .durum("CALIYOR")
                .karsiTaraf(telefon)
                .karsiAd(karsiAd)
                .musteriCariId(musteriCariId)
                .kullaniciId(cagriKullaniciId)
                .dahiliNo(dahiliNo)
                .baslangicTarihi(now)
                .sureSn(0)
                .saglayici(saglayici)
                .saglayiciCagriId(saglayiciCagriId)
                .disaridanGelenVeri(hamYanit)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        olayKaydet(sirketId, cagri.getId(), "BASLATILDI", "Tikla-ara ile arama baslatildi", now);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cagriId", cagri.getId());
        m.put("cagriNo", cagriNo);
        m.put("durum", "CALIYOR");
        m.put("saglayiciCagriId", saglayiciCagriId);
        m.put("mesaj", "Arama baslatildi");
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> gelenBekleyen(Long sirketId) {
        sirketZorunlu(sirketId);
        LocalDateTime sinir = LocalDateTime.now().minusMinutes(30);
        List<VoipCagri> cagrilar = cagriRepo.gelenBekleyenler(sirketId, sinir);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (VoipCagri c : cagrilar) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("cagriNo", c.getCagriNo());
            m.put("karsiTaraf", c.getKarsiTaraf());
            m.put("karsiAd", c.getKarsiAd());
            m.put("musteriCariId", c.getMusteriCariId());
            m.put("dahiliNo", c.getDahiliNo());
            m.put("durum", c.getDurum());
            m.put("baslangicTarihi", c.getBaslangicTarihi());
            m.put("sureSn", c.getSureSn());
            m.put("saglayiciCagriId", c.getSaglayiciCagriId());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- cagrilar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> aramalar(Long sirketId, String yon, String durum, String q,
                                              String tarihBaslangic, String tarihBitis, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String yonNorm = null;
        if (dolu(yon)) {
            yonNorm = yon.trim().toUpperCase(Locale.ROOT);
            if (!"GELEN".equals(yonNorm) && !"GIDEN".equals(yonNorm)) {
                throw new BusinessException("Gecersiz yon: " + yon);
            }
        }
        String durumNorm = null;
        if (dolu(durum)) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!DURUMLAR.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        LocalDateTime bas = tarihBaslangicDeger(tarihBaslangic);
        LocalDateTime bit = tarihBitisDeger(tarihBitis);
        String desen = desen(q);
        String sonYon = yonNorm;
        String sonDurum = durumNorm;
        Specification<VoipCagri> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (sonYon != null) kosullar.add(cb.equal(root.get("yon"), sonYon));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (bas != null) kosullar.add(cb.greaterThanOrEqualTo(root.get("baslangicTarihi"), bas));
            if (bit != null) kosullar.add(cb.lessThan(root.get("baslangicTarihi"), bit));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("cagriNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("karsiTaraf")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("karsiAd")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("baslangicTarihi"), Sort.Order.desc("id")));
        Page<VoipCagri> sonuc = cagriRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (VoipCagri c : sonuc.getContent()) icerik.add(cagriFullMap(sirketId, c));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> aramaDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return detayMap(sirketId, cagriBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> aramaDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String hamDurum = str(body.get("durum"));
        String yeniDurum = hamDurum == null ? "" : hamDurum.toUpperCase(Locale.ROOT);
        if (!DURUMLAR.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        VoipCagri cagri = cagriBul(sirketId, id);
        Set<String> izinli = GECISLER.getOrDefault(cagri.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + cagri.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        if ("CEVAPLANDI".equals(yeniDurum) && cagri.getCevaplanmaTarihi() == null) {
            cagri.setCevaplanmaTarihi(now);
        }
        if ("TAMAMLANDI".equals(yeniDurum) || "CEVAPSIZ".equals(yeniDurum) || "MESGUL".equals(yeniDurum)) {
            cagri.setBitisTarihi(now);
            if (body.containsKey("sureSn") && body.get("sureSn") != null) {
                Integer sure = tamsayi(body.get("sureSn"));
                if (sure == null || sure < 0) throw new BusinessException("Sure negatif olamaz");
                cagri.setSureSn(sure);
            } else {
                cagri.setSureSn(saniye(cagri.getBaslangicTarihi(), now));
            }
        }
        if (body.containsKey("notlar")) {
            String notlar = str(body.get("notlar"));
            if (notlar != null && notlar.length() > 500) {
                throw new BusinessException("Notlar en fazla 500 karakter olabilir");
            }
            cagri.setNotlar(notlar);
        }
        if (body.containsKey("kayitUrl")) {
            String kayitUrl = str(body.get("kayitUrl"));
            if (kayitUrl != null && kayitUrl.length() > 500) {
                throw new BusinessException("Kayit URL en fazla 500 karakter olabilir");
            }
            cagri.setKayitUrl(kayitUrl);
        }
        cagri.setDurum(yeniDurum);
        cagri.setGuncellemeTarihi(now);
        cagriRepo.save(cagri);
        olayKaydet(sirketId, cagri.getId(), yeniDurum, "Durum guncellendi: " + yeniDurum, now);
        return detayMap(sirketId, cagri);
    }

    @Transactional
    public Map<String, Object> aramaNot(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        VoipCagri cagri = cagriBul(sirketId, id);
        if (body == null || (!body.containsKey("notlar") && !body.containsKey("kayitUrl"))) {
            throw new BusinessException("En az bir alan (notlar veya kayitUrl) zorunludur");
        }
        if (body.containsKey("notlar")) {
            String notlar = str(body.get("notlar"));
            if (notlar != null && notlar.length() > 500) {
                throw new BusinessException("Notlar en fazla 500 karakter olabilir");
            }
            cagri.setNotlar(notlar);
        }
        if (body.containsKey("kayitUrl")) {
            String kayitUrl = str(body.get("kayitUrl"));
            if (kayitUrl != null && kayitUrl.length() > 500) {
                throw new BusinessException("Kayit URL en fazla 500 karakter olabilir");
            }
            cagri.setKayitUrl(kayitUrl);
        }
        cagri.setGuncellemeTarihi(LocalDateTime.now());
        cagriRepo.save(cagri);
        return detayMap(sirketId, cagri);
    }

    // ---------------------------------------------------------------- webhook

    @Transactional
    public Map<String, Object> webhook(String anahtar, Map<String, Object> body) {
        if (!dolu(anahtar)) throw new ResourceNotFoundException("Gecersiz webhook anahtari");
        VoipAyar ayar = ayarRepo.findByGelenWebhookAnahtari(anahtar.trim()).orElse(null);
        if (ayar == null || !Boolean.TRUE.equals(ayar.getAktif()) || ayar.getSirketId() == null) {
            throw new ResourceNotFoundException("Gecersiz webhook anahtari");
        }
        Long sirketId = ayar.getSirketId();
        if (body == null) throw new BusinessException("Webhook verisi zorunludur");
        String hamOlay = str(body.get("olay"));
        String olay = hamOlay == null ? "" : hamOlay.toUpperCase(Locale.ROOT);
        if (!OLAYLAR.contains(olay)) {
            throw new BusinessException("Gecersiz cagri olayi: " + (hamOlay == null ? "" : hamOlay));
        }
        String saglayiciCagriId = str(body.get("saglayiciCagriId"));
        if (saglayiciCagriId == null) throw new BusinessException("saglayiciCagriId zorunludur");
        saglayiciCagriId = limit(saglayiciCagriId, 120);
        LocalDateTime now = LocalDateTime.now();

        if ("GELEN_ARAMA".equals(olay)) {
            VoipCagri mevcut = cagriRepo.findFirstBySirketIdAndSaglayiciCagriIdAndYonOrderByIdAsc(
                    sirketId, saglayiciCagriId, "GELEN").orElse(null);
            if (mevcut != null) {
                Map<String, Object> yanit = new LinkedHashMap<>();
                yanit.put("cagri", cagriFullMap(sirketId, mevcut));
                yanit.put("olay", "GELEN_ARAMA");
                yanit.put("mevcutMu", true);
                return yanit;
            }
            String karsiTaraf = str(body.get("karsiTaraf"));
            if (karsiTaraf == null) throw new BusinessException("karsiTaraf zorunludur");
            karsiTaraf = limit(karsiTaraf, 60);
            String karsiAd = limit(str(body.get("karsiAd")), 200);
            LocalDateTime baslangic = baslangicTarihiCoz(body.get("baslangicTarihi"), now);
            Long musteriCariId = tamsayiLong(body.get("musteriCariId"));
            if (musteriCariId != null) {
                CariHesap cari = cariRepo.findById(musteriCariId).orElse(null);
                if (cari == null || !sirketId.equals(cari.getSirketId())) {
                    throw new BusinessException("Cari hesap bulunamadi");
                }
            } else {
                musteriCariId = telefonlaCariBul(sirketId, karsiTaraf);
            }
            String dahiliNo = str(body.get("dahiliNo"));
            if (dahiliNo == null) dahiliNo = ayar.getDahiliNo();
            dahiliNo = limit(dahiliNo, 40);
            String saglayici = dolu(ayar.getSaglayici()) ? ayar.getSaglayici() : "OZEL";
            String disaridan = jsonYaz(body);
            LocalDateTime olusturma = now;
            VoipCagri cagri = cagriRepo.save(VoipCagri.builder()
                    .sirketId(sirketId)
                    .cagriNo(seriNoServisi.cagriNoUret(sirketId))
                    .yon("GELEN")
                    .durum("CALIYOR")
                    .karsiTaraf(karsiTaraf)
                    .karsiAd(karsiAd)
                    .musteriCariId(musteriCariId)
                    .dahiliNo(dahiliNo)
                    .baslangicTarihi(baslangic)
                    .sureSn(0)
                    .saglayici(saglayici)
                    .saglayiciCagriId(saglayiciCagriId)
                    .disaridanGelenVeri(disaridan)
                    .olusturmaTarihi(olusturma)
                    .version(0L)
                    .build());
            olayKaydet(sirketId, cagri.getId(), "GELEN_ARAMA", "Gelen arama", now);
            Map<String, Object> yanit = new LinkedHashMap<>();
            yanit.put("cagri", cagriFullMap(sirketId, cagri));
            yanit.put("olay", "GELEN_ARAMA");
            yanit.put("mevcutMu", false);
            return yanit;
        }

        VoipCagri cagri = cagriRepo.findFirstBySirketIdAndSaglayiciCagriIdOrderByIdDesc(
                sirketId, saglayiciCagriId).orElse(null);
        if (cagri == null) throw new ResourceNotFoundException("Cagri bulunamadi");
        String hedefDurum = olay;
        if (hedefDurum.equals(cagri.getDurum())) {
            Map<String, Object> yanit = new LinkedHashMap<>();
            yanit.put("cagri", cagriFullMap(sirketId, cagri));
            yanit.put("olay", olay);
            yanit.put("mevcutMu", true);
            return yanit;
        }
        if ("CEVAPLANDI".equals(hedefDurum)) {
            cagri.setDurum("CEVAPLANDI");
            if (cagri.getCevaplanmaTarihi() == null) cagri.setCevaplanmaTarihi(now);
        } else {
            cagri.setDurum(hedefDurum);
            cagri.setBitisTarihi(now);
            if (body.containsKey("sureSn") && body.get("sureSn") != null) {
                Integer sure = tamsayi(body.get("sureSn"));
                if (sure == null || sure < 0) throw new BusinessException("Sure negatif olamaz");
                cagri.setSureSn(sure);
            } else {
                cagri.setSureSn(saniye(cagri.getBaslangicTarihi(), now));
            }
        }
        if (body.containsKey("kayitUrl")) {
            String kayitUrl = str(body.get("kayitUrl"));
            if (kayitUrl != null && kayitUrl.length() > 500) {
                throw new BusinessException("Kayit URL en fazla 500 karakter olabilir");
            }
            cagri.setKayitUrl(kayitUrl);
        }
        if (body.containsKey("notlar")) {
            String notlar = str(body.get("notlar"));
            if (notlar != null && notlar.length() > 500) {
                throw new BusinessException("Notlar en fazla 500 karakter olabilir");
            }
            cagri.setNotlar(notlar);
        }
        cagri.setGuncellemeTarihi(now);
        cagriRepo.save(cagri);
        String aciklama = str(body.get("aciklama"));
        if (!dolu(aciklama)) aciklama = "Webhook: " + olay;
        olayKaydet(sirketId, cagri.getId(), olay, limit(aciklama, 500), now);
        Map<String, Object> yanit = new LinkedHashMap<>();
        yanit.put("cagri", cagriFullMap(sirketId, cagri));
        yanit.put("olay", olay);
        yanit.put("mevcutMu", false);
        return yanit;
    }

    // ---------------------------------------------------------------- kullanicilar / cariler

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kullanicilar(Long sirketId) {
        sirketZorunlu(sirketId);
        List<Kullanici> aktifler = new ArrayList<>();
        for (Kullanici k : kullaniciRepo.findBySirketId(sirketId)) {
            if (Boolean.TRUE.equals(k.getActive())) aktifler.add(k);
        }
        aktifler.sort((a, b) -> kullaniciAd(a).compareToIgnoreCase(kullaniciAd(b)));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Kullanici k : aktifler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", k.getId());
            m.put("ad", kullaniciAd(k));
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cariler(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        List<CariHesap> cariler = cariRepo.aramaAdaylari(sirketId, desen(q), PageRequest.of(0, 50));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (CariHesap c : cariler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("ad", c.getAd());
            m.put("telefon", c.getTelefon());
            m.put("email", c.getEmail());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- yardimcilar

    private VoipCagri cagriBul(Long sirketId, Long id) {
        return cagriRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Cagri", id));
    }

    private Map<String, Object> detayMap(Long sirketId, VoipCagri c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cagri", cagriFullMap(sirketId, c));
        List<Map<String, Object>> olaylar = new ArrayList<>();
        for (VoipOlay o : olayRepo.findBySirketIdAndCagriIdOrderByOlusturmaTarihiDescIdDesc(sirketId, c.getId())) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.getId());
            om.put("olay", o.getOlay());
            om.put("aciklama", o.getAciklama());
            om.put("olusturmaTarihi", o.getOlusturmaTarihi());
            olaylar.add(om);
        }
        m.put("olaylar", olaylar);
        return m;
    }

    private Map<String, Object> cagriFullMap(Long sirketId, VoipCagri c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("cagriNo", c.getCagriNo());
        m.put("yon", c.getYon());
        m.put("durum", c.getDurum());
        m.put("karsiTaraf", c.getKarsiTaraf());
        m.put("karsiAd", c.getKarsiAd());
        m.put("musteriCariId", c.getMusteriCariId());
        m.put("musteriAd", musteriAd(sirketId, c.getMusteriCariId()));
        m.put("kullaniciId", c.getKullaniciId());
        m.put("kullaniciAd", kullaniciAdBul(sirketId, c.getKullaniciId()));
        m.put("dahiliNo", c.getDahiliNo());
        m.put("baslangicTarihi", c.getBaslangicTarihi());
        m.put("cevaplanmaTarihi", c.getCevaplanmaTarihi());
        m.put("bitisTarihi", c.getBitisTarihi());
        m.put("sureSn", c.getSureSn());
        m.put("kayitUrl", c.getKayitUrl());
        m.put("notlar", c.getNotlar());
        m.put("saglayici", c.getSaglayici());
        m.put("saglayiciCagriId", c.getSaglayiciCagriId());
        m.put("disaridanGelenVeri", c.getDisaridanGelenVeri());
        m.put("olusturanKullaniciId", c.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", c.getOlusturmaTarihi());
        m.put("guncellemeTarihi", c.getGuncellemeTarihi());
        return m;
    }

    private String musteriAd(Long sirketId, Long cariId) {
        if (cariId == null) return null;
        CariHesap cari = cariRepo.findById(cariId).orElse(null);
        if (cari == null || !sirketId.equals(cari.getSirketId())) return null;
        return cari.getAd();
    }

    private String kullaniciAdBul(Long sirketId, Long kullaniciId) {
        if (kullaniciId == null) return null;
        Kullanici k = kullaniciRepo.findById(kullaniciId).orElse(null);
        if (k == null) return null;
        if (k.getSirketId() != null && !sirketId.equals(k.getSirketId())) return null;
        return kullaniciAd(k);
    }

    private String kullaniciAd(Kullanici k) {
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    private void olayKaydet(Long sirketId, Long cagriId, String olay, String aciklama, LocalDateTime zaman) {
        olayRepo.save(VoipOlay.builder()
                .sirketId(sirketId)
                .cagriId(cagriId)
                .olay(limit(olay, 30))
                .aciklama(limit(aciklama, 500))
                .olusturmaTarihi(zaman != null ? zaman : LocalDateTime.now())
                .build());
    }

    private Long telefonlaCariBul(Long sirketId, String telefon) {
        if (!dolu(telefon)) return null;
        for (CariHesap c : cariRepo.findBySirketIdOrderByAdAsc(sirketId)) {
            if (telefonEslesir(telefon, c.getTelefon()) || telefonEslesir(telefon, c.getYetkiliTelefon())) {
                return c.getId();
            }
        }
        return null;
    }

    private static boolean telefonEslesir(String a, String b) {
        String da = sadeceRakam(a);
        String db = sadeceRakam(b);
        if (da.isEmpty() || db.isEmpty()) return false;
        String sa = da.length() >= 10 ? da.substring(da.length() - 10) : da;
        String sb = db.length() >= 10 ? db.substring(db.length() - 10) : db;
        return sa.equals(sb);
    }

    private static String sadeceRakam(String s) {
        if (s == null) return "";
        return s.replaceAll("[^0-9]", "");
    }

    private LocalDateTime baslangicTarihiCoz(Object deger, LocalDateTime varsayilan) {
        if (deger == null || String.valueOf(deger).isBlank()) return varsayilan;
        String s = String.valueOf(deger).trim();
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(s).atStartOfDay();
            } catch (DateTimeParseException e2) {
                throw new BusinessException("Gecersiz baslangic tarihi: " + s);
            }
        }
    }

    private LocalDateTime tarihBaslangicDeger(String deger) {
        if (!dolu(deger)) return null;
        try {
            return LocalDate.parse(deger.trim()).atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BusinessException("Gecersiz tarih: " + deger);
        }
    }

    private LocalDateTime tarihBitisDeger(String deger) {
        if (!dolu(deger)) return null;
        try {
            return LocalDate.parse(deger.trim()).plusDays(1).atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BusinessException("Gecersiz tarih: " + deger);
        }
    }

    private String jsonYaz(Map<String, Object> veri) {
        try {
            return limit(objectMapper.writeValueAsString(veri), 4000);
        } catch (Exception e) {
            log.warn("Webhook verisi JSON olarak yazilamadi: {}", e.getMessage());
            return null;
        }
    }

    private static int saniye(LocalDateTime baslangic, LocalDateTime bitis) {
        if (baslangic == null || bitis == null) return 0;
        long sn = Duration.between(baslangic, bitis).getSeconds();
        if (sn <= 0) return 0;
        return sn > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sn;
    }

    private String apiUrlDogrula(String url) {
        if (url == null || url.isBlank()) return null;
        String t = url.trim();
        if (!t.startsWith("http://") && !t.startsWith("https://")) {
            throw new BusinessException("API URL http:// veya https:// ile baslamalidir");
        }
        if (t.length() > 300) throw new BusinessException("API URL en fazla 300 karakter olabilir");
        return t;
    }

    private static String maskele(String anahtar) {
        if (anahtar == null || anahtar.isBlank()) return null;
        String son = anahtar.length() <= 4 ? anahtar : anahtar.substring(anahtar.length() - 4);
        return "****" + son;
    }

    private static String str(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    private static Boolean boolDeger(Object o) {
        if (o == null) return null;
        if (o instanceof Boolean b) return b;
        String s = String.valueOf(o).trim();
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        return null;
    }

    private static Integer tamsayi(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Long tamsayiLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static boolean dolu(String s) {
        return s != null && !s.isBlank();
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi zorunludur");
    }

    private static String desen(String q) {
        if (q == null || q.isBlank()) return null;
        String t = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut, Sort sort) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, sort);
    }
}
