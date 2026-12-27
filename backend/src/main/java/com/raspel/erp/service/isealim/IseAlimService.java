package com.raspel.erp.service.isealim;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.isealim.Basvuru;
import com.raspel.erp.entity.isealim.Ilan;
import com.raspel.erp.entity.isealim.Mulakat;
import com.raspel.erp.entity.isealim.Teklif;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.isealim.BasvuruRepository;
import com.raspel.erp.repository.isealim.IlanRepository;
import com.raspel.erp.repository.isealim.MulakatRepository;
import com.raspel.erp.repository.isealim.IseAlimTeklifRepository;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Is e alim (ATS): ilanlar, basvurular, mulakatlar, teklifler ve ise alim. */
@Service
@RequiredArgsConstructor
public class IseAlimService {

    public static final List<String> CALISMA_SEKILLERI = List.of("TAM_ZAMANLI", "YARI_ZAMANLI", "SOZLESMELI", "STAJ");
    public static final List<String> DENEYIM_SEVIYELERI = List.of("JUNIOR", "ORTA", "UZMAN", "YONETICI");
    public static final List<String> ILAN_DURUMLARI = List.of("TASLAK", "YAYINDA", "KAPALI", "IPTAL");
    public static final List<String> BASVURU_DURUMLARI = List.of(
            "YENI", "ELEME", "MULAKAT", "TEKLIF", "ISE_ALINDI", "REDDEDILDI", "GERI_CEKILDI");
    public static final List<String> MULAKAT_TURLERI = List.of("TELEFON", "ONLINE", "YUZYUZE", "TEKNIK");
    public static final List<String> MULAKAT_DURUMLARI = List.of("PLANLANDI", "TAMAMLANDI", "IPTAL");
    public static final List<String> TEKLIF_DURUMLARI = List.of("HAZIRLANDI", "GONDERILDI", "KABUL_EDILDI", "REDDEDILDI", "IPTAL");

    private static final Map<String, Set<String>> ILAN_GECISLER = Map.of(
            "TASLAK", Set.of("YAYINDA", "IPTAL"),
            "YAYINDA", Set.of("KAPALI", "IPTAL"),
            "KAPALI", Set.of("YAYINDA"),
            "IPTAL", Set.of());

    private static final Map<String, Set<String>> BASVURU_GECISLER = Map.of(
            "YENI", Set.of("ELEME", "MULAKAT", "REDDEDILDI", "GERI_CEKILDI"),
            "ELEME", Set.of("MULAKAT", "REDDEDILDI"),
            "MULAKAT", Set.of("TEKLIF", "REDDEDILDI"),
            "TEKLIF", Set.of("ISE_ALINDI", "REDDEDILDI"),
            "ISE_ALINDI", Set.of(),
            "REDDEDILDI", Set.of(),
            "GERI_CEKILDI", Set.of());

    private static final Map<String, Set<String>> TEKLIF_GECISLER = Map.of(
            "HAZIRLANDI", Set.of("GONDERILDI", "IPTAL"),
            "GONDERILDI", Set.of("KABUL_EDILDI", "REDDEDILDI", "IPTAL"),
            "KABUL_EDILDI", Set.of(),
            "REDDEDILDI", Set.of(),
            "IPTAL", Set.of());

    private final IlanRepository ilanRepo;
    private final BasvuruRepository basvuruRepo;
    private final MulakatRepository mulakatRepo;
    private final IseAlimTeklifRepository teklifRepo;
    private final PersonelRepository personelRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        long basvuruSayisi = basvuruRepo.countBySirketId(sirketId);
        long iseAlinan = basvuruRepo.countBySirketIdAndDurum(sirketId, "ISE_ALINDI");
        BigDecimal donusum = basvuruSayisi > 0
                ? BigDecimal.valueOf(iseAlinan).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(basvuruSayisi), 2, RoundingMode.HALF_UP)
                : null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ilanSayisi", ilanRepo.countBySirketId(sirketId));
        m.put("acikIlan", ilanRepo.countBySirketIdAndDurum(sirketId, "YAYINDA"));
        m.put("yayindaIlan", ilanRepo.countBySirketIdAndDurum(sirketId, "YAYINDA"));
        m.put("basvuruSayisi", basvuruSayisi);
        m.put("yeniBasvuru", basvuruRepo.countBySirketIdAndDurum(sirketId, "YENI"));
        m.put("mulakatSayisi", mulakatRepo.countBySirketId(sirketId));
        m.put("teklifSayisi", teklifRepo.countBySirketId(sirketId));
        m.put("iseAlinan", iseAlinan);
        m.put("donusumOrani", donusum);
        return m;
    }

    // ---------------------------------------------------------------- ilanlar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> ilanlar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Ilan> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("ilanNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("pozisyon"), "")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("departman"), "")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Ilan> sonuc = ilanRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Ilan i : sonuc.getContent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", i.getId());
            m.put("ilanNo", i.getIlanNo());
            m.put("baslik", i.getBaslik());
            m.put("departman", i.getDepartman());
            m.put("pozisyon", i.getPozisyon());
            m.put("konum", i.getKonum());
            m.put("calismaSekli", i.getCalismaSekli());
            m.put("deneyimSeviyesi", i.getDeneyimSeviyesi());
            m.put("durum", i.getDurum());
            m.put("acilisTarihi", i.getAcilisTarihi());
            m.put("kapanisTarihi", i.getKapanisTarihi());
            m.put("basvuruSayisi", basvuruRepo.countByIlanIdAndSirketId(i.getId(), sirketId));
            m.put("olusturmaTarihi", i.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ilanDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return ilanDetayMap(ilanBul(sirketId, id));
    }

    private Map<String, Object> ilanDetayMap(Ilan ilan) {
        Long sirketId = ilan.getSirketId();
        List<Basvuru> basvurular = basvuruRepo
                .findByIlanIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(ilan.getId(), sirketId);
        List<Map<String, Object>> basvuruList = new ArrayList<>();
        Set<Long> basvuruIdler = new HashSet<>();
        long iseAlinan = 0;
        for (Basvuru b : basvurular) {
            basvuruIdler.add(b.getId());
            if ("ISE_ALINDI".equals(b.getDurum())) iseAlinan++;
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("id", b.getId());
            bm.put("adayAd", b.getAdayAd());
            bm.put("adaySoyad", b.getAdaySoyad());
            bm.put("email", b.getEmail());
            bm.put("telefon", b.getTelefon());
            bm.put("durum", b.getDurum());
            bm.put("puan", b.getPuan());
            bm.put("kaynak", b.getKaynak());
            bm.put("olusturmaTarihi", b.getOlusturmaTarihi());
            basvuruList.add(bm);
        }
        long mulakatSayisi = basvuruIdler.isEmpty() ? 0
                : mulakatRepo.findByBasvuruIdInAndSirketId(new ArrayList<>(basvuruIdler), sirketId).size();
        long teklifSayisi = basvuruIdler.isEmpty() ? 0
                : teklifRepo.findByBasvuruIdInAndSirketId(new ArrayList<>(basvuruIdler), sirketId).size();
        Map<String, Object> istatistik = new LinkedHashMap<>();
        istatistik.put("basvuru", basvurular.size());
        istatistik.put("mulakat", mulakatSayisi);
        istatistik.put("teklif", teklifSayisi);
        istatistik.put("iseAlinan", iseAlinan);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("ilan", ilanMap(ilan));
        sonuc.put("basvurular", basvuruList);
        sonuc.put("istatistik", istatistik);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> ilanOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ilan bilgileri zorunludur");
        Ilan ilan = Ilan.builder()
                .sirketId(sirketId)
                .ilanNo(seriNoServisi.ilanNoUret(sirketId))
                .durum("TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        ilanDoldur(ilan, body);
        ilan = ilanRepo.save(ilan);
        return ilanDetayMap(ilan);
    }

    private void ilanDoldur(Ilan ilan, Map<String, Object> body) {
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Ilan basligi zorunludur");
        String calismaSekli = normalize(metin(body.get("calismaSekli")));
        if (calismaSekli.isBlank()) calismaSekli = "TAM_ZAMANLI";
        if (!CALISMA_SEKILLERI.contains(calismaSekli)) {
            throw new BusinessException("Gecersiz calisma sekli: " + calismaSekli);
        }
        String deneyim = normalize(metin(body.get("deneyimSeviyesi")));
        if (deneyim.isBlank()) deneyim = "UZMAN";
        if (!DENEYIM_SEVIYELERI.contains(deneyim)) {
            throw new BusinessException("Gecersiz deneyim seviyesi: " + deneyim);
        }
        BigDecimal maasAlt = ondalik(body.get("maasAlt"));
        BigDecimal maasUst = ondalik(body.get("maasUst"));
        if (maasAlt != null && maasUst != null && maasAlt.compareTo(maasUst) > 0) {
            throw new BusinessException("Maas alt siniri ust sinirdan buyuk olamaz");
        }
        ilan.setBaslik(limit(baslik, 250));
        ilan.setDepartman(limit(nullIfBlank(metin(body.get("departman"))), 100));
        ilan.setPozisyon(limit(nullIfBlank(metin(body.get("pozisyon"))), 150));
        ilan.setAciklama(metin(body.get("aciklama")));
        ilan.setKonum(limit(nullIfBlank(metin(body.get("konum"))), 150));
        ilan.setCalismaSekli(calismaSekli);
        ilan.setDeneyimSeviyesi(deneyim);
        ilan.setMaasAlt(maasAlt);
        ilan.setMaasUst(maasUst);
        ilan.setAcilisTarihi(tarih(body.get("acilisTarihi")));
        ilan.setKapanisTarihi(tarih(body.get("kapanisTarihi")));
    }

    @Transactional
    public Map<String, Object> ilanGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ilan bilgileri zorunludur");
        Ilan ilan = ilanBul(sirketId, id);
        ilanDoldur(ilan, body);
        ilan.setGuncellemeTarihi(LocalDateTime.now());
        ilanRepo.save(ilan);
        return ilanDetayMap(ilan);
    }

    @Transactional
    public Map<String, Object> ilanDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!ILAN_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Ilan ilan = ilanBul(sirketId, id);
        Set<String> izinli = ILAN_GECISLER.getOrDefault(ilan.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + ilan.getDurum() + " -> " + yeniDurum);
        }
        ilan.setDurum(yeniDurum);
        ilan.setGuncellemeTarihi(LocalDateTime.now());
        ilanRepo.save(ilan);
        return ilanDetayMap(ilan);
    }

    @Transactional
    public Map<String, Object> ilanSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Ilan ilan = ilanBul(sirketId, id);
        if (basvuruRepo.existsByIlanIdAndSirketId(ilan.getId(), sirketId)) {
            throw new BusinessException("Basvuru bulunan ilan silinemez");
        }
        ilanRepo.delete(ilan);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- basvurular

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> basvurular(Long sirketId, Long ilanId, String durum, String q,
                                                int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        Pageable pageable = sayfaAyarla(sayfa, boyut);
        String durumNorm = normalize(durum);
        String desen = desen(q);
        Specification<Basvuru> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (ilanId != null) kosullar.add(cb.equal(root.get("ilanId"), ilanId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                var adSoyad = cb.lower(cb.concat(cb.concat(root.<String>get("adayAd"), " "),
                        root.<String>get("adaySoyad")));
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("adayAd")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("adaySoyad")), desen, '\\'),
                        cb.like(adSoyad, desen, '\\'),
                        cb.like(cb.lower(root.<String>get("email")), desen, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("telefon"), "")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Basvuru> sonuc = basvuruRepo.findAll(spec, pageable);
        List<Basvuru> liste = sonuc.getContent();
        Set<Long> ilanIdler = new HashSet<>();
        Set<Long> basvuruIdler = new HashSet<>();
        for (Basvuru b : liste) {
            ilanIdler.add(b.getIlanId());
            basvuruIdler.add(b.getId());
        }
        Map<Long, String> ilanBasliklari = new HashMap<>();
        if (!ilanIdler.isEmpty()) {
            for (Ilan i : ilanRepo.findAllById(ilanIdler)) ilanBasliklari.put(i.getId(), i.getBaslik());
        }
        Map<Long, Long> mulakatSayilari = new HashMap<>();
        Map<Long, String> teklifDurumlari = new HashMap<>();
        if (!basvuruIdler.isEmpty()) {
            List<Long> idList = new ArrayList<>(basvuruIdler);
            for (Mulakat mk : mulakatRepo.findByBasvuruIdInAndSirketId(idList, sirketId)) {
                mulakatSayilari.merge(mk.getBasvuruId(), 1L, Long::sum);
            }
            for (Teklif t : teklifRepo.findByBasvuruIdInAndSirketId(idList, sirketId)) {
                teklifDurumlari.put(t.getBasvuruId(), t.getDurum());
            }
        }
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Basvuru b : liste) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("ilanId", b.getIlanId());
            m.put("ilanBaslik", ilanBasliklari.get(b.getIlanId()));
            m.put("adayAd", b.getAdayAd());
            m.put("adaySoyad", b.getAdaySoyad());
            m.put("adSoyad", adSoyad(b));
            m.put("email", b.getEmail());
            m.put("telefon", b.getTelefon());
            m.put("durum", b.getDurum());
            m.put("puan", b.getPuan());
            m.put("kaynak", b.getKaynak());
            m.put("mulakatSayisi", mulakatSayilari.getOrDefault(b.getId(), 0L));
            m.put("teklifVar", teklifDurumlari.containsKey(b.getId()));
            m.put("teklifDurumu", teklifDurumlari.get(b.getId()));
            m.put("olusturmaTarihi", b.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> basvuruDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return basvuruDetayMap(basvuruBul(sirketId, id));
    }

    private Map<String, Object> basvuruDetayMap(Basvuru b) {
        Long sirketId = b.getSirketId();
        Ilan ilan = ilanRepo.findByIdAndSirketId(b.getIlanId(), sirketId).orElse(null);
        String ilanBaslik = ilan != null ? ilan.getBaslik() : null;
        Map<String, Object> bm = basvuruMap(b, ilanBaslik);

        List<Mulakat> mulakatlar = mulakatRepo
                .findByBasvuruIdAndSirketIdOrderByPlanlananTarihAscIdAsc(b.getId(), sirketId);
        Set<Long> kullaniciIdler = new HashSet<>();
        for (Mulakat mk : mulakatlar) {
            if (mk.getMulakatciKullaniciId() != null) kullaniciIdler.add(mk.getMulakatciKullaniciId());
        }
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);
        List<Map<String, Object>> mulakatList = new ArrayList<>();
        for (Mulakat mk : mulakatlar) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", mk.getId());
            mm.put("tur", mk.getTur());
            mm.put("planlananTarih", mk.getPlanlananTarih());
            mm.put("sureDk", mk.getSureDk());
            mm.put("konum", mk.getKonum());
            mm.put("mulakatciKullaniciId", mk.getMulakatciKullaniciId());
            mm.put("mulakatciAd", mk.getMulakatciKullaniciId() != null
                    ? kullaniciAdlari.get(mk.getMulakatciKullaniciId()) : null);
            mm.put("durum", mk.getDurum());
            mm.put("notlar", mk.getNotlar());
            mm.put("degerlendirme", mk.getDegerlendirme());
            mm.put("puan", mk.getPuan());
            mulakatList.add(mm);
        }
        Teklif teklif = teklifRepo.findByBasvuruIdAndSirketId(b.getId(), sirketId).orElse(null);
        Map<String, Object> tm = null;
        if (teklif != null) {
            tm = new LinkedHashMap<>();
            tm.put("id", teklif.getId());
            tm.put("pozisyon", teklif.getPozisyon());
            tm.put("maas", teklif.getMaas());
            tm.put("paraBirimi", teklif.getParaBirimi());
            tm.put("baslangicTarihi", teklif.getBaslangicTarihi());
            tm.put("sonGecerlilik", teklif.getSonGecerlilik());
            tm.put("durum", teklif.getDurum());
            tm.put("notlar", teklif.getNotlar());
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("basvuru", bm);
        sonuc.put("mulakatlar", mulakatList);
        sonuc.put("teklif", tm);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> basvuruOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Basvuru bilgileri zorunludur");
        Long ilanId = sayi(body.get("ilanId"));
        if (ilanId == null) throw new BusinessException("Ilan secilmelidir");
        Ilan ilan = ilanRepo.findByIdAndSirketId(ilanId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ilan", ilanId));
        Basvuru b = Basvuru.builder()
                .sirketId(sirketId)
                .ilanId(ilan.getId())
                .durum("YENI")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build();
        basvuruDoldur(b, body, true);
        b = basvuruRepo.save(b);
        return basvuruDetayMap(b);
    }

    private void basvuruDoldur(Basvuru b, Map<String, Object> body, boolean yeni) {
        String ad = metin(body.get("adayAd"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Aday adi zorunludur");
        String soyad = metin(body.get("adaySoyad"));
        if (soyad == null || soyad.isBlank()) throw new BusinessException("Aday soyadi zorunludur");
        String email = metin(body.get("email"));
        if (email == null || email.isBlank()) throw new BusinessException("E-posta zorunludur");
        b.setAdayAd(limit(ad, 150));
        b.setAdaySoyad(limit(soyad, 150));
        b.setEmail(limit(email, 200));
        if (yeni || body.containsKey("telefon")) {
            b.setTelefon(limit(nullIfBlank(metin(body.get("telefon"))), 40));
        }
        if (yeni || body.containsKey("tcKimlik")) {
            b.setTcKimlik(limit(nullIfBlank(metin(body.get("tcKimlik"))), 11));
        }
        if (yeni || body.containsKey("dogumTarihi")) {
            b.setDogumTarihi(tarih(body.get("dogumTarihi")));
        }
        if (yeni || body.containsKey("ozgecmis")) b.setOzgecmis(metin(body.get("ozgecmis")));
        if (yeni || body.containsKey("kaynak")) {
            String kaynak = normalize(metin(body.get("kaynak")));
            if (kaynak.isBlank()) kaynak = "DIGER";
            b.setKaynak(limit(kaynak, 30));
        }
        if (yeni || body.containsKey("notlar")) b.setNotlar(metin(body.get("notlar")));
    }

    @Transactional
    public Map<String, Object> basvuruGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Basvuru bilgileri zorunludur");
        Basvuru b = basvuruBul(sirketId, id);
        basvuruDoldur(b, body, false);
        if (body.containsKey("puan")) {
            b.setPuan(tamsayi(body.get("puan"), "Puan"));
        }
        b.setGuncellemeTarihi(LocalDateTime.now());
        basvuruRepo.save(b);
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> basvuruDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!BASVURU_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Basvuru b = basvuruBul(sirketId, id);
        Set<String> izinli = BASVURU_GECISLER.getOrDefault(b.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + b.getDurum() + " -> " + yeniDurum);
        }
        b.setDurum(yeniDurum);
        b.setGuncellemeTarihi(LocalDateTime.now());
        basvuruRepo.save(b);
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> basvuruSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Basvuru b = basvuruBul(sirketId, id);
        mulakatRepo.deleteByBasvuruIdAndSirketId(b.getId(), sirketId);
        teklifRepo.deleteByBasvuruIdAndSirketId(b.getId(), sirketId);
        basvuruRepo.delete(b);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    // ---------------------------------------------------------------- mulakatlar

    @Transactional
    public Map<String, Object> mulakatEkle(Long sirketId, Long kullaniciId, Long basvuruId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Mulakat bilgileri zorunludur");
        Basvuru b = basvuruBul(sirketId, basvuruId);
        String tur = normalize(metin(body.get("tur")));
        if (!MULAKAT_TURLERI.contains(tur)) throw new BusinessException("Gecersiz mulakat turu: " + tur);
        LocalDateTime planlanan = tarihSaat(body.get("planlananTarih"));
        if (planlanan == null) throw new BusinessException("Planlanan tarih zorunludur");
        Integer sure = tamsayi(body.get("sureDk"), "Sure");
        if (sure == null) sure = 60;
        if (sure <= 0) throw new BusinessException("Sure sifirdan buyuk olmalidir");
        Long mulakatciId = sayi(body.get("mulakatciKullaniciId"));
        if (mulakatciId != null) kullaniciBul(sirketId, mulakatciId);
        Integer puan = tamsayi(body.get("puan"), "Puan");
        if (puan != null && (puan < 1 || puan > 5)) {
            throw new BusinessException("Puan 1-5 arasinda olmalidir");
        }
        mulakatRepo.save(Mulakat.builder()
                .sirketId(sirketId)
                .basvuruId(b.getId())
                .tur(tur)
                .planlananTarih(planlanan)
                .sureDk(sure)
                .konum(limit(nullIfBlank(metin(body.get("konum"))), 300))
                .mulakatciKullaniciId(mulakatciId)
                .durum("PLANLANDI")
                .notlar(metin(body.get("notlar")))
                .puan(puan)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> mulakatGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Mulakat bilgileri zorunludur");
        Mulakat mk = mulakatRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Mulakat", id));
        if (body.containsKey("tur")) {
            String tur = normalize(metin(body.get("tur")));
            if (!MULAKAT_TURLERI.contains(tur)) throw new BusinessException("Gecersiz mulakat turu: " + tur);
            mk.setTur(tur);
        }
        if (body.containsKey("planlananTarih")) {
            LocalDateTime planlanan = tarihSaat(body.get("planlananTarih"));
            if (planlanan == null) throw new BusinessException("Planlanan tarih zorunludur");
            mk.setPlanlananTarih(planlanan);
        }
        if (body.containsKey("sureDk")) {
            Integer sure = tamsayi(body.get("sureDk"), "Sure");
            if (sure == null || sure <= 0) throw new BusinessException("Sure sifirdan buyuk olmalidir");
            mk.setSureDk(sure);
        }
        if (body.containsKey("konum")) mk.setKonum(limit(nullIfBlank(metin(body.get("konum"))), 300));
        if (body.containsKey("mulakatciKullaniciId")) {
            Long mulakatciId = sayi(body.get("mulakatciKullaniciId"));
            if (mulakatciId != null) kullaniciBul(sirketId, mulakatciId);
            mk.setMulakatciKullaniciId(mulakatciId);
        }
        if (body.containsKey("notlar")) mk.setNotlar(metin(body.get("notlar")));
        if (body.containsKey("degerlendirme")) mk.setDegerlendirme(metin(body.get("degerlendirme")));
        if (body.containsKey("puan")) {
            Integer puan = tamsayi(body.get("puan"), "Puan");
            if (puan != null && (puan < 1 || puan > 5)) {
                throw new BusinessException("Puan 1-5 arasinda olmalidir");
            }
            mk.setPuan(puan);
        }
        if (body.containsKey("durum")) {
            String durum = normalize(metin(body.get("durum")));
            if (!MULAKAT_DURUMLARI.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
            mk.setDurum(durum);
        }
        mk.setGuncellemeTarihi(LocalDateTime.now());
        mulakatRepo.save(mk);
        Basvuru b = basvuruBul(sirketId, mk.getBasvuruId());
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> mulakatSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Mulakat mk = mulakatRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Mulakat", id));
        Long basvuruId = mk.getBasvuruId();
        mulakatRepo.delete(mk);
        Basvuru b = basvuruBul(sirketId, basvuruId);
        return basvuruDetayMap(b);
    }

    // ---------------------------------------------------------------- teklifler

    @Transactional
    public Map<String, Object> teklifOlustur(Long sirketId, Long kullaniciId, Long basvuruId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        Basvuru b = basvuruBul(sirketId, basvuruId);
        if (teklifRepo.existsByBasvuruIdAndSirketId(b.getId(), sirketId)) {
            throw new BusinessException("Bu basvuru icin teklif zaten mevcut");
        }
        Ilan ilan = ilanRepo.findByIdAndSirketId(b.getIlanId(), sirketId).orElse(null);
        String pozisyon = metin(body.get("pozisyon"));
        if (pozisyon == null || pozisyon.isBlank()) {
            pozisyon = ilan != null ? ilan.getPozisyon() : null;
        }
        BigDecimal maas = ondalik(body.get("maas"));
        if (maas != null && maas.signum() < 0) throw new BusinessException("Maas negatif olamaz");
        String paraBirimi = normalize(metin(body.get("paraBirimi")));
        if (paraBirimi.isBlank()) paraBirimi = "TRY";
        Teklif t = teklifRepo.save(Teklif.builder()
                .sirketId(sirketId)
                .basvuruId(b.getId())
                .pozisyon(limit(nullIfBlank(pozisyon), 150))
                .maas(maas)
                .paraBirimi(limit(paraBirimi, 10))
                .baslangicTarihi(tarih(body.get("baslangicTarihi")))
                .sonGecerlilik(tarih(body.get("sonGecerlilik")))
                .durum("HAZIRLANDI")
                .notlar(metin(body.get("notlar")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(LocalDateTime.now())
                .version(0L)
                .build());
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> teklifGuncelle(Long sirketId, Long kullaniciId, Long teklifId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        Teklif t = teklifRepo.findByIdAndSirketId(teklifId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Teklif", teklifId));
        if (Set.of("KABUL_EDILDI", "REDDEDILDI", "IPTAL").contains(t.getDurum())) {
            throw new BusinessException("Bu durumdaki teklif guncellenemez");
        }
        String pozisyon = metin(body.get("pozisyon"));
        BigDecimal maas = ondalik(body.get("maas"));
        if (maas != null && maas.signum() < 0) throw new BusinessException("Maas negatif olamaz");
        String paraBirimi = normalize(metin(body.get("paraBirimi")));
        if (paraBirimi.isBlank()) paraBirimi = "TRY";
        t.setPozisyon(limit(nullIfBlank(pozisyon), 150));
        t.setMaas(maas);
        t.setParaBirimi(limit(paraBirimi, 10));
        t.setBaslangicTarihi(tarih(body.get("baslangicTarihi")));
        t.setSonGecerlilik(tarih(body.get("sonGecerlilik")));
        t.setNotlar(metin(body.get("notlar")));
        t.setGuncellemeTarihi(LocalDateTime.now());
        teklifRepo.save(t);
        Basvuru b = basvuruBul(sirketId, t.getBasvuruId());
        return basvuruDetayMap(b);
    }

    @Transactional
    public Map<String, Object> teklifDurum(Long sirketId, Long kullaniciId, Long teklifId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!TEKLIF_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        Teklif t = teklifRepo.findByIdAndSirketId(teklifId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Teklif", teklifId));
        Set<String> izinli = TEKLIF_GECISLER.getOrDefault(t.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + t.getDurum() + " -> " + yeniDurum);
        }
        t.setDurum(yeniDurum);
        t.setGuncellemeTarihi(LocalDateTime.now());
        teklifRepo.save(t);
        Basvuru b = basvuruBul(sirketId, t.getBasvuruId());
        return basvuruDetayMap(b);
    }

    // ---------------------------------------------------------------- ise al

    @Transactional
    public Map<String, Object> iseAl(Long sirketId, Long kullaniciId, Long basvuruId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        Basvuru b = basvuruBul(sirketId, basvuruId);
        if ("ISE_ALINDI".equals(b.getDurum())) {
            throw new BusinessException("Basvuru zaten ise alindi");
        }
        if (Set.of("REDDEDILDI", "GERI_CEKILDI").contains(b.getDurum())) {
            throw new BusinessException("Bu durumdaki basvuru ise alinamaz");
        }
        String tc = nullIfBlank(metin(b.getTcKimlik()));
        if (tc != null && personelRepo.existsByTcKimlik(tc)) {
            throw new BusinessException("TC Kimlik zaten kayitli");
        }
        Ilan ilan = ilanRepo.findByIdAndSirketId(b.getIlanId(), sirketId).orElse(null);
        Teklif teklif = teklifRepo.findByBasvuruIdAndSirketId(b.getId(), sirketId).orElse(null);

        LocalDate iseGiris = tarih(body.get("iseGirisTarihi"));
        if (iseGiris == null) iseGiris = LocalDate.now();
        String rol = normalize(metin(body.get("rol")));
        if (rol.isBlank()) rol = "USER";
        String departman = metin(body.get("departman"));
        if (departman == null || departman.isBlank()) {
            departman = ilan != null ? ilan.getDepartman() : null;
        }
        String pozisyon = metin(body.get("pozisyon"));
        if (pozisyon == null || pozisyon.isBlank()) {
            pozisyon = teklif != null && teklif.getPozisyon() != null && !teklif.getPozisyon().isBlank()
                    ? teklif.getPozisyon()
                    : (ilan != null ? ilan.getPozisyon() : null);
        }
        Long kullaniciIdBagli = sayi(body.get("kullaniciId"));
        if (kullaniciIdBagli != null) kullaniciBul(sirketId, kullaniciIdBagli);
        BigDecimal maas = ondalik(body.get("maas"));
        if (maas == null && teklif != null) maas = teklif.getMaas();
        if (maas != null && maas.signum() < 0) throw new BusinessException("Maas negatif olamaz");
        String telefon = metin(body.get("telefon"));
        if (telefon == null || telefon.isBlank()) telefon = b.getTelefon();
        String email = metin(body.get("email"));
        if (email == null || email.isBlank()) email = b.getEmail();
        String adres = metin(body.get("adres"));

        Personel personel = personelRepo.save(Personel.builder()
                .ad(b.getAdayAd())
                .soyad(b.getAdaySoyad())
                .tcKimlik(tc)
                .dogumTarihi(b.getDogumTarihi())
                .iseGirisTarihi(iseGiris)
                .departman(limit(nullIfBlank(departman), 100))
                .pozisyon(limit(nullIfBlank(pozisyon), 100))
                .rol(limit(rol, 20))
                .kullaniciId(kullaniciIdBagli)
                .maas(maas)
                .telefon(limit(nullIfBlank(telefon), 20))
                .email(limit(nullIfBlank(email), 100))
                .adres(adres)
                .aktif(true)
                .sirketId(sirketId)
                .olusturmaTarihi(LocalDateTime.now())
                .build());

        b.setDurum("ISE_ALINDI");
        b.setGuncellemeTarihi(LocalDateTime.now());
        basvuruRepo.save(b);
        if (teklif != null) {
            teklif.setDurum("KABUL_EDILDI");
            teklif.setGuncellemeTarihi(LocalDateTime.now());
            teklifRepo.save(teklif);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("basvuruId", b.getId());
        m.put("personelId", personel.getId());
        m.put("personelAd", personel.getAd() + " " + personel.getSoyad());
        m.put("durum", "ISE_ALINDI");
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

    // ---------------------------------------------------------------- yardimcilar

    private Ilan ilanBul(Long sirketId, Long id) {
        return ilanRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ilan", id));
    }

    private Basvuru basvuruBul(Long sirketId, Long id) {
        return basvuruRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Basvuru", id));
    }

    private static Map<String, Object> ilanMap(Ilan i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("ilanNo", i.getIlanNo());
        m.put("baslik", i.getBaslik());
        m.put("departman", i.getDepartman());
        m.put("pozisyon", i.getPozisyon());
        m.put("aciklama", i.getAciklama());
        m.put("konum", i.getKonum());
        m.put("calismaSekli", i.getCalismaSekli());
        m.put("deneyimSeviyesi", i.getDeneyimSeviyesi());
        m.put("maasAlt", i.getMaasAlt());
        m.put("maasUst", i.getMaasUst());
        m.put("acilisTarihi", i.getAcilisTarihi());
        m.put("kapanisTarihi", i.getKapanisTarihi());
        m.put("durum", i.getDurum());
        m.put("olusturanKullaniciId", i.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", i.getOlusturmaTarihi());
        m.put("guncellemeTarihi", i.getGuncellemeTarihi());
        return m;
    }

    private static String adSoyad(Basvuru b) {
        return b.getAdayAd() + " " + b.getAdaySoyad();
    }

    private static Map<String, Object> basvuruMap(Basvuru b, String ilanBaslik) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("ilanId", b.getIlanId());
        m.put("ilanBaslik", ilanBaslik);
        m.put("adayAd", b.getAdayAd());
        m.put("adaySoyad", b.getAdaySoyad());
        m.put("adSoyad", adSoyad(b));
        m.put("email", b.getEmail());
        m.put("telefon", b.getTelefon());
        m.put("tcKimlik", b.getTcKimlik());
        m.put("dogumTarihi", b.getDogumTarihi());
        m.put("ozgecmis", b.getOzgecmis());
        m.put("kaynak", b.getKaynak());
        m.put("durum", b.getDurum());
        m.put("puan", b.getPuan());
        m.put("notlar", b.getNotlar());
        m.put("olusturanKullaniciId", b.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", b.getOlusturmaTarihi());
        m.put("guncellemeTarihi", b.getGuncellemeTarihi());
        return m;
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

    private static LocalDateTime tarihSaat(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime dt) return dt;
        if (v instanceof OffsetDateTime odt) return odt.toLocalDateTime();
        if (v instanceof LocalDate d) return d.atStartOfDay();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(s.replace(' ', 'T'));
            } catch (Exception ex) {
                try {
                    return OffsetDateTime.parse(s).toLocalDateTime();
                } catch (Exception ex2) {
                    try {
                        return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s).atStartOfDay();
                    } catch (Exception ex3) {
                        throw new BusinessException("Gecersiz tarih degeri: " + s);
                    }
                }
            }
        }
    }
}
