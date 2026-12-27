package com.raspel.erp.service.kalite;

import com.raspel.erp.entity.kalite.KontrolKaydi;
import com.raspel.erp.entity.kalite.KontrolNoktasi;
import com.raspel.erp.entity.kalite.KontrolPlani;
import com.raspel.erp.entity.kalite.Ncr;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.kalite.KontrolKaydiRepository;
import com.raspel.erp.repository.kalite.KontrolNoktasiRepository;
import com.raspel.erp.repository.kalite.KontrolPlaniRepository;
import com.raspel.erp.repository.kalite.NcrRepository;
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

/** Kalite yonetimi: kontrol planlari, kontrol noktalari, kayitlari ve NCR yasam dongusu. */
@Service
@RequiredArgsConstructor
public class KaliteService {

    public static final List<String> KONTROL_TURLERI = List.of("GORSEL", "OLCUM", "TEST", "BELGE");
    public static final List<String> SONUCLAR = List.of("UYGUN", "UYGUNSUZ", "BEKLIYOR");
    public static final List<String> NCR_KAYNAKLARI = List.of("URETIM", "KALITE", "SATINALMA", "MUSTERI", "DIGER");
    public static final List<String> ACIK_NCR_DURUMLARI = List.of("ACIK", "INCELEME", "DUZELTME");
    public static final List<String> KAPALI_NCR_DURUMLARI = List.of("KAPALI", "IPTAL");

    private static final Map<String, Set<String>> NCR_GECISLER = Map.of(
            "ACIK", Set.of("INCELEME", "IPTAL"),
            "INCELEME", Set.of("DUZELTME", "IPTAL"),
            "DUZELTME", Set.of("KAPALI", "IPTAL"),
            "KAPALI", Set.of(),
            "IPTAL", Set.of());

    private final KontrolPlaniRepository planRepo;
    private final KontrolNoktasiRepository noktaRepo;
    private final KontrolKaydiRepository kayitRepo;
    private final NcrRepository ncrRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        long uygun = kayitRepo.countBySirketIdAndSonuc(sirketId, "UYGUN");
        long uygunsuz = kayitRepo.countBySirketIdAndSonuc(sirketId, "UYGUNSUZ");
        BigDecimal uygunOran = null;
        long degerlendirilen = uygun + uygunsuz;
        if (degerlendirilen > 0) {
            uygunOran = BigDecimal.valueOf(uygun).multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(degerlendirilen), 2, RoundingMode.HALF_UP);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("planSayisi", planRepo.countBySirketId(sirketId));
        m.put("aktifPlan", planRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("kayitSayisi", kayitRepo.countBySirketId(sirketId));
        m.put("uygunsuzKayit", uygunsuz);
        m.put("ncrAcik", ncrRepo.countBySirketIdAndDurumIn(sirketId, ACIK_NCR_DURUMLARI));
        m.put("ncrToplam", ncrRepo.countBySirketId(sirketId));
        m.put("uygunOran", uygunOran);
        return m;
    }

    // ---------------------------------------------------------------- kontrol planlari

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> planlar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<KontrolPlani> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("planNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<KontrolPlani> sonuc = planRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (KontrolPlani p : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("planNo", p.getPlanNo());
            m.put("ad", p.getAd());
            m.put("aciklama", p.getAciklama());
            m.put("urunId", p.getUrunId());
            m.put("receteId", p.getReceteId());
            m.put("durum", p.getDurum());
            m.put("noktaSayisi", noktaRepo.countByPlanId(p.getId()));
            m.put("kayitSayisi", kayitRepo.countByPlanId(p.getId()));
            m.put("olusturmaTarihi", p.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> planDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        KontrolPlani plan = planBul(sirketId, id);
        Map<String, Object> pm = new LinkedHashMap<>();
        pm.put("id", plan.getId());
        pm.put("planNo", plan.getPlanNo());
        pm.put("ad", plan.getAd());
        pm.put("aciklama", plan.getAciklama());
        pm.put("urunId", plan.getUrunId());
        pm.put("receteId", plan.getReceteId());
        pm.put("durum", plan.getDurum());
        pm.put("olusturmaTarihi", plan.getOlusturmaTarihi());
        pm.put("guncellemeTarihi", plan.getGuncellemeTarihi());
        List<Map<String, Object>> noktalar = new ArrayList<>();
        for (KontrolNoktasi n : noktaRepo.findByPlanIdAndSirketIdOrderBySiraAscIdAsc(id, sirketId)) {
            noktalar.add(noktaMap(n));
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("plan", pm);
        sonuc.put("noktalar", noktalar);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> planOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kontrol plani bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kontrol plani adi zorunludur");
        List<Map<String, Object>> noktaGirdileri = noktaGirdileri(body.get("noktalar"));
        LocalDateTime now = LocalDateTime.now();
        KontrolPlani plan = planRepo.save(KontrolPlani.builder()
                .sirketId(sirketId)
                .planNo(seriNoServisi.kalitePlanNoUret(sirketId))
                .ad(limit(ad, 250))
                .aciklama(metin(body.get("aciklama")))
                .urunId(sayi(body.get("urunId")))
                .receteId(sayi(body.get("receteId")))
                .durum("AKTIF")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        int i = 0;
        for (Map<String, Object> g : noktaGirdileri) {
            noktaRepo.save(noktaKur(plan, sirketId, g, i, null, true));
            i++;
        }
        return planDetay(sirketId, plan.getId());
    }

    @Transactional
    public Map<String, Object> planGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kontrol plani bilgileri zorunludur");
        KontrolPlani plan = planBul(sirketId, id);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kontrol plani adi zorunludur");
        List<Map<String, Object>> noktaGirdileri = noktaGirdileri(body.get("noktalar"));

        List<KontrolNoktasi> mevcutlar = noktaRepo.findByPlanIdAndSirketIdOrderBySiraAscIdAsc(id, sirketId);
        Map<Long, KontrolNoktasi> mevcutMap = new LinkedHashMap<>();
        for (KontrolNoktasi n : mevcutlar) mevcutMap.put(n.getId(), n);
        Set<Long> gorulen = new HashSet<>();

        int i = 0;
        for (Map<String, Object> g : noktaGirdileri) {
            Long noktaId = sayi(g.get("id"));
            if (noktaId != null) {
                KontrolNoktasi mevcut = mevcutMap.get(noktaId);
                if (mevcut == null) throw new BusinessException("Kontrol noktasi plana ait degil: " + noktaId);
                noktaDoldur(mevcut, g, i);
                mevcut.setAktif(true);
                noktaRepo.save(mevcut);
                gorulen.add(noktaId);
            } else {
                noktaRepo.save(noktaKur(plan, sirketId, g, i, null, true));
            }
            i++;
        }
        for (KontrolNoktasi eski : mevcutlar) {
            if (!gorulen.contains(eski.getId())) {
                eski.setAktif(false);
                noktaRepo.save(eski);
            }
        }
        plan.setAd(limit(ad, 250));
        plan.setAciklama(metin(body.get("aciklama")));
        plan.setUrunId(sayi(body.get("urunId")));
        plan.setReceteId(sayi(body.get("receteId")));
        plan.setGuncellemeTarihi(LocalDateTime.now());
        planRepo.save(plan);
        return planDetay(sirketId, plan.getId());
    }

    @Transactional
    public Map<String, Object> planSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        KontrolPlani plan = planBul(sirketId, id);
        if (kayitRepo.existsByPlanId(plan.getId())) {
            throw new BusinessException("Kayıt bulunan plan silinemez");
        }
        List<KontrolNoktasi> noktalar = noktaRepo.findByPlanIdAndSirketIdOrderBySiraAscIdAsc(id, sirketId);
        noktaRepo.deleteAll(noktalar);
        planRepo.delete(plan);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- kontrol kayitlari

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> kayitlar(Long sirketId, Long planId, String sonuc, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String sonucNorm = normalize(sonuc);
        Specification<KontrolKaydi> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (planId != null) kosullar.add(cb.equal(root.get("planId"), planId));
            if (!sonucNorm.isBlank()) kosullar.add(cb.equal(root.get("sonuc"), sonucNorm));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<KontrolKaydi> sonucSayfa = kayitRepo.findAll(spec, pageable);
        List<KontrolKaydi> kayitList = sonucSayfa.getContent();
        Map<Long, String> planAdlari = new HashMap<>();
        Set<Long> planIdler = new HashSet<>();
        Set<Long> noktaIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        for (KontrolKaydi k : kayitList) {
            if (k.getPlanId() != null) planIdler.add(k.getPlanId());
            if (k.getNoktaId() != null) noktaIdler.add(k.getNoktaId());
            if (k.getKaydedenKullaniciId() != null) kullaniciIdler.add(k.getKaydedenKullaniciId());
        }
        if (!planIdler.isEmpty()) {
            for (KontrolPlani p : planRepo.findAllById(planIdler)) planAdlari.put(p.getId(), p.getAd());
        }
        Map<Long, String> noktaAdlari = new HashMap<>();
        if (!noktaIdler.isEmpty()) {
            for (KontrolNoktasi n : noktaRepo.findAllById(noktaIdler)) noktaAdlari.put(n.getId(), n.getAd());
        }
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (KontrolKaydi k : kayitList) {
            icerik.add(kayitMap(k, planAdlari, noktaAdlari, kullaniciAdlari));
        }
        return new PageImpl<>(icerik, pageable, sonucSayfa.getTotalElements());
    }

    @Transactional
    public Map<String, Object> kayitOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kontrol kaydi bilgileri zorunludur");
        Long planId = sayi(body.get("planId"));
        if (planId == null) throw new BusinessException("Kontrol plani secilmelidir");
        KontrolPlani plan = planRepo.findByIdAndSirketId(planId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kontrol plani", planId));

        Long noktaId = sayi(body.get("noktaId"));
        KontrolNoktasi nokta = null;
        if (noktaId != null) {
            nokta = noktaRepo.findByIdAndPlanIdAndSirketId(noktaId, planId, sirketId)
                    .orElseThrow(() -> new BusinessException("Kontrol noktasi plana ait degil: " + noktaId));
        }
        BigDecimal olcumDeger = ondalik(body.get("olcumDeger"));
        String sonuc;
        if (nokta != null && olcumDeger != null
                && (nokta.getToleransMin() != null || nokta.getToleransMax() != null)) {
            boolean uygun = true;
            if (nokta.getToleransMin() != null && olcumDeger.compareTo(nokta.getToleransMin()) < 0) uygun = false;
            if (nokta.getToleransMax() != null && olcumDeger.compareTo(nokta.getToleransMax()) > 0) uygun = false;
            sonuc = uygun ? "UYGUN" : "UYGUNSUZ";
        } else {
            String verilen = normalize(metin(body.get("sonuc")));
            if (verilen.isBlank()) verilen = "UYGUN";
            if (!SONUCLAR.contains(verilen)) throw new BusinessException("Gecersiz sonuc: " + verilen);
            sonuc = verilen;
        }
        Long urunId = sayi(body.get("urunId"));
        if (urunId == null) urunId = plan.getUrunId();
        KontrolKaydi kayit = kayitRepo.save(KontrolKaydi.builder()
                .sirketId(sirketId)
                .planId(planId)
                .noktaId(noktaId)
                .uretimEmriId(sayi(body.get("uretimEmriId")))
                .urunId(urunId)
                .lotNo(limit(nullIfBlank(metin(body.get("lotNo"))), 80))
                .ornekAdet(ondalik(body.get("ornekAdet")))
                .olcumDeger(olcumDeger)
                .sonuc(sonuc)
                .aciklama(limit(nullIfBlank(metin(body.get("aciklama"))), 500))
                .kaydedenKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .build());
        Map<Long, String> planAdlari = Map.of(plan.getId(), plan.getAd());
        Map<Long, String> noktaAdlari = new HashMap<>();
        if (nokta != null) noktaAdlari.put(nokta.getId(), nokta.getAd());
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciId != null ? Set.of(kullaniciId) : Set.of());
        return kayitMap(kayit, planAdlari, noktaAdlari, kullaniciAdlari);
    }

    @Transactional
    public Map<String, Object> kayitSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        KontrolKaydi kayit = kayitRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kontrol kaydi", id));
        kayitRepo.delete(kayit);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- NCR

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> ncrListe(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Ncr> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("ncrNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Ncr> sonuc = ncrRepo.findAll(spec, pageable);
        Set<Long> kullaniciIdler = new HashSet<>();
        for (Ncr n : sonuc.getContent()) {
            if (n.getSorumluKullaniciId() != null) kullaniciIdler.add(n.getSorumluKullaniciId());
        }
        Map<Long, String> adlar = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Ncr n : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("ncrNo", n.getNcrNo());
            m.put("baslik", n.getBaslik());
            m.put("durum", n.getDurum());
            m.put("kaynak", n.getKaynak());
            m.put("sorumluKullaniciId", n.getSorumluKullaniciId());
            m.put("sorumluAd", n.getSorumluKullaniciId() != null ? adlar.get(n.getSorumluKullaniciId()) : null);
            m.put("hedefTarih", n.getHedefTarih());
            m.put("kapanmaTarihi", n.getKapanmaTarihi());
            m.put("olusturmaTarihi", n.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ncrDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return ncrMap(ncrBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> ncrOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("NCR bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("NCR basligi zorunludur");
        String kaynak = kaynakCoz(body.get("kaynak"), "DIGER");
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);
        LocalDateTime now = LocalDateTime.now();
        Ncr ncr = ncrRepo.save(Ncr.builder()
                .sirketId(sirketId)
                .ncrNo(seriNoServisi.ncrNoUret(sirketId))
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .kaynak(kaynak)
                .uretimEmriId(sayi(body.get("uretimEmriId")))
                .urunId(sayi(body.get("urunId")))
                .cariId(sayi(body.get("cariId")))
                .kokNeden(metin(body.get("kokNeden")))
                .duzelticiFaaliyet(metin(body.get("duzelticiFaaliyet")))
                .onleyiciFaaliyet(metin(body.get("onleyiciFaaliyet")))
                .sorumluKullaniciId(sorumluId)
                .hedefTarih(tarih(body.get("hedefTarih")))
                .durum("ACIK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        return ncrMap(ncr);
    }

    @Transactional
    public Map<String, Object> ncrGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("NCR bilgileri zorunludur");
        Ncr ncr = ncrBul(sirketId, id);
        if (KAPALI_NCR_DURUMLARI.contains(ncr.getDurum())) {
            throw new BusinessException("Kapali NCr duzenlenemez");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("NCR basligi zorunludur");
        String kaynak = kaynakCoz(body.get("kaynak"), ncr.getKaynak());
        Long sorumluId = sayi(body.get("sorumluKullaniciId"));
        if (sorumluId != null) kullaniciBul(sirketId, sorumluId);
        ncr.setBaslik(limit(baslik, 250));
        ncr.setAciklama(metin(body.get("aciklama")));
        ncr.setKaynak(kaynak);
        ncr.setUretimEmriId(sayi(body.get("uretimEmriId")));
        ncr.setUrunId(sayi(body.get("urunId")));
        ncr.setCariId(sayi(body.get("cariId")));
        ncr.setKokNeden(metin(body.get("kokNeden")));
        ncr.setDuzelticiFaaliyet(metin(body.get("duzelticiFaaliyet")));
        ncr.setOnleyiciFaaliyet(metin(body.get("onleyiciFaaliyet")));
        ncr.setSorumluKullaniciId(sorumluId);
        ncr.setHedefTarih(tarih(body.get("hedefTarih")));
        ncr.setGuncellemeTarihi(LocalDateTime.now());
        ncrRepo.save(ncr);
        return ncrMap(ncr);
    }

    @Transactional
    public Map<String, Object> ncrDurumDegistir(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        Set<String> izinli = NCR_GECISLER.getOrDefault(yeniDurum, null);
        if (izinli == null) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Ncr ncr = ncrBul(sirketId, id);
        Set<String> mevcutIzinli = NCR_GECISLER.getOrDefault(ncr.getDurum(), Set.of());
        if (!mevcutIzinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + ncr.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        ncr.setDurum(yeniDurum);
        if ("KAPALI".equals(yeniDurum)) ncr.setKapanmaTarihi(now);
        ncr.setGuncellemeTarihi(now);
        ncrRepo.save(ncr);
        return ncrMap(ncr);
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

    private KontrolPlani planBul(Long sirketId, Long id) {
        return planRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kontrol plani", id));
    }

    private Ncr ncrBul(Long sirketId, Long id) {
        return ncrRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("NCR", id));
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> noktaGirdileri(Object v) {
        if (!(v instanceof Collection<?> c) || c.isEmpty()) {
            throw new BusinessException("En az bir kontrol noktasi zorunludur");
        }
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Object o : c) {
            if (!(o instanceof Map<?, ?> m)) throw new BusinessException("Kontrol noktasi formati gecersiz");
            sonuc.add((Map<String, Object>) m);
        }
        return sonuc;
    }

    private static KontrolNoktasi noktaKur(KontrolPlani plan, Long sirketId, Map<String, Object> g,
                                            int sira, Long id, boolean aktif) {
        KontrolNoktasi n = KontrolNoktasi.builder()
                .sirketId(sirketId)
                .planId(plan.getId())
                .aktif(aktif)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        noktaDoldur(n, g, sira);
        return n;
    }

    private static void noktaDoldur(KontrolNoktasi n, Map<String, Object> g, int sira) {
        String ad = metin(g.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kontrol noktasi adi zorunludur");
        String kontrolTuru = normalize(metin(g.get("kontrolTuru")));
        if (kontrolTuru.isBlank()) kontrolTuru = "OLCUM";
        if (!KONTROL_TURLERI.contains(kontrolTuru)) {
            throw new BusinessException("Gecersiz kontrol turu: " + kontrolTuru);
        }
        BigDecimal toleransMin = ondalik(g.get("toleransMin"));
        BigDecimal toleransMax = ondalik(g.get("toleransMax"));
        if (toleransMin != null && toleransMax != null && toleransMin.compareTo(toleransMax) > 0) {
            throw new BusinessException("Tolerans alt siniri ust sinirdan buyuk olamaz");
        }
        Boolean zorunlu = g.get("zorunlu") == null ? Boolean.TRUE : Boolean.valueOf(String.valueOf(g.get("zorunlu")));
        n.setSira(sira);
        n.setAd(limit(ad, 250));
        n.setAciklama(limit(nullIfBlank(metin(g.get("aciklama"))), 500));
        n.setKontrolTuru(kontrolTuru);
        n.setHedefDeger(limit(nullIfBlank(metin(g.get("hedefDeger"))), 100));
        n.setToleransMin(toleransMin);
        n.setToleransMax(toleransMax);
        n.setBirim(limit(nullIfBlank(metin(g.get("birim"))), 20));
        n.setZorunlu(zorunlu);
    }

    private static Map<String, Object> noktaMap(KontrolNoktasi n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("sira", n.getSira());
        m.put("ad", n.getAd());
        m.put("aciklama", n.getAciklama());
        m.put("kontrolTuru", n.getKontrolTuru());
        m.put("hedefDeger", n.getHedefDeger());
        m.put("toleransMin", n.getToleransMin());
        m.put("toleransMax", n.getToleransMax());
        m.put("birim", n.getBirim());
        m.put("zorunlu", n.getZorunlu());
        m.put("aktif", n.getAktif());
        return m;
    }

    private static Map<String, Object> kayitMap(KontrolKaydi k, Map<Long, String> planAdlari,
                                                Map<Long, String> noktaAdlari, Map<Long, String> kullaniciAdlari) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("planId", k.getPlanId());
        m.put("planAd", k.getPlanId() != null ? planAdlari.get(k.getPlanId()) : null);
        m.put("noktaId", k.getNoktaId());
        m.put("noktaAd", k.getNoktaId() != null ? noktaAdlari.get(k.getNoktaId()) : null);
        m.put("uretimEmriId", k.getUretimEmriId());
        m.put("lotNo", k.getLotNo());
        m.put("ornekAdet", k.getOrnekAdet());
        m.put("olcumDeger", k.getOlcumDeger());
        m.put("sonuc", k.getSonuc());
        m.put("aciklama", k.getAciklama());
        m.put("kaydedenAd", k.getKaydedenKullaniciId() != null ? kullaniciAdlari.get(k.getKaydedenKullaniciId()) : null);
        m.put("olusturmaTarihi", k.getOlusturmaTarihi());
        return m;
    }

    private Map<String, Object> ncrMap(Ncr n) {
        Set<Long> idler = new HashSet<>();
        if (n.getSorumluKullaniciId() != null) idler.add(n.getSorumluKullaniciId());
        if (n.getOlusturanKullaniciId() != null) idler.add(n.getOlusturanKullaniciId());
        Map<Long, String> adlar = kullaniciAdHaritasi(idler);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("ncrNo", n.getNcrNo());
        m.put("baslik", n.getBaslik());
        m.put("aciklama", n.getAciklama());
        m.put("kaynak", n.getKaynak());
        m.put("uretimEmriId", n.getUretimEmriId());
        m.put("urunId", n.getUrunId());
        m.put("cariId", n.getCariId());
        m.put("kokNeden", n.getKokNeden());
        m.put("duzelticiFaaliyet", n.getDuzelticiFaaliyet());
        m.put("onleyiciFaaliyet", n.getOnleyiciFaaliyet());
        m.put("sorumluKullaniciId", n.getSorumluKullaniciId());
        m.put("sorumluAd", n.getSorumluKullaniciId() != null ? adlar.get(n.getSorumluKullaniciId()) : null);
        m.put("hedefTarih", n.getHedefTarih());
        m.put("durum", n.getDurum());
        m.put("kapanmaTarihi", n.getKapanmaTarihi());
        m.put("olusturanKullaniciId", n.getOlusturanKullaniciId());
        m.put("olusturanAd", n.getOlusturanKullaniciId() != null ? adlar.get(n.getOlusturanKullaniciId()) : null);
        m.put("olusturmaTarihi", n.getOlusturmaTarihi());
        m.put("guncellemeTarihi", n.getGuncellemeTarihi());
        return m;
    }

    private String kaynakCoz(Object v, String varsayilan) {
        String kaynak = normalize(metin(v));
        if (kaynak.isBlank()) return varsayilan;
        if (!NCR_KAYNAKLARI.contains(kaynak)) throw new BusinessException("Gecersiz kaynak: " + kaynak);
        return kaynak;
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
