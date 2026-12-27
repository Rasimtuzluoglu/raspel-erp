package com.raspel.erp.service.filo;

import com.raspel.erp.entity.filo.Arac;
import com.raspel.erp.entity.filo.AracBakim;
import com.raspel.erp.entity.filo.AracMasraf;
import com.raspel.erp.entity.filo.AracSigorta;
import com.raspel.erp.entity.filo.AracYakit;
import com.raspel.erp.entity.filo.Surucu;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.filo.AracBakimRepository;
import com.raspel.erp.repository.filo.AracMasrafRepository;
import com.raspel.erp.repository.filo.AracRepository;
import com.raspel.erp.repository.filo.AracSigortaRepository;
import com.raspel.erp.repository.filo.AracYakitRepository;
import com.raspel.erp.repository.filo.SurucuRepository;
import com.raspel.erp.repository.ik.PersonelRepository;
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
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/** Filo yonetimi: araclar, suruculer, bakim, yakit, masraf, sigorta ve raporlar. */
@Service
@RequiredArgsConstructor
public class FiloService {

    public static final List<String> ARAC_TURLERI = List.of(
            "OTOMOBIL", "KAMYONET", "KAMYON", "OTOBUS", "MOTOSIKLET", "IS_MAKINESI", "DIGER");
    public static final List<String> YAKIT_TIPLERI = List.of("BENZIN", "DIZEL", "LPG", "ELEKTRIK", "HIBRIT");
    public static final List<String> ARAC_DURUMLARI = List.of("AKTIF", "BAKIMDA", "ARIZALI", "HURDA", "KIRADA");
    public static final List<String> BAKIM_TURLERI = List.of("PERIYODIK", "ARIZA", "LASTIK", "YAG", "FREN", "DIGER");
    public static final List<String> BAKIM_DURUMLARI = List.of("PLANLANDI", "TAMAMLANDI", "IPTAL");
    public static final List<String> MASRAF_TURLERI = List.of(
            "OTOPARK", "KOPRU_OTOYOL", "SIGORTA", "VERGI", "CEZA", "YIKAMA", "KIRALAMA", "DIGER");
    public static final List<String> SIGORTA_TURLERI = List.of("TRAFIK", "KASKO", "DIGER");

    private final AracRepository aracRepo;
    private final SurucuRepository surucuRepo;
    private final AracBakimRepository bakimRepo;
    private final AracYakitRepository yakitRepo;
    private final AracMasrafRepository masrafRepo;
    private final AracSigortaRepository sigortaRepo;
    private final PersonelRepository personelRepo;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        List<AracYakit> yakitlar = yakitRepo.findBySirketId(sirketId);
        List<AracBakim> bakimlar = bakimRepo.findBySirketId(sirketId);
        List<AracMasraf> masraflar = masrafRepo.findBySirketId(sirketId);
        BigDecimal yakitTutari = toplam(yakitlar.stream().map(AracYakit::getTutar).toList());
        BigDecimal bakimTutari = toplam(bakimlar.stream().map(AracBakim::getTutar).toList());
        BigDecimal masrafTutari = toplam(masraflar.stream().map(AracMasraf::getTutar).toList());
        YearMonth simdi = YearMonth.now();
        BigDecimal buAy = BigDecimal.ZERO;
        for (AracYakit y : yakitlar) {
            if (y.getTarih() != null && YearMonth.from(y.getTarih()).equals(simdi)) {
                buAy = buAy.add(nz(y.getTutar()));
            }
        }
        for (AracBakim b : bakimlar) {
            if (b.getTarih() != null && YearMonth.from(b.getTarih()).equals(simdi)) {
                buAy = buAy.add(nz(b.getTutar()));
            }
        }
        for (AracMasraf m : masraflar) {
            if (m.getTarih() != null && YearMonth.from(m.getTarih()).equals(simdi)) {
                buAy = buAy.add(nz(m.getTutar()));
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aracSayisi", aracRepo.countBySirketId(sirketId));
        m.put("aktifArac", aracRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("bakimdaArac", aracRepo.countBySirketIdAndDurum(sirketId, "BAKIMDA"));
        m.put("arizaliArac", aracRepo.countBySirketIdAndDurum(sirketId, "ARIZALI"));
        m.put("surucuSayisi", surucuRepo.countBySirketId(sirketId));
        m.put("yakitTutari", yakitTutari);
        m.put("bakimTutari", bakimTutari);
        m.put("masrafTutari", masrafTutari);
        m.put("toplamGider", yakitTutari.add(bakimTutari).add(masrafTutari));
        m.put("buAyGider", buAy);
        return m;
    }

    // ---------------------------------------------------------------- araclar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> araclar(Long sirketId, String durum, String tur, String q,
                                             int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String turNorm = normalize(tur);
        String desen = desen(q);
        Specification<Arac> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (!turNorm.isBlank()) kosullar.add(cb.equal(root.get("tur"), turNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("plaka")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("marka"), "")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("model"), "")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Arac> sonuc = aracRepo.findAll(spec, pageable);
        Map<Long, String> surucuAdlari = personelAdHaritasi(sonuc.getContent().stream()
                .map(Arac::getSurucuPersonelId).filter(Objects::nonNull).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Arac a : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("plaka", a.getPlaka());
            m.put("marka", a.getMarka());
            m.put("model", a.getModel());
            m.put("yil", a.getYil());
            m.put("tur", a.getTur());
            m.put("yakitTipi", a.getYakitTipi());
            m.put("renk", a.getRenk());
            m.put("guncelKm", a.getGuncelKm());
            m.put("durum", a.getDurum());
            m.put("surucuPersonelId", a.getSurucuPersonelId());
            m.put("surucuAd", a.getSurucuPersonelId() != null
                    ? surucuAdlari.get(a.getSurucuPersonelId()) : null);
            m.put("sigortaBitis", a.getSigortaBitis());
            m.put("kaskoBitis", a.getKaskoBitis());
            m.put("muayeneBitis", a.getMuayeneBitis());
            m.put("alisTarihi", a.getAlisTarihi());
            m.put("alisFiyati", a.getAlisFiyati());
            m.put("olusturmaTarihi", a.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> aracDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return aracDetayMap(aracBul(sirketId, id));
    }

    private Map<String, Object> aracDetayMap(Arac arac) {
        Long sirketId = arac.getSirketId();
        String surucuAd = null;
        if (arac.getSurucuPersonelId() != null) {
            surucuAd = personelAdHaritasi(List.of(arac.getSurucuPersonelId())).get(arac.getSurucuPersonelId());
        }
        Map<String, Object> am = aracMap(arac, surucuAd);

        List<Surucu> suruculer = surucuRepo
                .findByAracIdAndSirketIdOrderByAdAscIdAsc(arac.getId(), sirketId);
        List<Map<String, Object>> surucuList = new ArrayList<>();
        for (Surucu s : suruculer) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", s.getId());
            sm.put("ad", s.getAd());
            sm.put("soyad", s.getSoyad());
            sm.put("adSoyad", adSoyad(s.getAd(), s.getSoyad()));
            sm.put("telefon", s.getTelefon());
            sm.put("ehliyetSinifi", s.getEhliyetSinifi());
            sm.put("ehliyetBitis", s.getEhliyetBitis());
            sm.put("aktif", s.getAktif());
            surucuList.add(sm);
        }
        List<AracBakim> bakimlar = bakimRepo.findByAracIdAndSirketIdOrderByTarihDescIdDesc(arac.getId(), sirketId);
        List<Map<String, Object>> bakimList = new ArrayList<>();
        for (AracBakim b : bakimlar) {
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("id", b.getId());
            bm.put("tur", b.getTur());
            bm.put("tarih", b.getTarih());
            bm.put("km", b.getKm());
            bm.put("aciklama", b.getAciklama());
            bm.put("tutar", b.getTutar());
            bm.put("servis", b.getServis());
            bm.put("sonrakiBakimKm", b.getSonrakiBakimKm());
            bm.put("sonrakiBakimTarihi", b.getSonrakiBakimTarihi());
            bm.put("durum", b.getDurum());
            bakimList.add(bm);
        }
        List<AracYakit> yakitlar = yakitRepo.findByAracIdAndSirketIdOrderByTarihDescIdDesc(arac.getId(), sirketId);
        List<Map<String, Object>> yakitList = new ArrayList<>();
        for (AracYakit y : yakitlar) {
            Map<String, Object> ym = new LinkedHashMap<>();
            ym.put("id", y.getId());
            ym.put("tarih", y.getTarih());
            ym.put("km", y.getKm());
            ym.put("litre", y.getLitre());
            ym.put("birimFiyat", y.getBirimFiyat());
            ym.put("tutar", y.getTutar());
            ym.put("istasyon", y.getIstasyon());
            ym.put("yakitTipi", y.getYakitTipi());
            ym.put("fisNo", y.getFisNo());
            ym.put("aciklama", y.getAciklama());
            yakitList.add(ym);
        }
        List<AracMasraf> masraflar = masrafRepo.findByAracIdAndSirketIdOrderByTarihDescIdDesc(arac.getId(), sirketId);
        List<Map<String, Object>> masrafList = new ArrayList<>();
        for (AracMasraf ms : masraflar) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", ms.getId());
            mm.put("tarih", ms.getTarih());
            mm.put("tur", ms.getTur());
            mm.put("aciklama", ms.getAciklama());
            mm.put("tutar", ms.getTutar());
            mm.put("belgeNo", ms.getBelgeNo());
            masrafList.add(mm);
        }
        List<AracSigorta> sigortalar = sigortaRepo
                .findByAracIdAndSirketIdOrderByBitisTarihiDescIdDesc(arac.getId(), sirketId);
        List<Map<String, Object>> sigortaList = new ArrayList<>();
        for (AracSigorta s : sigortalar) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", s.getId());
            sm.put("tur", s.getTur());
            sm.put("sirketAdi", s.getSirketAdi());
            sm.put("policeNo", s.getPoliceNo());
            sm.put("baslangicTarihi", s.getBaslangicTarihi());
            sm.put("bitisTarihi", s.getBitisTarihi());
            sm.put("tutar", s.getTutar());
            sm.put("aciklama", s.getAciklama());
            sigortaList.add(sm);
        }
        BigDecimal yakitTutari = toplam(yakitlar.stream().map(AracYakit::getTutar).toList());
        BigDecimal bakimTutari = toplam(bakimlar.stream().map(AracBakim::getTutar).toList());
        BigDecimal masrafTutari = toplam(masraflar.stream().map(AracMasraf::getTutar).toList());
        Map<String, Object> ozet = new LinkedHashMap<>();
        ozet.put("yakitTutari", yakitTutari);
        ozet.put("bakimTutari", bakimTutari);
        ozet.put("masrafTutari", masrafTutari);
        ozet.put("toplamGider", yakitTutari.add(bakimTutari).add(masrafTutari));
        ozet.put("ortalamaTuketim", ortalamaTuketim(yakitlar));

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("arac", am);
        sonuc.put("suruculer", surucuList);
        sonuc.put("bakimlar", bakimList);
        sonuc.put("yakitlar", yakitList);
        sonuc.put("masraflar", masrafList);
        sonuc.put("sigortalar", sigortaList);
        sonuc.put("ozet", ozet);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> aracOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Arac bilgileri zorunludur");
        String plaka = plakaCoz(body.get("plaka"));
        if (aracRepo.existsBySirketIdAndPlaka(sirketId, plaka)) {
            throw new BusinessException("Bu plaka zaten kayitli");
        }
        Arac arac = Arac.builder()
                .sirketId(sirketId)
                .plaka(plaka)
                .durum("AKTIF")
                .guncelKm(BigDecimal.ZERO)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        aracDoldur(arac, body, sirketId, true);
        arac = aracRepo.save(arac);
        return aracDetayMap(arac);
    }

    private static String plakaCoz(Object v) {
        String plaka = normalize(metin(v));
        if (plaka.isBlank()) throw new BusinessException("Plaka zorunludur");
        if (plaka.length() > 20) throw new BusinessException("Plaka en fazla 20 karakter olabilir");
        return plaka;
    }

    private void aracDoldur(Arac arac, Map<String, Object> body, Long sirketId, boolean yeni) {
        String plaka = plakaCoz(body.get("plaka"));
        if (!yeni && aracRepo.existsBySirketIdAndPlakaAndIdNot(sirketId, plaka, arac.getId())) {
            throw new BusinessException("Bu plaka zaten kayitli");
        }
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = yeni ? "OTOMOBIL" : arac.getTur();
        if (!ARAC_TURLERI.contains(tur)) throw new BusinessException("Gecersiz arac turu: " + tur);
        String yakitTipi = normalize(metin(body.get("yakitTipi")));
        if (yakitTipi.isBlank()) yakitTipi = yeni ? "DIZEL" : arac.getYakitTipi();
        if (!YAKIT_TIPLERI.contains(yakitTipi)) {
            throw new BusinessException("Gecersiz yakit tipi: " + yakitTipi);
        }
        Long surucuId = body.containsKey("surucuPersonelId") ? sayi(body.get("surucuPersonelId"))
                : arac.getSurucuPersonelId();
        if (surucuId != null) personelBul(sirketId, surucuId);
        BigDecimal guncelKm = ondalik(body.get("guncelKm"));
        if (guncelKm == null) guncelKm = arac.getGuncelKm() != null ? arac.getGuncelKm() : BigDecimal.ZERO;
        if (guncelKm.signum() < 0) throw new BusinessException("Guncel km negatif olamaz");
        arac.setPlaka(plaka);
        arac.setMarka(limit(nullIfBlank(metin(body.get("marka"))), 100));
        arac.setModel(limit(nullIfBlank(metin(body.get("model"))), 100));
        arac.setYil(tamsayi(body.get("yil"), "Yil"));
        arac.setTur(tur);
        arac.setYakitTipi(yakitTipi);
        arac.setRenk(limit(nullIfBlank(metin(body.get("renk"))), 50));
        arac.setSasiNo(limit(nullIfBlank(metin(body.get("sasiNo"))), 100));
        arac.setMotorNo(limit(nullIfBlank(metin(body.get("motorNo"))), 100));
        arac.setAlisTarihi(tarih(body.get("alisTarihi")));
        arac.setAlisFiyati(ondalik(body.get("alisFiyati")));
        arac.setGuncelKm(guncelKm);
        arac.setSurucuPersonelId(surucuId);
        arac.setSigortaBitis(tarih(body.get("sigortaBitis")));
        arac.setKaskoBitis(tarih(body.get("kaskoBitis")));
        arac.setMuayeneBitis(tarih(body.get("muayeneBitis")));
        arac.setAciklama(metin(body.get("aciklama")));
    }

    @Transactional
    public Map<String, Object> aracGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Arac bilgileri zorunludur");
        Arac arac = aracBul(sirketId, id);
        aracDoldur(arac, body, sirketId, false);
        arac.setGuncellemeTarihi(LocalDateTime.now());
        aracRepo.save(arac);
        return aracDetayMap(arac);
    }

    @Transactional
    public Map<String, Object> aracDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!ARAC_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Arac arac = aracBul(sirketId, id);
        arac.setDurum(yeniDurum);
        arac.setGuncellemeTarihi(LocalDateTime.now());
        aracRepo.save(arac);
        return aracDetayMap(arac);
    }

    @Transactional
    public Map<String, Object> aracSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Arac arac = aracBul(sirketId, id);
        if (bakimRepo.existsByAracIdAndSirketId(id, sirketId)
                || yakitRepo.existsByAracIdAndSirketId(id, sirketId)
                || masrafRepo.existsByAracIdAndSirketId(id, sirketId)
                || sigortaRepo.existsByAracIdAndSirketId(id, sirketId)
                || surucuRepo.existsByAracIdAndSirketId(id, sirketId)) {
            throw new BusinessException("Araca bagli kayitlar bulundugu icin silinemez");
        }
        aracRepo.delete(arac);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- suruculer

    @Transactional(readOnly = true)
    public List<Map<String, Object>> suruculer(Long sirketId, String q, Boolean aktif) {
        sirketZorunlu(sirketId);
        String desen = desen(q);
        Specification<Surucu> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (aktif != null) kosullar.add(cb.equal(root.get("aktif"), aktif));
            if (desen != null) {
                var adSoyad = cb.lower(cb.concat(cb.concat(root.<String>get("ad"), " "),
                        cb.coalesce(root.<String>get("soyad"), "")));
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("ad")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("soyad"), "")), desen, '\\'),
                        cb.like(adSoyad, desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("telefon"), "")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("ehliyetNo"), "")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable limitli = PageRequest.of(0, 100, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        List<Surucu> liste = surucuRepo.findAll(spec, limitli).getContent();
        Set<Long> aracIdler = new HashSet<>();
        for (Surucu s : liste) if (s.getAracId() != null) aracIdler.add(s.getAracId());
        Map<Long, String> plakalar = new HashMap<>();
        if (!aracIdler.isEmpty()) {
            for (Arac a : aracRepo.findAllById(aracIdler)) plakalar.put(a.getId(), a.getPlaka());
        }
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Surucu s : liste) sonuc.add(surucuMap(s, plakalar.get(s.getAracId())));
        return sonuc;
    }

    private Map<String, Object> surucuMap(Surucu s, String aracPlaka) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("ad", s.getAd());
        m.put("soyad", s.getSoyad());
        m.put("adSoyad", adSoyad(s.getAd(), s.getSoyad()));
        m.put("personelId", s.getPersonelId());
        m.put("tcKimlik", s.getTcKimlik());
        m.put("telefon", s.getTelefon());
        m.put("ehliyetSinifi", s.getEhliyetSinifi());
        m.put("ehliyetNo", s.getEhliyetNo());
        m.put("ehliyetBitis", s.getEhliyetBitis());
        m.put("aracId", s.getAracId());
        m.put("aracPlaka", aracPlaka);
        m.put("aktif", s.getAktif());
        m.put("olusturmaTarihi", s.getOlusturmaTarihi());
        return m;
    }

    private Map<String, Object> surucuMap(Surucu s) {
        String plaka = null;
        if (s.getAracId() != null) {
            Arac a = aracRepo.findByIdAndSirketId(s.getAracId(), s.getSirketId()).orElse(null);
            if (a != null) plaka = a.getPlaka();
        }
        return surucuMap(s, plaka);
    }

    @Transactional
    public Map<String, Object> surucuOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Surucu bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Surucu adi zorunludur");
        Surucu s = Surucu.builder()
                .sirketId(sirketId)
                .aktif(true)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        surucuDoldur(s, body, sirketId, true);
        s = surucuRepo.save(s);
        return surucuMap(s);
    }

    private void surucuDoldur(Surucu s, Map<String, Object> body, Long sirketId, boolean yeni) {
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Surucu adi zorunludur");
        Long personelId = body.containsKey("personelId") ? sayi(body.get("personelId")) : s.getPersonelId();
        if (personelId != null) personelBul(sirketId, personelId);
        Long aracId = body.containsKey("aracId") ? sayi(body.get("aracId")) : s.getAracId();
        if (aracId != null) aracBul(sirketId, aracId);
        boolean aktif;
        if (body.containsKey("aktif") && body.get("aktif") != null) {
            aktif = bool(body.get("aktif"));
        } else {
            aktif = yeni ? true : Boolean.TRUE.equals(s.getAktif());
        }
        s.setAd(limit(ad, 150));
        s.setSoyad(limit(nullIfBlank(metin(body.get("soyad"))), 150));
        s.setPersonelId(personelId);
        s.setTcKimlik(limit(nullIfBlank(metin(body.get("tcKimlik"))), 11));
        s.setTelefon(limit(nullIfBlank(metin(body.get("telefon"))), 40));
        s.setEhliyetSinifi(limit(nullIfBlank(metin(body.get("ehliyetSinifi"))), 10));
        s.setEhliyetNo(limit(nullIfBlank(metin(body.get("ehliyetNo"))), 50));
        s.setEhliyetBitis(tarih(body.get("ehliyetBitis")));
        s.setAracId(aracId);
        s.setAktif(aktif);
    }

    @Transactional
    public Map<String, Object> surucuGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Surucu bilgileri zorunludur");
        Surucu s = surucuBul(sirketId, id);
        surucuDoldur(s, body, sirketId, false);
        surucuRepo.save(s);
        return surucuMap(s);
    }

    @Transactional
    public Map<String, Object> surucuSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Surucu s = surucuBul(sirketId, id);
        surucuRepo.delete(s);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- bakimlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> bakimlar(Long sirketId, Long aracId, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = PageRequest.of(Math.max(sayfa, 0),
                boyut <= 0 ? 20 : Math.min(boyut, 200),
                Sort.by(Sort.Order.desc("tarih"), Sort.Order.desc("id")));
        Specification<AracBakim> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (aracId != null) kosullar.add(cb.equal(root.get("aracId"), aracId));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<AracBakim> sonuc = bakimRepo.findAll(spec, pageable);
        Map<Long, String> plakalar = aracPlakalari(sirketId, sonuc.getContent().stream()
                .map(AracBakim::getAracId).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (AracBakim b : sonuc.getContent()) {
            icerik.add(bakimMap(b, plakalar.get(b.getAracId())));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Map<String, Object> bakimMap(AracBakim b, String plaka) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("aracId", b.getAracId());
        m.put("aracPlaka", plaka);
        m.put("plaka", plaka);
        m.put("tur", b.getTur());
        m.put("tarih", b.getTarih());
        m.put("km", b.getKm());
        m.put("aciklama", b.getAciklama());
        m.put("tutar", b.getTutar());
        m.put("servis", b.getServis());
        m.put("sonrakiBakimKm", b.getSonrakiBakimKm());
        m.put("sonrakiBakimTarihi", b.getSonrakiBakimTarihi());
        m.put("durum", b.getDurum());
        return m;
    }

    private Map<String, Object> bakimMap(AracBakim b) {
        return bakimMap(b, aracRepo.findByIdAndSirketId(b.getAracId(), b.getSirketId())
                .map(Arac::getPlaka).orElse(null));
    }

    @Transactional
    public Map<String, Object> bakimOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Bakim bilgileri zorunludur");
        AracBakim b = AracBakim.builder()
                .sirketId(sirketId)
                .tutar(BigDecimal.ZERO)
                .durum("TAMAMLANDI")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        bakimDoldur(b, body, sirketId, true);
        b = bakimRepo.save(b);
        aracKmGuncelle(bulArac(b.getAracId(), sirketId), b);
        return bakimMap(b);
    }

    private void bakimDoldur(AracBakim b, Map<String, Object> body, Long sirketId, boolean yeni) {
        Long aracId = body.containsKey("aracId") || yeni ? sayi(body.get("aracId")) : b.getAracId();
        if (aracId == null) throw new BusinessException("Arac secilmelidir");
        aracBul(sirketId, aracId);
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = yeni ? "PERIYODIK" : b.getTur();
        if (!BAKIM_TURLERI.contains(tur)) throw new BusinessException("Gecersiz bakim turu: " + tur);
        LocalDate tarih = tarih(body.get("tarih"));
        if (tarih == null) tarih = yeni ? LocalDate.now() : b.getTarih();
        String durum = normalize(metin(body.get("durum")));
        if (durum.isBlank()) durum = yeni ? "TAMAMLANDI" : b.getDurum();
        if (!BAKIM_DURUMLARI.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
        BigDecimal tutar = ondalik(body.get("tutar"));
        if (tutar == null) tutar = yeni ? BigDecimal.ZERO : nz(b.getTutar());
        b.setAracId(aracId);
        b.setTur(tur);
        b.setTarih(tarih);
        b.setKm(ondalik(body.get("km")));
        b.setAciklama(metin(body.get("aciklama")));
        b.setTutar(tutar);
        b.setServis(limit(nullIfBlank(metin(body.get("servis"))), 200));
        b.setSonrakiBakimKm(ondalik(body.get("sonrakiBakimKm")));
        b.setSonrakiBakimTarihi(tarih(body.get("sonrakiBakimTarihi")));
        b.setDurum(durum);
    }

    private void aracKmGuncelle(Arac arac, AracBakim bakim) {
        if (arac == null || bakim == null) return;
        if ("TAMAMLANDI".equals(bakim.getDurum()) && bakim.getKm() != null) {
            BigDecimal guncel = arac.getGuncelKm() != null ? arac.getGuncelKm() : BigDecimal.ZERO;
            if (bakim.getKm().compareTo(guncel) > 0) {
                arac.setGuncelKm(bakim.getKm());
                arac.setGuncellemeTarihi(LocalDateTime.now());
                aracRepo.save(arac);
            }
        }
    }

    @Transactional
    public Map<String, Object> bakimGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Bakim bilgileri zorunludur");
        AracBakim b = bakimBul(sirketId, id);
        bakimDoldur(b, body, sirketId, false);
        b.setGuncellemeTarihi(LocalDateTime.now());
        bakimRepo.save(b);
        aracKmGuncelle(bulArac(b.getAracId(), sirketId), b);
        return bakimMap(b);
    }

    @Transactional
    public Map<String, Object> bakimSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        AracBakim b = bakimBul(sirketId, id);
        bakimRepo.delete(b);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- yakitlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> yakitlar(Long sirketId, Long aracId, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = PageRequest.of(Math.max(sayfa, 0),
                boyut <= 0 ? 20 : Math.min(boyut, 200),
                Sort.by(Sort.Order.desc("tarih"), Sort.Order.desc("id")));
        Specification<AracYakit> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (aracId != null) kosullar.add(cb.equal(root.get("aracId"), aracId));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<AracYakit> sonuc = yakitRepo.findAll(spec, pageable);
        Map<Long, String> plakalar = aracPlakalari(sirketId, sonuc.getContent().stream()
                .map(AracYakit::getAracId).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (AracYakit y : sonuc.getContent()) {
            icerik.add(yakitMap(y, plakalar.get(y.getAracId())));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Map<String, Object> yakitMap(AracYakit y, String plaka) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", y.getId());
        m.put("aracId", y.getAracId());
        m.put("aracPlaka", plaka);
        m.put("plaka", plaka);
        m.put("tarih", y.getTarih());
        m.put("km", y.getKm());
        m.put("litre", y.getLitre());
        m.put("birimFiyat", y.getBirimFiyat());
        m.put("tutar", y.getTutar());
        m.put("istasyon", y.getIstasyon());
        m.put("yakitTipi", y.getYakitTipi());
        m.put("fisNo", y.getFisNo());
        m.put("aciklama", y.getAciklama());
        return m;
    }

    private Map<String, Object> yakitMap(AracYakit y) {
        return yakitMap(y, aracRepo.findByIdAndSirketId(y.getAracId(), y.getSirketId())
                .map(Arac::getPlaka).orElse(null));
    }

    @Transactional
    public Map<String, Object> yakitOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Yakit bilgileri zorunludur");
        AracYakit y = AracYakit.builder()
                .sirketId(sirketId)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        yakitDoldur(y, body, sirketId, true);
        y = yakitRepo.save(y);
        Arac arac = bulArac(y.getAracId(), sirketId);
        if (arac != null) {
            BigDecimal guncel = arac.getGuncelKm() != null ? arac.getGuncelKm() : BigDecimal.ZERO;
            if (y.getKm().compareTo(guncel) > 0) {
                arac.setGuncelKm(y.getKm());
                arac.setGuncellemeTarihi(LocalDateTime.now());
                aracRepo.save(arac);
            }
        }
        return yakitMap(y);
    }

    private void yakitDoldur(AracYakit y, Map<String, Object> body, Long sirketId, boolean yeni) {
        Long aracId = body.containsKey("aracId") || yeni ? sayi(body.get("aracId")) : y.getAracId();
        if (aracId == null) throw new BusinessException("Arac secilmelidir");
        aracBul(sirketId, aracId);
        LocalDate tarih = tarih(body.get("tarih"));
        if (tarih == null) tarih = yeni ? LocalDate.now() : y.getTarih();
        BigDecimal km = ondalik(body.get("km"));
        if (km == null) throw new BusinessException("Km zorunludur");
        if (km.signum() < 0) throw new BusinessException("Km negatif olamaz");
        BigDecimal litre = ondalik(body.get("litre"));
        if (litre == null || litre.signum() <= 0) {
            throw new BusinessException("Litre sifirdan buyuk olmalidir");
        }
        BigDecimal birimFiyat = ondalik(body.get("birimFiyat"));
        BigDecimal tutar = ondalik(body.get("tutar"));
        if (tutar == null) {
            if (birimFiyat == null) throw new BusinessException("Tutar veya birim fiyat zorunludur");
            tutar = litre.multiply(birimFiyat).setScale(2, RoundingMode.HALF_UP);
        } else if (birimFiyat == null) {
            birimFiyat = tutar.divide(litre, 4, RoundingMode.HALF_UP);
        }
        y.setAracId(aracId);
        y.setTarih(tarih);
        y.setKm(km);
        y.setLitre(litre);
        y.setBirimFiyat(birimFiyat);
        y.setTutar(tutar);
        y.setIstasyon(limit(nullIfBlank(metin(body.get("istasyon"))), 200));
        String yakitTipi = normalize(metin(body.get("yakitTipi")));
        y.setYakitTipi(yakitTipi.isBlank() ? null : limit(yakitTipi, 20));
        y.setFisNo(limit(nullIfBlank(metin(body.get("fisNo"))), 50));
        y.setAciklama(limit(nullIfBlank(metin(body.get("aciklama"))), 300));
    }

    @Transactional
    public Map<String, Object> yakitGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Yakit bilgileri zorunludur");
        AracYakit y = yakitBul(sirketId, id);
        yakitDoldur(y, body, sirketId, false);
        yakitRepo.save(y);
        Arac arac = bulArac(y.getAracId(), sirketId);
        if (arac != null) {
            BigDecimal guncel = arac.getGuncelKm() != null ? arac.getGuncelKm() : BigDecimal.ZERO;
            if (y.getKm().compareTo(guncel) > 0) {
                arac.setGuncelKm(y.getKm());
                arac.setGuncellemeTarihi(LocalDateTime.now());
                aracRepo.save(arac);
            }
        }
        return yakitMap(y);
    }

    @Transactional
    public Map<String, Object> yakitSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        AracYakit y = yakitBul(sirketId, id);
        yakitRepo.delete(y);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- masraflar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> masraflar(Long sirketId, Long aracId, String tur, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = PageRequest.of(Math.max(sayfa, 0),
                boyut <= 0 ? 20 : Math.min(boyut, 200),
                Sort.by(Sort.Order.desc("tarih"), Sort.Order.desc("id")));
        String turNorm = normalize(tur);
        Specification<AracMasraf> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (aracId != null) kosullar.add(cb.equal(root.get("aracId"), aracId));
            if (!turNorm.isBlank()) kosullar.add(cb.equal(root.get("tur"), turNorm));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<AracMasraf> sonuc = masrafRepo.findAll(spec, pageable);
        Map<Long, String> plakalar = aracPlakalari(sirketId, sonuc.getContent().stream()
                .map(AracMasraf::getAracId).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (AracMasraf ms : sonuc.getContent()) {
            icerik.add(masrafMap(ms, plakalar.get(ms.getAracId())));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Map<String, Object> masrafMap(AracMasraf ms, String plaka) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", ms.getId());
        m.put("aracId", ms.getAracId());
        m.put("aracPlaka", plaka);
        m.put("plaka", plaka);
        m.put("tarih", ms.getTarih());
        m.put("tur", ms.getTur());
        m.put("aciklama", ms.getAciklama());
        m.put("tutar", ms.getTutar());
        m.put("belgeNo", ms.getBelgeNo());
        return m;
    }

    private Map<String, Object> masrafMap(AracMasraf ms) {
        return masrafMap(ms, aracRepo.findByIdAndSirketId(ms.getAracId(), ms.getSirketId())
                .map(Arac::getPlaka).orElse(null));
    }

    @Transactional
    public Map<String, Object> masrafOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Masraf bilgileri zorunludur");
        AracMasraf ms = AracMasraf.builder()
                .sirketId(sirketId)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        masrafDoldur(ms, body, sirketId, true);
        ms = masrafRepo.save(ms);
        return masrafMap(ms);
    }

    private void masrafDoldur(AracMasraf ms, Map<String, Object> body, Long sirketId, boolean yeni) {
        Long aracId = body.containsKey("aracId") || yeni ? sayi(body.get("aracId")) : ms.getAracId();
        if (aracId == null) throw new BusinessException("Arac secilmelidir");
        aracBul(sirketId, aracId);
        BigDecimal tutar = ondalik(body.get("tutar"));
        if (tutar == null || tutar.signum() <= 0) {
            throw new BusinessException("Tutar sifirdan buyuk olmalidir");
        }
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = yeni ? "DIGER" : ms.getTur();
        if (!MASRAF_TURLERI.contains(tur)) throw new BusinessException("Gecersiz masraf turu: " + tur);
        LocalDate tarih = tarih(body.get("tarih"));
        if (tarih == null) tarih = yeni ? LocalDate.now() : ms.getTarih();
        ms.setAracId(aracId);
        ms.setTarih(tarih);
        ms.setTur(tur);
        ms.setAciklama(limit(nullIfBlank(metin(body.get("aciklama"))), 300));
        ms.setTutar(tutar);
        ms.setBelgeNo(limit(nullIfBlank(metin(body.get("belgeNo"))), 80));
    }

    @Transactional
    public Map<String, Object> masrafGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Masraf bilgileri zorunludur");
        AracMasraf ms = masrafBul(sirketId, id);
        masrafDoldur(ms, body, sirketId, false);
        masrafRepo.save(ms);
        return masrafMap(ms);
    }

    @Transactional
    public Map<String, Object> masrafSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        AracMasraf ms = masrafBul(sirketId, id);
        masrafRepo.delete(ms);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- sigortalar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> sigortalar(Long sirketId, Long aracId, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = PageRequest.of(Math.max(sayfa, 0),
                boyut <= 0 ? 20 : Math.min(boyut, 200),
                Sort.by(Sort.Order.desc("bitisTarihi"), Sort.Order.desc("id")));
        Specification<AracSigorta> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (aracId != null) kosullar.add(cb.equal(root.get("aracId"), aracId));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<AracSigorta> sonuc = sigortaRepo.findAll(spec, pageable);
        Map<Long, String> plakalar = aracPlakalari(sirketId, sonuc.getContent().stream()
                .map(AracSigorta::getAracId).toList());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (AracSigorta s : sonuc.getContent()) {
            icerik.add(sigortaMap(s, plakalar.get(s.getAracId())));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Map<String, Object> sigortaMap(AracSigorta s, String plaka) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("aracId", s.getAracId());
        m.put("aracPlaka", plaka);
        m.put("plaka", plaka);
        m.put("tur", s.getTur());
        m.put("sirketAdi", s.getSirketAdi());
        m.put("policeNo", s.getPoliceNo());
        m.put("baslangicTarihi", s.getBaslangicTarihi());
        m.put("bitisTarihi", s.getBitisTarihi());
        m.put("tutar", s.getTutar());
        m.put("aciklama", s.getAciklama());
        return m;
    }

    private Map<String, Object> sigortaMap(AracSigorta s) {
        return sigortaMap(s, aracRepo.findByIdAndSirketId(s.getAracId(), s.getSirketId())
                .map(Arac::getPlaka).orElse(null));
    }

    @Transactional
    public Map<String, Object> sigortaOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Sigorta bilgileri zorunludur");
        AracSigorta s = AracSigorta.builder()
                .sirketId(sirketId)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .build();
        sigortaDoldur(s, body, sirketId, true);
        s = sigortaRepo.save(s);
        sigortaAracGuncelle(bulArac(s.getAracId(), sirketId), s);
        return sigortaMap(s);
    }

    private void sigortaDoldur(AracSigorta s, Map<String, Object> body, Long sirketId, boolean yeni) {
        Long aracId = body.containsKey("aracId") || yeni ? sayi(body.get("aracId")) : s.getAracId();
        if (aracId == null) throw new BusinessException("Arac secilmelidir");
        aracBul(sirketId, aracId);
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = yeni ? "TRAFIK" : s.getTur();
        if (!SIGORTA_TURLERI.contains(tur)) throw new BusinessException("Gecersiz sigorta turu: " + tur);
        s.setAracId(aracId);
        s.setTur(tur);
        s.setSirketAdi(limit(nullIfBlank(metin(body.get("sirketAdi"))), 200));
        s.setPoliceNo(limit(nullIfBlank(metin(body.get("policeNo"))), 80));
        s.setBaslangicTarihi(tarih(body.get("baslangicTarihi")));
        s.setBitisTarihi(tarih(body.get("bitisTarihi")));
        s.setTutar(ondalik(body.get("tutar")));
        s.setAciklama(limit(nullIfBlank(metin(body.get("aciklama"))), 300));
    }

    private void sigortaAracGuncelle(Arac arac, AracSigorta s) {
        if (arac == null || s == null || s.getBitisTarihi() == null) return;
        boolean degisti = false;
        if ("TRAFIK".equals(s.getTur())) {
            if (arac.getSigortaBitis() == null || s.getBitisTarihi().isAfter(arac.getSigortaBitis())) {
                arac.setSigortaBitis(s.getBitisTarihi());
                degisti = true;
            }
        } else if ("KASKO".equals(s.getTur())) {
            if (arac.getKaskoBitis() == null || s.getBitisTarihi().isAfter(arac.getKaskoBitis())) {
                arac.setKaskoBitis(s.getBitisTarihi());
                degisti = true;
            }
        }
        if (degisti) {
            arac.setGuncellemeTarihi(LocalDateTime.now());
            aracRepo.save(arac);
        }
    }

    @Transactional
    public Map<String, Object> sigortaGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Sigorta bilgileri zorunludur");
        AracSigorta s = sigortaBul(sirketId, id);
        sigortaDoldur(s, body, sirketId, false);
        sigortaRepo.save(s);
        sigortaAracGuncelle(bulArac(s.getAracId(), sirketId), s);
        return sigortaMap(s);
    }

    @Transactional
    public Map<String, Object> sigortaSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        AracSigorta s = sigortaBul(sirketId, id);
        sigortaRepo.delete(s);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- raporlar

    @Transactional(readOnly = true)
    public Map<String, Object> raporlar(Long sirketId, String baslangicStr, String bitisStr) {
        sirketZorunlu(sirketId);
        LocalDate baslangic = tarih(baslangicStr);
        LocalDate bitis = tarih(bitisStr);
        List<Arac> araclar = aracRepo.findBySirketIdOrderByPlakaAscIdAsc(sirketId);
        List<AracYakit> yakitlar = new ArrayList<>();
        for (AracYakit y : yakitRepo.findBySirketId(sirketId)) {
            if (tarihAraliginda(y.getTarih(), baslangic, bitis)) yakitlar.add(y);
        }
        List<AracBakim> bakimlar = new ArrayList<>();
        for (AracBakim b : bakimRepo.findBySirketId(sirketId)) {
            if (tarihAraliginda(b.getTarih(), baslangic, bitis)) bakimlar.add(b);
        }
        List<AracMasraf> masraflar = new ArrayList<>();
        for (AracMasraf ms : masrafRepo.findBySirketId(sirketId)) {
            if (tarihAraliginda(ms.getTarih(), baslangic, bitis)) masraflar.add(ms);
        }
        Map<Long, List<AracYakit>> yakitByArac = new HashMap<>();
        for (AracYakit y : yakitlar) yakitByArac.computeIfAbsent(y.getAracId(), k -> new ArrayList<>()).add(y);
        Map<Long, List<AracBakim>> bakimByArac = new HashMap<>();
        for (AracBakim b : bakimlar) bakimByArac.computeIfAbsent(b.getAracId(), k -> new ArrayList<>()).add(b);
        Map<Long, List<AracMasraf>> masrafByArac = new HashMap<>();
        for (AracMasraf ms : masraflar) masrafByArac.computeIfAbsent(ms.getAracId(), k -> new ArrayList<>()).add(ms);

        List<Map<String, Object>> aracBazli = new ArrayList<>();
        BigDecimal genelYakit = BigDecimal.ZERO;
        BigDecimal genelBakim = BigDecimal.ZERO;
        BigDecimal genelMasraf = BigDecimal.ZERO;
        BigDecimal genelKm = BigDecimal.ZERO;
        BigDecimal toplamLitre = BigDecimal.ZERO;
        for (Arac a : araclar) {
            List<AracYakit> aYakit = yakitByArac.getOrDefault(a.getId(), List.of());
            List<AracBakim> aBakim = bakimByArac.getOrDefault(a.getId(), List.of());
            List<AracMasraf> aMasraf = masrafByArac.getOrDefault(a.getId(), List.of());
            BigDecimal yt = toplam(aYakit.stream().map(AracYakit::getTutar).toList());
            BigDecimal bt = toplam(aBakim.stream().map(AracBakim::getTutar).toList());
            BigDecimal mt = toplam(aMasraf.stream().map(AracMasraf::getTutar).toList());
            BigDecimal kmFarki = kmFarki(aYakit);
            BigDecimal litre = toplam(aYakit.stream().map(AracYakit::getLitre).toList());
            BigDecimal ort = kmFarki.signum() > 0
                    ? litre.multiply(BigDecimal.valueOf(100)).divide(kmFarki, 2, RoundingMode.HALF_UP) : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("aracId", a.getId());
            m.put("plaka", a.getPlaka());
            m.put("marka", a.getMarka());
            m.put("model", a.getModel());
            m.put("yakitTutari", yt);
            m.put("bakimTutari", bt);
            m.put("masrafTutari", mt);
            m.put("toplamGider", yt.add(bt).add(mt));
            m.put("toplamKm", kmFarki);
            m.put("ortalamaTuketim", ort);
            aracBazli.add(m);
            genelYakit = genelYakit.add(yt);
            genelBakim = genelBakim.add(bt);
            genelMasraf = genelMasraf.add(mt);
            genelKm = genelKm.add(kmFarki);
            toplamLitre = toplamLitre.add(litre);
        }
        Map<String, BigDecimal[]> aylikMap = new TreeMap<>();
        for (AracYakit y : yakitlar) {
            if (y.getTarih() == null) continue;
            String ay = YearMonth.from(y.getTarih()).toString();
            BigDecimal[] d = aylikMap.computeIfAbsent(ay, k -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            d[0] = d[0].add(nz(y.getTutar()));
        }
        for (AracBakim b : bakimlar) {
            if (b.getTarih() == null) continue;
            String ay = YearMonth.from(b.getTarih()).toString();
            BigDecimal[] d = aylikMap.computeIfAbsent(ay, k -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            d[1] = d[1].add(nz(b.getTutar()));
        }
        for (AracMasraf ms : masraflar) {
            if (ms.getTarih() == null) continue;
            String ay = YearMonth.from(ms.getTarih()).toString();
            BigDecimal[] d = aylikMap.computeIfAbsent(ay, k -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            d[2] = d[2].add(nz(ms.getTutar()));
        }
        List<Map<String, Object>> aylik = new ArrayList<>();
        for (Map.Entry<String, BigDecimal[]> e : aylikMap.entrySet()) {
            BigDecimal[] d = e.getValue();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ay", e.getKey());
            m.put("yakitTutari", d[0]);
            m.put("bakimTutari", d[1]);
            m.put("masrafTutari", d[2]);
            m.put("toplam", d[0].add(d[1]).add(d[2]));
            aylik.add(m);
        }
        Map<String, Object> ozet = new LinkedHashMap<>();
        ozet.put("aracSayisi", araclar.size());
        ozet.put("yakitTutari", genelYakit);
        ozet.put("bakimTutari", genelBakim);
        ozet.put("masrafTutari", genelMasraf);
        ozet.put("toplamGider", genelYakit.add(genelBakim).add(genelMasraf));
        ozet.put("toplamKm", genelKm);
        ozet.put("ortalamaTuketim", genelKm.signum() > 0
                ? toplamLitre.multiply(BigDecimal.valueOf(100)).divide(genelKm, 2, RoundingMode.HALF_UP) : null);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("ozet", ozet);
        sonuc.put("aracBazli", aracBazli);
        sonuc.put("aylik", aylik);
        return sonuc;
    }

    private static boolean tarihAraliginda(LocalDate tarih, LocalDate baslangic, LocalDate bitis) {
        if (tarih == null) return false;
        if (baslangic != null && tarih.isBefore(baslangic)) return false;
        if (bitis != null && tarih.isAfter(bitis)) return false;
        return true;
    }

    private static BigDecimal kmFarki(List<AracYakit> yakitlar) {
        if (yakitlar == null || yakitlar.size() < 2) return BigDecimal.ZERO;
        BigDecimal min = null;
        BigDecimal max = null;
        for (AracYakit y : yakitlar) {
            if (y.getKm() == null) continue;
            if (min == null || y.getKm().compareTo(min) < 0) min = y.getKm();
            if (max == null || y.getKm().compareTo(max) > 0) max = y.getKm();
        }
        if (min == null || max == null || max.compareTo(min) <= 0) return BigDecimal.ZERO;
        return max.subtract(min);
    }

    private static BigDecimal ortalamaTuketim(List<AracYakit> yakitlar) {
        BigDecimal kmFarki = kmFarki(yakitlar);
        if (kmFarki.signum() <= 0) return null;
        BigDecimal litre = toplam(yakitlar.stream().map(AracYakit::getLitre).toList());
        return litre.multiply(BigDecimal.valueOf(100)).divide(kmFarki, 2, RoundingMode.HALF_UP);
    }

    // ---------------------------------------------------------------- personel secimi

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
            m.put("adSoyad", p.getAd() + " " + p.getSoyad());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- yardimcilar

    private Arac aracBul(Long sirketId, Long id) {
        return aracRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Arac", id));
    }

    private Arac bulArac(Long id, Long sirketId) {
        return aracRepo.findByIdAndSirketId(id, sirketId).orElse(null);
    }

    private Surucu surucuBul(Long sirketId, Long id) {
        return surucuRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Surucu", id));
    }

    private AracBakim bakimBul(Long sirketId, Long id) {
        return bakimRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Bakim", id));
    }

    private AracYakit yakitBul(Long sirketId, Long id) {
        return yakitRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Yakit", id));
    }

    private AracMasraf masrafBul(Long sirketId, Long id) {
        return masrafRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Masraf", id));
    }

    private AracSigorta sigortaBul(Long sirketId, Long id) {
        return sigortaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sigorta", id));
    }

    private void personelBul(Long sirketId, Long personelId) {
        Personel p = personelRepo.findById(personelId)
                .orElseThrow(() -> new ResourceNotFoundException("Personel", personelId));
        if (!Objects.equals(p.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Personel", personelId);
        }
    }

    private Map<String, Object> aracMap(Arac a, String surucuAd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("plaka", a.getPlaka());
        m.put("marka", a.getMarka());
        m.put("model", a.getModel());
        m.put("yil", a.getYil());
        m.put("tur", a.getTur());
        m.put("yakitTipi", a.getYakitTipi());
        m.put("renk", a.getRenk());
        m.put("sasiNo", a.getSasiNo());
        m.put("motorNo", a.getMotorNo());
        m.put("alisTarihi", a.getAlisTarihi());
        m.put("alisFiyati", a.getAlisFiyati());
        m.put("guncelKm", a.getGuncelKm());
        m.put("durum", a.getDurum());
        m.put("surucuPersonelId", a.getSurucuPersonelId());
        m.put("surucuAd", surucuAd);
        m.put("sigortaBitis", a.getSigortaBitis());
        m.put("kaskoBitis", a.getKaskoBitis());
        m.put("muayeneBitis", a.getMuayeneBitis());
        m.put("aciklama", a.getAciklama());
        m.put("olusturanKullaniciId", a.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", a.getOlusturmaTarihi());
        m.put("guncellemeTarihi", a.getGuncellemeTarihi());
        return m;
    }

    private Map<Long, String> aracPlakalari(Long sirketId, List<Long> aracIdler) {
        Map<Long, String> sonuc = new HashMap<>();
        Set<Long> tekil = new HashSet<>();
        for (Long id : aracIdler) if (id != null) tekil.add(id);
        if (tekil.isEmpty()) return sonuc;
        for (Arac a : aracRepo.findAllById(tekil)) {
            if (Objects.equals(a.getSirketId(), sirketId)) sonuc.put(a.getId(), a.getPlaka());
        }
        return sonuc;
    }

    private Map<Long, String> personelAdHaritasi(List<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        Set<Long> tekil = new HashSet<>();
        for (Long id : idler) if (id != null) tekil.add(id);
        if (tekil.isEmpty()) return sonuc;
        for (Personel p : personelRepo.findAllById(tekil)) {
            sonuc.put(p.getId(), p.getAd() + " " + p.getSoyad());
        }
        return sonuc;
    }

    private static String adSoyad(String ad, String soyad) {
        if (soyad == null || soyad.isBlank()) return ad;
        return ad + " " + soyad;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static BigDecimal toplam(List<BigDecimal> degerler) {
        BigDecimal sonuc = BigDecimal.ZERO;
        if (degerler == null) return sonuc;
        for (BigDecimal d : degerler) {
            if (d != null) sonuc = sonuc.add(d);
        }
        return sonuc;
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

    private static boolean bool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(v).trim());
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
