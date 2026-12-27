package com.raspel.erp.service.destek;

import com.raspel.erp.entity.destek.HazirYanit;
import com.raspel.erp.entity.destek.Mesaj;
import com.raspel.erp.entity.destek.SlaPolitika;
import com.raspel.erp.entity.destek.Talep;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.destek.HazirYanitRepository;
import com.raspel.erp.repository.destek.MesajRepository;
import com.raspel.erp.repository.destek.TalepRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.BildirimService;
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

import java.time.LocalDateTime;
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
import java.util.UUID;

/** Yardim Masasi talep yasam dongusu, mesajlasma, sla ve public portal. */
@Service
@RequiredArgsConstructor
@Slf4j
public class DestekTalepService {

    public static final List<String> DURUMLAR = List.of("YENI", "ACIK", "BEKLEMEDE", "COZULDU", "KAPALI");
    public static final List<String> KAPALI_DURUMLAR = List.of("COZULDU", "KAPALI");

    private final TalepRepository talepRepo;
    private final MesajRepository mesajRepo;
    private final HazirYanitRepository hazirYanitRepo;
    private final KullaniciRepository kullaniciRepo;
    private final DestekSlaService slaService;
    private final BildirimService bildirimService;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- sorgular

    @Transactional
    public Map<String, Object> ozet(Long sirketId, Long kullaniciId) {
        LocalDateTime now = LocalDateTime.now();
        long yeni = count(sirketId, (r, q, cb) -> cb.equal(r.get("durum"), "YENI"));
        long acikDurum = count(sirketId, (r, q, cb) -> r.get("durum").in(DestekSlaService.ACIK_DURUMLAR));
        long beklemede = count(sirketId, (r, q, cb) -> cb.equal(r.get("durum"), "BEKLEMEDE"));
        long cozuldu = count(sirketId, (r, q, cb) -> cb.equal(r.get("durum"), "COZULDU"));
        long kapali = count(sirketId, (r, q, cb) -> cb.equal(r.get("durum"), "KAPALI"));
        long gecikmis = count(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(DestekSlaService.ACIK_DURUMLAR),
                gecikmeKosulu(r, cb, now)));
        long banaAtanan = kullaniciId == null ? 0L : count(sirketId, (r, q, cb) -> cb.and(
                r.get("durum").in(DestekSlaService.ACIK_DURUMLAR),
                cb.equal(r.get("atananKullaniciId"), kullaniciId)));
        long toplam = count(sirketId, (r, q, cb) -> cb.conjunction());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("acik", acikDurum);
        m.put("yeni", yeni);
        m.put("beklemede", beklemede);
        m.put("cozuldu", cozuldu);
        m.put("kapali", kapali);
        m.put("gecikmis", gecikmis);
        m.put("banaAtanan", banaAtanan);
        m.put("toplam", toplam);
        return m;
    }

    @Transactional
    public Page<Map<String, Object>> talepler(Long sirketId, String durum, String oncelik, String q,
                                              Long atananId, Boolean gecikmis, int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("sonMesajTarihi"),
                Sort.Order.desc("olusturmaTarihi"),
                Sort.Order.desc("id")));
        LocalDateTime now = LocalDateTime.now();
        String durumNorm = DestekSlaService.normalize(durum);
        String oncelikNorm = DestekSlaService.normalize(oncelik);
        String desen = desen(q);

        Specification<Talep> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (!oncelikNorm.isBlank()) kosullar.add(cb.equal(root.get("oncelik"), oncelikNorm));
            if (atananId != null) kosullar.add(cb.equal(root.get("atananKullaniciId"), atananId));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("konu")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("talepNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("kisiAd")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("kisiEposta")), desen, '\\')));
            }
            if (Boolean.TRUE.equals(gecikmis)) {
                kosullar.add(root.get("durum").in(DestekSlaService.ACIK_DURUMLAR));
                kosullar.add(gecikmeKosulu(root, cb, now));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Talep> sonuc = talepRepo.findAll(spec, pageable);
        Map<Long, String> adlar = adHaritasi(sonuc.getContent());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Talep t : sonuc.getContent()) icerik.add(ozetMap(t, adlar, now));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> detay(Long sirketId, Long id) {
        Talep talep = talepBul(sirketId, id);
        List<Map<String, Object>> mesajlar = new ArrayList<>();
        for (Mesaj m : mesajRepo.findByTalepIdOrderByOlusturmaTarihiAscIdAsc(talep.getId())) {
            mesajlar.add(mesajMap(m));
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("talep", detayMap(talep, adHaritasi(List.of(talep))));
        sonuc.put("mesajlar", mesajlar);
        return sonuc;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> kullanicilar(Long sirketId) {
        List<Kullanici> kullanicilar = kullaniciRepo.findBySirketId(sirketId);
        List<Kullanici> aktifler = new ArrayList<>();
        for (Kullanici k : kullanicilar) {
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

    // ---------------------------------------------------------------- olusturma / guncelleme

    @Transactional
    public Map<String, Object> olustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Talep bilgileri zorunludur");
        String konu = metin(body.get("konu"));
        if (konu == null || konu.isBlank()) throw new BusinessException("Talep konusu zorunludur");
        String aciklama = metin(body.get("aciklama"));
        String oncelik = DestekSlaService.normalize(metin(body.get("oncelik")));
        if (oncelik.isBlank()) oncelik = "NORMAL";
        if (!DestekSlaService.ONCELIKLER.contains(oncelik)) {
            throw new BusinessException("Gecersiz oncelik: " + oncelik);
        }
        String kategori = nullIfBlank(metin(body.get("kategori")));
        String kanal = DestekSlaService.normalize(metin(body.get("kanal")));
        if (kanal.isBlank()) kanal = "WEB";
        String kisiAd = nullIfBlank(metin(body.get("kisiAd")));
        String kisiEposta = nullIfBlank(metin(body.get("kisiEposta")));
        String kisiTelefon = nullIfBlank(metin(body.get("kisiTelefon")));
        String ekip = nullIfBlank(metin(body.get("ekip")));
        String etiketler = etiketDegeri(body.get("etiketler"));
        Long cariId = sayi(body.get("cariId"));
        Long atananId = sayi(body.get("atananKullaniciId"));
        Kullanici atanan = null;
        if (atananId != null) {
            atanan = kullaniciBul(sirketId, atananId);
        }

        LocalDateTime now = LocalDateTime.now();
        SlaPolitika politika = slaService.politikaBul(sirketId, oncelik);

        Talep talep = Talep.builder()
                .sirketId(sirketId)
                .talepNo(seriNoServisi.destekTalepNoUret(sirketId))
                .konu(limit(konu, 300))
                .aciklama(aciklama)
                .durum("YENI")
                .oncelik(oncelik)
                .kategori(limit(kategori, 60))
                .etiketler(etiketler)
                .kanal(limit(kanal, 30))
                .cariId(cariId)
                .kisiAd(limit(kisiAd, 200))
                .kisiEposta(limit(kisiEposta, 255))
                .kisiTelefon(limit(kisiTelefon, 50))
                .atananKullaniciId(atanan != null ? atanan.getId() : null)
                .ekip(limit(ekip, 100))
                .portalToken(UUID.randomUUID().toString())
                .ilkYanitGecikmeBildirildi(false)
                .cozumGecikmeBildirildi(false)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .guncellemeTarihi(now)
                .sonMesajTarihi(now)
                .build();
        slaService.hedefleriUygula(talep, politika, now);
        talep = talepRepo.save(talep);
        if (atanan != null) {
            atamaBildirimi(sirketId, atanan, talep);
        }
        return detay(sirketId, talep.getId());
    }

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Talep bilgileri zorunludur");
        Talep talep = talepBul(sirketId, id);
        LocalDateTime now = LocalDateTime.now();
        boolean degisti = false;
        String eskiDurum = talep.getDurum();

        if (body.containsKey("durum")) {
            String yeniDurum = DestekSlaService.normalize(metin(body.get("durum")));
            if (!DURUMLAR.contains(yeniDurum)) throw new BusinessException("Gecersiz durum: " + yeniDurum);
            boolean eskiKapali = KAPALI_DURUMLAR.contains(eskiDurum);
            boolean yeniKapali = KAPALI_DURUMLAR.contains(yeniDurum);
            if (yeniKapali && talep.getCozulmeTarihi() == null) talep.setCozulmeTarihi(now);
            if (eskiKapali && !yeniKapali) talep.setCozulmeTarihi(null);
            talep.setDurum(yeniDurum);
            degisti = true;
        }
        if (body.containsKey("oncelik")) {
            String yeniOncelik = DestekSlaService.normalize(metin(body.get("oncelik")));
            if (!DestekSlaService.ONCELIKLER.contains(yeniOncelik)) {
                throw new BusinessException("Gecersiz oncelik: " + yeniOncelik);
            }
            if (!Objects.equals(yeniOncelik, talep.getOncelik())) {
                talep.setOncelik(yeniOncelik);
                SlaPolitika politika = slaService.politikaBul(sirketId, yeniOncelik);
                slaService.hedefleriUygula(talep, politika, now);
                degisti = true;
            }
        }
        if (body.containsKey("kategori")) {
            talep.setKategori(limit(nullIfBlank(metin(body.get("kategori"))), 60));
            degisti = true;
        }
        if (body.containsKey("ekip")) {
            talep.setEkip(limit(nullIfBlank(metin(body.get("ekip"))), 100));
            degisti = true;
        }
        if (body.containsKey("etiketler")) {
            talep.setEtiketler(etiketDegeri(body.get("etiketler")));
            degisti = true;
        }
        if (body.containsKey("atananKullaniciId")) {
            Long eskiAtanan = talep.getAtananKullaniciId();
            Long yeniAtananId = sayi(body.get("atananKullaniciId"));
            Kullanici yeniAtanan = yeniAtananId != null ? kullaniciBul(sirketId, yeniAtananId) : null;
            talep.setAtananKullaniciId(yeniAtanan != null ? yeniAtanan.getId() : null);
            degisti = true;
            if (yeniAtanan != null && !Objects.equals(eskiAtanan, yeniAtanan.getId())) {
                atamaBildirimi(sirketId, yeniAtanan, talep);
            }
        }
        talep.setGuncellemeTarihi(now);
        talepRepo.save(talep);
        return detay(sirketId, talep.getId());
    }

    @Transactional
    public Map<String, Object> mesajEkle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Mesaj bilgileri zorunludur");
        String icerik = metin(body.get("icerik"));
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Mesaj icerigi zorunludur");
        String yon = DestekSlaService.normalize(metin(body.get("yon")));
        if (!"AJAN".equals(yon) && !"IC_NOT".equals(yon)) {
            throw new BusinessException("Gecersiz mesaj yonu: " + (yon.isBlank() ? "bos" : yon));
        }
        Talep talep = talepBul(sirketId, id);
        Kullanici kullanici = kullaniciId != null ? kullaniciRepo.findById(kullaniciId).orElse(null) : null;
        LocalDateTime now = LocalDateTime.now();
        mesajRepo.save(Mesaj.builder()
                .talepId(talep.getId())
                .sirketId(sirketId)
                .yon(yon)
                .icerik(icerik)
                .kullaniciId(kullaniciId)
                .gonderenAd(kullanici != null ? kullaniciAd(kullanici) : null)
                .olusturmaTarihi(now)
                .build());
        if ("AJAN".equals(yon)) {
            if (talep.getIlkYanitTarihi() == null) talep.setIlkYanitTarihi(now);
            if ("YENI".equals(talep.getDurum()) || "ACIK".equals(talep.getDurum())) {
                talep.setDurum("BEKLEMEDE");
            }
        }
        talep.setSonMesajTarihi(now);
        talep.setGuncellemeTarihi(now);
        talepRepo.save(talep);
        return detay(sirketId, talep.getId());
    }

    // ---------------------------------------------------------------- public portal

    @Transactional
    public Map<String, Object> publicTalep(String token) {
        Talep talep = tokenluTalep(token);
        List<Map<String, Object>> mesajlar = new ArrayList<>();
        for (Mesaj m : mesajRepo.findByTalepIdAndYonInOrderByOlusturmaTarihiAscIdAsc(
                talep.getId(), List.of("MUSTERI", "AJAN"))) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", m.getId());
            mm.put("yon", m.getYon());
            mm.put("icerik", m.getIcerik());
            mm.put("olusturmaTarihi", m.getOlusturmaTarihi());
            mesajlar.add(mm);
        }
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("talepNo", talep.getTalepNo());
        t.put("konu", talep.getKonu());
        t.put("durum", talep.getDurum());
        t.put("oncelik", talep.getOncelik());
        t.put("olusturmaTarihi", talep.getOlusturmaTarihi());
        t.put("sonMesajTarihi", talep.getSonMesajTarihi());
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("talep", t);
        sonuc.put("mesajlar", mesajlar);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> publicMesaj(String token, Map<String, Object> body) {
        Talep talep = tokenluTalep(token);
        if (body == null) throw new BusinessException("Mesaj bilgileri zorunludur");
        String icerik = metin(body.get("icerik"));
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Mesaj icerigi zorunludur");
        LocalDateTime now = LocalDateTime.now();
        mesajRepo.save(Mesaj.builder()
                .talepId(talep.getId())
                .sirketId(talep.getSirketId())
                .yon("MUSTERI")
                .icerik(icerik)
                .kullaniciId(null)
                .gonderenAd(talep.getKisiAd() != null && !talep.getKisiAd().isBlank()
                        ? talep.getKisiAd() : "Musteri")
                .olusturmaTarihi(now)
                .build());
        talep.setDurum("ACIK");
        talep.setCozulmeTarihi(null);
        talep.setSonMesajTarihi(now);
        talep.setGuncellemeTarihi(now);
        talepRepo.save(talep);

        String baslik = "Destek talebine yeni musteri mesaji: " + talep.getTalepNo();
        String mesaj = icerik.length() > 500 ? icerik.substring(0, 500) : icerik;
        Kullanici atanan = null;
        if (talep.getAtananKullaniciId() != null) {
            atanan = kullaniciRepo.findById(talep.getAtananKullaniciId()).orElse(null);
            if (atanan != null && atanan.getSirketId() != null
                    && !Objects.equals(atanan.getSirketId(), talep.getSirketId())) {
                atanan = null;
            }
        }
        if (atanan != null) {
            bildirimService.bildirimGonder(talep.getSirketId(), "DESTEK", baslik, mesaj,
                    atanan.getUsername(), atanan.getId());
        } else {
            bildirimService.bildirimGonder(talep.getSirketId(), "DESTEK", baslik, mesaj);
        }
        return publicTalep(token);
    }

    // ---------------------------------------------------------------- hazir yanitlar

    @Transactional(readOnly = true)
    public List<Map<String, Object>> hazirYanitlar(Long sirketId) {
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (HazirYanit h : hazirYanitRepo.findBySirketIdOrderByIdAsc(sirketId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId());
            m.put("baslik", h.getBaslik());
            m.put("icerik", h.getIcerik());
            m.put("kategori", h.getKategori());
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional
    public Map<String, Object> hazirYanitEkle(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Hazir yanit bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Hazir yanit basligi zorunludur");
        String icerik = metin(body.get("icerik"));
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Hazir yanit icerigi zorunludur");
        String kategori = nullIfBlank(metin(body.get("kategori")));
        HazirYanit h = hazirYanitRepo.save(HazirYanit.builder()
                .sirketId(sirketId)
                .baslik(limit(baslik, 200))
                .icerik(icerik)
                .kategori(limit(kategori, 60))
                .olusturmaTarihi(LocalDateTime.now())
                .build());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", h.getId());
        m.put("baslik", h.getBaslik());
        m.put("icerik", h.getIcerik());
        m.put("kategori", h.getKategori());
        return m;
    }

    @Transactional
    public void hazirYanitSil(Long sirketId, Long id) {
        HazirYanit h = hazirYanitRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Hazir yanit", id));
        hazirYanitRepo.delete(h);
    }

    // ---------------------------------------------------------------- yardimcilar

    private Talep talepBul(Long sirketId, Long id) {
        return talepRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Destek talebi", id));
    }

    private Talep tokenluTalep(String token) {
        if (token == null || token.isBlank()) {
            throw new ResourceNotFoundException("Destek talebi bulunamadi");
        }
        return talepRepo.findByPortalToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Destek talebi bulunamadi"));
    }

    private Kullanici kullaniciBul(Long sirketId, Long kullaniciId) {
        Kullanici k = kullaniciRepo.findById(kullaniciId)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanici", kullaniciId));
        if (k.getSirketId() != null && !Objects.equals(k.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Kullanici", kullaniciId);
        }
        return k;
    }

    private void atamaBildirimi(Long sirketId, Kullanici kullanici, Talep talep) {
        String baslik = "Size yeni bir destek talebi atandi: " + talep.getTalepNo();
        String mesaj = talep.getKonu() + " | Oncelik: " + talep.getOncelik();
        bildirimService.bildirimGonder(sirketId, "DESTEK", baslik, mesaj,
                kullanici.getUsername(), kullanici.getId());
    }

    private Map<String, Object> detayMap(Talep t, Map<Long, String> adlar) {
        Map<String, Object> m = ozetMap(t, adlar, LocalDateTime.now());
        m.put("aciklama", t.getAciklama());
        m.put("cariId", t.getCariId());
        m.put("slaPolitikaId", t.getSlaPolitikaId());
        m.put("portalToken", t.getPortalToken());
        m.put("olusturanKullaniciId", t.getOlusturanKullaniciId());
        m.put("guncellemeTarihi", t.getGuncellemeTarihi());
        return m;
    }

    private Map<String, Object> ozetMap(Talep t, Map<Long, String> adlar, LocalDateTime now) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("talepNo", t.getTalepNo());
        m.put("konu", t.getKonu());
        m.put("durum", t.getDurum());
        m.put("oncelik", t.getOncelik());
        m.put("kategori", t.getKategori());
        m.put("kanal", t.getKanal());
        m.put("kisiAd", t.getKisiAd());
        m.put("kisiEposta", t.getKisiEposta());
        m.put("kisiTelefon", t.getKisiTelefon());
        m.put("atananKullaniciId", t.getAtananKullaniciId());
        m.put("atananAd", t.getAtananKullaniciId() != null ? adlar.get(t.getAtananKullaniciId()) : null);
        m.put("ekip", t.getEkip());
        m.put("etiketler", t.getEtiketler());
        m.put("sonMesajTarihi", t.getSonMesajTarihi());
        m.put("olusturmaTarihi", t.getOlusturmaTarihi());
        m.put("ilkYanitHedef", t.getIlkYanitHedef());
        m.put("cozumHedef", t.getCozumHedef());
        m.put("ilkYanitGecikti", ilkYanitGecikti(t, now));
        m.put("cozumGecikti", cozumGecikti(t, now));
        m.put("ilkYanitTarihi", t.getIlkYanitTarihi());
        m.put("cozulmeTarihi", t.getCozulmeTarihi());
        m.put("memnuniyetPuani", t.getMemnuniyetPuani());
        return m;
    }

    private Map<String, Object> mesajMap(Mesaj m) {
        Map<String, Object> mm = new LinkedHashMap<>();
        mm.put("id", m.getId());
        mm.put("yon", m.getYon());
        mm.put("icerik", m.getIcerik());
        mm.put("kullaniciId", m.getKullaniciId());
        mm.put("gonderenAd", m.getGonderenAd());
        mm.put("olusturmaTarihi", m.getOlusturmaTarihi());
        return mm;
    }

    private static boolean ilkYanitGecikti(Talep t, LocalDateTime now) {
        if (t.getIlkYanitHedef() == null) return false;
        if (t.getIlkYanitTarihi() != null) return t.getIlkYanitTarihi().isAfter(t.getIlkYanitHedef());
        return now.isAfter(t.getIlkYanitHedef());
    }

    private static boolean cozumGecikti(Talep t, LocalDateTime now) {
        if (t.getCozumHedef() == null) return false;
        if (t.getCozulmeTarihi() != null) return t.getCozulmeTarihi().isAfter(t.getCozumHedef());
        return now.isAfter(t.getCozumHedef());
    }

    private interface Kosul {
        Predicate uygula(jakarta.persistence.criteria.Root<Talep> r,
                         jakarta.persistence.criteria.CriteriaQuery<?> q,
                         jakarta.persistence.criteria.CriteriaBuilder cb);
    }

    private long count(Long sirketId, Kosul kosul) {
        Specification<Talep> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("sirketId"), sirketId),
                kosul.uygula(root, query, cb));
        return talepRepo.count(spec);
    }

    private static Predicate gecikmeKosulu(jakarta.persistence.criteria.Root<Talep> r,
                                           jakarta.persistence.criteria.CriteriaBuilder cb,
                                           LocalDateTime now) {
        Predicate ilk = cb.and(
                cb.isNull(r.get("ilkYanitTarihi")),
                cb.isNotNull(r.get("ilkYanitHedef")),
                cb.lessThan(r.get("ilkYanitHedef"), now));
        Predicate cozum = cb.and(
                cb.isNull(r.get("cozulmeTarihi")),
                cb.isNotNull(r.get("cozumHedef")),
                cb.lessThan(r.get("cozumHedef"), now));
        return cb.or(ilk, cozum);
    }

    private Map<Long, String> adHaritasi(Collection<Talep> talepler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (talepler == null || talepler.isEmpty()) return sonuc;
        Set<Long> idler = new HashSet<>();
        for (Talep t : talepler) {
            if (t.getAtananKullaniciId() != null) idler.add(t.getAtananKullaniciId());
        }
        if (idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) {
            sonuc.put(k.getId(), kullaniciAd(k));
        }
        return sonuc;
    }

    private static String kullaniciAd(Kullanici k) {
        if (k == null) return null;
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    private static String desen(String q) {
        if (q == null || q.trim().isEmpty()) return null;
        String escaped = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static String etiketDegeri(Object deger) {
        if (deger == null) return null;
        String sonuc;
        if (deger instanceof Collection<?> kol) {
            List<String> parcalar = new ArrayList<>();
            for (Object o : kol) {
                if (o == null) continue;
                String s = String.valueOf(o).trim();
                if (!s.isEmpty()) parcalar.add(s);
            }
            sonuc = String.join(",", parcalar);
        } else {
            sonuc = String.valueOf(deger).trim();
        }
        if (sonuc.isBlank()) return null;
        return limit(sonuc, 500);
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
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

    private static String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
