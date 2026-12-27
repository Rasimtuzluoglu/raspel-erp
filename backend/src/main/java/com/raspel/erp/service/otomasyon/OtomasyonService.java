package com.raspel.erp.service.otomasyon;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.otomasyon.OtomasyonKuralCalisma;
import com.raspel.erp.entity.otomasyon.OtomasyonKuralCalismaLog;
import com.raspel.erp.entity.otomasyon.OtomasyonKural;
import com.raspel.erp.entity.otomasyon.OtomasyonOlay;
import com.raspel.erp.entity.ozelalan.OzelAlanDeger;
import com.raspel.erp.entity.sistem.Bildirim;
import com.raspel.erp.entity.sistem.Gorev;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.otomasyon.OtomasyonKuralCalismaLogRepository;
import com.raspel.erp.repository.otomasyon.OtomasyonKuralCalismaRepository;
import com.raspel.erp.repository.otomasyon.OtomasyonKuralRepository;
import com.raspel.erp.repository.otomasyon.OtomasyonOlayRepository;
import com.raspel.erp.repository.sistem.BildirimRepository;
import com.raspel.erp.repository.sistem.GorevRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.ozelalan.OzelAlanService;
import com.raspel.erp.service.sistem.EmailService;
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

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** Otomasyon kural motoru: kurallar, outbox olaylari, kuyruk isleme ve calisma gecmisi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class OtomasyonService {

    public static final List<String> VARLIK_TURLERI = OzelAlanService.VARLIK_TURLERI;
    public static final Set<String> VARLIK_TURU_SET = Set.copyOf(VARLIK_TURLERI);
    public static final List<String> OLAYLAR = List.of("OLUSTURULDU", "GUNCELLENDI", "SILINDI", "DURUM_DEGISTI");
    public static final List<String> OPERATORLER = List.of(
            "ESITTIR", "ESIT_DEGIL", "ICERIR", "ICERMEZ", "BUYUK", "KUCUK",
            "BUYUK_ESIT", "KUCUK_ESIT", "BOS", "DOLU", "ICINDE");
    public static final List<String> AKSIYON_TIPLERI = List.of(
            "BILDIRIM_OLUSTUR", "GOREV_OLUSTUR", "OZEL_ALAN_GUNCELLE", "EPOSTA_GONDER", "OLAY_YAYINLA");
    public static final List<String> KURAL_DURUMLARI = List.of("AKTIF", "PASIF");
    public static final List<String> OLAY_DURUMLARI = List.of("BEKLIYOR", "ISLENDI", "HATA", "ATLANDI");
    public static final List<String> CALISMA_DURUMLARI = List.of("BEKLIYOR", "ISLENIYOR", "TAMAMLANDI", "HATA", "ATLANDI");
    public static final List<String> CALISMA_MODLARI = List.of("CANLI", "DRY_RUN");
    public static final int MAX_DERINLIK = 3;
    private static final Pattern EPOSTA_REGEX = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final OtomasyonKuralRepository kuralRepo;
    private final OtomasyonOlayRepository olayRepo;
    private final OtomasyonKuralCalismaRepository calismaRepo;
    private final OtomasyonKuralCalismaLogRepository logRepo;
    private final KullaniciRepository kullaniciRepo;
    private final BildirimRepository bildirimRepo;
    private final GorevRepository gorevRepo;
    private final OzelAlanService ozelAlanService;
    private final EmailService emailService;
    private final SeriNoServisi seriNoServisi;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("toplamKural", kuralRepo.countBySirketId(sirketId));
        m.put("aktifKural", kuralRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("pasifKural", kuralRepo.countBySirketIdAndDurum(sirketId, "PASIF"));
        m.put("bekleyenOlay", olayRepo.countBySirketIdAndDurum(sirketId, "BEKLIYOR"));
        m.put("islenenOlay", olayRepo.countBySirketIdAndDurum(sirketId, "ISLENDI"));
        m.put("hataOlay", olayRepo.countBySirketIdAndDurum(sirketId, "HATA"));
        m.put("toplamCalisma", calismaRepo.countBySirketId(sirketId));
        m.put("son24SaatCalisma", calismaRepo.countBySirketIdAndOlusturmaTarihiAfter(
                sirketId, LocalDateTime.now().minusHours(24)));
        m.put("basariliCalisma", calismaRepo.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"));
        m.put("hataliCalisma", calismaRepo.countBySirketIdAndDurum(sirketId, "HATA"));
        return m;
    }

    // ---------------------------------------------------------------- kurallar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> kurallar(Long sirketId, String durum, String varlikTuru, String q,
                                              int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String durumNorm = null;
        if (durum != null && !durum.isBlank()) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!KURAL_DURUMLARI.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        String varlikNorm = null;
        if (varlikTuru != null && !varlikTuru.isBlank()) varlikNorm = varlikTuruDogrula(varlikTuru);
        String desen = desen(q);
        String sonDurum = durumNorm;
        String sonVarlik = varlikNorm;
        Specification<OtomasyonKural> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (sonVarlik != null) kosullar.add(cb.equal(root.get("varlikTuru"), sonVarlik));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("kuralNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.asc("oncelik"), Sort.Order.asc("id")));
        Page<OtomasyonKural> sonuc = kuralRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (OtomasyonKural k : sonuc.getContent()) {
            List<Map<String, Object>> kosullar = kosulListeOku(k.getKosullarJson());
            List<Map<String, Object>> aksiyonlar = aksiyonListeOku(k.getAksiyonlarJson());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", k.getId());
            m.put("kuralNo", k.getKuralNo());
            m.put("ad", k.getAd());
            m.put("aciklama", k.getAciklama());
            m.put("varlikTuru", k.getVarlikTuru());
            m.put("olay", k.getOlay());
            m.put("durum", k.getDurum());
            m.put("oncelik", k.getOncelik());
            m.put("kosulSayisi", kosullar.size());
            m.put("aksiyonSayisi", aksiyonlar.size());
            m.put("olusturmaTarihi", k.getOlusturmaTarihi());
            m.put("guncellemeTarihi", k.getGuncellemeTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> kuralDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return kuralDetayMap(kuralBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> kuralOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kural bilgileri zorunludur");
        KuralVerisi veri = kuralVerisiCoz(sirketId, body);
        LocalDateTime now = LocalDateTime.now();
        OtomasyonKural kural = OtomasyonKural.builder()
                .sirketId(sirketId)
                .kuralNo(seriNoServisi.otomasyonKuralNoUret(sirketId))
                .ad(veri.ad)
                .aciklama(veri.aciklama)
                .varlikTuru(veri.varlikTuru)
                .olay(veri.olay)
                .kosullarJson(jsonYaz(veri.kosullar))
                .aksiyonlarJson(jsonYaz(veri.aksiyonlar))
                .oncelik(veri.oncelik)
                .durum(veri.durum)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build();
        kural = kuralRepo.save(kural);
        return kuralDetayMap(kural);
    }

    @Transactional
    public Map<String, Object> kuralGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kural bilgileri zorunludur");
        OtomasyonKural kural = kuralBul(sirketId, id);
        KuralVerisi veri = kuralVerisiCoz(sirketId, body);
        kural.setAd(veri.ad);
        kural.setAciklama(veri.aciklama);
        kural.setVarlikTuru(veri.varlikTuru);
        kural.setOlay(veri.olay);
        kural.setKosullarJson(jsonYaz(veri.kosullar));
        kural.setAksiyonlarJson(jsonYaz(veri.aksiyonlar));
        kural.setOncelik(veri.oncelik);
        kural.setDurum(veri.durum);
        kural.setGuncellemeTarihi(LocalDateTime.now());
        kuralRepo.save(kural);
        return kuralDetayMap(kural);
    }

    @Transactional
    public Map<String, Object> kuralDurum(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String durum = metin(body.get("durum"));
        durum = durum == null ? "" : durum.trim().toUpperCase(Locale.ROOT);
        if (!KURAL_DURUMLARI.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
        OtomasyonKural kural = kuralBul(sirketId, id);
        kural.setDurum(durum);
        kural.setGuncellemeTarihi(LocalDateTime.now());
        kuralRepo.save(kural);
        return kuralDetayMap(kural);
    }

    @Transactional
    public Map<String, Object> kuralSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        OtomasyonKural kural = kuralBul(sirketId, id);
        if (calismaRepo.existsBySirketIdAndKuralId(sirketId, id)) {
            throw new BusinessException("Calisma gecmisi bulunan kural silinemez, pasiflestirin");
        }
        kuralRepo.delete(kural);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    private record KuralVerisi(String ad, String aciklama, String varlikTuru, String olay,
                               List<Map<String, Object>> kosullar, List<Map<String, Object>> aksiyonlar,
                               int oncelik, String durum) {
    }

    private KuralVerisi kuralVerisiCoz(Long sirketId, Map<String, Object> body) {
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kural adi zorunludur");
        ad = ad.trim();
        if (ad.length() > 250) throw new BusinessException("Kural adi en fazla 250 karakter olabilir");
        String aciklama = metin(body.get("aciklama"));
        if (aciklama != null) aciklama = aciklama.isBlank() ? null : aciklama;
        String varlikTuru = varlikTuruDogrula(metin(body.get("varlikTuru")));
        String olay = olayDogrula(metin(body.get("olay")));

        List<Map<String, Object>> kosullar = new ArrayList<>();
        Object rawKosullar = body.get("kosullar");
        if (rawKosullar != null) {
            if (!(rawKosullar instanceof List<?> liste)) throw new BusinessException("Kosullar liste olmalidir");
            for (Object item : liste) {
                if (!(item instanceof Map<?, ?> km)) throw new BusinessException("Kosul formati gecersiz");
                Map<String, Object> k = kosulNormallestir(km);
                kosullar.add(k);
            }
        }

        Object rawAksiyonlar = body.get("aksiyonlar");
        if (!(rawAksiyonlar instanceof List<?> aListe) || aListe.isEmpty()) {
            throw new BusinessException("En az bir aksiyon zorunludur");
        }
        if (aListe.size() > 20) throw new BusinessException("En fazla 20 aksiyon eklenebilir");
        List<Map<String, Object>> aksiyonlar = new ArrayList<>();
        for (Object item : aListe) {
            if (!(item instanceof Map<?, ?> am)) throw new BusinessException("Aksiyon formati gecersiz");
            aksiyonlar.add(aksiyonNormallestir(sirketId, am));
        }

        int oncelik = 100;
        if (body.get("oncelik") != null) {
            Integer p = tamsayiCoz(body.get("oncelik"));
            if (p == null) throw new BusinessException("Oncelik sayisal olmalidir");
            if (p < 1 || p > 1000) throw new BusinessException("Oncelik 1 ile 1000 arasinda olmalidir");
            oncelik = p;
        }
        String durum = "AKTIF";
        if (body.get("durum") != null) {
            durum = metin(body.get("durum")).trim().toUpperCase(Locale.ROOT);
            if (!KURAL_DURUMLARI.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        return new KuralVerisi(ad, aciklama, varlikTuru, olay, kosullar, aksiyonlar, oncelik, durum);
    }

    private Map<String, Object> kosulNormallestir(Map<?, ?> km) {
        String alan = km.get("alan") == null ? "" : String.valueOf(km.get("alan")).trim();
        if (alan.isEmpty()) throw new BusinessException("Kosul alani zorunludur");
        if (alan.length() > 120) throw new BusinessException("Kosul alani en fazla 120 karakter olabilir");
        String operator = km.get("operator") == null ? "" : String.valueOf(km.get("operator")).trim().toUpperCase(Locale.ROOT);
        if (!OPERATORLER.contains(operator)) throw new BusinessException("Gecersiz operator: " + operator);
        Object deger = km.get("deger");
        if (!"BOS".equals(operator) && !"DOLU".equals(operator)) {
            if (deger == null || (deger instanceof String s && s.trim().isEmpty())
                    || (deger instanceof Collection<?> c && c.isEmpty())) {
                throw new BusinessException("Kosul degeri zorunludur: " + alan);
            }
        }
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("alan", alan);
        k.put("operator", operator);
        k.put("deger", deger);
        return k;
    }

    private Map<String, Object> aksiyonNormallestir(Long sirketId, Map<?, ?> am) {
        String tip = am.get("tip") == null ? "" : String.valueOf(am.get("tip")).trim().toUpperCase(Locale.ROOT);
        if (!AKSIYON_TIPLERI.contains(tip)) throw new BusinessException("Gecersiz aksiyon tipi: " + tip);
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("tip", tip);
        switch (tip) {
            case "BILDIRIM_OLUSTUR" -> {
                Long kid = longZorunlu(am.get("kullaniciId"), "Bildirim icin kullaniciId zorunludur");
                kullaniciBul(sirketId, kid);
                String baslik = zorunluMetin(am.get("baslik"), "Bildirim basligi zorunludur", 150);
                String mesaj = zorunluMetin(am.get("mesaj"), "Bildirim mesaji zorunludur", 500);
                a.put("kullaniciId", kid);
                a.put("baslik", baslik);
                a.put("mesaj", mesaj);
            }
            case "GOREV_OLUSTUR" -> {
                String baslik = zorunluMetin(am.get("baslik"), "Gorev basligi zorunludur", 200);
                a.put("baslik", baslik);
                if (am.get("aciklama") != null) {
                    String aciklama = String.valueOf(am.get("aciklama")).trim();
                    if (!aciklama.isEmpty()) {
                        if (aciklama.length() > 1000) throw new BusinessException("Gorev aciklamasi en fazla 1000 karakter olabilir");
                        a.put("aciklama", aciklama);
                    }
                }
                if (am.get("atanan") != null) {
                    String atanan = String.valueOf(am.get("atanan")).trim();
                    if (!atanan.isEmpty()) {
                        if (atanan.length() > 100) throw new BusinessException("Atanan en fazla 100 karakter olabilir");
                        a.put("atanan", atanan);
                    }
                }
                if (am.get("atananKullaniciId") != null) {
                    Long kid = longZorunlu(am.get("atananKullaniciId"), "Atanan kullanici id gecersiz");
                    kullaniciBul(sirketId, kid);
                    a.put("atananKullaniciId", kid);
                }
                if (am.get("bitis") != null && !String.valueOf(am.get("bitis")).isBlank()) {
                    String bitis = String.valueOf(am.get("bitis")).trim();
                    try {
                        LocalDate.parse(bitis);
                    } catch (DateTimeParseException e) {
                        throw new BusinessException("Gecersiz bitis tarihi: " + bitis);
                    }
                    a.put("bitis", bitis);
                }
                if (am.get("projeId") != null) {
                    Long projeId = sayiOpsiyonel(am.get("projeId"));
                    if (projeId != null) a.put("projeId", projeId);
                }
                if (am.get("personelId") != null) {
                    Long personelId = sayiOpsiyonel(am.get("personelId"));
                    if (personelId != null) a.put("personelId", personelId);
                }
            }
            case "OZEL_ALAN_GUNCELLE" -> {
                String alanKodu = am.get("alanKodu") == null ? "" : String.valueOf(am.get("alanKodu")).trim();
                if (alanKodu.isEmpty()) throw new BusinessException("Alan kodu zorunludur");
                if (alanKodu.length() > 60) throw new BusinessException("Alan kodu en fazla 60 karakter olabilir");
                a.put("alanKodu", alanKodu);
                a.put("deger", am.get("deger"));
                if (am.get("idempotencyKey") != null && !String.valueOf(am.get("idempotencyKey")).isBlank()) {
                    String ik = String.valueOf(am.get("idempotencyKey")).trim();
                    if (ik.length() > 80) throw new BusinessException("Aksiyon idempotency anahtari en fazla 80 karakter olabilir");
                    a.put("idempotencyKey", ik);
                }
            }
            case "EPOSTA_GONDER" -> {
                String alici = zorunluMetin(am.get("alici"), "Alici e-posta adresi zorunludur", 255);
                if (!EPOSTA_REGEX.matcher(alici).matches()) throw new BusinessException("Gecersiz alici e-posta adresi: " + alici);
                String konu = zorunluMetin(am.get("konu"), "E-posta konusu zorunludur", 200);
                String icerik = metin(am.get("icerik"));
                if (icerik == null || icerik.isBlank()) throw new BusinessException("E-posta icerigi zorunludur");
                if (icerik.length() > 5000) throw new BusinessException("E-posta icerigi en fazla 5000 karakter olabilir");
                boolean html = true;
                if (am.get("html") != null) html = bool(am.get("html"));
                a.put("alici", alici);
                a.put("konu", konu);
                a.put("icerik", icerik);
                a.put("html", html);
            }
            case "OLAY_YAYINLA" -> {
                String varlikTuru = varlikTuruDogrula(metin(am.get("varlikTuru")));
                String olay = olayDogrula(metin(am.get("olay")));
                String kayitId = zorunluMetin(am.get("kayitId"), "Kayit id zorunludur", 80);
                a.put("varlikTuru", varlikTuru);
                a.put("olay", olay);
                a.put("kayitId", kayitId);
                Object veri = am.get("veri");
                if (veri != null) {
                    if (veri instanceof Map<?, ?> vm) {
                        a.put("veri", new LinkedHashMap<>(vm));
                    } else if (veri instanceof String s && (s.trim().startsWith("{") || s.trim().startsWith("["))) {
                        a.put("veri", s);
                    } else {
                        throw new BusinessException("Olay verisi map olmalidir");
                    }
                }
                if (am.get("idempotencyKey") != null && !String.valueOf(am.get("idempotencyKey")).isBlank()) {
                    String ik = String.valueOf(am.get("idempotencyKey")).trim();
                    if (ik.length() > 80) throw new BusinessException("Aksiyon idempotency anahtari en fazla 80 karakter olabilir");
                    a.put("idempotencyKey", ik);
                }
            }
            default -> throw new BusinessException("Gecersiz aksiyon tipi: " + tip);
        }
        return a;
    }

    private Map<String, Object> kuralDetayMap(OtomasyonKural k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("kuralNo", k.getKuralNo());
        m.put("ad", k.getAd());
        m.put("aciklama", k.getAciklama());
        m.put("varlikTuru", k.getVarlikTuru());
        m.put("olay", k.getOlay());
        m.put("durum", k.getDurum());
        m.put("oncelik", k.getOncelik());
        m.put("kosullar", kosulListeOku(k.getKosullarJson()));
        m.put("aksiyonlar", aksiyonListeOku(k.getAksiyonlarJson()));
        m.put("olusturmaTarihi", k.getOlusturmaTarihi());
        m.put("guncellemeTarihi", k.getGuncellemeTarihi());
        return m;
    }

    // ---------------------------------------------------------------- dry-run

    @Transactional
    public Map<String, Object> dene(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Deneme bilgileri zorunludur");
        OtomasyonKural kural = kuralBul(sirketId, id);
        String kayitId = metin(body.get("kayitId"));
        if (kayitId == null || kayitId.isBlank()) throw new BusinessException("Kayit id zorunludur");
        kayitId = kayitId.trim();
        if (kayitId.length() > 80) throw new BusinessException("Kayit id en fazla 80 karakter olabilir");

        Map<String, Object> kullaniciVeri = new LinkedHashMap<>();
        Object rawVeri = body.get("veri");
        if (rawVeri != null) {
            if (!(rawVeri instanceof Map<?, ?> vm)) throw new BusinessException("Veri formati gecersiz");
            for (Map.Entry<?, ?> e : vm.entrySet()) {
                kullaniciVeri.put(String.valueOf(e.getKey()), e.getValue());
            }
        }
        String olay = kural.getOlay();
        if (body.get("olay") != null && !String.valueOf(body.get("olay")).isBlank()) {
            olay = olayDogrula(String.valueOf(body.get("olay")));
        }
        Map<String, Object> degerlendirmeVeri = veriMap(kullaniciVeri, kayitId, kural.getVarlikTuru(), olay);
        List<Map<String, Object>> kosullar = kosulListeOku(kural.getKosullarJson());
        KosulSonuc kosulSonuc = kosullariDegerlendir(kosullar, degerlendirmeVeri);
        List<Map<String, Object>> aksiyonlar = aksiyonListeOku(kural.getAksiyonlarJson());
        List<Map<String, Object>> simule = new ArrayList<>();
        for (Map<String, Object> a : aksiyonlar) {
            String tip = String.valueOf(a.get("tip"));
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("tip", tip);
            s.put("hedef", simulasyonHedef(a));
            s.put("mesaj", simulasyonMesaj(tip));
            s.put("simule", true);
            simule.add(s);
        }
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("kosulSonucu", kosulSonuc.sonuc);
        sonuc.put("kosulDetaylari", kosulSonuc.detaylar);
        sonuc.put("simuleAksiyonlar", simule);
        sonuc.put("kayitId", kayitId);
        sonuc.put("olay", olay);
        OtomasyonKuralCalisma calisma = OtomasyonKuralCalisma.builder()
                .sirketId(sirketId)
                .kuralId(kural.getId())
                .kuralAd(kural.getAd())
                .olayId(null)
                .tetikleyiciVarlik(kural.getVarlikTuru())
                .kayitId(kayitId)
                .olay(olay)
                .mod("DRY_RUN")
                .durum("TAMAMLANDI")
                .idempotencyKey("dry:" + kural.getId() + ":" + UUID.randomUUID())
                .derinlik(0)
                .tetikleyiciVeri(jsonYaz(kullaniciVeri))
                .sonuc(jsonYaz(sonuc))
                .baslangicTarihi(now)
                .bitisTarihi(now)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .build();
        calisma = calismaRepo.save(calisma);
        for (Map<String, Object> s : simule) {
            logRepo.save(OtomasyonKuralCalismaLog.builder()
                    .sirketId(sirketId)
                    .calismaId(calisma.getId())
                    .kuralId(kural.getId())
                    .aksiyonTip(String.valueOf(s.get("tip")))
                    .hedef(limit(String.valueOf(s.get("hedef")), 120))
                    .basarili(true)
                    .mesaj(limit(String.valueOf(s.get("mesaj")), 600))
                    .olusturmaTarihi(now)
                    .build());
        }
        Map<String, Object> sonucYanit = new LinkedHashMap<>();
        sonucYanit.put("kuralId", kural.getId());
        sonucYanit.put("kuralAd", kural.getAd());
        sonucYanit.put("kayitId", kayitId);
        sonucYanit.put("olay", olay);
        sonucYanit.put("kosulSonucu", kosulSonuc.sonuc);
        sonucYanit.put("kosulDetaylari", kosulSonuc.detaylar);
        sonucYanit.put("simuleAksiyonlar", simule);
        sonucYanit.put("calismaId", calisma.getId());
        return sonucYanit;
    }

    private String simulasyonHedef(Map<String, Object> a) {
        String tip = String.valueOf(a.get("tip"));
        return switch (tip) {
            case "BILDIRIM_OLUSTUR" -> "kullanici:" + a.get("kullaniciId");
            case "GOREV_OLUSTUR" -> "gorev:" + a.get("baslik");
            case "OZEL_ALAN_GUNCELLE" -> "alan:" + a.get("alanKodu");
            case "EPOSTA_GONDER" -> String.valueOf(a.get("alici"));
            case "OLAY_YAYINLA" -> a.get("varlikTuru") + ":" + a.get("kayitId");
            default -> "";
        };
    }

    private String simulasyonMesaj(String tip) {
        return switch (tip) {
            case "BILDIRIM_OLUSTUR" -> "Bildirim olusturulacak (simulasyon)";
            case "GOREV_OLUSTUR" -> "Gorev olusturulacak (simulasyon)";
            case "OZEL_ALAN_GUNCELLE" -> "Ozel alan guncellenecek (simulasyon)";
            case "EPOSTA_GONDER" -> "E-posta gonderilecek (simulasyon)";
            case "OLAY_YAYINLA" -> "Olay yayinlanacak (simulasyon)";
            default -> "Aksiyon calistirilacak (simulasyon)";
        };
    }

    // ---------------------------------------------------------------- olaylar

    @Transactional
    public Map<String, Object> olayYayinla(Long sirketId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Olay bilgileri zorunludur");
        String varlikTuru = varlikTuruDogrula(metin(body.get("varlikTuru")));
        String olay = olayDogrula(metin(body.get("olay")));
        String kayitId = metin(body.get("kayitId"));
        if (kayitId == null || kayitId.isBlank()) throw new BusinessException("Kayit id zorunludur");
        kayitId = kayitId.trim();
        if (kayitId.length() > 80) throw new BusinessException("Kayit id en fazla 80 karakter olabilir");
        String idempotencyKey = metin(body.get("idempotencyKey"));
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = UUID.randomUUID().toString();
        } else {
            idempotencyKey = idempotencyKey.trim();
            if (idempotencyKey.length() > 160) {
                throw new BusinessException("Idempotency anahtari en fazla 160 karakter olabilir");
            }
        }
        OtomasyonOlay mevcut = olayRepo.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (mevcut != null) {
            if (!mevcut.getSirketId().equals(sirketId)) {
                throw new BusinessException("Idempotency anahtari zaten kullanilmis");
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("olayId", mevcut.getId());
            m.put("durum", mevcut.getDurum());
            m.put("mevcutMu", true);
            m.put("mesaj", "Mevcut olay (idempotent)");
            return m;
        }
        int derinlik = 0;
        if (body.get("derinlik") != null) {
            Integer d = tamsayiCoz(body.get("derinlik"));
            if (d == null) throw new BusinessException("Derinlik sayisal olmalidir");
            if (d < 0) throw new BusinessException("Derinlik negatif olamaz");
            derinlik = d;
        }
        String veri = veriJson(body.get("veri"));
        LocalDateTime now = LocalDateTime.now();
        OtomasyonOlay olayKaydi = OtomasyonOlay.builder()
                .sirketId(sirketId)
                .olayTuru(varlikTuru + "." + olay)
                .varlikTuru(varlikTuru)
                .kayitId(kayitId)
                .olay(olay)
                .veri(veri)
                .durum("BEKLIYOR")
                .idempotencyKey(idempotencyKey)
                .derinlik(derinlik)
                .denemeSayisi(0)
                .olusturmaTarihi(now)
                .build();
        olayKaydi = olayRepo.save(olayKaydi);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("olayId", olayKaydi.getId());
        m.put("durum", olayKaydi.getDurum());
        m.put("mevcutMu", false);
        m.put("mesaj", "Olay kuyruga alindi");
        return m;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> olaylar(Long sirketId, String durum, String varlikTuru, String q,
                                             int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String durumNorm = null;
        if (durum != null && !durum.isBlank()) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!OLAY_DURUMLARI.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        String varlikNorm = null;
        if (varlikTuru != null && !varlikTuru.isBlank()) varlikNorm = varlikTuruDogrula(varlikTuru);
        String desen = desen(q);
        String sonDurum = durumNorm;
        String sonVarlik = varlikNorm;
        Specification<OtomasyonOlay> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (sonVarlik != null) kosullar.add(cb.equal(root.get("varlikTuru"), sonVarlik));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("olayTuru")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("kayitId")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("idempotencyKey")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        Page<OtomasyonOlay> sonuc = olayRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (OtomasyonOlay o : sonuc.getContent()) icerik.add(olayOzetMap(o));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> olayDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        OtomasyonOlay o = olayBul(sirketId, id);
        Map<String, Object> om = olayOzetMap(o);
        om.put("veri", jsonParseObj(o.getVeri()));
        List<Map<String, Object>> calismalar = new ArrayList<>();
        for (OtomasyonKuralCalisma c : calismaRepo.findByOlayIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(id, sirketId)) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("id", c.getId());
            cm.put("kuralId", c.getKuralId());
            cm.put("kuralAd", c.getKuralAd());
            cm.put("mod", c.getMod());
            cm.put("durum", c.getDurum());
            cm.put("derinlik", c.getDerinlik());
            cm.put("idempotencyKey", c.getIdempotencyKey());
            cm.put("hataMesaji", c.getHataMesaji());
            cm.put("sonuc", jsonParseObj(c.getSonuc()));
            cm.put("olusturmaTarihi", c.getOlusturmaTarihi());
            calismalar.add(cm);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("olay", om);
        m.put("calismalar", calismalar);
        return m;
    }

    @Transactional
    public Map<String, Object> olaylariIsle(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        int limit = 50;
        if (body != null && body.get("limit") != null) {
            Integer l = tamsayiCoz(body.get("limit"));
            if (l == null) throw new BusinessException("Limit sayisal olmalidir");
            limit = l;
        }
        limit = Math.max(1, Math.min(200, limit));
        List<OtomasyonOlay> bekleyenler = olayRepo.findBySirketIdAndDurumOrderByOlusturmaTarihiAscIdAsc(
                sirketId, "BEKLIYOR", PageRequest.of(0, limit));
        int islenen = 0, basarili = 0, hatali = 0, atlanan = 0;
        List<Map<String, Object>> olaySonuclari = new ArrayList<>();
        for (OtomasyonOlay olay : bekleyenler) {
            int derinlik = olay.getDerinlik() == null ? 0 : olay.getDerinlik();
            LocalDateTime simdi = LocalDateTime.now();
            if (derinlik >= MAX_DERINLIK) {
                olay.setDurum("ATLANDI");
                olay.setHataMesaji("Dongu korumasi: maksimum derinlik asildi");
                olay.setIslemeTarihi(simdi);
                olay.setDenemeSayisi((olay.getDenemeSayisi() == null ? 0 : olay.getDenemeSayisi()) + 1);
                olayRepo.save(olay);
                atlanan++;
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("olayId", olay.getId());
                r.put("durum", "ATLANDI");
                r.put("tetiklenenKuralSayisi", 0);
                r.put("hataMesaji", olay.getHataMesaji());
                olaySonuclari.add(r);
                continue;
            }
            int tetiklenen = 0;
            String ilkHata = null;
            boolean hataVar = false;
            List<OtomasyonKural> kurallar = kuralRepo
                    .findBySirketIdAndVarlikTuruAndOlayAndDurumOrderByOncelikAscIdAsc(
                            sirketId, olay.getVarlikTuru(), olay.getOlay(), "AKTIF");
            for (OtomasyonKural kural : kurallar) {
                String idempotencyKey = "olay:" + olay.getId() + ":kural:" + kural.getId();
                OtomasyonKuralCalisma mevcutCalisma = calismaRepo.findByIdempotencyKey(idempotencyKey).orElse(null);
                if (mevcutCalisma != null) {
                    if (!"ATLANDI".equals(mevcutCalisma.getDurum())) tetiklenen++;
                    if ("HATA".equals(mevcutCalisma.getDurum())) {
                        hataVar = true;
                        if (ilkHata == null) ilkHata = mevcutCalisma.getHataMesaji();
                    }
                    continue;
                }
                LocalDateTime baslangic = LocalDateTime.now();
                OtomasyonKuralCalisma calisma = calismaRepo.save(OtomasyonKuralCalisma.builder()
                        .sirketId(sirketId)
                        .kuralId(kural.getId())
                        .kuralAd(kural.getAd())
                        .olayId(olay.getId())
                        .tetikleyiciVarlik(olay.getVarlikTuru())
                        .kayitId(olay.getKayitId())
                        .olay(olay.getOlay())
                        .mod("CANLI")
                        .durum("ISLENIYOR")
                        .idempotencyKey(idempotencyKey)
                        .derinlik(derinlik)
                        .tetikleyiciVeri(olay.getVeri())
                        .baslangicTarihi(baslangic)
                        .olusturanKullaniciId(kullaniciId)
                        .olusturmaTarihi(baslangic)
                        .build());
                Map<String, Object> veriMap = olayVeriMap(olay);
                List<Map<String, Object>> kosullar = kosulListeOku(kural.getKosullarJson());
                KosulSonuc kosulSonuc = kosullariDegerlendir(kosullar, veriMap);
                if (!kosulSonuc.sonuc) {
                    Map<String, Object> sonuc = new LinkedHashMap<>();
                    sonuc.put("kosulSonucu", false);
                    sonuc.put("kosulDetaylari", kosulSonuc.detaylar);
                    calisma.setDurum("ATLANDI");
                    calisma.setSonuc(jsonYaz(sonuc));
                    calisma.setBitisTarihi(LocalDateTime.now());
                    calisma.setHataMesaji(null);
                    calismaRepo.save(calisma);
                    continue;
                }
                tetiklenen++;
                List<Map<String, Object>> aksiyonlar = aksiyonListeOku(kural.getAksiyonlarJson());
                List<Map<String, Object>> aksiyonSonuclari = new ArrayList<>();
                boolean aksiyonHatasi = false;
                String aksiyonHataMesaji = null;
                for (int i = 0; i < aksiyonlar.size(); i++) {
                    Map<String, Object> a = aksiyonlar.get(i);
                    String tip = String.valueOf(a.get("tip"));
                    String hedef = aksiyonHedef(a, olay);
                    Map<String, Object> ar = new LinkedHashMap<>();
                    ar.put("tip", tip);
                    ar.put("hedef", hedef);
                    boolean ok = true;
                    String mesaj;
                    Long referansId = null;
                    try {
                        ActionResult sonuc = aksiyonCalistir(sirketId, kullaniciId, olay, calisma, kural, a, i);
                        mesaj = sonuc.mesaj;
                        referansId = sonuc.referansId;
                    } catch (Exception e) {
                        ok = false;
                        mesaj = e.getMessage() != null && !e.getMessage().isBlank()
                                ? e.getMessage() : "Aksiyon calistirilamadi";
                        log.warn("Otomasyon aksiyonu basarisiz (kural={}, olay={}, tip={}): {}",
                                kural.getId(), olay.getId(), tip, mesaj);
                    }
                    ar.put("basarili", ok);
                    ar.put("mesaj", mesaj);
                    if (referansId != null) ar.put("referansId", referansId);
                    aksiyonSonuclari.add(ar);
                    logRepo.save(OtomasyonKuralCalismaLog.builder()
                            .sirketId(sirketId)
                            .calismaId(calisma.getId())
                            .kuralId(kural.getId())
                            .aksiyonTip(tip)
                            .hedef(limit(hedef, 120))
                            .basarili(ok)
                            .mesaj(limit(mesaj, 600))
                            .olusturmaTarihi(LocalDateTime.now())
                            .build());
                    if (!ok) {
                        aksiyonHatasi = true;
                        aksiyonHataMesaji = mesaj;
                        break;
                    }
                }
                Map<String, Object> sonuc = new LinkedHashMap<>();
                sonuc.put("kosulSonucu", true);
                sonuc.put("kosulDetaylari", kosulSonuc.detaylar);
                sonuc.put("aksiyonSonuclari", aksiyonSonuclari);
                if (aksiyonHatasi) {
                    calisma.setDurum("HATA");
                    calisma.setHataMesaji(aksiyonHataMesaji);
                    hataVar = true;
                    if (ilkHata == null) ilkHata = aksiyonHataMesaji;
                } else {
                    calisma.setDurum("TAMAMLANDI");
                }
                calisma.setSonuc(jsonYaz(sonuc));
                calisma.setBitisTarihi(LocalDateTime.now());
                calismaRepo.save(calisma);
            }
            olay.setDurum(hataVar ? "HATA" : "ISLENDI");
            olay.setHataMesaji(ilkHata);
            olay.setIslemeTarihi(LocalDateTime.now());
            olay.setDenemeSayisi((olay.getDenemeSayisi() == null ? 0 : olay.getDenemeSayisi()) + 1);
            olayRepo.save(olay);
            islenen++;
            if (hataVar) hatali++;
            else basarili++;
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("olayId", olay.getId());
            r.put("durum", olay.getDurum());
            r.put("tetiklenenKuralSayisi", tetiklenen);
            r.put("hataMesaji", ilkHata);
            olaySonuclari.add(r);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("islenen", islenen);
        m.put("basarili", basarili);
        m.put("hatali", hatali);
        m.put("atlanan", atlanan);
        m.put("olaylar", olaySonuclari);
        return m;
    }

    private record ActionResult(String mesaj, Long referansId) {
    }

    private ActionResult aksiyonCalistir(Long sirketId, Long kullaniciId, OtomasyonOlay olay,
                                         OtomasyonKuralCalisma calisma, OtomasyonKural kural,
                                         Map<String, Object> a, int index) {
        String tip = String.valueOf(a.get("tip"));
        LocalDateTime now = LocalDateTime.now();
        switch (tip) {
            case "BILDIRIM_OLUSTUR" -> {
                Long kid = sayiOpsiyonel(a.get("kullaniciId"));
                Kullanici k = kid != null ? kullaniciRepo.findById(kid).orElse(null) : null;
                String kullaniciAdi = k != null ? k.getUsername() : null;
                Bildirim b = Bildirim.builder()
                        .sirketId(sirketId)
                        .tur("OTOMASYON")
                        .kullaniciId(kid)
                        .kullaniciAdi(kullaniciAdi)
                        .baslik(limit(String.valueOf(a.get("baslik")), 200))
                        .mesaj(String.valueOf(a.get("mesaj")))
                        .okundu(false)
                        .olusturmaTarihi(now)
                        .build();
                b = bildirimRepo.save(b);
                return new ActionResult("Bildirim olusturuldu", b.getId());
            }
            case "GOREV_OLUSTUR" -> {
                String atanan = null;
                if (a.get("atanan") != null && !String.valueOf(a.get("atanan")).isBlank()) {
                    atanan = String.valueOf(a.get("atanan")).trim();
                } else if (a.get("atananKullaniciId") != null) {
                    Long kid = sayiOpsiyonel(a.get("atananKullaniciId"));
                    Kullanici k = kid != null ? kullaniciRepo.findById(kid).orElse(null) : null;
                    if (k == null) throw new BusinessException("Kullanici bulunamadi");
                    atanan = k.getDisplayName() != null && !k.getDisplayName().isBlank()
                            ? k.getDisplayName() : k.getUsername();
                }
                LocalDate bitis = null;
                if (a.get("bitis") != null && !String.valueOf(a.get("bitis")).isBlank()) {
                    bitis = LocalDate.parse(String.valueOf(a.get("bitis")));
                }
                Long projeId = sayiOpsiyonel(a.get("projeId"));
                Gorev g = Gorev.builder()
                        .projeId(projeId)
                        .ad(limit(String.valueOf(a.get("baslik")), 200))
                        .aciklama(a.get("aciklama") != null ? limit(String.valueOf(a.get("aciklama")), 1000) : null)
                        .durum("YAPILACAK")
                        .atanan(limit(atanan, 100))
                        .baslangic(LocalDate.now())
                        .bitis(bitis)
                        .olusturmaTarihi(now)
                        .build();
                g = gorevRepo.save(g);
                return new ActionResult("Gorev olusturuldu", g.getId());
            }
            case "OZEL_ALAN_GUNCELLE" -> {
                String alanKodu = String.valueOf(a.get("alanKodu"));
                OzelAlanDeger d = ozelAlanService.tekAlanDegeriAyarla(sirketId, kullaniciId,
                        olay.getVarlikTuru(), olay.getKayitId(), alanKodu, a.get("deger"));
                return new ActionResult("Ozel alan guncellendi", d != null ? d.getId() : null);
            }
            case "EPOSTA_GONDER" -> {
                if (!emailService.smtpYapilandirilmis()) {
                    throw new BusinessException("E-posta saglayicisi yapilandirilmamis (SMTP)");
                }
                boolean gonderildi = emailService.epostaHtmlGonder(
                        String.valueOf(a.get("alici")),
                        String.valueOf(a.get("konu")),
                        String.valueOf(a.get("icerik")));
                if (!gonderildi) throw new BusinessException("E-posta gonderilemedi");
                return new ActionResult("E-posta gonderildi", null);
            }
            case "OLAY_YAYINLA" -> {
                int yeniDerinlik = (olay.getDerinlik() == null ? 0 : olay.getDerinlik()) + 1;
                if (yeniDerinlik > MAX_DERINLIK) {
                    throw new BusinessException("Dongu korumasi: maksimum derinlik asildi");
                }
                String varlikTuru = String.valueOf(a.get("varlikTuru"));
                String yeniOlay = String.valueOf(a.get("olay"));
                String kayitId = String.valueOf(a.get("kayitId"));
                String ik = "zincir:" + olay.getId() + ":" + calisma.getId() + ":" + index;
                if (a.get("idempotencyKey") != null && !String.valueOf(a.get("idempotencyKey")).isBlank()) {
                    ik = ik + ":" + String.valueOf(a.get("idempotencyKey")).trim();
                }
                if (ik.length() > 160) ik = ik.substring(0, 160);
                OtomasyonOlay yeni = OtomasyonOlay.builder()
                        .sirketId(sirketId)
                        .olayTuru(varlikTuru + "." + yeniOlay)
                        .varlikTuru(varlikTuru)
                        .kayitId(kayitId)
                        .olay(yeniOlay)
                        .veri(veriJson(a.get("veri")))
                        .durum("BEKLIYOR")
                        .idempotencyKey(ik)
                        .derinlik(yeniDerinlik)
                        .denemeSayisi(0)
                        .olusturmaTarihi(now)
                        .build();
                yeni = olayRepo.save(yeni);
                return new ActionResult("Olay kuyruga alindi", yeni.getId());
            }
            default -> throw new BusinessException("Gecersiz aksiyon tipi: " + tip);
        }
    }

    private String aksiyonHedef(Map<String, Object> a, OtomasyonOlay olay) {
        String tip = String.valueOf(a.get("tip"));
        return switch (tip) {
            case "BILDIRIM_OLUSTUR" -> "kullanici:" + a.get("kullaniciId");
            case "GOREV_OLUSTUR" -> "gorev:" + a.get("baslik");
            case "OZEL_ALAN_GUNCELLE" -> "alan:" + a.get("alanKodu");
            case "EPOSTA_GONDER" -> String.valueOf(a.get("alici"));
            case "OLAY_YAYINLA" -> a.get("varlikTuru") + ":" + a.get("kayitId");
            default -> olay.getVarlikTuru() + ":" + olay.getKayitId();
        };
    }

    // ---------------------------------------------------------------- calismalar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> calismalar(Long sirketId, Long kuralId, String durum, String mod,
                                                int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String durumNorm = null;
        if (durum != null && !durum.isBlank()) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!CALISMA_DURUMLARI.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        String modNorm = null;
        if (mod != null && !mod.isBlank()) {
            modNorm = mod.trim().toUpperCase(Locale.ROOT);
            if (!CALISMA_MODLARI.contains(modNorm)) throw new BusinessException("Gecersiz mod: " + mod);
        }
        String sonDurum = durumNorm;
        String sonMod = modNorm;
        Specification<OtomasyonKuralCalisma> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (kuralId != null) kosullar.add(cb.equal(root.get("kuralId"), kuralId));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (sonMod != null) kosullar.add(cb.equal(root.get("mod"), sonMod));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        Page<OtomasyonKuralCalisma> sonuc = calismaRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (OtomasyonKuralCalisma c : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("kuralId", c.getKuralId());
            m.put("kuralAd", c.getKuralAd());
            m.put("tetikleyiciVarlik", c.getTetikleyiciVarlik());
            m.put("kayitId", c.getKayitId());
            m.put("olay", c.getOlay());
            m.put("mod", c.getMod());
            m.put("durum", c.getDurum());
            m.put("derinlik", c.getDerinlik());
            m.put("idempotencyKey", c.getIdempotencyKey());
            m.put("hataMesaji", c.getHataMesaji());
            m.put("baslangicTarihi", c.getBaslangicTarihi());
            m.put("bitisTarihi", c.getBitisTarihi());
            m.put("olusturmaTarihi", c.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> calismaDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        OtomasyonKuralCalisma c = calismaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Otomasyon calismasi", id));
        Map<String, Object> cm = new LinkedHashMap<>();
        cm.put("id", c.getId());
        cm.put("kuralId", c.getKuralId());
        cm.put("kuralAd", c.getKuralAd());
        cm.put("olayId", c.getOlayId());
        cm.put("tetikleyiciVarlik", c.getTetikleyiciVarlik());
        cm.put("kayitId", c.getKayitId());
        cm.put("olay", c.getOlay());
        cm.put("mod", c.getMod());
        cm.put("durum", c.getDurum());
        cm.put("derinlik", c.getDerinlik());
        cm.put("idempotencyKey", c.getIdempotencyKey());
        cm.put("tetikleyiciVeri", jsonParseObj(c.getTetikleyiciVeri()));
        cm.put("sonuc", jsonParseObj(c.getSonuc()));
        cm.put("baslangicTarihi", c.getBaslangicTarihi());
        cm.put("bitisTarihi", c.getBitisTarihi());
        cm.put("hataMesaji", c.getHataMesaji());
        cm.put("olusturanKullaniciId", c.getOlusturanKullaniciId());
        cm.put("olusturmaTarihi", c.getOlusturmaTarihi());
        List<Map<String, Object>> loglar = new ArrayList<>();
        for (OtomasyonKuralCalismaLog l : logRepo.findByCalismaIdOrderByOlusturmaTarihiAscIdAsc(id)) {
            Map<String, Object> lm = new LinkedHashMap<>();
            lm.put("id", l.getId());
            lm.put("aksiyonTip", l.getAksiyonTip());
            lm.put("hedef", l.getHedef());
            lm.put("basarili", l.getBasarili());
            lm.put("mesaj", l.getMesaj());
            lm.put("olusturmaTarihi", l.getOlusturmaTarihi());
            loglar.add(lm);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("calisma", cm);
        m.put("loglar", loglar);
        return m;
    }

    // ---------------------------------------------------------------- kullanicilar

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

    private String kullaniciAd(Kullanici k) {
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    // ---------------------------------------------------------------- kosul degerlendirme

    private record KosulSonuc(boolean sonuc, List<Map<String, Object>> detaylar) {
    }

    private KosulSonuc kosullariDegerlendir(List<Map<String, Object>> kosullar, Map<String, Object> veri) {
        List<Map<String, Object>> detaylar = new ArrayList<>();
        boolean tumu = true;
        for (Map<String, Object> k : kosullar) {
            String alan = k.get("alan") == null ? "" : String.valueOf(k.get("alan"));
            String operator = k.get("operator") == null ? "" : String.valueOf(k.get("operator")).toUpperCase(Locale.ROOT);
            Object beklenen = k.get("deger");
            Object gercek = veri.get(alan);
            boolean sonuc = operatorDegerlendir(operator, gercek, beklenen);
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("alan", alan);
            d.put("operator", operator);
            d.put("beklenen", beklenen);
            d.put("gercek", gercek);
            d.put("sonuc", sonuc);
            detaylar.add(d);
            if (!sonuc) tumu = false;
        }
        return new KosulSonuc(tumu, detaylar);
    }

    private boolean operatorDegerlendir(String operator, Object gercek, Object beklenen) {
        switch (operator) {
            case "ESITTIR", "ESIT_DEGIL" -> {
                boolean esit;
                if (gercek == null && beklenen == null) {
                    esit = true;
                } else if (gercek == null || beklenen == null) {
                    esit = false;
                } else {
                    BigDecimal a = bigDecimalDene(gercek);
                    BigDecimal b = bigDecimalDene(beklenen);
                    if (a != null && b != null) {
                        esit = a.compareTo(b) == 0;
                    } else {
                        esit = String.valueOf(gercek).trim().equalsIgnoreCase(String.valueOf(beklenen).trim());
                    }
                }
                return "ESITTIR".equals(operator) == esit;
            }
            case "ICERIR", "ICERMEZ" -> {
                boolean icerir = false;
                if (gercek != null) {
                    String g = String.valueOf(gercek).toLowerCase(Locale.ROOT);
                    String b = String.valueOf(beklenen == null ? "" : beklenen).toLowerCase(Locale.ROOT);
                    icerir = g.contains(b);
                }
                return "ICERIR".equals(operator) == icerir;
            }
            case "BUYUK", "KUCUK", "BUYUK_ESIT", "KUCUK_ESIT" -> {
                BigDecimal a = bigDecimalDene(gercek);
                BigDecimal b = bigDecimalDene(beklenen);
                if (a == null || b == null) return false;
                int cmp = a.compareTo(b);
                return switch (operator) {
                    case "BUYUK" -> cmp > 0;
                    case "KUCUK" -> cmp < 0;
                    case "BUYUK_ESIT" -> cmp >= 0;
                    case "KUCUK_ESIT" -> cmp <= 0;
                    default -> false;
                };
            }
            case "BOS" -> {
                return bosMu(gercek);
            }
            case "DOLU" -> {
                return !bosMu(gercek);
            }
            case "ICINDE" -> {
                if (gercek == null) return false;
                List<String> beklenenler = beklenenListe(beklenen);
                if (gercek instanceof Collection<?> c) {
                    for (Object el : c) {
                        if (el == null) continue;
                        String s = String.valueOf(el).trim();
                        for (String b : beklenenler) if (b.equalsIgnoreCase(s)) return true;
                    }
                    return false;
                }
                if (gercek.getClass().isArray()) {
                    int n = Array.getLength(gercek);
                    for (int i = 0; i < n; i++) {
                        Object el = Array.get(gercek, i);
                        if (el == null) continue;
                        String s = String.valueOf(el).trim();
                        for (String b : beklenenler) if (b.equalsIgnoreCase(s)) return true;
                    }
                    return false;
                }
                String g = String.valueOf(gercek).trim();
                for (String b : beklenenler) if (b.equalsIgnoreCase(g)) return true;
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    private boolean bosMu(Object gercek) {
        if (gercek == null) return true;
        if (gercek instanceof CharSequence cs) {
            String t = cs.toString().trim();
            return t.isEmpty() || "[]".equals(t);
        }
        if (gercek instanceof Collection<?> c) return c.isEmpty();
        if (gercek instanceof Map<?, ?> m) return m.isEmpty();
        if (gercek.getClass().isArray()) return Array.getLength(gercek) == 0;
        return false;
    }

    private List<String> beklenenListe(Object beklenen) {
        List<String> sonuc = new ArrayList<>();
        if (beklenen == null) return sonuc;
        if (beklenen instanceof Collection<?> c) {
            for (Object o : c) {
                if (o == null) continue;
                String s = String.valueOf(o).trim();
                if (!s.isEmpty()) sonuc.add(s);
            }
            return sonuc;
        }
        for (String p : String.valueOf(beklenen).split(",")) {
            String s = p.trim();
            if (!s.isEmpty()) sonuc.add(s);
        }
        return sonuc;
    }

    private BigDecimal bigDecimalDene(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal bd) return bd;
        if (v instanceof Boolean || v instanceof Collection<?> || v instanceof Map<?, ?>) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- yardimcilar

    private OtomasyonKural kuralBul(Long sirketId, Long id) {
        return kuralRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Otomasyon kurali", id));
    }

    private OtomasyonOlay olayBul(Long sirketId, Long id) {
        return olayRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Otomasyon olayi", id));
    }

    private Kullanici kullaniciBul(Long sirketId, Long id) {
        Kullanici k = kullaniciRepo.findById(id).orElse(null);
        if (k == null) throw new BusinessException("Kullanici bulunamadi");
        boolean ayni = k.getSirketId() != null && k.getSirketId().equals(sirketId);
        if (!ayni && k.getSirketler() != null) {
            ayni = k.getSirketler().stream().anyMatch(s -> s != null && s.getId() != null && s.getId().equals(sirketId));
        }
        if (!ayni) throw new BusinessException("Kullanici bulunamadi");
        return k;
    }

    private Map<String, Object> olayOzetMap(OtomasyonOlay o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("olayTuru", o.getOlayTuru());
        m.put("varlikTuru", o.getVarlikTuru());
        m.put("kayitId", o.getKayitId());
        m.put("olay", o.getOlay());
        m.put("durum", o.getDurum());
        m.put("idempotencyKey", o.getIdempotencyKey());
        m.put("derinlik", o.getDerinlik());
        m.put("denemeSayisi", o.getDenemeSayisi());
        m.put("hataMesaji", o.getHataMesaji());
        m.put("olusturmaTarihi", o.getOlusturmaTarihi());
        m.put("islemeTarihi", o.getIslemeTarihi());
        return m;
    }

    private Map<String, Object> olayVeriMap(OtomasyonOlay olay) {
        Map<String, Object> veri = parseMap(olay.getVeri());
        return veriMap(veri, olay.getKayitId(), olay.getVarlikTuru(), olay.getOlay());
    }

    private Map<String, Object> veriMap(Map<String, Object> veri, String kayitId, String varlikTuru, String olay) {
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("kayitId", kayitId);
        sonuc.put("varlikTuru", varlikTuru);
        sonuc.put("olay", olay);
        if (veri != null) sonuc.putAll(veri);
        return sonuc;
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try {
            Map<String, Object> m = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            return m != null ? m : new LinkedHashMap<>();
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private Object jsonParseObj(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return json;
        }
    }

    private String veriJson(Object veri) {
        if (veri == null) return null;
        if (veri instanceof String s) {
            String t = s.trim();
            if (t.isEmpty()) return null;
            if (t.startsWith("{") || t.startsWith("[")) return t;
        }
        try {
            return objectMapper.writeValueAsString(veri);
        } catch (Exception e) {
            throw new BusinessException("Veri JSON olarak serilestirilemedi");
        }
    }

    private List<Map<String, Object>> kosulListeOku(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            List<Map<String, Object>> l = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            return l != null ? l : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<Map<String, Object>> aksiyonListeOku(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            List<Map<String, Object>> l = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
            return l != null ? l : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String jsonYaz(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new BusinessException("JSON serilestirme hatasi");
        }
    }

    private String varlikTuruDogrula(String varlikTuru) {
        String norm = varlikTuru == null ? "" : varlikTuru.trim().toUpperCase(Locale.ROOT);
        if (norm.isEmpty()) throw new BusinessException("Varlik turu zorunludur");
        if (!VARLIK_TURU_SET.contains(norm)) throw new BusinessException("Gecersiz varlik turu: " + varlikTuru);
        return norm;
    }

    private String olayDogrula(String olay) {
        String norm = olay == null ? "" : olay.trim().toUpperCase(Locale.ROOT);
        if (norm.isEmpty()) throw new BusinessException("Olay zorunludur");
        if (!OLAYLAR.contains(norm)) throw new BusinessException("Gecersiz olay: " + olay);
        return norm;
    }

    private String zorunluMetin(Object v, String mesaj, int max) {
        String s = metin(v);
        if (s == null || s.isBlank()) throw new BusinessException(mesaj);
        s = s.trim();
        if (s.length() > max) throw new BusinessException(mesaj.replace("zorunludur", "en fazla " + max + " karakter olabilir"));
        return s;
    }

    private Long longZorunlu(Object v, String mesaj) {
        Long l = sayiOpsiyonel(v);
        if (l == null) throw new BusinessException(mesaj);
        return l;
    }

    private Long sayiOpsiyonel(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer tamsayiCoz(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean bool(Object v) {
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if ("true".equalsIgnoreCase(s) || "1".equals(s)) return true;
        if ("false".equalsIgnoreCase(s) || "0".equals(s)) return false;
        throw new BusinessException("Gecersiz boolean degeri: " + s);
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut, Sort sort) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, sort);
    }

    private static String desen(String q) {
        if (q == null || q.isBlank()) return null;
        String t = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi zorunludur");
    }
}

