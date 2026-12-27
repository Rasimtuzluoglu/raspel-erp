package com.raspel.erp.service.ozelalan;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.ozelalan.OzelAlan;
import com.raspel.erp.entity.ozelalan.OzelAlanDeger;
import com.raspel.erp.entity.ozelalan.OzelAlanFormDuzeni;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ozelalan.OzelAlanDegerRepository;
import com.raspel.erp.repository.ozelalan.OzelAlanFormDuzeniRepository;
import com.raspel.erp.repository.ozelalan.OzelAlanRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Ozel alan tanimlari, kayit degerleri ve form duzeni. */
@Service
@RequiredArgsConstructor
public class OzelAlanService {

    public static final List<String> VARLIK_TURLERI = List.of(
            "CARI", "STOK", "FATURA", "PERSONEL", "PROJE", "SIPARIS", "GOREV");
    public static final Set<String> VARLIK_TURU_SET = Set.copyOf(VARLIK_TURLERI);
    public static final List<String> ALAN_TIPLERI = List.of(
            "METIN", "METIN_UZUN", "SAYI", "TARIH", "TARIH_SAAT", "BOOLEAN",
            "SECIM", "COKLU_SECIM", "EPOSTA", "TELEFON", "URL");
    private static final Pattern ALAN_KODU_REGEX = Pattern.compile("^[a-z][a-z0-9_]{1,59}$");
    private static final Pattern EPOSTA_REGEX = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFON_REGEX = Pattern.compile("^[0-9+()\\-\\s]{7,40}$");

    private final OzelAlanRepository alanRepo;
    private final OzelAlanDegerRepository degerRepo;
    private final OzelAlanFormDuzeniRepository formRepo;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- meta

    public List<Map<String, Object>> varlikTurleri() {
        Map<String, String> adlar = new LinkedHashMap<>();
        adlar.put("CARI", "Cari Hesap");
        adlar.put("STOK", "Stok");
        adlar.put("FATURA", "Fatura");
        adlar.put("PERSONEL", "Personel");
        adlar.put("PROJE", "Proje");
        adlar.put("SIPARIS", "Sipariş");
        adlar.put("GOREV", "Görev");
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Map.Entry<String, String> e : adlar.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kod", e.getKey());
            m.put("ad", e.getValue());
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("varlikTuruSayisi", alanRepo.varlikTuruSayisi(sirketId));
        m.put("alanSayisi", alanRepo.countBySirketId(sirketId));
        m.put("aktifAlan", alanRepo.countBySirketIdAndAktifTrue(sirketId));
        m.put("degerSayisi", degerRepo.countBySirketId(sirketId));
        m.put("formDuzeniSayisi", formRepo.countBySirketId(sirketId));
        return m;
    }

    // ---------------------------------------------------------------- alanlar

    @Transactional(readOnly = true)
    public List<Map<String, Object>> alanlar(Long sirketId, String varlikTuru, String q, Boolean aktif) {
        sirketZorunlu(sirketId);
        String varlikNorm = varlikTuru != null && !varlikTuru.isBlank() ? varlikTuruDogrula(varlikTuru) : null;
        String desen = desen(q);
        Specification<OzelAlan> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (varlikNorm != null) kosullar.add(cb.equal(root.get("varlikTuru"), varlikNorm));
            if (aktif != null) kosullar.add(cb.equal(root.get("aktif"), aktif));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("alanKodu")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("etiket")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(0, 5000, Sort.by(
                Sort.Order.asc("sira"), Sort.Order.asc("etiket"), Sort.Order.asc("id")));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (OzelAlan a : alanRepo.findAll(spec, pageable).getContent()) {
            sonuc.add(alanMap(a));
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> alanDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return alanMap(alanBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> alanOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Alan bilgileri zorunludur");
        String varlikTuru = varlikTuruDogrula(metin(body.get("varlikTuru")));
        String alanKodu = alanKoduDogrula(metin(body.get("alanKodu")));
        if (alanRepo.existsBySirketIdAndVarlikTuruAndAlanKodu(sirketId, varlikTuru, alanKodu)) {
            throw new BusinessException("Bu varlik turunde alan kodu zaten mevcut");
        }
        OzelAlan alan = OzelAlan.builder()
                .sirketId(sirketId)
                .varlikTuru(varlikTuru)
                .alanKodu(alanKodu)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        alanDoldur(alan, body, true);
        alan = alanRepo.save(alan);
        return alanMap(alan);
    }

    @Transactional
    public Map<String, Object> alanGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Alan bilgileri zorunludur");
        OzelAlan alan = alanBul(sirketId, id);
        if (body.get("varlikTuru") != null) {
            String varlikTuru = varlikTuruDogrula(metin(body.get("varlikTuru")));
            if (!varlikTuru.equals(alan.getVarlikTuru())) {
                throw new BusinessException("Varlik turu ve alan kodu degistirilemez");
            }
        }
        if (body.get("alanKodu") != null) {
            String alanKodu = metin(body.get("alanKodu")).trim().toLowerCase(Locale.ROOT);
            if (!alanKodu.equals(alan.getAlanKodu())) {
                throw new BusinessException("Varlik turu ve alan kodu degistirilemez");
            }
        }
        String eskiTip = alan.getAlanTipi();
        alanDoldur(alan, body, false);
        if (!alan.getAlanTipi().equals(eskiTip) && degerRepo.existsByAlanIdAndSirketId(alan.getId(), sirketId)) {
            throw new BusinessException("Deger girilmis alan tipi degistirilemez");
        }
        alan.setGuncellemeTarihi(LocalDateTime.now());
        alanRepo.save(alan);
        return alanMap(alan);
    }

    @Transactional
    public Map<String, Object> alanSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        OzelAlan alan = alanBul(sirketId, id);
        if (degerRepo.existsByAlanIdAndSirketId(alan.getId(), sirketId)) {
            throw new BusinessException("Deger girilmis alan silinemez, pasiflestirin");
        }
        alanRepo.delete(alan);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    private void alanDoldur(OzelAlan alan, Map<String, Object> body, boolean yeni) {
        String etiket = metin(body.get("etiket"));
        if (etiket == null || etiket.isBlank()) throw new BusinessException("Etiket zorunludur");
        etiket = etiket.trim();
        if (etiket.length() > 150) throw new BusinessException("Etiket en fazla 150 karakter olabilir");

        String alanTipi = metin(body.get("alanTipi"));
        if (alanTipi == null || alanTipi.isBlank()) {
            alanTipi = yeni ? "METIN" : alan.getAlanTipi();
        } else {
            alanTipi = alanTipi.trim().toUpperCase(Locale.ROOT);
        }
        if (!ALAN_TIPLERI.contains(alanTipi)) {
            throw new BusinessException("Gecersiz alan tipi: " + alanTipi);
        }

        boolean zorunlu = body.containsKey("zorunlu") && body.get("zorunlu") != null
                ? bool(body.get("zorunlu"))
                : (!yeni && alan.getZorunlu() != null ? alan.getZorunlu() : false);

        boolean secenekli = "SECIM".equals(alanTipi) || "COKLU_SECIM".equals(alanTipi);
        List<String> secenekler = null;
        if (secenekli) {
            secenekler = seceneklerCoz(body.get("secenekler"));
            if (secenekler.isEmpty()) {
                throw new BusinessException("Secim tipleri icin en az bir secenek zorunludur");
            }
        }

        String varsayilanDeger;
        if (body.containsKey("varsayilanDeger")) {
            varsayilanDeger = varsayilanCoz(body.get("varsayilanDeger"), alanTipi, secenekler);
        } else if (!yeni) {
            varsayilanDeger = alan.getVarsayilanDeger();
            if (varsayilanDeger != null) {
                varsayilanDeger = varsayilanCoz(varsayilanDeger, alanTipi, secenekler);
            }
        } else {
            varsayilanDeger = null;
        }
        if (varsayilanDeger != null && varsayilanDeger.length() > 500) {
            throw new BusinessException("Varsayilan deger en fazla 500 karakter olabilir");
        }

        String dogrulamaJson;
        if (body.containsKey("dogrulama")) {
            dogrulamaJson = dogrulamaCoz(body.get("dogrulama"));
        } else if (!yeni) {
            dogrulamaJson = alan.getDogrulamaJson();
        } else {
            dogrulamaJson = null;
        }

        Integer sira;
        if (body.containsKey("sira") && body.get("sira") != null) {
            sira = tamsayi(body.get("sira"), "Sira");
        } else {
            sira = yeni ? 0 : (alan.getSira() != null ? alan.getSira() : 0);
        }
        boolean aktif = body.containsKey("aktif") && body.get("aktif") != null
                ? bool(body.get("aktif"))
                : (yeni || alan.getAktif() == null ? true : alan.getAktif());

        alan.setEtiket(etiket);
        alan.setAlanTipi(alanTipi);
        alan.setZorunlu(zorunlu);
        alan.setVarsayilanDeger(varsayilanDeger);
        alan.setSeceneklerJson(secenekli ? jsonYaz(secenekler) : null);
        alan.setDogrulamaJson(dogrulamaJson);
        alan.setSira(sira);
        alan.setAktif(aktif);
    }

    private List<String> seceneklerCoz(Object raw) {
        if (!(raw instanceof Collection<?> c)) {
            if (raw == null) return List.of();
            throw new BusinessException("Secenekler liste olmalidir");
        }
        Set<String> sonuc = new LinkedHashSet<>();
        for (Object o : c) {
            if (o == null) continue;
            String s = String.valueOf(o).trim();
            if (!s.isEmpty()) sonuc.add(s);
        }
        return new ArrayList<>(sonuc);
    }

    @SuppressWarnings("unchecked")
    private String varsayilanCoz(Object raw, String alanTipi, List<String> secenekler) {
        if (raw == null) return null;
        if ("SECIM".equals(alanTipi)) {
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            if (secenekler == null || !secenekler.contains(s)) {
                throw new BusinessException("Gecersiz varsayilan deger: " + s);
            }
            return s;
        }
        if ("COKLU_SECIM".equals(alanTipi)) {
            List<String> values = cokluSecimListe(raw);
            if (values.isEmpty()) return null;
            if (secenekler == null) throw new BusinessException("Gecersiz varsayilan deger");
            for (String v : values) {
                if (!secenekler.contains(v)) throw new BusinessException("Gecersiz varsayilan deger: " + v);
            }
            List<String> sirali = new ArrayList<>();
            for (String sec : secenekler) if (values.contains(sec)) sirali.add(sec);
            return jsonYaz(sirali);
        }
        String s = String.valueOf(raw).trim();
        return s.isEmpty() ? null : s;
    }

    private String dogrulamaCoz(Object raw) {
        if (raw == null) return null;
        if (!(raw instanceof Map<?, ?> map)) {
            throw new BusinessException("Dogrulama formati gecersiz");
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        if (map.containsKey("min") && map.get("min") != null) {
            BigDecimal min = sayisalCoz(map.get("min"));
            if (min == null) throw new BusinessException("Dogrulama min degeri sayisal olmalidir");
            sonuc.put("min", min);
        }
        if (map.containsKey("max") && map.get("max") != null) {
            BigDecimal max = sayisalCoz(map.get("max"));
            if (max == null) throw new BusinessException("Dogrulama max degeri sayisal olmalidir");
            sonuc.put("max", max);
        }
        if (map.containsKey("regex") && map.get("regex") != null) {
            String regex = String.valueOf(map.get("regex"));
            try {
                Pattern.compile(regex);
            } catch (PatternSyntaxException e) {
                throw new BusinessException("Gecersiz regex");
            }
            sonuc.put("regex", regex);
        }
        return sonuc.isEmpty() ? null : jsonYaz(sonuc);
    }

    // ---------------------------------------------------------------- degerler

    @Transactional(readOnly = true)
    public Map<String, Object> degerlerGet(Long sirketId, String varlikTuru, String kayitId) {
        sirketZorunlu(sirketId);
        String varlikNorm = varlikTuruZorunlu(varlikTuru);
        String kayit = kayitIdZorunlu(kayitId);
        List<OzelAlan> alanlar = alanRepo
                .findBySirketIdAndVarlikTuruAndAktifTrueOrderBySiraAscEtiketAscIdAsc(sirketId, varlikNorm);
        Map<Long, String> degerler = new LinkedHashMap<>();
        for (OzelAlanDeger d : degerRepo.findBySirketIdAndVarlikTuruAndKayitId(sirketId, varlikNorm, kayit)) {
            degerler.put(d.getAlanId(), d.getDeger());
        }
        List<Map<String, Object>> alanList = new ArrayList<>();
        for (OzelAlan a : alanlar) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("alanId", a.getId());
            m.put("alanKodu", a.getAlanKodu());
            m.put("etiket", a.getEtiket());
            m.put("alanTipi", a.getAlanTipi());
            m.put("zorunlu", a.getZorunlu());
            m.put("secenekler", seceneklerOku(a));
            m.put("dogrulama", dogrulamaOku(a));
            m.put("deger", degerler.get(a.getId()));
            alanList.add(m);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("varlikTuru", varlikNorm);
        sonuc.put("kayitId", kayit);
        sonuc.put("alanlar", alanList);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> degerlerKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Deger bilgileri zorunludur");
        String varlikNorm = varlikTuruZorunlu(metin(body.get("varlikTuru")));
        String kayit = kayitIdZorunlu(metin(body.get("kayitId")));
        Object rawDegerler = body.get("degerler");
        Map<?, ?> degerler;
        if (rawDegerler == null) {
            degerler = Map.of();
        } else if (rawDegerler instanceof Map<?, ?> m) {
            degerler = m;
        } else {
            throw new BusinessException("Degerler map olmalidir");
        }

        List<OzelAlan> alanlar = alanRepo
                .findBySirketIdAndVarlikTuruAndAktifTrueOrderBySiraAscEtiketAscIdAsc(sirketId, varlikNorm);
        Map<String, OzelAlan> kodMap = new LinkedHashMap<>();
        for (OzelAlan a : alanlar) kodMap.put(a.getAlanKodu(), a);
        Map<Long, OzelAlanDeger> mevcut = new LinkedHashMap<>();
        for (OzelAlanDeger d : degerRepo.findBySirketIdAndVarlikTuruAndKayitId(sirketId, varlikNorm, kayit)) {
            mevcut.put(d.getAlanId(), d);
        }

        Set<String> islenenKodlar = new LinkedHashSet<>();
        for (Map.Entry<?, ?> e : degerler.entrySet()) {
            String hamKod = e.getKey() == null ? "" : String.valueOf(e.getKey()).trim();
            OzelAlan alan = kodMap.get(hamKod);
            if (alan == null) alan = kodMap.get(hamKod.toLowerCase(Locale.ROOT));
            if (alan == null) throw new BusinessException("Bilinmeyen alan kodu: " + hamKod);
            islenenKodlar.add(alan.getAlanKodu());
            String normalize = degerNormalizeVeDogrula(alan, e.getValue());
            if (normalize == null) {
                if (Boolean.TRUE.equals(alan.getZorunlu())) {
                    throw new BusinessException("Zorunlu alan bos birakilamaz: " + alan.getEtiket());
                }
                OzelAlanDeger eski = mevcut.remove(alan.getId());
                if (eski != null) degerRepo.delete(eski);
                continue;
            }
            degerUpsert(sirketId, kullaniciId, varlikNorm, kayit, alan, normalize, mevcut.get(alan.getId()));
            // mevcutMap guncel referansi tut (id gerekmiyor, yeniden cekilmesin diye isaretle)
        }
        for (OzelAlan a : alanlar) {
            if (!Boolean.TRUE.equals(a.getZorunlu())) continue;
            if (islenenKodlar.contains(a.getAlanKodu())) continue;
            OzelAlanDeger mevcutDeger = mevcut.get(a.getId());
            if (mevcutDeger == null || mevcutDeger.getDeger() == null || mevcutDeger.getDeger().trim().isEmpty()) {
                throw new BusinessException("Zorunlu alan eksik: " + a.getEtiket());
            }
        }
        return degerlerGet(sirketId, varlikNorm, kayit);
    }

    private void degerUpsert(Long sirketId, Long kullaniciId, String varlikTuru, String kayitId,
                             OzelAlan alan, String normalize, OzelAlanDeger mevcut) {
        LocalDateTime now = LocalDateTime.now();
        OzelAlanDeger kayit = mevcut;
        if (kayit == null) {
            kayit = degerRepo.findByAlanIdAndKayitId(alan.getId(), kayitId).orElse(null);
        }
        if (kayit == null) {
            kayit = OzelAlanDeger.builder()
                    .sirketId(sirketId)
                    .alanId(alan.getId())
                    .varlikTuru(varlikTuru)
                    .kayitId(kayitId)
                    .deger(normalize)
                    .olusturanKullaniciId(kullaniciId)
                    .guncellemeKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .guncellemeTarihi(now)
                    .version(0L)
                    .build();
        } else {
            kayit.setSirketId(sirketId);
            kayit.setVarlikTuru(varlikTuru);
            kayit.setKayitId(kayitId);
            kayit.setDeger(normalize);
            kayit.setGuncellemeKullaniciId(kullaniciId);
            kayit.setGuncellemeTarihi(now);
        }
        degerRepo.save(kayit);
    }

    /**
     * Otomasyon aksiyonu icin tek alan degeri dogrula ve upsert et.
     * Diger zorunlu alanlarin eksiklik kontrolu yapilmaz.
     */
    @Transactional
    public OzelAlanDeger tekAlanDegeriAyarla(Long sirketId, Long kullaniciId, String varlikTuru,
                                              String kayitId, String alanKodu, Object hamDeger) {
        sirketZorunlu(sirketId);
        String varlikNorm = varlikTuruZorunlu(varlikTuru);
        String kayit = kayitIdZorunlu(kayitId);
        String kod = alanKodu == null ? "" : alanKodu.trim();
        OzelAlan alan = alanRepo
                .findBySirketIdAndVarlikTuruAndAlanKoduAndAktifTrue(sirketId, varlikNorm, kod)
                .or(() -> alanRepo.findBySirketIdAndVarlikTuruAndAlanKoduAndAktifTrue(
                        sirketId, varlikNorm, kod.toLowerCase(Locale.ROOT)))
                .orElseThrow(() -> new BusinessException("Ozel alan bulunamadi: " + kod));
        String normalize = degerNormalizeVeDogrula(alan, hamDeger);
        OzelAlanDeger mevcut = degerRepo.findByAlanIdAndKayitId(alan.getId(), kayit).orElse(null);
        if (normalize == null) {
            if (Boolean.TRUE.equals(alan.getZorunlu())) {
                throw new BusinessException("Zorunlu alan bos birakilamaz: " + alan.getEtiket());
            }
            if (mevcut != null) {
                degerRepo.delete(mevcut);
            }
            return null;
        }
        if (mevcut == null) {
            mevcut = OzelAlanDeger.builder()
                    .sirketId(sirketId)
                    .alanId(alan.getId())
                    .varlikTuru(varlikNorm)
                    .kayitId(kayit)
                    .deger(normalize)
                    .olusturanKullaniciId(kullaniciId)
                    .guncellemeKullaniciId(kullaniciId)
                    .olusturmaTarihi(LocalDateTime.now())
                    .guncellemeTarihi(LocalDateTime.now())
                    .version(0L)
                    .build();
        } else {
            mevcut.setDeger(normalize);
            mevcut.setGuncellemeKullaniciId(kullaniciId);
            mevcut.setGuncellemeTarihi(LocalDateTime.now());
        }
        return degerRepo.save(mevcut);
    }

    private String degerNormalizeVeDogrula(OzelAlan alan, Object raw) {
        String tip = alan.getAlanTipi() == null ? "METIN" : alan.getAlanTipi();
        if (tip.equals("METIN") || tip.equals("METIN_UZUN") || tip.equals("EPOSTA")
                || tip.equals("TELEFON") || tip.equals("URL")) {
            if (raw == null) return null;
            if (raw instanceof Collection<?> c && c.isEmpty()) return null;
            if (raw instanceof Map<?, ?>) throw new BusinessException("Gecersiz deger: " + alan.getEtiket());
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            int max = "METIN_UZUN".equals(tip) ? 5000 : 500;
            if (s.length() > max) {
                throw new BusinessException(alan.getEtiket() + " en fazla " + max + " karakter olabilir");
            }
            if ("EPOSTA".equals(tip) && !EPOSTA_REGEX.matcher(s).matches()) {
                throw new BusinessException("Gecersiz e-posta adresi: " + s);
            }
            if ("TELEFON".equals(tip)) {
                if (s.length() > 40 || !TELEFON_REGEX.matcher(s).matches()) {
                    throw new BusinessException("Gecersiz telefon numarasi: " + s);
                }
            }
            if ("URL".equals(tip) && !(s.startsWith("http://") || s.startsWith("https://"))) {
                throw new BusinessException("Gecersiz URL: " + s);
            }
            metinDogrulamaUygula(alan, s);
            return s;
        }
        if (tip.equals("SAYI")) {
            if (raw == null) return null;
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            BigDecimal bd;
            try {
                bd = new BigDecimal(s);
            } catch (NumberFormatException e) {
                throw new BusinessException("Gecersiz sayi degeri: " + s);
            }
            sayisalDogrulamaUygula(alan, bd);
            return bd.toPlainString();
        }
        if (tip.equals("TARIH")) {
            if (raw == null) return null;
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            try {
                return LocalDate.parse(s).toString();
            } catch (DateTimeParseException e) {
                throw new BusinessException("Gecersiz tarih: " + s);
            }
        }
        if (tip.equals("TARIH_SAAT")) {
            if (raw == null) return null;
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            try {
                return LocalDateTime.parse(s).toString();
            } catch (DateTimeParseException e) {
                try {
                    return LocalDate.parse(s).atStartOfDay().toString();
                } catch (DateTimeParseException e2) {
                    throw new BusinessException("Gecersiz tarih/saat: " + s);
                }
            }
        }
        if (tip.equals("BOOLEAN")) {
            if (raw == null) return null;
            if (raw instanceof Boolean b) return b.toString();
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            if (s.equalsIgnoreCase("true")) return "true";
            if (s.equalsIgnoreCase("false")) return "false";
            throw new BusinessException("Gecersiz boolean degeri: " + s);
        }
        if (tip.equals("SECIM")) {
            if (raw == null) return null;
            String s = String.valueOf(raw).trim();
            if (s.isEmpty()) return null;
            List<String> secenekler = seceneklerOku(alan);
            if (secenekler == null || !secenekler.contains(s)) {
                throw new BusinessException("Gecersiz secenek: " + s);
            }
            return s;
        }
        if (tip.equals("COKLU_SECIM")) {
            if (raw == null) return null;
            List<String> gelen = cokluSecimListe(raw);
            if (gelen.isEmpty()) return null;
            List<String> secenekler = seceneklerOku(alan);
            if (secenekler == null) secenekler = List.of();
            for (String x : gelen) {
                if (!secenekler.contains(x)) throw new BusinessException("Gecersiz secenek: " + x);
            }
            List<String> sirali = new ArrayList<>();
            for (String sec : secenekler) if (gelen.contains(sec)) sirali.add(sec);
            return jsonYaz(sirali);
        }
        throw new BusinessException("Gecersiz alan tipi: " + tip);
    }

    private List<String> cokluSecimListe(Object raw) {
        List<String> gelen = new ArrayList<>();
        if (raw == null) return gelen;
        if (raw instanceof Collection<?> c) {
            for (Object o : c) {
                if (o == null) continue;
                String s = String.valueOf(o).trim();
                if (!s.isEmpty()) gelen.add(s);
            }
            return gelen;
        }
        String s = String.valueOf(raw).trim();
        if (s.isEmpty()) return gelen;
        if (s.startsWith("[")) {
            try {
                List<?> parsed = objectMapper.readValue(s, new TypeReference<List<Object>>() {});
                for (Object o : parsed) {
                    if (o == null) continue;
                    String x = String.valueOf(o).trim();
                    if (!x.isEmpty()) gelen.add(x);
                }
                return gelen;
            } catch (Exception e) {
                throw new BusinessException("Gecersiz coklu secim degeri");
            }
        }
        for (String p : s.split(",")) {
            String x = p.trim();
            if (!x.isEmpty()) gelen.add(x);
        }
        return gelen;
    }

    private void metinDogrulamaUygula(OzelAlan alan, String deger) {
        Map<String, Object> dog = dogrulamaOku(alan);
        if (dog == null) return;
        if (dog.get("regex") != null) {
            String regex = String.valueOf(dog.get("regex"));
            try {
                if (!Pattern.compile(regex).matcher(deger).matches()) {
                    throw new BusinessException("Deger dogrulama kuralina uymuyor: " + alan.getEtiket());
                }
            } catch (PatternSyntaxException e) {
                throw new BusinessException("Gecersiz regex");
            }
        }
        BigDecimal uzunluk = BigDecimal.valueOf(deger.length());
        sayisalSinirKontrol(alan, dog, uzunluk);
    }

    private void sayisalDogrulamaUygula(OzelAlan alan, BigDecimal deger) {
        Map<String, Object> dog = dogrulamaOku(alan);
        if (dog == null) return;
        sayisalSinirKontrol(alan, dog, deger);
    }

    private void sayisalSinirKontrol(OzelAlan alan, Map<String, Object> dog, BigDecimal deger) {
        if (dog.get("min") != null) {
            BigDecimal min = sayisalCoz(dog.get("min"));
            if (min != null && deger.compareTo(min) < 0) {
                throw new BusinessException("Deger minimum sinirin altinda: " + alan.getEtiket());
            }
        }
        if (dog.get("max") != null) {
            BigDecimal max = sayisalCoz(dog.get("max"));
            if (max != null && deger.compareTo(max) > 0) {
                throw new BusinessException("Deger maksimum sinirin ustunde: " + alan.getEtiket());
            }
        }
    }

    // ---------------------------------------------------------------- form duzeni

    @Transactional(readOnly = true)
    public Map<String, Object> formDuzeniGet(Long sirketId, String varlikTuru) {
        sirketZorunlu(sirketId);
        String varlikNorm = varlikTuruZorunlu(varlikTuru);
        OzelAlanFormDuzeni mevcut = formRepo.findBySirketIdAndVarlikTuru(sirketId, varlikNorm).orElse(null);
        if (mevcut != null) {
            Map<String, Object> sonuc = new LinkedHashMap<>();
            sonuc.put("varlikTuru", varlikNorm);
            sonuc.put("bolumler", bolumlerOku(mevcut.getBolumlerJson()));
            sonuc.put("varsayilan", false);
            return sonuc;
        }
        List<String> kodlar = new ArrayList<>();
        for (OzelAlan a : alanRepo.findBySirketIdAndVarlikTuruAndAktifTrueOrderBySiraAscEtiketAscIdAsc(sirketId, varlikNorm)) {
            kodlar.add(a.getAlanKodu());
        }
        Map<String, Object> bolum = new LinkedHashMap<>();
        bolum.put("baslik", "Genel");
        bolum.put("alanKodlari", kodlar);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("varlikTuru", varlikNorm);
        sonuc.put("bolumler", List.of(bolum));
        sonuc.put("varsayilan", true);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> formDuzeniKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Form duzeni bilgileri zorunludur");
        String varlikNorm = varlikTuruZorunlu(metin(body.get("varlikTuru")));
        Object rawBolumler = body.get("bolumler");
        if (!(rawBolumler instanceof List<?> liste) || liste.isEmpty()) {
            throw new BusinessException("En az bir bolum olmalidir");
        }
        if (liste.size() > 20) throw new BusinessException("En fazla 20 bolum olabilir");
        List<Map<String, Object>> bolumler = new ArrayList<>();
        Set<String> tumKodlar = new LinkedHashSet<>();
        int toplamAlan = 0;
        for (Object item : liste) {
            if (!(item instanceof Map<?, ?> bm)) throw new BusinessException("Bolum formati gecersiz");
            String baslik = bm.get("baslik") == null ? "" : String.valueOf(bm.get("baslik")).trim();
            if (baslik.isEmpty()) throw new BusinessException("Bolum basligi zorunludur");
            if (baslik.length() > 150) throw new BusinessException("Bolum basligi en fazla 150 karakter olabilir");
            Object rawKodlar = bm.get("alanKodlari");
            if (!(rawKodlar instanceof List<?> kodListe)) {
                throw new BusinessException("Alan kodlari liste olmalidir");
            }
            if (kodListe.size() > 100) throw new BusinessException("Bir bolumde en fazla 100 alan olabilir");
            List<String> kodlar = new ArrayList<>();
            Set<String> bolumKodlari = new LinkedHashSet<>();
            for (Object ko : kodListe) {
                if (ko == null) throw new BusinessException("Alan kodu bos olamaz");
                String kod = String.valueOf(ko).trim();
                if (kod.isEmpty()) throw new BusinessException("Alan kodu bos olamaz");
                String kucuk = kod.toLowerCase(Locale.ROOT);
                if (!bolumKodlari.add(kucuk)) {
                    throw new BusinessException("Alan kodu ayni bolumde birden fazla yer alamaz: " + kod);
                }
                if (!tumKodlar.add(kucuk)) {
                    throw new BusinessException("Alan kodu birden fazla bolumde yer alamaz");
                }
                kodlar.add(kod);
                toplamAlan++;
            }
            Map<String, Object> bolum = new LinkedHashMap<>();
            bolum.put("baslik", baslik);
            bolum.put("alanKodlari", kodlar);
            bolumler.add(bolum);
        }
        if (toplamAlan < 1) throw new BusinessException("En az bir alan kodu eklenmelidir");

        OzelAlanFormDuzeni kayit = formRepo.findBySirketIdAndVarlikTuru(sirketId, varlikNorm).orElse(null);
        LocalDateTime now = LocalDateTime.now();
        if (kayit == null) {
            kayit = OzelAlanFormDuzeni.builder()
                    .sirketId(sirketId)
                    .varlikTuru(varlikNorm)
                    .bolumlerJson(jsonYaz(bolumler))
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .guncellemeTarihi(now)
                    .version(0L)
                    .build();
        } else {
            kayit.setBolumlerJson(jsonYaz(bolumler));
            kayit.setGuncellemeTarihi(now);
        }
        formRepo.save(kayit);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("varlikTuru", varlikNorm);
        sonuc.put("bolumler", bolumler);
        sonuc.put("varsayilan", false);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> formDuzeniSil(Long sirketId, String varlikTuru) {
        sirketZorunlu(sirketId);
        String varlikNorm = varlikTuruZorunlu(varlikTuru);
        formRepo.findBySirketIdAndVarlikTuru(sirketId, varlikNorm).ifPresent(formRepo::delete);
        return formDuzeniGet(sirketId, varlikNorm);
    }

    // ---------------------------------------------------------------- yardimcilar

    private OzelAlan alanBul(Long sirketId, Long id) {
        return alanRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ozel alan", id));
    }

    private Map<String, Object> alanMap(OzelAlan a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("varlikTuru", a.getVarlikTuru());
        m.put("alanKodu", a.getAlanKodu());
        m.put("etiket", a.getEtiket());
        m.put("alanTipi", a.getAlanTipi());
        m.put("zorunlu", a.getZorunlu());
        m.put("varsayilanDeger", a.getVarsayilanDeger());
        m.put("secenekler", seceneklerOku(a));
        m.put("dogrulama", dogrulamaOku(a));
        m.put("sira", a.getSira());
        m.put("aktif", a.getAktif());
        m.put("olusturmaTarihi", a.getOlusturmaTarihi());
        m.put("guncellemeTarihi", a.getGuncellemeTarihi());
        return m;
    }

    private List<String> seceneklerOku(OzelAlan alan) {
        if (alan.getSeceneklerJson() == null || alan.getSeceneklerJson().isBlank()) return null;
        try {
            return objectMapper.readValue(alan.getSeceneklerJson(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> dogrulamaOku(OzelAlan alan) {
        if (alan.getDogrulamaJson() == null || alan.getDogrulamaJson().isBlank()) return null;
        try {
            Map<String, Object> m = objectMapper.readValue(alan.getDogrulamaJson(),
                    new TypeReference<Map<String, Object>>() {});
            return m.isEmpty() ? null : m;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> bolumlerOku(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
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

    private String varlikTuruZorunlu(String varlikTuru) {
        if (varlikTuru == null || varlikTuru.isBlank()) throw new BusinessException("Varlik turu zorunludur");
        return varlikTuruDogrula(varlikTuru);
    }

    private String kayitIdZorunlu(String kayitId) {
        if (kayitId == null || kayitId.isBlank()) throw new BusinessException("Kayit id zorunludur");
        String k = kayitId.trim();
        if (k.length() > 80) throw new BusinessException("Kayit id en fazla 80 karakter olabilir");
        return k;
    }

    private String alanKoduDogrula(String ham) {
        String kod = ham == null ? "" : ham.trim().toLowerCase(Locale.ROOT);
        if (!ALAN_KODU_REGEX.matcher(kod).matches()) {
            throw new BusinessException("Alan kodu kucuk harf ile baslamali, harf/rakam/alt cizgi icermelidir");
        }
        return kod;
    }

    private void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi zorunludur");
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static boolean bool(Object v) {
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if ("true".equalsIgnoreCase(s) || "1".equals(s)) return true;
        if ("false".equalsIgnoreCase(s) || "0".equals(s)) return false;
        throw new BusinessException("Gecersiz boolean degeri: " + s);
    }

    private static Integer tamsayi(Object v, String alan) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(alan + " sayisal olmalidir");
        }
    }

    private static BigDecimal sayisalCoz(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal bd) return bd;
        try {
            return new BigDecimal(String.valueOf(v).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static String desen(String q) {
        if (q == null || q.isBlank()) return null;
        String t = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }
}
