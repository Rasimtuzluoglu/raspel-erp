package com.raspel.erp.service.ozluk;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.ozluk.OzlukBelge;
import com.raspel.erp.entity.ozluk.OzlukDosya;
import com.raspel.erp.entity.ozluk.OzlukGorev;
import com.raspel.erp.entity.ozluk.OzlukOlay;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.ozluk.OzlukBelgeRepository;
import com.raspel.erp.repository.ozluk.OzlukDosyaRepository;
import com.raspel.erp.repository.ozluk.OzlukGorevRepository;
import com.raspel.erp.repository.ozluk.OzlukOlayRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Calisan ozluk dosyasi: dosyalar, belgeler, onboarding/offboarding gorevleri ve ayrilik. */
@Service
@RequiredArgsConstructor
public class OzlukService {

    public static final List<String> BELGE_TURLERI = List.of(
            "KIMLIK", "IKAMETGAH", "DIPLOMA", "SERTIFIKA", "SAGLIK_RAPORU",
            "SOZLESME", "SGK_BILDIRGE", "ISG_BELGESI", "REFERANS", "DIGER");
    public static final List<String> GOREV_TURLERI = List.of("ONBOARDING", "OFFBOARDING", "GENEL");
    public static final List<String> GOREV_DURUMLARI = List.of("BEKLIYOR", "TAMAMLANDI", "IPTAL");

    private static final List<String> VARSAYILAN_ONBOARDING = List.of(
            "Is sozlesmesi imzalandi",
            "Kimlik ve ogrenim belgeleri teslim alindi",
            "SGK ise giris bildirgesi verildi",
            "Is guvenligi egitimi tamamlandi");

    private static final List<String> VARSAYILAN_OFFBOARDING = List.of(
            "Ekipman ve zimmet teslimi",
            "Sistem ve yetki kapatma",
            "Son maas ve izin mutabakati",
            "Cikis gorusmesi");

    private static final Map<String, Set<String>> GOREV_GECISLER = Map.of(
            "BEKLIYOR", Set.of("TAMAMLANDI", "IPTAL"),
            "TAMAMLANDI", Set.of("BEKLIYOR"),
            "IPTAL", Set.of("BEKLIYOR"));

    private final OzlukDosyaRepository dosyaRepo;
    private final OzlukBelgeRepository belgeRepo;
    private final OzlukGorevRepository gorevRepo;
    private final OzlukOlayRepository olayRepo;
    private final PersonelRepository personelRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        LocalDate bugun = LocalDate.now();
        long yaklasan = 0;
        long dolan = 0;
        for (OzlukBelge b : belgeRepo.findBySirketId(sirketId)) {
            LocalDate g = b.getGecerlilikTarihi();
            if (g == null) continue;
            if (g.isBefore(bugun)) {
                dolan++;
            } else {
                int gun = b.getHatirlatmaGun() != null ? b.getHatirlatmaGun() : 30;
                if (!g.isAfter(bugun.plusDays(gun)) && !"SURESI_DOLMUS".equals(b.getDurum())) {
                    yaklasan++;
                }
            }
        }
        LocalDate ayBas = bugun.withDayOfMonth(1);
        LocalDate aySon = bugun.withDayOfMonth(bugun.lengthOfMonth());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dosyaSayisi", dosyaRepo.countBySirketId(sirketId));
        m.put("aktifDosya", dosyaRepo.countBySirketIdAndDurum(sirketId, "AKTIF"));
        m.put("belgeSayisi", belgeRepo.countBySirketId(sirketId));
        m.put("eksikBelge", belgeRepo.countBySirketIdAndDurum(sirketId, "EKSIK"));
        m.put("suresiYaklasan", yaklasan);
        m.put("suresiDolan", dolan);
        m.put("acikGorev", gorevRepo.countBySirketIdAndDurum(sirketId, "BEKLIYOR"));
        m.put("ayrildi", dosyaRepo.countBySirketIdAndDurum(sirketId, "AYRILDI"));
        m.put("buAyAyrilan", dosyaRepo.countBySirketIdAndCikisTarihiBetween(sirketId, ayBas, aySon));
        return m;
    }

    // ---------------------------------------------------------------- dosyalar

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> dosyalar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        String durumNorm = normalize(durum);
        String arama = q == null ? null : q.trim().toLowerCase(Locale.ROOT);
        List<OzlukDosya> tumu = dosyaRepo.findBySirketIdOrderByOlusturmaTarihiDescIdDesc(sirketId);
        Set<Long> personelIdler = new HashSet<>();
        for (OzlukDosya d : tumu) personelIdler.add(d.getPersonelId());
        Map<Long, Personel> personelMap = new HashMap<>();
        if (!personelIdler.isEmpty()) {
            for (Personel p : personelRepo.findAllById(personelIdler)) personelMap.put(p.getId(), p);
        }
        List<OzlukDosya> filtreli = new ArrayList<>();
        for (OzlukDosya d : tumu) {
            if (!durumNorm.isBlank() && !durumNorm.equals(d.getDurum())) continue;
            if (arama != null && !arama.isEmpty()) {
                Personel p = personelMap.get(d.getPersonelId());
                String adSoyad = p != null ? (p.getAd() + " " + p.getSoyad()).toLowerCase(Locale.ROOT) : "";
                String dosyaNo = d.getDosyaNo() != null ? d.getDosyaNo().toLowerCase(Locale.ROOT) : "";
                if (!dosyaNo.contains(arama) && !adSoyad.contains(arama)) continue;
            }
            filtreli.add(d);
        }
        int toplam = filtreli.size();
        int from = Math.min(s * b, toplam);
        int to = Math.min(from + b, toplam);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (OzlukDosya d : filtreli.subList(from, to)) {
            Personel p = personelMap.get(d.getPersonelId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("dosyaNo", d.getDosyaNo());
            m.put("personelId", d.getPersonelId());
            m.put("personelAd", p != null ? p.getAd() + " " + p.getSoyad() : null);
            m.put("departman", p != null ? p.getDepartman() : null);
            m.put("pozisyon", p != null ? p.getPozisyon() : null);
            m.put("iseGirisTarihi", d.getIseGirisTarihi());
            m.put("cikisTarihi", d.getCikisTarihi());
            m.put("durum", d.getDurum());
            m.put("belgeSayisi", belgeRepo.countByDosyaIdAndSirketId(d.getId(), sirketId));
            m.put("eksikBelgeSayisi", belgeRepo.countByDosyaIdAndSirketIdAndDurum(d.getId(), sirketId, "EKSIK"));
            m.put("acikGorevSayisi", gorevRepo.countByDosyaIdAndSirketIdAndDurum(d.getId(), sirketId, "BEKLIYOR"));
            m.put("olusturmaTarihi", d.getOlusturmaTarihi());
            icerik.add(m);
        }
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        return new PageImpl<>(icerik, pageable, toplam);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dosyaDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return dosyaDetayMap(dosyaBul(sirketId, id));
    }

    private Map<String, Object> dosyaDetayMap(OzlukDosya d) {
        Long sirketId = d.getSirketId();
        Personel p = personelRepo.findById(d.getPersonelId()).orElse(null);
        List<OzlukBelge> belgeler = belgeRepo
                .findByDosyaIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(d.getId(), sirketId);
        List<OzlukGorev> gorevler = gorevRepo
                .findByDosyaIdAndSirketIdOrderBySiraAscIdAsc(d.getId(), sirketId);
        List<OzlukOlay> olaylar = olayRepo
                .findByDosyaIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(d.getId(), sirketId);

        Set<Long> kullaniciIdler = new HashSet<>();
        if (d.getOlusturanKullaniciId() != null) kullaniciIdler.add(d.getOlusturanKullaniciId());
        for (OzlukGorev g : gorevler) {
            if (g.getAtananKullaniciId() != null) kullaniciIdler.add(g.getAtananKullaniciId());
        }
        for (OzlukOlay o : olaylar) {
            if (o.getKullaniciId() != null) kullaniciIdler.add(o.getKullaniciId());
        }
        Map<Long, String> kullaniciAdlari = kullaniciAdHaritasi(kullaniciIdler);

        Map<String, Object> dm = new LinkedHashMap<>();
        dm.put("id", d.getId());
        dm.put("dosyaNo", d.getDosyaNo());
        dm.put("personelId", d.getPersonelId());
        dm.put("personelAd", p != null ? p.getAd() + " " + p.getSoyad() : null);
        dm.put("departman", p != null ? p.getDepartman() : null);
        dm.put("pozisyon", p != null ? p.getPozisyon() : null);
        dm.put("durum", d.getDurum());
        dm.put("iseGirisTarihi", d.getIseGirisTarihi());
        dm.put("cikisTarihi", d.getCikisTarihi());
        dm.put("notlar", d.getNotlar());
        dm.put("olusturanKullaniciId", d.getOlusturanKullaniciId());
        dm.put("olusturanAd", d.getOlusturanKullaniciId() != null
                ? kullaniciAdlari.get(d.getOlusturanKullaniciId()) : null);
        dm.put("olusturmaTarihi", d.getOlusturmaTarihi());
        dm.put("guncellemeTarihi", d.getGuncellemeTarihi());

        List<Map<String, Object>> belgeList = new ArrayList<>();
        for (OzlukBelge b : belgeler) {
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("id", b.getId());
            bm.put("tur", b.getTur());
            bm.put("ad", b.getAd());
            bm.put("dosyaAdi", b.getDosyaAdi());
            bm.put("belgeId", b.getBelgeId());
            bm.put("gecerlilikTarihi", b.getGecerlilikTarihi());
            bm.put("hatirlatmaGun", b.getHatirlatmaGun());
            bm.put("durum", b.getDurum());
            bm.put("aciklama", b.getAciklama());
            bm.put("olusturmaTarihi", b.getOlusturmaTarihi());
            belgeList.add(bm);
        }
        List<Map<String, Object>> gorevList = new ArrayList<>();
        for (OzlukGorev g : gorevler) {
            Map<String, Object> gm = new LinkedHashMap<>();
            gm.put("id", g.getId());
            gm.put("baslik", g.getBaslik());
            gm.put("aciklama", g.getAciklama());
            gm.put("tur", g.getTur());
            gm.put("sira", g.getSira());
            gm.put("zorunlu", g.getZorunlu());
            gm.put("durum", g.getDurum());
            gm.put("atananKullaniciId", g.getAtananKullaniciId());
            gm.put("atananAd", g.getAtananKullaniciId() != null
                    ? kullaniciAdlari.get(g.getAtananKullaniciId()) : null);
            gm.put("sonTarih", g.getSonTarih());
            gm.put("tamamlanmaTarihi", g.getTamamlanmaTarihi());
            gorevList.add(gm);
        }
        List<Map<String, Object>> olayList = new ArrayList<>();
        for (OzlukOlay o : olaylar) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.getId());
            om.put("tur", o.getTur());
            om.put("aciklama", o.getAciklama());
            om.put("kullaniciId", o.getKullaniciId());
            om.put("kullaniciAd", o.getKullaniciId() != null ? kullaniciAdlari.get(o.getKullaniciId()) : null);
            om.put("olusturmaTarihi", o.getOlusturmaTarihi());
            olayList.add(om);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("dosya", dm);
        sonuc.put("belgeler", belgeList);
        sonuc.put("gorevler", gorevList);
        sonuc.put("olaylar", olayList);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> dosyaOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Ozluk dosyasi bilgileri zorunludur");
        Long personelId = sayi(body.get("personelId"));
        if (personelId == null) throw new BusinessException("Personel secilmelidir");
        Personel personel = personelRepo.findById(personelId)
                .orElseThrow(() -> new ResourceNotFoundException("Personel", personelId));
        if (!Objects.equals(personel.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Personel", personelId);
        }
        if (dosyaRepo.existsByPersonelIdAndSirketId(personelId, sirketId)) {
            throw new BusinessException("Bu personel icin ozluk dosyasi mevcut");
        }
        LocalDate iseGiris = tarih(body.get("iseGirisTarihi"));
        if (iseGiris == null) iseGiris = personel.getIseGirisTarihi();
        if (iseGiris == null) iseGiris = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        OzlukDosya dosya = dosyaRepo.save(OzlukDosya.builder()
                .sirketId(sirketId)
                .personelId(personelId)
                .dosyaNo(seriNoServisi.ozlukDosyaNoUret(sirketId))
                .durum("AKTIF")
                .iseGirisTarihi(iseGiris)
                .notlar(metin(body.get("notlar")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        int sira = 0;
        for (String baslik : VARSAYILAN_ONBOARDING) {
            gorevRepo.save(OzlukGorev.builder()
                    .sirketId(sirketId)
                    .dosyaId(dosya.getId())
                    .personelId(personelId)
                    .baslik(baslik)
                    .tur("ONBOARDING")
                    .sira(sira++)
                    .zorunlu(true)
                    .durum("BEKLIYOR")
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .version(0L)
                    .build());
        }
        olayRepo.save(OzlukOlay.builder()
                .sirketId(sirketId)
                .dosyaId(dosya.getId())
                .personelId(personelId)
                .tur("DOSYA_ACILDI")
                .aciklama("Ozluk dosyasi olusturuldu")
                .kullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .build());
        return dosyaDetayMap(dosya);
    }

    @Transactional
    public Map<String, Object> dosyaGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        OzlukDosya dosya = dosyaBul(sirketId, id);
        if (body.containsKey("iseGirisTarihi")) dosya.setIseGirisTarihi(tarih(body.get("iseGirisTarihi")));
        if (body.containsKey("cikisTarihi")) dosya.setCikisTarihi(tarih(body.get("cikisTarihi")));
        if (body.containsKey("notlar")) dosya.setNotlar(metin(body.get("notlar")));
        dosya.setGuncellemeTarihi(LocalDateTime.now());
        dosyaRepo.save(dosya);
        return dosyaDetayMap(dosya);
    }

    // ---------------------------------------------------------------- belgeler

    @Transactional
    public Map<String, Object> belgeEkle(Long sirketId, Long kullaniciId, Long dosyaId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Belge bilgileri zorunludur");
        OzlukDosya dosya = dosyaBul(sirketId, dosyaId);
        String tur = normalize(metin(body.get("tur")));
        if (!BELGE_TURLERI.contains(tur)) throw new BusinessException("Gecersiz belge turu: " + tur);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Belge adi zorunludur");
        Integer hatirlatma = tamsayi(body.get("hatirlatmaGun"), "Hatirlatma gunu");
        if (hatirlatma == null) hatirlatma = 30;
        if (hatirlatma < 0) throw new BusinessException("Hatirlatma gunu negatif olamaz");
        LocalDate gecerlilik = tarih(body.get("gecerlilikTarihi"));
        String durum = belgeDurumu(normalize(metin(body.get("durum"))), gecerlilik, hatirlatma, true);
        LocalDateTime now = LocalDateTime.now();
        belgeRepo.save(OzlukBelge.builder()
                .sirketId(sirketId)
                .dosyaId(dosya.getId())
                .personelId(dosya.getPersonelId())
                .tur(tur)
                .ad(limit(ad, 250))
                .dosyaAdi(limit(nullIfBlank(metin(body.get("dosyaAdi"))), 300))
                .belgeId(sayi(body.get("belgeId")))
                .gecerlilikTarihi(gecerlilik)
                .hatirlatmaGun(hatirlatma)
                .durum(durum)
                .aciklama(metin(body.get("aciklama")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        olayEkle(sirketId, dosya, "BELGE_EKLENDI", "Belge eklendi: " + limit(ad, 250), kullaniciId, now);
        return dosyaDetayMap(dosya);
    }

    private static String belgeDurumu(String girilen, LocalDate gecerlilik, int hatirlatma, boolean yeni) {
        if ("EKSIK".equals(girilen)) return "EKSIK";
        if (!yeni && "GECERLI".equals(girilen)) return "GECERLI";
        if (gecerlilik == null) return "GECERLI";
        LocalDate bugun = LocalDate.now();
        if (gecerlilik.isBefore(bugun)) return "SURESI_DOLMUS";
        if (!gecerlilik.isAfter(bugun.plusDays(hatirlatma))) return "YAKINDA_SURESI_DOLACAK";
        return "GECERLI";
    }

    @Transactional
    public Map<String, Object> belgeGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        OzlukBelge belge = belgeBul(sirketId, id);
        String tur = normalize(metin(body.get("tur")));
        if (!BELGE_TURLERI.contains(tur)) throw new BusinessException("Gecersiz belge turu: " + tur);
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Belge adi zorunludur");
        Integer hatirlatma = tamsayi(body.get("hatirlatmaGun"), "Hatirlatma gunu");
        if (hatirlatma == null) hatirlatma = 30;
        if (hatirlatma < 0) throw new BusinessException("Hatirlatma gunu negatif olamaz");
        LocalDate gecerlilik = tarih(body.get("gecerlilikTarihi"));
        String durum = belgeDurumu(normalize(metin(body.get("durum"))), gecerlilik, hatirlatma, false);
        belge.setTur(tur);
        belge.setAd(limit(ad, 250));
        belge.setDosyaAdi(limit(nullIfBlank(metin(body.get("dosyaAdi"))), 300));
        belge.setBelgeId(sayi(body.get("belgeId")));
        belge.setGecerlilikTarihi(gecerlilik);
        belge.setHatirlatmaGun(hatirlatma);
        belge.setDurum(durum);
        belge.setAciklama(metin(body.get("aciklama")));
        belge.setGuncellemeTarihi(LocalDateTime.now());
        belgeRepo.save(belge);
        return dosyaDetayMap(dosyaBul(sirketId, belge.getDosyaId()));
    }

    @Transactional
    public Map<String, Object> belgeSil(Long sirketId, Long kullaniciId, Long id) {
        sirketZorunlu(sirketId);
        OzlukBelge belge = belgeBul(sirketId, id);
        Long dosyaId = belge.getDosyaId();
        String ad = belge.getAd();
        Long personelId = belge.getPersonelId();
        belgeRepo.delete(belge);
        olayEkle(sirketId, dosyaId, personelId, "BELGE_SILINDI", "Belge silindi: " + ad, kullaniciId,
                LocalDateTime.now());
        return dosyaDetayMap(dosyaBul(sirketId, dosyaId));
    }

    // ---------------------------------------------------------------- gorevler

    @Transactional
    public Map<String, Object> gorevEkle(Long sirketId, Long kullaniciId, Long dosyaId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Gorev bilgileri zorunludur");
        OzlukDosya dosya = dosyaBul(sirketId, dosyaId);
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Gorev basligi zorunludur");
        String tur = normalize(metin(body.get("tur")));
        if (tur.isBlank()) tur = "ONBOARDING";
        if (!GOREV_TURLERI.contains(tur)) throw new BusinessException("Gecersiz gorev turu: " + tur);
        Integer sira = tamsayi(body.get("sira"), "Sira");
        if (sira == null) sira = 0;
        boolean zorunlu = bool(body.get("zorunlu"));
        Long atananId = sayi(body.get("atananKullaniciId"));
        if (atananId != null) kullaniciBul(sirketId, atananId);
        LocalDateTime now = LocalDateTime.now();
        gorevRepo.save(OzlukGorev.builder()
                .sirketId(sirketId)
                .dosyaId(dosya.getId())
                .personelId(dosya.getPersonelId())
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .tur(tur)
                .sira(sira)
                .zorunlu(zorunlu)
                .durum("BEKLIYOR")
                .atananKullaniciId(atananId)
                .sonTarih(tarih(body.get("sonTarih")))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build());
        return dosyaDetayMap(dosya);
    }

    @Transactional
    public Map<String, Object> gorevDurum(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String yeniDurum = normalize(metin(body.get("durum")));
        if (!GOREV_DURUMLARI.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
        OzlukGorev gorev = gorevRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Gorev", id));
        Set<String> izinli = GOREV_GECISLER.getOrDefault(gorev.getDurum(), Set.of());
        if (!izinli.contains(yeniDurum)) {
            throw new BusinessException("Gecersiz durum gecisi: " + gorev.getDurum() + " -> " + yeniDurum);
        }
        LocalDateTime now = LocalDateTime.now();
        gorev.setDurum(yeniDurum);
        if ("TAMAMLANDI".equals(yeniDurum)) {
            gorev.setTamamlanmaTarihi(now);
            olayEkle(sirketId, gorev.getDosyaId(), gorev.getPersonelId(), "GOREV_TAMAMLANDI",
                    "Gorev tamamlandi: " + gorev.getBaslik(), kullaniciId, now);
        } else {
            gorev.setTamamlanmaTarihi(null);
        }
        gorev.setGuncellemeTarihi(now);
        gorevRepo.save(gorev);
        return dosyaDetayMap(dosyaBul(sirketId, gorev.getDosyaId()));
    }

    @Transactional
    public Map<String, Object> gorevSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        OzlukGorev gorev = gorevRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Gorev", id));
        Long dosyaId = gorev.getDosyaId();
        gorevRepo.delete(gorev);
        return dosyaDetayMap(dosyaBul(sirketId, dosyaId));
    }

    // ---------------------------------------------------------------- ayrilik

    @Transactional
    public Map<String, Object> ayrilik(Long sirketId, Long kullaniciId, Long dosyaId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) body = Map.of();
        OzlukDosya dosya = dosyaBul(sirketId, dosyaId);
        if ("AYRILDI".equals(dosya.getDurum())) {
            throw new BusinessException("Dosya zaten ayrildi");
        }
        LocalDate cikis = tarih(body.get("cikisTarihi"));
        if (cikis == null) cikis = LocalDate.now();
        String aciklama = metin(body.get("aciklama"));
        LocalDateTime now = LocalDateTime.now();
        dosya.setDurum("AYRILDI");
        dosya.setCikisTarihi(cikis);
        dosya.setGuncellemeTarihi(now);
        dosyaRepo.save(dosya);

        Personel personel = personelRepo.findById(dosya.getPersonelId()).orElse(null);
        if (personel != null) {
            personel.setAktif(false);
            personel.setCikisTarihi(cikis);
            personelRepo.save(personel);
        }
        int sira = 0;
        for (String baslik : VARSAYILAN_OFFBOARDING) {
            gorevRepo.save(OzlukGorev.builder()
                    .sirketId(sirketId)
                    .dosyaId(dosya.getId())
                    .personelId(dosya.getPersonelId())
                    .baslik(baslik)
                    .tur("OFFBOARDING")
                    .sira(sira++)
                    .zorunlu(false)
                    .durum("BEKLIYOR")
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .version(0L)
                    .build());
        }
        String olayAciklama = "Ayrilik islemi yapildi";
        if (aciklama != null && !aciklama.isBlank()) olayAciklama += ": " + aciklama;
        olayEkle(sirketId, dosya, "AYRILDI", limit(olayAciklama, 500), kullaniciId, now);
        return dosyaDetayMap(dosya);
    }

    // ---------------------------------------------------------------- hatirlatmalar

    @Transactional(readOnly = true)
    public Map<String, Object> hatirlatmalar(Long sirketId) {
        sirketZorunlu(sirketId);
        LocalDate bugun = LocalDate.now();
        List<OzlukBelge> belgeler = belgeRepo.findBySirketId(sirketId);
        Set<Long> personelIdler = new HashSet<>();
        for (OzlukBelge b : belgeler) personelIdler.add(b.getPersonelId());
        Map<Long, String> personelAdlari = new HashMap<>();
        if (!personelIdler.isEmpty()) {
            for (Personel p : personelRepo.findAllById(personelIdler)) {
                personelAdlari.put(p.getId(), p.getAd() + " " + p.getSoyad());
            }
        }
        List<Map<String, Object>> yaklasan = new ArrayList<>();
        List<Map<String, Object>> dolan = new ArrayList<>();
        List<OzlukBelge> gecerliligiOlanlar = new ArrayList<>();
        for (OzlukBelge b : belgeler) {
            if (b.getGecerlilikTarihi() != null) gecerliligiOlanlar.add(b);
        }
        gecerliligiOlanlar.sort(Comparator
                .comparing(OzlukBelge::getGecerlilikTarihi)
                .thenComparing(OzlukBelge::getId));
        for (OzlukBelge b : gecerliligiOlanlar) {
            LocalDate g = b.getGecerlilikTarihi();
            int gun = b.getHatirlatmaGun() != null ? b.getHatirlatmaGun() : 30;
            boolean gecti = g.isBefore(bugun);
            boolean yakinda = !gecti && !g.isAfter(bugun.plusDays(gun));
            if (!gecti && !yakinda) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("belgeId", b.getId());
            m.put("dosyaId", b.getDosyaId());
            m.put("personelId", b.getPersonelId());
            m.put("personelAd", personelAdlari.get(b.getPersonelId()));
            m.put("tur", b.getTur());
            m.put("ad", b.getAd());
            m.put("gecerlilikTarihi", g);
            m.put("kalanGun", (int) ChronoUnit.DAYS.between(bugun, g));
            m.put("durum", b.getDurum());
            if (gecti) {
                if (dolan.size() < 100) dolan.add(m);
            } else {
                if (yaklasan.size() < 100) yaklasan.add(m);
            }
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("yaklasan", yaklasan);
        sonuc.put("dolan", dolan);
        return sonuc;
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

    private OzlukDosya dosyaBul(Long sirketId, Long id) {
        return dosyaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ozluk dosyasi", id));
    }

    private OzlukBelge belgeBul(Long sirketId, Long id) {
        return belgeRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Belge", id));
    }

    private void olayEkle(Long sirketId, OzlukDosya dosya, String tur, String aciklama,
                          Long kullaniciId, LocalDateTime now) {
        olayEkle(sirketId, dosya.getId(), dosya.getPersonelId(), tur, aciklama, kullaniciId, now);
    }

    private void olayEkle(Long sirketId, Long dosyaId, Long personelId, String tur, String aciklama,
                          Long kullaniciId, LocalDateTime now) {
        olayRepo.save(OzlukOlay.builder()
                .sirketId(sirketId)
                .dosyaId(dosyaId)
                .personelId(personelId)
                .tur(tur)
                .aciklama(limit(aciklama, 500))
                .kullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .build());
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

    private static Integer tamsayi(Object v, String alan) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new java.math.BigDecimal(s).intValueExact();
        } catch (Exception e) {
            throw new BusinessException("Gecersiz " + alan + " degeri: " + s);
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
