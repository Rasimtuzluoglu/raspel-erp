package com.raspel.erp.service.performans;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.performans.Degerlendirme;
import com.raspel.erp.entity.performans.DegerlendirmePuan;
import com.raspel.erp.entity.performans.Hedef;
import com.raspel.erp.entity.performans.PerformansDonem;
import com.raspel.erp.entity.performans.PerformansSablon;
import com.raspel.erp.entity.performans.SablonKriter;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.performans.DegerlendirmePuanRepository;
import com.raspel.erp.repository.performans.DegerlendirmeRepository;
import com.raspel.erp.repository.performans.HedefRepository;
import com.raspel.erp.repository.performans.PerformansDonemRepository;
import com.raspel.erp.repository.performans.PerformansSablonRepository;
import com.raspel.erp.repository.performans.SablonKriterRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.SeriNoServisi;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Performans degerlendirme: sablonlar, donemler, degerlendirmeler ve hedefler. */
@Service
@RequiredArgsConstructor
public class PerformansService {

    public static final List<String> DONEM_TIPLERI = List.of("AYLIK", "CEYREK", "YILLIK", "OZEL");
    public static final List<String> SABLON_DURUMLARI = List.of("AKTIF", "PASIF");
    public static final List<String> DONEM_DURUMLARI = List.of("TASLAK", "ACIK", "KAPALI", "IPTAL");

    private static final Map<String, Set<String>> DONEM_GECISLER = Map.of(
            "TASLAK", Set.of("ACIK", "IPTAL"),
            "ACIK", Set.of("KAPALI"),
            "KAPALI", Set.of(),
            "IPTAL", Set.of());

    private static final Map<String, Set<String>> HEDEF_GECISLER = Map.of(
            "ACIK", Set.of("TAMAMLANDI", "IPTAL"),
            "TAMAMLANDI", Set.of("ACIK"),
            "IPTAL", Set.of("ACIK"));

    private final PerformansSablonRepository sablonRepo;
    private final SablonKriterRepository kriterRepo;
    private final PerformansDonemRepository donemRepo;
    private final DegerlendirmeRepository degerlendirmeRepo;
    private final DegerlendirmePuanRepository puanRepo;
    private final HedefRepository hedefRepo;
    private final PersonelRepository personelRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        BigDecimal ortalama = null;
        List<Degerlendirme> tamamlananlar = degerlendirmeRepo.findBySirketIdAndDurum(sirketId, "TAMAMLANDI");
        BigDecimal toplam = BigDecimal.ZERO;
        int sayac = 0;
        for (Degerlendirme d : tamamlananlar) {
            if (d.getGenelPuan() != null) {
                toplam = toplam.add(d.getGenelPuan());
                sayac++;
            }
        }
        if (sayac > 0) {
            ortalama = toplam.divide(BigDecimal.valueOf(sayac), 2, RoundingMode.HALF_UP);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sablonSayisi", sablonRepo.countBySirketId(sirketId));
        m.put("donemSayisi", donemRepo.countBySirketId(sirketId));
        m.put("acikDonem", donemRepo.countBySirketIdAndDurum(sirketId, "ACIK"));
        m.put("degerlendirmeSayisi", degerlendirmeRepo.countBySirketId(sirketId));
        m.put("tamamlananDegerlendirme", degerlendirmeRepo.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"));
        m.put("ortalamaPuan", ortalama);
        m.put("hedefSayisi", hedefRepo.countBySirketId(sirketId));
        m.put("tamamlananHedef", hedefRepo.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"));
        return m;
    }

    // ---------------------------------------------------------------- sablonlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> sablonlar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<PerformansSablon> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.like(cb.lower(root.<String>get("ad")), desen, '\\'));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<PerformansSablon> sonuc = sablonRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (PerformansSablon s : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("ad", s.getAd());
            m.put("aciklama", s.getAciklama());
            m.put("donemTipi", s.getDonemTipi());
            m.put("durum", s.getDurum());
            m.put("kriterSayisi", kriterRepo.findBySablonIdAndSirketIdOrderBySiraAscIdAsc(s.getId(), sirketId).size());
            m.put("olusturmaTarihi", s.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> sablonDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return sablonDetayMap(sablonBul(sirketId, id));
    }

    private Map<String, Object> sablonDetayMap(PerformansSablon s) {
        Map<String, Object> sm = new LinkedHashMap<>();
        sm.put("id", s.getId());
        sm.put("ad", s.getAd());
        sm.put("aciklama", s.getAciklama());
        sm.put("donemTipi", s.getDonemTipi());
        sm.put("durum", s.getDurum());
        sm.put("olusturmaTarihi", s.getOlusturmaTarihi());
        sm.put("guncellemeTarihi", s.getGuncellemeTarihi());
        List<Map<String, Object>> kriterler = new ArrayList<>();
        for (SablonKriter k : kriterRepo.findBySablonIdAndSirketIdOrderBySiraAscIdAsc(s.getId(), s.getSirketId())) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("sira", k.getSira());
            km.put("ad", k.getAd());
            km.put("aciklama", k.getAciklama());
            km.put("agirlik", k.getAgirlik());
            km.put("hedefAciklama", k.getHedefAciklama());
            kriterler.add(km);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("sablon", sm);
        sonuc.put("kriterler", kriterler);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> sablonOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Sablon bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Sablon adi zorunludur");
        ad = limit(ad, 200);
        if (sablonRepo.existsBySirketIdAndAd(sirketId, ad)) {
            throw new BusinessException("Bu isimde sablon zaten mevcut");
        }
        String donemTipi = normalize(metin(body.get("donemTipi")));
        if (donemTipi.isBlank()) donemTipi = "YILLIK";
        if (!DONEM_TIPLERI.contains(donemTipi)) throw new BusinessException("Gecersiz donem tipi: " + donemTipi);
        List<Map<String, Object>> kriterGirdileri = kriterGirdileri(body.get("kriterler"));
        agirlikToplamiDogrula(kriterGirdileri);
        LocalDateTime now = LocalDateTime.now();
        PerformansSablon sablon = sablonRepo.save(PerformansSablon.builder()
                .sirketId(sirketId)
                .ad(ad)
                .aciklama(metin(body.get("aciklama")))
                .donemTipi(donemTipi)
                .durum("AKTIF")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        int i = 0;
        for (Map<String, Object> g : kriterGirdileri) {
            SablonKriter k = SablonKriter.builder()
                    .sablonId(sablon.getId())
                    .sirketId(sirketId)
                    .olusturmaTarihi(now)
                    .build();
            kriterDoldur(k, g, i);
            kriterRepo.save(k);
            i++;
        }
        return sablonDetayMap(sablon);
    }

    @Transactional
    public Map<String, Object> sablonGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Sablon bilgileri zorunludur");
        PerformansSablon sablon = sablonBul(sirketId, id);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Sablon adi zorunludur");
        ad = limit(ad, 200);
        if (sablonRepo.existsBySirketIdAndAdAndIdNot(sirketId, ad, sablon.getId())) {
            throw new BusinessException("Bu isimde sablon zaten mevcut");
        }
        String donemTipi = normalize(metin(body.get("donemTipi")));
        if (donemTipi.isBlank()) donemTipi = sablon.getDonemTipi();
        if (!DONEM_TIPLERI.contains(donemTipi)) throw new BusinessException("Gecersiz donem tipi: " + donemTipi);
        List<Map<String, Object>> kriterGirdileri = kriterGirdileri(body.get("kriterler"));
        agirlikToplamiDogrula(kriterGirdileri);

        List<SablonKriter> mevcutlar = kriterRepo.findBySablonIdAndSirketIdOrderBySiraAscIdAsc(id, sirketId);
        Map<Long, SablonKriter> mevcutMap = new LinkedHashMap<>();
        for (SablonKriter k : mevcutlar) mevcutMap.put(k.getId(), k);
        Set<Long> gorulen = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        int i = 0;
        for (Map<String, Object> g : kriterGirdileri) {
            Long kriterId = sayi(g.get("id"));
            if (kriterId != null) {
                SablonKriter mevcut = mevcutMap.get(kriterId);
                if (mevcut == null) throw new BusinessException("Kriter sablona ait degil: " + kriterId);
                kriterDoldur(mevcut, g, i);
                kriterRepo.save(mevcut);
                gorulen.add(kriterId);
            } else {
                SablonKriter yeni = SablonKriter.builder()
                        .sablonId(sablon.getId())
                        .sirketId(sirketId)
                        .olusturmaTarihi(now)
                        .build();
                kriterDoldur(yeni, g, i);
                kriterRepo.save(yeni);
            }
            i++;
        }
        for (SablonKriter eski : mevcutlar) {
            if (!gorulen.contains(eski.getId())) {
                if (puanRepo.existsByKriterIdAndPuanIsNotNull(eski.getId())) {
                    throw new BusinessException("Puan girilmis kriter silinemez");
                }
                kriterRepo.delete(eski);
            }
        }
        sablon.setAd(ad);
        sablon.setAciklama(metin(body.get("aciklama")));
        sablon.setDonemTipi(donemTipi);
        sablon.setGuncellemeTarihi(LocalDateTime.now());
        sablonRepo.save(sablon);
        return sablonDetayMap(sablon);
    }

    @Transactional
    public Map<String, Object> sablonSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        PerformansSablon sablon = sablonBul(sirketId, id);
        if (donemRepo.existsBySablonIdAndSirketId(sablon.getId(), sirketId)) {
            throw new BusinessException("Donemde kullanilan sablon silinemez");
        }
        kriterRepo.deleteBySablonIdAndSirketId(sablon.getId(), sirketId);
        sablonRepo.delete(sablon);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> kriterGirdileri(Object v) {
        if (!(v instanceof Collection<?> c) || c.isEmpty()) {
            throw new BusinessException("En az bir kriter zorunludur");
        }
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Object o : c) {
            if (!(o instanceof Map<?, ?> m)) throw new BusinessException("Kriter formati gecersiz");
            sonuc.add((Map<String, Object>) m);
        }
        return sonuc;
    }

    private static void agirlikToplamiDogrula(List<Map<String, Object>> kriterler) {
        if (kriterler.isEmpty()) throw new BusinessException("En az bir kriter zorunludur");
        int toplam = 0;
        for (Map<String, Object> g : kriterler) {
            String ad = metin(g.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Kriter adi zorunludur");
            Integer agirlik = tamsayi(g.get("agirlik"), "Agirlik");
            if (agirlik == null) throw new BusinessException("Kriter agirligi zorunludur");
            if (agirlik < 1 || agirlik > 100) {
                throw new BusinessException("Kriter agirligi 1-100 arasinda olmalidir");
            }
            toplam += agirlik;
        }
        if (toplam != 100) throw new BusinessException("Kriter agirliklari toplami 100 olmalidir");
    }

    private static void kriterDoldur(SablonKriter k, Map<String, Object> g, int sira) {
        String ad = metin(g.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kriter adi zorunludur");
        Integer agirlik = tamsayi(g.get("agirlik"), "Agirlik");
        if (agirlik == null) throw new BusinessException("Kriter agirligi zorunludur");
        if (agirlik < 1 || agirlik > 100) {
            throw new BusinessException("Kriter agirligi 1-100 arasinda olmalidir");
        }
        k.setSira(sira);
        k.setAd(limit(ad, 250));
        k.setAciklama(limit(nullIfBlank(metin(g.get("aciklama"))), 500));
        k.setAgirlik(agirlik);
        k.setHedefAciklama(limit(nullIfBlank(metin(g.get("hedefAciklama"))), 500));
    }

    // ---------------------------------------------------------------- donemler

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> donemler(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<PerformansDonem> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("donemNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<PerformansDonem> sonuc = donemRepo.findAll(spec, pageable);
        Set<Long> sablonIdler = new HashSet<>();
        for (PerformansDonem d : sonuc.getContent()) sablonIdler.add(d.getSablonId());
        Map<Long, String> sablonAdlari = new HashMap<>();
        if (!sablonIdler.isEmpty()) {
            for (PerformansSablon s : sablonRepo.findAllById(sablonIdler)) sablonAdlari.put(s.getId(), s.getAd());
        }
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (PerformansDonem d : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("donemNo", d.getDonemNo());
            m.put("ad", d.getAd());
            m.put("sablonId", d.getSablonId());
            m.put("sablonAd", sablonAdlari.get(d.getSablonId()));
            m.put("baslangicTarihi", d.getBaslangicTarihi());
            m.put("bitisTarihi", d.getBitisTarihi());
            m.put("durum", d.getDurum());
            m.put("degerlendirmeSayisi", degerlendirmeRepo.countByDonemIdAndSirketId(d.getId(), sirketId));
            m.put("tamamlananSayisi",
                    degerlendirmeRepo.countByDonemIdAndSirketIdAndDurum(d.getId(), sirketId, "TAMAMLANDI"));
            m.put("olusturmaTarihi", d.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> donemDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return donemDetayMap(donemBul(sirketId, id));
    }

    private Map<String, Object> donemDetayMap(PerformansDonem d) {
        Long sirketId = d.getSirketId();
        PerformansSablon sablon = sablonRepo.findByIdAndSirketId(d.getSablonId(), sirketId).orElse(null);
        Map<String, Object> dm = donemMap(d, sablon != null ? sablon.getAd() : null);
        List<Degerlendirme> degerlendirmeler = degerlendirmeRepo
                .findByDonemIdAndSirketIdOrderByIdAsc(d.getId(), sirketId);
        Set<Long> personelIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (Degerlendirme dg : degerlendirmeler) {
            personelIdler.add(dg.getPersonelId());
            if (dg.getDegerlendirenKullaniciId() != null) kullaniciIdler.add(dg.getDegerlendirenKullaniciId());
        }
        Map<Long, String> personelAdlari = personelAdHaritasi(personelIdler);
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> liste = new ArrayList<>();
        for (Degerlendirme dg : degerlendirmeler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", dg.getId());
            m.put("personelId", dg.getPersonelId());
            m.put("personelAd", personelAdlari.get(dg.getPersonelId()));
            m.put("degerlendirenKullaniciId", dg.getDegerlendirenKullaniciId());
            m.put("degerlendirenAd", dg.getDegerlendirenKullaniciId() != null
                    ? kullaniciAdlari.get(dg.getDegerlendirenKullaniciId()) : null);
            m.put("durum", dg.getDurum());
            m.put("genelPuan", dg.getGenelPuan());
            m.put("olusturmaTarihi", dg.getOlusturmaTarihi());
            liste.add(m);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("donem", dm);
        sonuc.put("degerlendirmeler", liste);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> donemOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Donem bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Donem adi zorunludur");
        Long sablonId = sayi(body.get("sablonId"));
        if (sablonId == null) throw new BusinessException("Sablon secilmelidir");
        PerformansSablon sablon = sablonRepo.findByIdAndSirketId(sablonId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sablon", sablonId));
        LocalDate baslangic = tarih(body.get("baslangicTarihi"));
        LocalDate bitis = tarih(body.get("bitisTarihi"));
        if (baslangic == null) throw new BusinessException("Baslangic tarihi zorunludur");
        if (bitis == null) throw new BusinessException("Bitis tarihi zorunludur");
        if (bitis.isBefore(baslangic)) {
            throw new BusinessException("Bitis tarihi baslangic tarihinden once olamaz");
        }
        PerformansDonem donem = donemRepo.save(PerformansDonem.builder()
                .sirketId(sirketId)
                .donemNo(seriNoServisi.performansDonemNoUret(sirketId))
                .ad(limit(ad, 250))
                .sablonId(sablon.getId())
                .baslangicTarihi(baslangic)
                .bitisTarihi(bitis)
                .durum("TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return donemDetayMap(donem);
    }

    @Transactional
    public Map<String, Object> donemGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Donem bilgileri zorunludur");
        PerformansDonem donem = donemBul(sirketId, id);
        if ("KAPALI".equals(donem.getDurum())) {
            throw new BusinessException("Kapanmis donem duzenlenemez");
        }
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Donem adi zorunludur");
        Long sablonId = sayi(body.get("sablonId"));
        if (sablonId == null) throw new BusinessException("Sablon secilmelidir");
        PerformansSablon sablon = sablonRepo.findByIdAndSirketId(sablonId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sablon", sablonId));
        if (!Objects.equals(donem.getSablonId(), sablon.getId())
                && degerlendirmeRepo.existsByDonemIdAndSirketId(donem.getId(), sirketId)) {
            throw new BusinessException("Degerlendirme bulunan donemin sablonu degistirilemez");
        }
        LocalDate baslangic = tarih(body.get("baslangicTarihi"));
        LocalDate bitis = tarih(body.get("bitisTarihi"));
        if (baslangic == null) throw new BusinessException("Baslangic tarihi zorunludur");
        if (bitis == null) throw new BusinessException("Bitis tarihi zorunludur");
        if (bitis.isBefore(baslangic)) {
            throw new BusinessException("Bitis tarihi baslangic tarihinden once olamaz");
        }
        donem.setAd(limit(ad, 250));
        donem.setSablonId(sablon.getId());
        donem.setBaslangicTarihi(baslangic);
        donem.setBitisTarihi(bitis);
        donem.setGuncellemeTarihi(LocalDateTime.now());
        donemRepo.save(donem);
        return donemDetayMap(donem);
    }

    @Transactional
    public Map<String, Object> donemDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!DONEM_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        PerformansDonem donem = donemBul(sirketId, id);
        Set<String> izinli = DONEM_GECISLER.getOrDefault(donem.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + donem.getDurum() + " -> " + yeniDurum);
        }
        donem.setDurum(yeniDurum);
        donem.setGuncellemeTarihi(LocalDateTime.now());
        donemRepo.save(donem);
        return donemDetayMap(donem);
    }

    @Transactional
    public Map<String, Object> donemSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        PerformansDonem donem = donemBul(sirketId, id);
        if (degerlendirmeRepo.existsByDonemIdAndSirketId(donem.getId(), sirketId)) {
            throw new BusinessException("Degerlendirme bulunan donem silinemez");
        }
        donemRepo.delete(donem);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- degerlendirmeler

    @Transactional
    public Map<String, Object> degerlendirmeOlustur(Long sirketId, Long kullaniciId, Long donemId,
                                                    Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Degerlendirme bilgileri zorunludur");
        PerformansDonem donem = donemBul(sirketId, donemId);
        if (!"ACIK".equals(donem.getDurum())) {
            throw new BusinessException("Degerlendirme icin donem acik olmalidir");
        }
        Long personelId = sayi(body.get("personelId"));
        if (personelId == null) throw new BusinessException("Personel secilmelidir");
        Personel personel = personelRepo.findById(personelId)
                .orElseThrow(() -> new ResourceNotFoundException("Personel", personelId));
        if (!Objects.equals(personel.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Personel", personelId);
        }
        if (!Boolean.TRUE.equals(personel.getAktif())) {
            throw new BusinessException("Pasif personel icin degerlendirme olusturulamaz");
        }
        if (degerlendirmeRepo.findByDonemIdAndPersonelIdAndSirketId(donem.getId(), personelId, sirketId).isPresent()) {
            throw new BusinessException("Bu personel icin degerlendirme zaten mevcut");
        }
        LocalDateTime now = LocalDateTime.now();
        Degerlendirme d = degerlendirmeRepo.save(Degerlendirme.builder()
                .sirketId(sirketId)
                .donemId(donem.getId())
                .personelId(personelId)
                .degerlendirenKullaniciId(kullaniciId)
                .durum("TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        List<SablonKriter> kriterler = kriterRepo
                .findBySablonIdAndSirketIdOrderBySiraAscIdAsc(donem.getSablonId(), sirketId);
        for (SablonKriter k : kriterler) {
            puanRepo.save(DegerlendirmePuan.builder()
                    .degerlendirmeId(d.getId())
                    .sirketId(sirketId)
                    .kriterId(k.getId())
                    .puan(null)
                    .yorum(null)
                    .olusturmaTarihi(now)
                    .build());
        }
        return degerlendirmeDetayMap(d);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> degerlendirmeDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return degerlendirmeDetayMap(degerlendirmeBul(sirketId, id));
    }

    private Map<String, Object> degerlendirmeDetayMap(Degerlendirme d) {
        Long sirketId = d.getSirketId();
        PerformansDonem donem = donemRepo.findByIdAndSirketId(d.getDonemId(), sirketId).orElse(null);
        List<SablonKriter> kriterler = donem == null ? List.of()
                : kriterRepo.findBySablonIdAndSirketIdOrderBySiraAscIdAsc(donem.getSablonId(), sirketId);
        Map<Long, DegerlendirmePuan> puanMap = new HashMap<>();
        for (DegerlendirmePuan p : puanRepo.findByDegerlendirmeIdAndSirketId(d.getId(), sirketId)) {
            puanMap.put(p.getKriterId(), p);
        }
        Set<Long> kullaniciIdler = new HashSet<>();
        if (d.getDegerlendirenKullaniciId() != null) kullaniciIdler.add(d.getDegerlendirenKullaniciId());
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        Map<Long, String> personelAdlari = personelAdHaritasi(Set.of(d.getPersonelId()));
        List<Map<String, Object>> kriterList = new ArrayList<>();
        for (SablonKriter k : kriterler) {
            DegerlendirmePuan p = puanMap.get(k.getId());
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("kriterId", k.getId());
            km.put("kriterAd", k.getAd());
            km.put("aciklama", k.getAciklama());
            km.put("agirlik", k.getAgirlik());
            km.put("hedefAciklama", k.getHedefAciklama());
            km.put("puan", p != null ? p.getPuan() : null);
            km.put("yorum", p != null ? p.getYorum() : null);
            kriterList.add(km);
        }
        Map<String, Object> dm = new LinkedHashMap<>();
        dm.put("id", d.getId());
        dm.put("donemId", d.getDonemId());
        dm.put("donemAd", donem != null ? donem.getAd() : null);
        dm.put("personelId", d.getPersonelId());
        dm.put("personelAd", personelAdlari.get(d.getPersonelId()));
        dm.put("degerlendirenKullaniciId", d.getDegerlendirenKullaniciId());
        dm.put("degerlendirenAd", d.getDegerlendirenKullaniciId() != null
                ? kullaniciAdlari.get(d.getDegerlendirenKullaniciId()) : null);
        dm.put("durum", d.getDurum());
        dm.put("genelPuan", d.getGenelPuan());
        dm.put("genelYorum", d.getGenelYorum());
        dm.put("olusturmaTarihi", d.getOlusturmaTarihi());
        dm.put("guncellemeTarihi", d.getGuncellemeTarihi());
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("degerlendirme", dm);
        sonuc.put("kriterler", kriterList);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> degerlendirmeGuncelle(Long sirketId, Long kullaniciId, Long id,
                                                     Map<String, Object> body) {
        sirketZorunlu(sirketId);
        Degerlendirme d = degerlendirmeBul(sirketId, id);
        if ("TAMAMLANDI".equals(d.getDurum())) {
            throw new BusinessException("Tamamlanmis degerlendirme duzenlenemez");
        }
        if (body == null) body = Map.of();
        if (body.containsKey("genelYorum")) d.setGenelYorum(metin(body.get("genelYorum")));

        PerformansDonem donem = donemBul(sirketId, d.getDonemId());
        List<SablonKriter> kriterler = kriterRepo
                .findBySablonIdAndSirketIdOrderBySiraAscIdAsc(donem.getSablonId(), sirketId);
        Map<Long, SablonKriter> kriterMap = new HashMap<>();
        for (SablonKriter k : kriterler) kriterMap.put(k.getId(), k);
        Map<Long, DegerlendirmePuan> puanMap = new HashMap<>();
        for (DegerlendirmePuan p : puanRepo.findByDegerlendirmeIdAndSirketId(d.getId(), sirketId)) {
            puanMap.put(p.getKriterId(), p);
        }
        Object puanlarObj = body.get("puanlar");
        if (puanlarObj instanceof Collection<?> c) {
            for (Object o : c) {
                if (!(o instanceof Map<?, ?> m)) throw new BusinessException("Puan formati gecersiz");
                Long kriterId = sayi(m.get("kriterId"));
                if (kriterId == null) throw new BusinessException("Kriter secilmelidir");
                if (!kriterMap.containsKey(kriterId)) {
                    throw new BusinessException("Kriter degerlendirmeye ait degil: " + kriterId);
                }
                DegerlendirmePuan p = puanMap.get(kriterId);
                if (p == null) {
                    p = DegerlendirmePuan.builder()
                            .degerlendirmeId(d.getId())
                            .sirketId(sirketId)
                            .kriterId(kriterId)
                            .olusturmaTarihi(LocalDateTime.now())
                            .build();
                }
                Map<?, ?> girdi = m;
                if (girdi.containsKey("puan")) {
                    Integer puan = tamsayi(girdi.get("puan"), "Puan");
                    if (puan != null && (puan < 1 || puan > 5)) {
                        throw new BusinessException("Puan 1-5 arasinda olmalidir");
                    }
                    p.setPuan(puan);
                }
                if (girdi.containsKey("yorum")) {
                    p.setYorum(limit(nullIfBlank(metin(girdi.get("yorum"))), 500));
                }
                p.setGuncellemeTarihi(LocalDateTime.now());
                puanRepo.save(p);
                puanMap.put(kriterId, p);
            }
        }
        d.setGenelPuan(hesaplaGenelPuan(kriterler, puanMap));
        d.setGuncellemeTarihi(LocalDateTime.now());
        degerlendirmeRepo.save(d);
        return degerlendirmeDetayMap(d);
    }

    @Transactional
    public Map<String, Object> degerlendirmeDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!List.of("TASLAK", "TAMAMLANDI").contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum: " + yeniDurum);
        }
        Degerlendirme d = degerlendirmeBul(sirketId, id);
        if ("TASLAK".equals(d.getDurum())) {
            if (!"TAMAMLANDI".equals(yeniDurum)) {
                throw new BusinessException("Gecersiz durum gecisi: " + d.getDurum() + " -> " + yeniDurum);
            }
            PerformansDonem donem = donemBul(sirketId, d.getDonemId());
            List<SablonKriter> kriterler = kriterRepo
                    .findBySablonIdAndSirketIdOrderBySiraAscIdAsc(donem.getSablonId(), sirketId);
            Map<Long, DegerlendirmePuan> puanMap = new HashMap<>();
            for (DegerlendirmePuan p : puanRepo.findByDegerlendirmeIdAndSirketId(d.getId(), sirketId)) {
                puanMap.put(p.getKriterId(), p);
            }
            BigDecimal genel = hesaplaGenelPuan(kriterler, puanMap);
            if (genel == null) throw new BusinessException("Tum kriterler puanlanmalidir");
            d.setGenelPuan(genel);
            d.setDurum("TAMAMLANDI");
        } else if ("TAMAMLANDI".equals(d.getDurum())) {
            if (!"TASLAK".equals(yeniDurum)) {
                throw new BusinessException("Gecersiz durum gecisi: " + d.getDurum() + " -> " + yeniDurum);
            }
            d.setDurum("TASLAK");
        } else {
            throw new BusinessException("Gecersiz durum gecisi: " + d.getDurum() + " -> " + yeniDurum);
        }
        d.setGuncellemeTarihi(LocalDateTime.now());
        degerlendirmeRepo.save(d);
        return degerlendirmeDetayMap(d);
    }

    @Transactional
    public Map<String, Object> degerlendirmeSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Degerlendirme d = degerlendirmeBul(sirketId, id);
        if ("TAMAMLANDI".equals(d.getDurum())) {
            throw new BusinessException("Tamamlanmis degerlendirme silinemez");
        }
        puanRepo.deleteByDegerlendirmeIdAndSirketId(d.getId(), sirketId);
        degerlendirmeRepo.delete(d);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    private static BigDecimal hesaplaGenelPuan(List<SablonKriter> kriterler,
                                               Map<Long, DegerlendirmePuan> puanMap) {
        if (kriterler == null || kriterler.isEmpty()) return null;
        BigDecimal toplam = BigDecimal.ZERO;
        for (SablonKriter k : kriterler) {
            DegerlendirmePuan p = puanMap.get(k.getId());
            if (p == null || p.getPuan() == null) return null;
            toplam = toplam.add(BigDecimal.valueOf(p.getPuan())
                    .multiply(BigDecimal.valueOf(k.getAgirlik() != null ? k.getAgirlik() : 0)));
        }
        return toplam.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    // ---------------------------------------------------------------- hedefler

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> hedefler(Long sirketId, Long personelId, Long donemId, String durum,
                                              String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Hedef> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (personelId != null) kosullar.add(cb.equal(root.get("personelId"), personelId));
            if (donemId != null) kosullar.add(cb.equal(root.get("donemId"), donemId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Hedef> sonuc = hedefRepo.findAll(spec, pageable);
        Set<Long> personelIdler = new HashSet<>();
        Set<Long> donemIdler = new HashSet<>();
        for (Hedef h : sonuc.getContent()) {
            personelIdler.add(h.getPersonelId());
            if (h.getDonemId() != null) donemIdler.add(h.getDonemId());
        }
        Map<Long, String> personelAdlari = personelAdHaritasi(personelIdler);
        Map<Long, String> donemAdlari = new HashMap<>();
        if (!donemIdler.isEmpty()) {
            for (PerformansDonem d : donemRepo.findAllById(donemIdler)) donemAdlari.put(d.getId(), d.getAd());
        }
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Hedef h : sonuc.getContent()) {
            icerik.add(hedefMap(h, personelAdlari, donemAdlari));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> hedefDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return hedefMap(hedefBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> hedefOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Hedef bilgileri zorunludur");
        Hedef h = Hedef.builder()
                .sirketId(sirketId)
                .durum("ACIK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        hedefDoldur(h, body, sirketId, true);
        h = hedefRepo.save(h);
        return hedefMap(h);
    }

    private void hedefDoldur(Hedef h, Map<String, Object> body, Long sirketId, boolean yeni) {
        Long personelId = sayi(body.get("personelId"));
        if (personelId == null) throw new BusinessException("Personel secilmelidir");
        Personel personel = personelRepo.findById(personelId)
                .orElseThrow(() -> new ResourceNotFoundException("Personel", personelId));
        if (!Objects.equals(personel.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Personel", personelId);
        }
        Long donemId = sayi(body.get("donemId"));
        if (donemId != null) {
            donemRepo.findByIdAndSirketId(donemId, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Donem", donemId));
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Hedef basligi zorunludur");
        BigDecimal hedefDeger = ondalik(body.get("hedefDeger"));
        if (hedefDeger == null || hedefDeger.signum() <= 0) {
            throw new BusinessException("Hedef deger sifirdan buyuk olmalidir");
        }
        BigDecimal gerceklesen = ondalik(body.get("gerceklesenDeger"));
        if (gerceklesen == null) {
            if (yeni) gerceklesen = BigDecimal.ZERO;
            else gerceklesen = h.getGerceklesenDeger() != null ? h.getGerceklesenDeger() : BigDecimal.ZERO;
        }
        h.setPersonelId(personelId);
        h.setDonemId(donemId);
        h.setBaslik(limit(baslik, 250));
        h.setAciklama(metin(body.get("aciklama")));
        h.setHedefDeger(hedefDeger);
        h.setGerceklesenDeger(gerceklesen);
        h.setBirim(limit(nullIfBlank(metin(body.get("birim"))), 30));
        h.setBaslangicTarihi(tarih(body.get("baslangicTarihi")));
        h.setBitisTarihi(tarih(body.get("bitisTarihi")));
    }

    @Transactional
    public Map<String, Object> hedefGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Hedef bilgileri zorunludur");
        Hedef h = hedefBul(sirketId, id);
        if ("IPTAL".equals(h.getDurum())) throw new BusinessException("Iptal edilmis hedef duzenlenemez");
        hedefDoldur(h, body, sirketId, false);
        h.setGuncellemeTarihi(LocalDateTime.now());
        hedefRepo.save(h);
        return hedefMap(h);
    }

    @Transactional
    public Map<String, Object> hedefDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!List.of("ACIK", "TAMAMLANDI", "IPTAL").contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum: " + yeniDurum);
        }
        Hedef h = hedefBul(sirketId, id);
        Set<String> izinli = HEDEF_GECISLER.getOrDefault(h.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + h.getDurum() + " -> " + yeniDurum);
        }
        h.setDurum(yeniDurum);
        h.setGuncellemeTarihi(LocalDateTime.now());
        hedefRepo.save(h);
        return hedefMap(h);
    }

    @Transactional
    public Map<String, Object> hedefSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Hedef h = hedefBul(sirketId, id);
        hedefRepo.delete(h);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- secim listeleri

    @Transactional(readOnly = true)
    public List<Map<String, Object>> personeller(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        String desen = desen(q);
        Specification<Personel> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            kosullar.add(cb.isTrue(root.get("aktif")));
            if (desen != null) {
                var adSoyad = cb.lower(cb.concat(cb.concat(root.<String>get("ad"), " "),
                        root.<String>get("soyad")));
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("soyad")), desen, '\\'),
                        cb.like(adSoyad, desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable limitli = PageRequest.of(0, 50, Sort.by(
                Sort.Order.asc("ad"), Sort.Order.asc("soyad"), Sort.Order.asc("id")));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Personel p : personelRepo.findAll(spec, limitli).getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("ad", p.getAd());
            m.put("soyad", p.getSoyad());
            m.put("adSoyad", p.getAd() + " " + p.getSoyad());
            m.put("departman", p.getDepartman());
            m.put("pozisyon", p.getPozisyon());
            sonuc.add(m);
        }
        return sonuc;
    }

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

    // ---------------------------------------------------------------- yardimcilar

    private PerformansSablon sablonBul(Long sirketId, Long id) {
        return sablonRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sablon", id));
    }

    private PerformansDonem donemBul(Long sirketId, Long id) {
        return donemRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Donem", id));
    }

    private Degerlendirme degerlendirmeBul(Long sirketId, Long id) {
        return degerlendirmeRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Degerlendirme", id));
    }

    private Hedef hedefBul(Long sirketId, Long id) {
        return hedefRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Hedef", id));
    }

    private Map<String, Object> donemMap(PerformansDonem d, String sablonAd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("donemNo", d.getDonemNo());
        m.put("ad", d.getAd());
        m.put("sablonId", d.getSablonId());
        m.put("sablonAd", sablonAd);
        m.put("baslangicTarihi", d.getBaslangicTarihi());
        m.put("bitisTarihi", d.getBitisTarihi());
        m.put("durum", d.getDurum());
        m.put("olusturmaTarihi", d.getOlusturmaTarihi());
        m.put("guncellemeTarihi", d.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> hedefMap(Hedef h) {
        Map<Long, String> personelAdlari = personelAdHaritasi(Set.of(h.getPersonelId()));
        Map<Long, String> donemAdlari = new HashMap<>();
        if (h.getDonemId() != null) {
            donemRepo.findByIdAndSirketId(h.getDonemId(), h.getSirketId())
                    .ifPresent(d -> donemAdlari.put(d.getId(), d.getAd()));
        }
        return hedefMap(h, personelAdlari, donemAdlari);
    }

    private Map<String, Object> hedefMap(Hedef h, Map<Long, String> personelAdlari,
                                         Map<Long, String> donemAdlari) {
        BigDecimal gerceklesen = h.getGerceklesenDeger() != null ? h.getGerceklesenDeger() : BigDecimal.ZERO;
        BigDecimal ilerleme = null;
        if (h.getHedefDeger() != null && h.getHedefDeger().signum() > 0) {
            ilerleme = gerceklesen.multiply(BigDecimal.valueOf(100))
                    .divide(h.getHedefDeger(), 2, RoundingMode.HALF_UP);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId());
        m.put("personelId", h.getPersonelId());
        m.put("personelAd", personelAdlari.get(h.getPersonelId()));
        m.put("donemId", h.getDonemId());
        m.put("donemAd", h.getDonemId() != null ? donemAdlari.get(h.getDonemId()) : null);
        m.put("baslik", h.getBaslik());
        m.put("aciklama", h.getAciklama());
        m.put("hedefDeger", h.getHedefDeger());
        m.put("gerceklesenDeger", gerceklesen);
        m.put("birim", h.getBirim());
        m.put("baslangicTarihi", h.getBaslangicTarihi());
        m.put("bitisTarihi", h.getBitisTarihi());
        m.put("durum", h.getDurum());
        m.put("ilerlemeYuzde", ilerleme);
        m.put("olusturmaTarihi", h.getOlusturmaTarihi());
        m.put("guncellemeTarihi", h.getGuncellemeTarihi());
        return m;
    }

    private Map<Long, String> personelAdHaritasi(Set<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Personel p : personelRepo.findAllById(idler)) {
            sonuc.put(p.getId(), p.getAd() + " " + p.getSoyad());
        }
        return sonuc;
    }

    private Map<Long, String> kullaniciAdHaritasi(Set<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) sonuc.put(k.getId(), kullaniciAd(k));
        return sonuc;
    }

    private static String kullaniciAd(Kullanici k) {
        if (k == null) return null;
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String desen(String q) {
        if (q == null || q.trim().isEmpty()) return null;
        String escaped = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static Long sayi(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
        }
    }

    private static Integer tamsayi(Object v, String alan) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s).intValueExact();
        } catch (Exception e) {
            throw new BusinessException("Gecersiz " + alan + " degeri: " + s);
        }
    }

    private static BigDecimal ondalik(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return new BigDecimal(String.valueOf(n));
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
        }
    }

    private static LocalDate tarih(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate d) return d;
        if (v instanceof LocalDateTime dt) return dt.toLocalDate();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (Exception e) {
            try {
                return OffsetDateTime.parse(s).toLocalDate();
            } catch (Exception ex) {
                throw new BusinessException("Gecersiz tarih degeri: " + s);
            }
        }
    }
}
