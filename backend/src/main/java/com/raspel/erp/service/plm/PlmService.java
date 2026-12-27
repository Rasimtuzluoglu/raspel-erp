package com.raspel.erp.service.plm;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.plm.BomKalem;
import com.raspel.erp.entity.plm.DegisiklikTalebi;
import com.raspel.erp.entity.plm.TeknikDokuman;
import com.raspel.erp.entity.plm.UrunRevizyon;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.plm.BomKalemRepository;
import com.raspel.erp.repository.plm.DegisiklikTalebiRepository;
import com.raspel.erp.repository.plm.TeknikDokumanRepository;
import com.raspel.erp.repository.plm.UrunRevizyonRepository;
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

/** PLM: urun revizyonlari, BOM, degisiklik talepleri (ECR/ECO) ve teknik dokuman versiyonlari. */
@Service
@RequiredArgsConstructor
public class PlmService {

    public static final List<String> REVIZYON_DURUMLARI = List.of("TASLAK", "ONAYDA", "AKTIF", "ARSIV", "IPTAL");
    public static final List<String> TALEP_DURUMLARI =
            List.of("ACIK", "INCELEME", "ONAYDA", "ONAYLANDI", "REDDEDILDI", "UYGULANDI", "IPTAL");
    public static final List<String> TALEP_DUZENLENEBILIR = List.of("ACIK", "INCELEME", "ONAYDA");
    public static final List<String> TALEP_KAYNAKLARI =
            List.of("MUHENDISLIK", "KALITE", "URETIM", "MUSTERI", "DIGER");
    public static final List<String> ONCELIKLER = List.of("DUSUK", "NORMAL", "YUKSEK", "ACIL");
    public static final List<String> DOKUMAN_TIPLERI =
            List.of("TEKNIK_RESIM", "SEME", "KULLANMA_KILAVUZU", "TEST_RAPORU", "DIGER");
    public static final List<String> DOKUMAN_DURUMLARI = List.of("TASLAK", "YAYINDA", "ARSIV");
    public static final List<String> AKTIF_YAPILABILIR_REVIZYONLAR = List.of("TASLAK", "ONAYDA", "AKTIF");

    private static final Map<String, Set<String>> REVIZYON_GECISLER = Map.of(
            "TASLAK", Set.of("ONAYDA", "IPTAL"),
            "ONAYDA", Set.of("AKTIF", "IPTAL"),
            "AKTIF", Set.of("ARSIV"),
            "ARSIV", Set.of(),
            "IPTAL", Set.of());

    private static final Map<String, Set<String>> TALEP_GECISLER = Map.of(
            "ACIK", Set.of("INCELEME", "IPTAL"),
            "INCELEME", Set.of("ONAYDA", "IPTAL"),
            "ONAYDA", Set.of("ONAYLANDI", "REDDEDILDI"),
            "ONAYLANDI", Set.of("UYGULANDI"),
            "REDDEDILDI", Set.of(),
            "UYGULANDI", Set.of(),
            "IPTAL", Set.of());

    private static final Map<String, Set<String>> DOKUMAN_GECISLER = Map.of(
            "TASLAK", Set.of("YAYINDA", "ARSIV"),
            "YAYINDA", Set.of("ARSIV"),
            "ARSIV", Set.of());

    private final UrunRevizyonRepository revizyonRepo;
    private final BomKalemRepository bomRepo;
    private final DegisiklikTalebiRepository talepRepo;
    private final TeknikDokumanRepository dokumanRepo;
    private final StokRepository stokRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("revizyonSayisi", revizyonRepo.countBySirketId(sirketId));
        m.put("aktifRevizyon", revizyonRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("talepAcik", talepRepo.countBySirketIdAndDurum(sirketId, "ACIK"));
        m.put("talepOnayda", talepRepo.countBySirketIdAndDurum(sirketId, "ONAYDA"));
        m.put("talepToplam", talepRepo.countBySirketId(sirketId));
        m.put("dokumanSayisi", dokumanRepo.countBySirketId(sirketId));
        m.put("yayindaDokuman", dokumanRepo.countBySirketIdAndDurum(sirketId, "YAYINDA"));
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> urunler(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        String desen = desen(q);
        Page<Stok> sayfa = stokRepo.filtreli(sirketId, desen, null, null, null, null, null, null, null,
                PageRequest.of(0, 50, Sort.by("ad").ascending()));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Stok s : sayfa.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("ad", s.getAd());
            m.put("kod", s.getStokKodu());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- revizyonlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> revizyonlar(Long sirketId, Long urunId, String durum, String q,
                                                 int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<UrunRevizyon> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (urunId != null) kosullar.add(cb.equal(root.get("urunId"), urunId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("revizyonKodu")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<UrunRevizyon> sonuc = revizyonRepo.findAll(spec, pageable);
        Map<Long, String> urunAdlari = urunAdHaritasi(sonuc.getContent().stream().map(UrunRevizyon::getUrunId).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (UrunRevizyon r : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("urunId", r.getUrunId());
            m.put("urunAd", urunAdlari.get(r.getUrunId()));
            m.put("revizyonKodu", r.getRevizyonKodu());
            m.put("ad", r.getAd());
            m.put("durum", r.getDurum());
            m.put("gecerlilikTarihi", r.getGecerlilikTarihi());
            m.put("kalemSayisi", bomRepo.countByRevizyonId(r.getId()));
            m.put("olusturmaTarihi", r.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> revizyonDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        UrunRevizyon rev = revizyonBul(sirketId, id);
        List<BomKalem> kalemler = bomRepo.findByRevizyonIdOrderBySiraAscIdAsc(id);
        Set<Long> hammaddeIdler = new HashSet<>();
        for (BomKalem k : kalemler) if (k.getHammaddeId() != null) hammaddeIdler.add(k.getHammaddeId());
        Map<Long, String> hammaddeAdlari = new HashMap<>();
        if (!hammaddeIdler.isEmpty()) {
            for (Stok s : stokRepo.findAllById(hammaddeIdler)) hammaddeAdlari.put(s.getId(), s.getAd());
        }
        List<Map<String, Object>> kalemListe = new ArrayList<>();
        for (BomKalem k : kalemler) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("hammaddeId", k.getHammaddeId());
            km.put("hammaddeAd", k.getHammaddeId() != null ? hammaddeAdlari.get(k.getHammaddeId()) : null);
            km.put("aciklama", k.getAciklama());
            km.put("miktar", k.getMiktar());
            km.put("birim", k.getBirim());
            km.put("fireOrani", k.getFireOrani());
            km.put("sira", k.getSira());
            kalemListe.add(km);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("revizyon", revizyonMap(rev));
        sonuc.put("kalemler", kalemListe);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> revizyonOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Revizyon bilgileri zorunludur");
        Long urunId = sayi(body.get("urunId"));
        if (urunId == null) throw new BusinessException("Urun secilmelidir");
        urunBul(sirketId, urunId);
        String revizyonKodu = metin(body.get("revizyonKodu"));
        if (revizyonKodu == null || revizyonKodu.isBlank()) {
            throw new BusinessException("Revizyon kodu zorunludur");
        }
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Revizyon adi zorunludur");
        List<Map<String, Object>> kalemGirdileri = kalemGirdileri(body.get("kalemler"));
        if (revizyonRepo.existsBySirketIdAndUrunIdAndRevizyonKodu(sirketId, urunId, revizyonKodu)) {
            throw new BusinessException("Bu urun ve revizyon kodu zaten mevcut: " + revizyonKodu);
        }
        LocalDateTime now = LocalDateTime.now();
        UrunRevizyon rev = revizyonRepo.save(UrunRevizyon.builder()
                .sirketId(sirketId)
                .urunId(urunId)
                .revizyonKodu(limit(revizyonKodu, 20))
                .ad(limit(ad, 250))
                .aciklama(metin(body.get("aciklama")))
                .durum("TASLAK")
                .gecerlilikTarihi(tarih(body.get("gecerlilikTarihi")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        kalemKaydet(rev, sirketId, kalemGirdileri);
        return revizyonDetay(sirketId, rev.getId());
    }

    @Transactional
    public Map<String, Object> revizyonGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Revizyon bilgileri zorunludur");
        UrunRevizyon rev = revizyonBul(sirketId, id);
        if (!"TASLAK".equals(rev.getDurum()) && !"ONAYDA".equals(rev.getDurum())) {
            throw new BusinessException("Sadece taslak veya onaydaki revizyon guncellenebilir");
        }
        Long urunId = sayi(body.get("urunId"));
        if (urunId == null) throw new BusinessException("Urun secilmelidir");
        urunBul(sirketId, urunId);
        String revizyonKodu = metin(body.get("revizyonKodu"));
        if (revizyonKodu == null || revizyonKodu.isBlank()) {
            throw new BusinessException("Revizyon kodu zorunludur");
        }
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Revizyon adi zorunludur");
        List<Map<String, Object>> kalemGirdileri = kalemGirdileri(body.get("kalemler"));
        if (revizyonRepo.existsBySirketIdAndUrunIdAndRevizyonKoduAndIdNot(sirketId, urunId, revizyonKodu, id)) {
            throw new BusinessException("Bu urun ve revizyon kodu zaten mevcut: " + revizyonKodu);
        }
        rev.setUrunId(urunId);
        rev.setRevizyonKodu(limit(revizyonKodu, 20));
        rev.setAd(limit(ad, 250));
        rev.setAciklama(metin(body.get("aciklama")));
        rev.setGecerlilikTarihi(tarih(body.get("gecerlilikTarihi")));
        rev.setGuncellemeTarihi(LocalDateTime.now());
        revizyonRepo.save(rev);
        bomRepo.deleteByRevizyonId(id);
        kalemKaydet(rev, sirketId, kalemGirdileri);
        return revizyonDetay(sirketId, id);
    }

    @Transactional
    public Map<String, Object> revizyonDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!REVIZYON_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        UrunRevizyon rev = revizyonBul(sirketId, id);
        Set<String> izinli = REVIZYON_GECISLER.getOrDefault(rev.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + rev.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        if ("AKTIF".equals(yeniDurum)) {
            revizyonAktifYap(rev, sirketId, now);
        } else {
            rev.setDurum(yeniDurum);
            rev.setGuncellemeTarihi(now);
            revizyonRepo.save(rev);
        }
        return revizyonDetay(sirketId, id);
    }

    private void revizyonAktifYap(UrunRevizyon rev, Long sirketId, LocalDateTime now) {
        for (UrunRevizyon diger : revizyonRepo.findBySirketIdAndUrunIdAndDurum(sirketId, rev.getUrunId(), "AKTIF")) {
            if (!Objects.equals(diger.getId(), rev.getId())) {
                diger.setDurum("ARSIV");
                diger.setGuncellemeTarihi(now);
                revizyonRepo.save(diger);
            }
        }
        rev.setDurum("AKTIF");
        if (rev.getGecerlilikTarihi() == null) rev.setGecerlilikTarihi(LocalDate.now());
        rev.setGuncellemeTarihi(now);
        revizyonRepo.save(rev);
    }

    private void kalemKaydet(UrunRevizyon rev, Long sirketId, List<Map<String, Object>> girdiler) {
        int i = 0;
        for (Map<String, Object> g : girdiler) {
            BigDecimal miktar = ondalik(g.get("miktar"));
            if (miktar == null || miktar.signum() <= 0) {
                throw new BusinessException("Kalem miktari 0'dan buyuk olmalidir");
            }
            BigDecimal fireOrani = ondalik(g.get("fireOrani"));
            if (fireOrani == null) fireOrani = BigDecimal.ZERO;
            Integer sira = tamSayi(g.get("sira"));
            bomRepo.save(BomKalem.builder()
                    .revizyonId(rev.getId())
                    .sirketId(sirketId)
                    .hammaddeId(sayi(g.get("hammaddeId")))
                    .aciklama(limit(nullIfBlank(metin(g.get("aciklama"))), 300))
                    .miktar(miktar)
                    .birim(limit(nullIfBlank(metin(g.get("birim"))), 20))
                    .fireOrani(fireOrani)
                    .sira(sira != null ? sira : i)
                    .olusturmaTarihi(LocalDateTime.now())
                    .build());
            i++;
        }
    }

    // ---------------------------------------------------------------- degisiklik talepleri

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> talepler(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<DegisiklikTalebi> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("talepNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<DegisiklikTalebi> sonuc = talepRepo.findAll(spec, pageable);
        Map<Long, String> urunAdlari = urunAdHaritasi(sonuc.getContent().stream()
                .map(DegisiklikTalebi::getUrunId).filter(Objects::nonNull).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (DegisiklikTalebi t : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("talepNo", t.getTalepNo());
            m.put("baslik", t.getBaslik());
            m.put("durum", t.getDurum());
            m.put("oncelik", t.getOncelik());
            m.put("kaynak", t.getKaynak());
            m.put("urunId", t.getUrunId());
            m.put("urunAd", t.getUrunId() != null ? urunAdlari.get(t.getUrunId()) : null);
            m.put("hedefTarih", t.getHedefTarih());
            m.put("olusturmaTarihi", t.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> talepDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return talepMap(talepBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> talepOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Degisiklik talebi bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Talep basligi zorunludur");
        String kaynak = kaynakCoz(body.get("kaynak"), "DIGER");
        String oncelik = oncelikCoz(body.get("oncelik"), "NORMAL");
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);

        Long urunId = sayi(body.get("urunId"));
        Long mevcutRevId = sayi(body.get("mevcutRevizyonId"));
        Long hedefRevId = sayi(body.get("hedefRevizyonId"));
        UrunRevizyon mevcut = mevcutRevId != null ? revizyonDogrula(sirketId, mevcutRevId, urunId) : null;
        if (mevcut != null && urunId == null) urunId = mevcut.getUrunId();
        UrunRevizyon hedef = hedefRevId != null ? revizyonDogrula(sirketId, hedefRevId, urunId) : null;
        if (hedef != null && urunId == null) urunId = hedef.getUrunId();
        if (urunId != null) urunBul(sirketId, urunId);

        LocalDateTime now = LocalDateTime.now();
        DegisiklikTalebi talep = talepRepo.save(DegisiklikTalebi.builder()
                .sirketId(sirketId)
                .talepNo(seriNoServisi.degisiklikTalepNoUret(sirketId))
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .kaynak(kaynak)
                .urunId(urunId)
                .mevcutRevizyonId(mevcutRevId)
                .hedefRevizyonId(hedefRevId)
                .gerekce(metin(body.get("gerekce")))
                .etkiAnalizi(metin(body.get("etkiAnalizi")))
                .oncelik(oncelik)
                .durum("ACIK")
                .sorumluKullaniciId(sorumluId)
                .hedefTarih(tarih(body.get("hedefTarih")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        return talepMap(talep);
    }

    @Transactional
    public Map<String, Object> talepGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Degisiklik talebi bilgileri zorunludur");
        DegisiklikTalebi talep = talepBul(sirketId, id);
        if (!TALEP_DUZENLENEBILIR.contains(talep.getDurum())) {
            throw new BusinessException("Bu durumdaki degisiklik talebi duzenlenemez");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Talep basligi zorunludur");
        String kaynak = kaynakCoz(body.get("kaynak"), talep.getKaynak());
        String oncelik = oncelikCoz(body.get("oncelik"), talep.getOncelik());
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);

        Long urunId = sayi(body.get("urunId"));
        Long mevcutRevId = sayi(body.get("mevcutRevizyonId"));
        Long hedefRevId = sayi(body.get("hedefRevizyonId"));
        UrunRevizyon mevcut = mevcutRevId != null ? revizyonDogrula(sirketId, mevcutRevId, urunId) : null;
        if (mevcut != null && urunId == null) urunId = mevcut.getUrunId();
        UrunRevizyon hedef = hedefRevId != null ? revizyonDogrula(sirketId, hedefRevId, urunId) : null;
        if (hedef != null && urunId == null) urunId = hedef.getUrunId();
        if (urunId != null) urunBul(sirketId, urunId);

        talep.setBaslik(limit(baslik, 250));
        talep.setAciklama(metin(body.get("aciklama")));
        talep.setKaynak(kaynak);
        talep.setUrunId(urunId);
        talep.setMevcutRevizyonId(mevcutRevId);
        talep.setHedefRevizyonId(hedefRevId);
        talep.setGerekce(metin(body.get("gerekce")));
        talep.setEtkiAnalizi(metin(body.get("etkiAnalizi")));
        talep.setOncelik(oncelik);
        talep.setSorumluKullaniciId(sorumluId);
        talep.setHedefTarih(tarih(body.get("hedefTarih")));
        talep.setGuncellemeTarihi(LocalDateTime.now());
        talepRepo.save(talep);
        return talepMap(talep);
    }

    @Transactional
    public Map<String, Object> talepDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!TALEP_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        DegisiklikTalebi talep = talepBul(sirketId, id);
        Set<String> izinli = TALEP_GECISLER.getOrDefault(talep.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + talep.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        if ("ONAYLANDI".equals(yeniDurum)) {
            talep.setOnaylayanKullaniciId(kullaniciId);
            talep.setOnayTarihi(now);
        } else if ("UYGULANDI".equals(yeniDurum)) {
            if (talep.getHedefRevizyonId() == null) {
                throw new BusinessException("Uygulamak icin hedef revizyon secilmelidir");
            }
            UrunRevizyon hedef = revizyonBul(sirketId, talep.getHedefRevizyonId());
            if (AKTIF_YAPILABILIR_REVIZYONLAR.contains(hedef.getDurum())) {
                revizyonAktifYap(hedef, sirketId, now);
            }
        }
        talep.setDurum(yeniDurum);
        talep.setGuncellemeTarihi(now);
        talepRepo.save(talep);
        return talepMap(talep);
    }

    // ---------------------------------------------------------------- teknik dokumanlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> dokumanlar(Long sirketId, Long urunId, String tip, String durum,
                                                String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String tipNorm = normalize(tip);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<TeknikDokuman> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (urunId != null) kosullar.add(cb.equal(root.get("urunId"), urunId));
            if (!tipNorm.isBlank()) kosullar.add(cb.equal(root.get("tip"), tipNorm));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("kod")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<TeknikDokuman> sonuc = dokumanRepo.findAll(spec, pageable);
        Map<Long, String> urunAdlari = urunAdHaritasi(sonuc.getContent().stream()
                .map(TeknikDokuman::getUrunId).filter(Objects::nonNull).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (TeknikDokuman d : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("urunId", d.getUrunId());
            m.put("urunAd", d.getUrunId() != null ? urunAdlari.get(d.getUrunId()) : null);
            m.put("kod", d.getKod());
            m.put("ad", d.getAd());
            m.put("tip", d.getTip());
            m.put("versiyon", d.getVersiyon());
            m.put("durum", d.getDurum());
            m.put("revizyonId", d.getRevizyonId());
            m.put("belgeId", d.getBelgeId());
            m.put("oncekiDokumanId", d.getOncekiDokumanId());
            m.put("aciklama", d.getAciklama());
            m.put("olusturmaTarihi", d.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dokumanDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return dokumanMap(dokumanBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> dokumanOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Dokuman bilgileri zorunludur");
        Long urunId = sayi(body.get("urunId"));
        if (urunId == null) throw new BusinessException("Urun secilmelidir");
        urunBul(sirketId, urunId);
        String kod = metin(body.get("kod"));
        if (kod == null || kod.isBlank()) throw new BusinessException("Dokuman kodu zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Dokuman adi zorunludur");
        String tip = tipCoz(body.get("tip"), "DIGER");
        Long revizyonId = sayi(body.get("revizyonId"));
        if (revizyonId != null) revizyonDogrula(sirketId, revizyonId, urunId);
        if (dokumanRepo.existsBySirketIdAndUrunIdAndKodAndVersiyon(sirketId, urunId, kod, 1)) {
            throw new BusinessException("Bu urun ve kod icin dokuman zaten mevcut: " + kod);
        }
        TeknikDokuman dokuman = dokumanRepo.save(TeknikDokuman.builder()
                .sirketId(sirketId)
                .urunId(urunId)
                .revizyonId(revizyonId)
                .kod(limit(kod, 40))
                .ad(limit(ad, 250))
                .tip(tip)
                .versiyon(1)
                .durum("TASLAK")
                .belgeId(sayi(body.get("belgeId")))
                .aciklama(metin(body.get("aciklama")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return dokumanMap(dokuman);
    }

    @Transactional
    public Map<String, Object> dokumanGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Dokuman bilgileri zorunludur");
        TeknikDokuman dokuman = dokumanBul(sirketId, id);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Dokuman adi zorunludur");
        String tip = tipCoz(body.get("tip"), dokuman.getTip());
        dokuman.setAd(limit(ad, 250));
        dokuman.setTip(tip);
        dokuman.setAciklama(metin(body.get("aciklama")));
        if (body.containsKey("belgeId")) {
            dokuman.setBelgeId(sayi(body.get("belgeId")));
        }
        dokuman.setGuncellemeTarihi(LocalDateTime.now());
        dokumanRepo.save(dokuman);
        return dokumanMap(dokuman);
    }

    @Transactional
    public Map<String, Object> dokumanDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!DOKUMAN_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        TeknikDokuman dokuman = dokumanBul(sirketId, id);
        Set<String> izinli = DOKUMAN_GECISLER.getOrDefault(dokuman.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + dokuman.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        if ("YAYINDA".equals(yeniDurum)) {
            List<TeknikDokuman> oncekiYayinda = dokumanRepo.findBySirketIdAndUrunIdAndKodAndDurum(
                    sirketId, dokuman.getUrunId(), dokuman.getKod(), "YAYINDA");
            for (TeknikDokuman d : oncekiYayinda) {
                if (!Objects.equals(d.getId(), dokuman.getId())) {
                    d.setDurum("ARSIV");
                    d.setGuncellemeTarihi(now);
                    dokumanRepo.save(d);
                }
            }
        }
        dokuman.setDurum(yeniDurum);
        dokuman.setGuncellemeTarihi(now);
        dokumanRepo.save(dokuman);
        return dokumanMap(dokuman);
    }

    @Transactional
    public Map<String, Object> dokumanYeniVersiyon(Long sirketId, Long kullaniciId, Long id,
                                                    Map<String, Object> body) {
        sirketZorunlu(sirketId);
        TeknikDokuman eski = dokumanBul(sirketId, id);
        List<TeknikDokuman> tum = dokumanRepo.findBySirketIdAndUrunIdAndKodOrderByVersiyonDesc(
                sirketId, eski.getUrunId(), eski.getKod());
        int max = 0;
        for (TeknikDokuman d : tum) {
            if (d.getVersiyon() != null && d.getVersiyon() > max) max = d.getVersiyon();
        }
        int yeniVersiyon = max + 1;
        while (dokumanRepo.existsBySirketIdAndUrunIdAndKodAndVersiyon(
                sirketId, eski.getUrunId(), eski.getKod(), yeniVersiyon)) {
            yeniVersiyon++;
        }
        Map<String, Object> g = body == null ? Map.of() : body;
        String ad = metin(g.get("ad"));
        if (ad == null || ad.isBlank()) ad = eski.getAd();
        String tip = tipCoz(g.get("tip"), eski.getTip());
        String aciklama = g.containsKey("aciklama") ? metin(g.get("aciklama")) : eski.getAciklama();
        Long belgeId = g.containsKey("belgeId") ? sayi(g.get("belgeId")) : eski.getBelgeId();
        TeknikDokuman yeni = dokumanRepo.save(TeknikDokuman.builder()
                .sirketId(sirketId)
                .urunId(eski.getUrunId())
                .revizyonId(eski.getRevizyonId())
                .kod(eski.getKod())
                .ad(limit(ad, 250))
                .tip(tip)
                .versiyon(yeniVersiyon)
                .durum("TASLAK")
                .belgeId(belgeId)
                .oncekiDokumanId(eski.getId())
                .aciklama(aciklama)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return dokumanMap(yeni);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> dokumanGecmis(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        TeknikDokuman eski = dokumanBul(sirketId, id);
        List<TeknikDokuman> tum = dokumanRepo.findBySirketIdAndUrunIdAndKodOrderByVersiyonDesc(
                sirketId, eski.getUrunId(), eski.getKod());
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (TeknikDokuman d : tum) sonuc.add(dokumanMap(d));
        return sonuc;
    }

    @Transactional
    public Map<String, Object> dokumanSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        TeknikDokuman dokuman = dokumanBul(sirketId, id);
        if (!"TASLAK".equals(dokuman.getDurum())) {
            throw new BusinessException("Sadece taslak dokuman silinebilir");
        }
        dokumanRepo.delete(dokuman);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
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

    private UrunRevizyon revizyonBul(Long sirketId, Long id) {
        return revizyonRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Urun revizyonu", id));
    }

    private DegisiklikTalebi talepBul(Long sirketId, Long id) {
        return talepRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Degisiklik talebi", id));
    }

    private TeknikDokuman dokumanBul(Long sirketId, Long id) {
        return dokumanRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Teknik dokuman", id));
    }

    private UrunRevizyon revizyonDogrula(Long sirketId, Long revizyonId, Long urunId) {
        UrunRevizyon rev = revizyonRepo.findByIdAndSirketId(revizyonId, sirketId)
                .orElseThrow(() -> new BusinessException("Revizyon bulunamadi: " + revizyonId));
        if (urunId != null && !Objects.equals(rev.getUrunId(), urunId)) {
            throw new BusinessException("Revizyon urunle uyumlu degil: " + revizyonId);
        }
        return rev;
    }

    private Stok urunBul(Long sirketId, Long urunId) {
        Stok stok = stokRepo.findById(urunId).orElse(null);
        if (stok == null || !Objects.equals(stok.getSirketId(), sirketId)) {
            throw new BusinessException("Urun bulunamadi: " + urunId);
        }
        return stok;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> kalemGirdileri(Object v) {
        if (!(v instanceof Collection<?> c) || c.isEmpty()) {
            throw new BusinessException("En az bir BOM kalemi zorunludur");
        }
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Object o : c) {
            if (!(o instanceof Map<?, ?> m)) throw new BusinessException("BOM kalemi formati gecersiz");
            sonuc.add((Map<String, Object>) m);
        }
        return sonuc;
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, Sort.by(Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
    }

    private Map<String, Object> revizyonMap(UrunRevizyon r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("urunId", r.getUrunId());
        m.put("urunAd", urunAd(r.getUrunId()));
        m.put("revizyonKodu", r.getRevizyonKodu());
        m.put("ad", r.getAd());
        m.put("aciklama", r.getAciklama());
        m.put("durum", r.getDurum());
        m.put("gecerlilikTarihi", r.getGecerlilikTarihi());
        m.put("olusturanKullaniciId", r.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", r.getOlusturmaTarihi());
        m.put("guncellemeTarihi", r.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> talepMap(DegisiklikTalebi t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("talepNo", t.getTalepNo());
        m.put("baslik", t.getBaslik());
        m.put("aciklama", t.getAciklama());
        m.put("kaynak", t.getKaynak());
        m.put("urunId", t.getUrunId());
        m.put("urunAd", t.getUrunId() != null ? urunAd(t.getUrunId()) : null);
        m.put("mevcutRevizyonId", t.getMevcutRevizyonId());
        m.put("mevcutRevizyonKodu", revizyonKodu(t.getMevcutRevizyonId(), t.getSirketId()));
        m.put("hedefRevizyonId", t.getHedefRevizyonId());
        m.put("hedefRevizyonKodu", revizyonKodu(t.getHedefRevizyonId(), t.getSirketId()));
        m.put("gerekce", t.getGerekce());
        m.put("etkiAnalizi", t.getEtkiAnalizi());
        m.put("oncelik", t.getOncelik());
        m.put("durum", t.getDurum());
        m.put("sorumluKullaniciId", t.getSorumluKullaniciId());
        m.put("sorumluAd", kullaniciAdBul(t.getSorumluKullaniciId()));
        m.put("hedefTarih", t.getHedefTarih());
        m.put("onaylayanKullaniciId", t.getOnaylayanKullaniciId());
        m.put("onaylayanAd", kullaniciAdBul(t.getOnaylayanKullaniciId()));
        m.put("onayTarihi", t.getOnayTarihi());
        m.put("olusturanKullaniciId", t.getOlusturanKullaniciId());
        m.put("olusturanAd", kullaniciAdBul(t.getOlusturanKullaniciId()));
        m.put("olusturmaTarihi", t.getOlusturmaTarihi());
        m.put("guncellemeTarihi", t.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> dokumanMap(TeknikDokuman d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("urunId", d.getUrunId());
        m.put("urunAd", urunAd(d.getUrunId()));
        m.put("kod", d.getKod());
        m.put("ad", d.getAd());
        m.put("tip", d.getTip());
        m.put("versiyon", d.getVersiyon());
        m.put("durum", d.getDurum());
        m.put("revizyonId", d.getRevizyonId());
        m.put("belgeId", d.getBelgeId());
        m.put("oncekiDokumanId", d.getOncekiDokumanId());
        m.put("aciklama", d.getAciklama());
        m.put("olusturanKullaniciId", d.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", d.getOlusturmaTarihi());
        m.put("guncellemeTarihi", d.getGuncellemeTarihi());
        return m;
    }

    private String urunAd(Long urunId) {
        if (urunId == null) return null;
        return stokRepo.findById(urunId).map(Stok::getAd).orElse(null);
    }

    private Map<Long, String> urunAdHaritasi(List<Long> urunIdler) {
        Map<Long, String> sonuc = new HashMap<>();
        Set<Long> idler = new HashSet<>();
        for (Long id : urunIdler) if (id != null) idler.add(id);
        if (idler.isEmpty()) return sonuc;
        for (Stok s : stokRepo.findAllById(idler)) sonuc.put(s.getId(), s.getAd());
        return sonuc;
    }

    private String revizyonKodu(Long revizyonId, Long sirketId) {
        if (revizyonId == null) return null;
        return revizyonRepo.findByIdAndSirketId(revizyonId, sirketId)
                .map(UrunRevizyon::getRevizyonKodu).orElse(null);
    }

    private String kullaniciAdBul(Long kullaniciId) {
        if (kullaniciId == null) return null;
        return kullaniciRepo.findById(kullaniciId).map(PlmService::kullaniciAd).orElse(null);
    }

    private void kullaniciBul(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (k.getSirketId() != null && !Objects.equals(k.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kullanici", kullaniciId);
        }
    }

    private String kaynakCoz(Object v, String varsayilan) {
        String kaynak = normalize(metin(v));
        if (kaynak.isBlank()) return varsayilan;
        if (!TALEP_KAYNAKLARI.contains(kaynak)) throw new BusinessException("Gecersiz kaynak: " + kaynak);
        return kaynak;
    }

    private String oncelikCoz(Object v, String varsayilan) {
        String oncelik = normalize(metin(v));
        if (oncelik.isBlank()) return varsayilan;
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + oncelik);
        return oncelik;
    }

    private String tipCoz(Object v, String varsayilan) {
        String tip = normalize(metin(v));
        if (tip.isBlank()) return varsayilan;
        if (!DOKUMAN_TIPLERI.contains(tip)) throw new BusinessException("Gecersiz dokuman tipi: " + tip);
        return tip;
    }

    private static String kullaniciAd(Kullanici k) {
        if (k == null) return null;
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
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

    private static Integer tamSayi(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("Gecersiz sayisal deger: " + s);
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
