package com.raspel.erp.service.bakim;

import com.raspel.erp.entity.bakim.Ariza;
import com.raspel.erp.entity.bakim.BakimEmri;
import com.raspel.erp.entity.bakim.BakimKalem;
import com.raspel.erp.entity.bakim.Ekipman;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.bakim.ArizaRepository;
import com.raspel.erp.repository.bakim.BakimEmriRepository;
import com.raspel.erp.repository.bakim.BakimKalemRepository;
import com.raspel.erp.repository.bakim.EkipmanRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.SeriNoServisi;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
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

/** Bakim yonetimi: ekipman, bakim emirleri, kalemler ve ariza yasam dongusu. */
@Service
@RequiredArgsConstructor
public class BakimService {

    public static final List<String> EMIR_DURUMLARI = List.of("ACIK", "PLANLANDI", "DEVAM_EDEN", "TAMAMLANDI", "IPTAL");
    public static final List<String> KAPALI_EMIR_DURUMLARI = List.of("TAMAMLANDI", "IPTAL");
    public static final List<String> EMIR_TURLERI = List.of("PERIYODIK", "ARIZA", "ONLEYICI");
    public static final List<String> ONCELIKLER = List.of("DUSUK", "NORMAL", "YUKSEK", "ACIL");
    public static final List<String> KALEM_TURLERI = List.of("ISGUCU", "PARCA", "DIS_HIZMET");
    public static final List<String> ARIZA_DURUMLARI = List.of("ACIK", "BAKIMDA", "COZULDU", "IPTAL");
    public static final List<String> ACIK_ARIZA_DURUMLARI = List.of("ACIK", "BAKIMDA");
    public static final List<String> KAPALI_ARIZA_DURUMLARI = List.of("COZULDU", "IPTAL");

    private static final Map<String, Set<String>> EMIR_GECISLER = Map.of(
            "ACIK", Set.of("PLANLANDI", "IPTAL"),
            "PLANLANDI", Set.of("DEVAM_EDEN", "IPTAL"),
            "DEVAM_EDEN", Set.of("TAMAMLANDI"),
            "TAMAMLANDI", Set.of(),
            "IPTAL", Set.of());

    private static final Map<String, Set<String>> ARIZA_GECISLER = Map.of(
            "ACIK", Set.of("BAKIMDA", "COZULDU", "IPTAL"),
            "BAKIMDA", Set.of("COZULDU", "IPTAL"),
            "COZULDU", Set.of(),
            "IPTAL", Set.of());

    private final EkipmanRepository ekipmanRepo;
    private final BakimEmriRepository emriRepo;
    private final BakimKalemRepository kalemRepo;
    private final ArizaRepository arizaRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        LocalDate bugun = LocalDate.now();
        BigDecimal toplamMaliyet = emriRepo.toplamTamamlananMaliyet(sirketId);
        if (toplamMaliyet == null) toplamMaliyet = BigDecimal.ZERO;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ekipmanSayisi", ekipmanRepo.countBySirketId(sirketId));
        m.put("aktifEkipman", ekipmanRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("acikEmir", emriRepo.countBySirketIdAndDurumNotIn(sirketId, KAPALI_EMIR_DURUMLARI));
        m.put("gecikmisEmir", emriRepo.countGecikmis(sirketId, KAPALI_EMIR_DURUMLARI, bugun));
        m.put("arizaliEkipman", ekipmanRepo.countBySirketIdAndDurum(sirketId, "ARIZALI"));
        m.put("buHaftaBakim", ekipmanRepo.countBySirketIdAndDurumAndSonrakiBakimTarihiBetween(
                sirketId, "AKTIF", bugun, bugun.plusDays(7)));
        m.put("toplamMaliyet", toplamMaliyet.setScale(2, RoundingMode.HALF_UP));
        return m;
    }

    // ---------------------------------------------------------------- ekipmanlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> ekipmanlar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut, "olusturmaTarihi");
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Ekipman> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("ekipmanKodu")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("seriNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("lokasyon")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Ekipman> sonuc = ekipmanRepo.findAll(spec, pageable);
        LocalDate bugun = LocalDate.now();
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Ekipman e : sonuc.getContent()) {
            Map<String, Object> m = ekipmanMap(e);
            boolean gecikti = "AKTIF".equals(e.getDurum()) && e.getSonrakiBakimTarihi() != null
                    && e.getSonrakiBakimTarihi().isBefore(bugun);
            m.put("bakimGecikti", gecikti);
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ekipmanDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Ekipman ekipman = ekipmanBul(sirketId, id);
        Map<String, Object> em = ekipmanMap(ekipman);
        List<Map<String, Object>> emirler = new ArrayList<>();
        for (BakimEmri e : emriRepo.findByEkipmanIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(id, sirketId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("emirNo", e.getEmirNo());
            m.put("tur", e.getTur());
            m.put("baslik", e.getBaslik());
            m.put("durum", e.getDurum());
            m.put("oncelik", e.getOncelik());
            m.put("planlananTarih", e.getPlanlananTarih());
            m.put("tamamlanmaTarihi", e.getTamamlanmaTarihi());
            m.put("maliyet", e.getMaliyet());
            emirler.add(m);
        }
        List<Map<String, Object>> arizalar = new ArrayList<>();
        for (Ariza a : arizaRepo.findByEkipmanIdAndSirketIdOrderByBaslangicTarihiDescIdDesc(id, sirketId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("baslik", a.getBaslik());
            m.put("durum", a.getDurum());
            m.put("oncelik", a.getOncelik());
            m.put("baslangicTarihi", a.getBaslangicTarihi());
            m.put("cozumTarihi", a.getCozumTarihi());
            arizalar.add(m);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("ekipman", em);
        sonuc.put("emirler", emirler);
        sonuc.put("arizalar", arizalar);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> ekipmanOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ekipman bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Ekipman adi zorunludur");
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);
        LocalDate alisTarihi = tarih(body.get("alisTarihi"));
        Integer periyodikGun = tamSayi(body.get("periyodikGun"));
        LocalDate sonrakiBakim = null;
        if (periyodikGun != null && periyodikGun > 0 && alisTarihi != null) {
            sonrakiBakim = alisTarihi.plusDays(periyodikGun);
        }
        LocalDateTime now = LocalDateTime.now();
        Ekipman ekipman = ekipmanRepo.save(Ekipman.builder()
                .sirketId(sirketId)
                .ekipmanKodu(seriNoServisi.ekipmanNoUret(sirketId))
                .ad(limit(ad, 250))
                .kategori(limit(nullIfBlank(metin(body.get("kategori"))), 100))
                .marka(limit(nullIfBlank(metin(body.get("marka"))), 100))
                .model(limit(nullIfBlank(metin(body.get("model"))), 100))
                .seriNo(limit(nullIfBlank(metin(body.get("seriNo"))), 100))
                .demirbasId(sayi(body.get("demirbasId")))
                .lokasyon(limit(nullIfBlank(metin(body.get("lokasyon"))), 200))
                .sorumluKullaniciId(sorumluId)
                .alisTarihi(alisTarihi)
                .garantiBitis(tarih(body.get("garantiBitis")))
                .periyodikGun(periyodikGun)
                .sonrakiBakimTarihi(sonrakiBakim)
                .durum("AKTIF")
                .aciklama(metin(body.get("aciklama")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        return ekipmanDetay(sirketId, ekipman.getId());
    }

    @Transactional
    public Map<String, Object> ekipmanGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ekipman bilgileri zorunludur");
        Ekipman ekipman = ekipmanBul(sirketId, id);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Ekipman adi zorunludur");
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);
        Integer yeniPeriyodik = tamSayi(body.get("periyodikGun"));
        if (!Objects.equals(yeniPeriyodik, ekipman.getPeriyodikGun())) {
            if (yeniPeriyodik != null && yeniPeriyodik > 0) {
                LocalDate baz = ekipman.getSonBakimTarihi() != null
                        ? ekipman.getSonBakimTarihi() : LocalDate.now();
                ekipman.setSonrakiBakimTarihi(baz.plusDays(yeniPeriyodik));
            } else {
                ekipman.setSonrakiBakimTarihi(null);
            }
        }
        ekipman.setAd(limit(ad, 250));
        ekipman.setKategori(limit(nullIfBlank(metin(body.get("kategori"))), 100));
        ekipman.setMarka(limit(nullIfBlank(metin(body.get("marka"))), 100));
        ekipman.setModel(limit(nullIfBlank(metin(body.get("model"))), 100));
        ekipman.setSeriNo(limit(nullIfBlank(metin(body.get("seriNo"))), 100));
        ekipman.setDemirbasId(sayi(body.get("demirbasId")));
        ekipman.setLokasyon(limit(nullIfBlank(metin(body.get("lokasyon"))), 200));
        ekipman.setSorumluKullaniciId(sorumluId);
        ekipman.setAlisTarihi(tarih(body.get("alisTarihi")));
        ekipman.setGarantiBitis(tarih(body.get("garantiBitis")));
        ekipman.setPeriyodikGun(yeniPeriyodik);
        ekipman.setAciklama(metin(body.get("aciklama")));
        ekipman.setGuncellemeTarihi(LocalDateTime.now());
        ekipmanRepo.save(ekipman);
        return ekipmanDetay(sirketId, ekipman.getId());
    }

    @Transactional
    public Map<String, Object> ekipmanSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Ekipman ekipman = ekipmanBul(sirketId, id);
        if (emriRepo.existsByEkipmanIdAndSirketIdAndDurumNotIn(id, sirketId, KAPALI_EMIR_DURUMLARI)) {
            throw new BusinessException("Acik bakim emri bulunan ekipman silinemez");
        }
        if (arizaRepo.existsByEkipmanIdAndSirketIdAndDurumNotIn(id, sirketId, KAPALI_ARIZA_DURUMLARI)) {
            throw new BusinessException("Acik ariza bulunan ekipman silinemez");
        }
        ekipman.setDurum("HURDA");
        ekipman.setGuncellemeTarihi(LocalDateTime.now());
        ekipmanRepo.save(ekipman);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "HURDA");
        return m;
    }

    // ---------------------------------------------------------------- bakim emirleri

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> emirler(Long sirketId, String durum, String tur, String q,
                                             int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut, "olusturmaTarihi");
        String durumNorm = normalize(durum);
        String turNorm = normalize(tur);
        String desen = desen(q);
        Specification<BakimEmri> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (!turNorm.isBlank()) kosullar.add(cb.equal(root.get("tur"), turNorm));
            if (desen != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<Ekipman> er = sub.from(Ekipman.class);
                sub.select(er.get("id")).where(
                        cb.equal(er.get("sirketId"), sirketId),
                        cb.like(cb.lower(er.<String>get("ad")), desen, '\\'));
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("emirNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'),
                        root.get("ekipmanId").in(sub)));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<BakimEmri> sonuc = emriRepo.findAll(spec, pageable);
        List<BakimEmri> list = sonuc.getContent();
        Map<Long, String> ekipmanAdlari = new HashMap<>();
        Set<Long> ekipmanIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (BakimEmri e : list) {
            if (e.getEkipmanId() != null) ekipmanIdler.add(e.getEkipmanId());
            if (e.getAtananKullaniciId() != null) kullaniciIdler.add(e.getAtananKullaniciId());
        }
        if (!ekipmanIdler.isEmpty()) {
            for (Ekipman ek : ekipmanRepo.findAllById(ekipmanIdler)) ekipmanAdlari.put(ek.getId(), ek.getAd());
        }
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (BakimEmri e : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("emirNo", e.getEmirNo());
            m.put("ekipmanId", e.getEkipmanId());
            m.put("ekipmanAd", e.getEkipmanId() != null ? ekipmanAdlari.get(e.getEkipmanId()) : null);
            m.put("tur", e.getTur());
            m.put("baslik", e.getBaslik());
            m.put("durum", e.getDurum());
            m.put("oncelik", e.getOncelik());
            m.put("planlananTarih", e.getPlanlananTarih());
            m.put("atananKullaniciId", e.getAtananKullaniciId());
            m.put("atananAd", e.getAtananKullaniciId() != null ? kullaniciAdlari.get(e.getAtananKullaniciId()) : null);
            m.put("maliyet", e.getMaliyet());
            m.put("olusturmaTarihi", e.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> emirDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        BakimEmri emri = emriBul(sirketId, id);
        List<Map<String, Object>> kalemler = new ArrayList<>();
        for (BakimKalem k : kalemRepo.findByEmirIdOrderByIdAsc(emri.getId())) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("tur", k.getTur());
            km.put("aciklama", k.getAciklama());
            km.put("miktar", k.getMiktar());
            km.put("birimFiyat", k.getBirimFiyat());
            km.put("toplam", k.getToplam());
            kalemler.add(km);
        }
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(emri.getEkipmanId(), sirketId).orElse(null);
        Map<String, Object> em = new LinkedHashMap<>();
        if (ekipman != null) {
            em.put("id", ekipman.getId());
            em.put("ekipmanKodu", ekipman.getEkipmanKodu());
            em.put("ad", ekipman.getAd());
            em.put("seriNo", ekipman.getSeriNo());
            em.put("lokasyon", ekipman.getLokasyon());
            em.put("durum", ekipman.getDurum());
            em.put("periyodikGun", ekipman.getPeriyodikGun());
            em.put("sonBakimTarihi", ekipman.getSonBakimTarihi());
            em.put("sonrakiBakimTarihi", ekipman.getSonrakiBakimTarihi());
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("emir", emirMap(emri));
        sonuc.put("kalemler", kalemler);
        sonuc.put("ekipman", em);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> emirOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Bakim emri bilgileri zorunludur");
        Long ekipmanId = sayi(body.get("ekipmanId"));
        if (ekipmanId == null) throw new BusinessException("Ekipman secilmelidir");
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(ekipmanId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman", ekipmanId));
        if ("HURDA".equals(ekipman.getDurum())) {
            throw new BusinessException("Hurda ekipman icin bakim emri olusturulamaz");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Bakim emri basligi zorunludur");
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = "PERIYODIK";
        if (!EMIR_TURLERI.contains(tur)) throw new BusinessException("Gecersiz bakim emri turu: " + tur);
        String oncelik = normalize(metin(body.get("oncelik")));
        if (oncelik.isBlank()) oncelik = "NORMAL";
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + oncelik);
        Long atananId = sayi(body.get("atananKullaniciId"));
        if (atananId != null) kullaniciBul(sirketId, atananId);
        BakimEmri emri = emriRepo.save(BakimEmri.builder()
                .sirketId(sirketId)
                .emirNo(seriNoServisi.bakimEmriNoUret(sirketId))
                .ekipmanId(ekipmanId)
                .tur(tur)
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .durum("ACIK")
                .oncelik(oncelik)
                .planlananTarih(tarih(body.get("planlananTarih")))
                .atananKullaniciId(atananId)
                .maliyet(BigDecimal.ZERO)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return emirDetay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> emirDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!EMIR_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        BakimEmri emri = emriBul(sirketId, id);
        Set<String> izinli = EMIR_GECISLER.getOrDefault(emri.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + emri.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(emri.getEkipmanId(), sirketId).orElse(null);

        emri.setDurum(yeniDurum);
        if ("DEVAM_EDEN".equals(yeniDurum)) {
            if (emri.getBaslangicTarihi() == null) emri.setBaslangicTarihi(now);
            if (ekipman != null && "AKTIF".equals(ekipman.getDurum())) {
                ekipman.setDurum("BAKIMDA");
                ekipman.setGuncellemeTarihi(now);
                ekipmanRepo.save(ekipman);
            }
        } else if ("TAMAMLANDI".equals(yeniDurum)) {
            emri.setTamamlanmaTarihi(now);
            emri.setMaliyet(kalemToplami(emri.getId()));
            if (ekipman != null) {
                LocalDate bugun = LocalDate.now();
                ekipman.setSonBakimTarihi(bugun);
                if (ekipman.getPeriyodikGun() != null && ekipman.getPeriyodikGun() > 0) {
                    ekipman.setSonrakiBakimTarihi(bugun.plusDays(ekipman.getPeriyodikGun()));
                }
                if (!"ARIZALI".equals(ekipman.getDurum())) ekipman.setDurum("AKTIF");
                ekipman.setGuncellemeTarihi(now);
                ekipmanRepo.save(ekipman);
            }
        } else if ("IPTAL".equals(yeniDurum)) {
            if (ekipman != null && "BAKIMDA".equals(ekipman.getDurum())) {
                ekipman.setDurum("AKTIF");
                ekipman.setGuncellemeTarihi(now);
                ekipmanRepo.save(ekipman);
            }
        }
        emri.setGuncellemeTarihi(now);
        emriRepo.save(emri);
        return emirDetay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> kalemEkle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kalem bilgileri zorunludur");
        BakimEmri emri = emriBul(sirketId, id);
        if (KAPALI_EMIR_DURUMLARI.contains(emri.getDurum())) {
            throw new BusinessException("Tamamlanmis veya iptal edilmis bakim emrine kalem eklenemez");
        }
        String aciklama = metin(body.get("aciklama"));
        if (aciklama == null || aciklama.isBlank()) throw new BusinessException("Kalem aciklamasi zorunludur");
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = "PARCA";
        if (!KALEM_TURLERI.contains(tur)) throw new BusinessException("Gecersiz kalem turu: " + tur);
        BigDecimal miktar = ondalik(body.get("miktar"));
        if (miktar == null || miktar.signum() <= 0) {
            throw new BusinessException("Kalem miktari 0'dan buyuk olmalidir");
        }
        BigDecimal birimFiyat = ondalik(body.get("birimFiyat"));
        if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
        if (birimFiyat.signum() < 0) throw new BusinessException("Birim fiyat negatif olamaz");
        BigDecimal toplam = miktar.multiply(birimFiyat).setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();
        kalemRepo.save(BakimKalem.builder()
                .emirId(emri.getId())
                .sirketId(sirketId)
                .tur(tur)
                .aciklama(limit(aciklama, 300))
                .miktar(miktar)
                .birimFiyat(birimFiyat)
                .toplam(toplam)
                .olusturmaTarihi(now)
                .build());
        emri.setMaliyet(kalemToplami(emri.getId()));
        emri.setGuncellemeTarihi(now);
        emriRepo.save(emri);
        return emirDetay(sirketId, emri.getId());
    }

    @Transactional
    public Map<String, Object> kalemSil(Long sirketId, Long id, Long kalemId) {
        sirketZorunlu(sirketId);
        BakimEmri emri = emriBul(sirketId, id);
        if (KAPALI_EMIR_DURUMLARI.contains(emri.getDurum())) {
            throw new BusinessException("Tamamlanmis veya iptal edilmis bakim emrinden kalem silinemez");
        }
        BakimKalem kalem = kalemRepo.findByIdAndEmirIdAndSirketId(kalemId, emri.getId(), sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Bakim kalemi", kalemId));
        kalemRepo.delete(kalem);
        emri.setMaliyet(kalemToplami(emri.getId()));
        emri.setGuncellemeTarihi(LocalDateTime.now());
        emriRepo.save(emri);
        return emirDetay(sirketId, emri.getId());
    }

    // ---------------------------------------------------------------- arizalar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> arizalar(Long sirketId, String durum, String q,
                                              int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = PageRequest.of(Math.max(sayfa, 0), boyut <= 0 ? 20 : Math.min(boyut, 200),
                Sort.by(Sort.Order.desc("baslangicTarihi"), Sort.Order.desc("id")));
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Ariza> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                Subquery<Long> sub = query.subquery(Long.class);
                Root<Ekipman> er = sub.from(Ekipman.class);
                sub.select(er.get("id")).where(
                        cb.equal(er.get("sirketId"), sirketId),
                        cb.like(cb.lower(er.<String>get("ad")), desen, '\\'));
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'),
                        root.get("ekipmanId").in(sub)));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Ariza> sonuc = arizaRepo.findAll(spec, pageable);
        List<Ariza> list = sonuc.getContent();
        Map<Long, String> ekipmanAdlari = new HashMap<>();
        Set<Long> ekipmanIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (Ariza a : list) {
            if (a.getEkipmanId() != null) ekipmanIdler.add(a.getEkipmanId());
            if (a.getAtananKullaniciId() != null) kullaniciIdler.add(a.getAtananKullaniciId());
        }
        if (!ekipmanIdler.isEmpty()) {
            for (Ekipman ek : ekipmanRepo.findAllById(ekipmanIdler)) ekipmanAdlari.put(ek.getId(), ek.getAd());
        }
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Ariza a : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("ekipmanId", a.getEkipmanId());
            m.put("ekipmanAd", a.getEkipmanId() != null ? ekipmanAdlari.get(a.getEkipmanId()) : null);
            m.put("baslik", a.getBaslik());
            m.put("oncelik", a.getOncelik());
            m.put("durum", a.getDurum());
            m.put("bildiren", a.getBildiren());
            m.put("atananKullaniciId", a.getAtananKullaniciId());
            m.put("atananAd", a.getAtananKullaniciId() != null ? kullaniciAdlari.get(a.getAtananKullaniciId()) : null);
            m.put("baslangicTarihi", a.getBaslangicTarihi());
            m.put("cozumTarihi", a.getCozumTarihi());
            m.put("bakimEmriId", a.getBakimEmriId());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> arizaDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Ariza ariza = arizaBul(sirketId, id);
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(ariza.getEkipmanId(), sirketId).orElse(null);
        Map<String, Object> em = new LinkedHashMap<>();
        if (ekipman != null) {
            em.put("id", ekipman.getId());
            em.put("ekipmanKodu", ekipman.getEkipmanKodu());
            em.put("ad", ekipman.getAd());
            em.put("lokasyon", ekipman.getLokasyon());
            em.put("durum", ekipman.getDurum());
        }
        Map<String, Object> bakimEmri = null;
        if (ariza.getBakimEmriId() != null) {
            BakimEmri emir = emriRepo.findByIdAndSirketId(ariza.getBakimEmriId(), sirketId).orElse(null);
            if (emir != null) {
                bakimEmri = new LinkedHashMap<>();
                bakimEmri.put("id", emir.getId());
                bakimEmri.put("emirNo", emir.getEmirNo());
                bakimEmri.put("durum", emir.getDurum());
                bakimEmri.put("planlananTarih", emir.getPlanlananTarih());
                bakimEmri.put("maliyet", emir.getMaliyet());
            }
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("ariza", arizaMap(ariza, ekipman != null ? ekipman.getAd() : null, null));
        sonuc.put("ekipman", em);
        sonuc.put("bakimEmri", bakimEmri);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> arizaOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ariza bilgileri zorunludur");
        Long ekipmanId = sayi(body.get("ekipmanId"));
        if (ekipmanId == null) throw new BusinessException("Ekipman secilmelidir");
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(ekipmanId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman", ekipmanId));
        if ("HURDA".equals(ekipman.getDurum())) {
            throw new BusinessException("Hurda ekipman icin ariza kaydi olusturulamaz");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Ariza basligi zorunludur");
        String oncelik = normalize(metin(body.get("oncelik")));
        if (oncelik.isBlank()) oncelik = "NORMAL";
        if (!ONCELIKLER.contains(oncelik)) throw new BusinessException("Gecersiz oncelik: " + oncelik);
        Long atananId = sayi(body.get("atananKullaniciId"));
        if (atananId != null) kullaniciBul(sirketId, atananId);
        LocalDateTime now = LocalDateTime.now();
        Ariza ariza = arizaRepo.save(Ariza.builder()
                .sirketId(sirketId)
                .ekipmanId(ekipmanId)
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .oncelik(oncelik)
                .durum("ACIK")
                .bildiren(limit(nullIfBlank(metin(body.get("bildiren"))), 200))
                .atananKullaniciId(atananId)
                .baslangicTarihi(now)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        ekipman.setDurum("ARIZALI");
        ekipman.setGuncellemeTarihi(now);
        ekipmanRepo.save(ekipman);
        return arizaMap(ariza, ekipman.getAd(), atananAd(ariza.getAtananKullaniciId()));
    }

    @Transactional
    public Map<String, Object> arizaDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!ARIZA_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Ariza ariza = arizaBul(sirketId, id);
        Set<String> izinli = ARIZA_GECISLER.getOrDefault(ariza.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + ariza.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(ariza.getEkipmanId(), sirketId).orElse(null);
        ariza.setDurum(yeniDurum);
        if ("COZULDU".equals(yeniDurum)) {
            ariza.setCozumTarihi(now);
            if (body.containsKey("cozum") && body.get("cozum") != null) {
                ariza.setCozum(metin(body.get("cozum")));
            }
        }
        ariza.setGuncellemeTarihi(now);
        arizaRepo.save(ariza);
        if (ekipman != null) {
            if ("BAKIMDA".equals(yeniDurum)) {
                ekipman.setDurum("BAKIMDA");
                ekipman.setGuncellemeTarihi(now);
                ekipmanRepo.save(ekipman);
            } else if ("COZULDU".equals(yeniDurum) || "IPTAL".equals(yeniDurum)) {
                long acikSayisi = arizaRepo.countByEkipmanIdAndSirketIdAndDurumIn(
                        ekipman.getId(), sirketId, ACIK_ARIZA_DURUMLARI);
                if (acikSayisi == 0) {
                    ekipman.setDurum("AKTIF");
                    ekipman.setGuncellemeTarihi(now);
                    ekipmanRepo.save(ekipman);
                }
            }
        }
        return arizaDetay(sirketId, ariza.getId());
    }

    @Transactional
    public Map<String, Object> arizaBakimEmri(Long sirketId, Long kullaniciId, Long id) {
        sirketZorunlu(sirketId);
        Ariza ariza = arizaBul(sirketId, id);
        if (ariza.getBakimEmriId() != null) {
            throw new BusinessException("Ariza zaten bakim emrine bagli");
        }
        Ekipman ekipman = ekipmanRepo.findByIdAndSirketId(ariza.getEkipmanId(), sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman", ariza.getEkipmanId()));
        if ("HURDA".equals(ekipman.getDurum())) {
            throw new BusinessException("Hurda ekipman icin bakim emri olusturulamaz");
        }
        LocalDateTime now = LocalDateTime.now();
        BakimEmri emir = emriRepo.save(BakimEmri.builder()
                .sirketId(sirketId)
                .emirNo(seriNoServisi.bakimEmriNoUret(sirketId))
                .ekipmanId(ariza.getEkipmanId())
                .tur("ARIZA")
                .baslik(ariza.getBaslik())
                .aciklama(ariza.getAciklama())
                .durum("ACIK")
                .oncelik(ariza.getOncelik())
                .atananKullaniciId(ariza.getAtananKullaniciId())
                .maliyet(BigDecimal.ZERO)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        ariza.setBakimEmriId(emir.getId());
        ariza.setGuncellemeTarihi(now);
        arizaRepo.save(ariza);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("emirId", emir.getId());
        sonuc.put("emirNo", emir.getEmirNo());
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

    private Ekipman ekipmanBul(Long sirketId, Long id) {
        return ekipmanRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman", id));
    }

    private BakimEmri emriBul(Long sirketId, Long id) {
        return emriRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Bakim emri", id));
    }

    private Ariza arizaBul(Long sirketId, Long id) {
        return arizaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ariza", id));
    }

    private BigDecimal kalemToplami(Long emirId) {
        BigDecimal toplam = BigDecimal.ZERO;
        for (BakimKalem k : kalemRepo.findByEmirIdOrderByIdAsc(emirId)) {
            if (k.getToplam() != null) toplam = toplam.add(k.getToplam());
        }
        return toplam.setScale(2, RoundingMode.HALF_UP);
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut, String sortAlan) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, Sort.by(Sort.Order.desc(sortAlan), Sort.Order.desc("id")));
    }

    private static Map<String, Object> ekipmanMap(Ekipman e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("ekipmanKodu", e.getEkipmanKodu());
        m.put("ad", e.getAd());
        m.put("kategori", e.getKategori());
        m.put("marka", e.getMarka());
        m.put("model", e.getModel());
        m.put("seriNo", e.getSeriNo());
        m.put("demirbasId", e.getDemirbasId());
        m.put("lokasyon", e.getLokasyon());
        m.put("sorumluKullaniciId", e.getSorumluKullaniciId());
        m.put("alisTarihi", e.getAlisTarihi());
        m.put("garantiBitis", e.getGarantiBitis());
        m.put("periyodikGun", e.getPeriyodikGun());
        m.put("sonBakimTarihi", e.getSonBakimTarihi());
        m.put("sonrakiBakimTarihi", e.getSonrakiBakimTarihi());
        m.put("durum", e.getDurum());
        m.put("aciklama", e.getAciklama());
        m.put("olusturanKullaniciId", e.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", e.getOlusturmaTarihi());
        m.put("guncellemeTarihi", e.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> emirMap(BakimEmri e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("emirNo", e.getEmirNo());
        m.put("ekipmanId", e.getEkipmanId());
        m.put("tur", e.getTur());
        m.put("baslik", e.getBaslik());
        m.put("aciklama", e.getAciklama());
        m.put("durum", e.getDurum());
        m.put("oncelik", e.getOncelik());
        m.put("planlananTarih", e.getPlanlananTarih());
        m.put("baslangicTarihi", e.getBaslangicTarihi());
        m.put("tamamlanmaTarihi", e.getTamamlanmaTarihi());
        m.put("atananKullaniciId", e.getAtananKullaniciId());
        m.put("atananAd", e.getAtananKullaniciId() != null ? atananAd(e.getAtananKullaniciId()) : null);
        m.put("maliyet", e.getMaliyet());
        m.put("olusturanKullaniciId", e.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", e.getOlusturmaTarihi());
        m.put("guncellemeTarihi", e.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> arizaMap(Ariza a, String ekipmanAd, String atananAdDegeri) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("ekipmanId", a.getEkipmanId());
        m.put("ekipmanAd", ekipmanAd != null ? ekipmanAd : ekipmanAdBul(a.getEkipmanId(), a.getSirketId()));
        m.put("baslik", a.getBaslik());
        m.put("aciklama", a.getAciklama());
        m.put("oncelik", a.getOncelik());
        m.put("durum", a.getDurum());
        m.put("bildiren", a.getBildiren());
        m.put("atananKullaniciId", a.getAtananKullaniciId());
        m.put("atananAd", atananAdDegeri != null ? atananAdDegeri : atananAd(a.getAtananKullaniciId()));
        m.put("bakimEmriId", a.getBakimEmriId());
        m.put("baslangicTarihi", a.getBaslangicTarihi());
        m.put("cozumTarihi", a.getCozumTarihi());
        m.put("cozum", a.getCozum());
        m.put("olusturanKullaniciId", a.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", a.getOlusturmaTarihi());
        m.put("guncellemeTarihi", a.getGuncellemeTarihi());
        return m;
    }

    private String ekipmanAdBul(Long ekipmanId, Long sirketId) {
        if (ekipmanId == null) return null;
        return ekipmanRepo.findByIdAndSirketId(ekipmanId, sirketId).map(Ekipman::getAd).orElse(null);
    }

    private String atananAd(Long kullaniciId) {
        if (kullaniciId == null) return null;
        return kullaniciRepo.findById(kullaniciId).map(BakimService::kullaniciAd).orElse(null);
    }

    private Map<Long, String> kullaniciAdHaritasi(Set<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) sonuc.put(k.getId(), kullaniciAd(k));
        return sonuc;
    }

    private void kullaniciBul(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (k.getSirketId() != null && !Objects.equals(k.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kullanici", kullaniciId);
        }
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
