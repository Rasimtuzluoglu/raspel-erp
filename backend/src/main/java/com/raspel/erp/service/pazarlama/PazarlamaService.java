package com.raspel.erp.service.pazarlama;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.pazarlama.IletisimIzni;
import com.raspel.erp.entity.pazarlama.Kampanya;
import com.raspel.erp.entity.pazarlama.KampanyaAlici;
import com.raspel.erp.entity.pazarlama.Otomasyon;
import com.raspel.erp.entity.pazarlama.OtomasyonCalisma;
import com.raspel.erp.entity.pazarlama.Sablon;
import com.raspel.erp.entity.pazarlama.Segment;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.pazarlama.IletisimIzniRepository;
import com.raspel.erp.repository.pazarlama.KampanyaAliciRepository;
import com.raspel.erp.repository.pazarlama.KampanyaRepository;
import com.raspel.erp.repository.pazarlama.OtomasyonCalismaRepository;
import com.raspel.erp.repository.pazarlama.OtomasyonRepository;
import com.raspel.erp.repository.pazarlama.SablonRepository;
import com.raspel.erp.repository.pazarlama.SegmentRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.sistem.SmsService;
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

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** E-posta/SMS kampanya studyosu, segmentler, izinler ve pazarlama otomasyonlari. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PazarlamaService {

    private static final byte[] TRANSPARAN_GIF = Base64.getDecoder().decode(
            "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7");
    private static final Pattern URL_PATTERN = Pattern.compile("(https?://[^\\s<>]+)");
    private static final int ADAY_LIMITI = 200;

    private final SablonRepository sablonRepo;
    private final SegmentRepository segmentRepo;
    private final IletisimIzniRepository izinRepo;
    private final KampanyaRepository kampanyaRepo;
    private final KampanyaAliciRepository aliciRepo;
    private final OtomasyonRepository otomasyonRepo;
    private final OtomasyonCalismaRepository calismaRepo;
    private final CariHesapRepository cariRepo;
    private final FaturaRepository faturaRepo;
    private final EmailService emailService;
    private final SmsService smsService;

    // ================================================================ SABLONLAR

    @Transactional(readOnly = true)
    public List<Map<String, Object>> sablonlar(Long sirketId, String tur) {
        List<Sablon> liste;
        if (tur != null && !tur.isBlank()) {
            liste = sablonRepo.findBySirketIdAndTurOrderByIdDesc(sirketId, tur.trim().toUpperCase(Locale.ROOT));
        } else {
            liste = sablonRepo.findBySirketIdOrderByIdDesc(sirketId);
        }
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Sablon s : liste) sonuc.add(sablonMap(s));
        return sonuc;
    }

    @Transactional
    public Map<String, Object> sablonOlustur(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Sablon bilgileri zorunludur");
        String ad = AbonelikYardimci.metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Sablon adi zorunludur");
        String tur = kanalDogrula(AbonelikYardimci.metin(body.get("tur")));
        Boolean aktif = AbonelikYardimci.mantik(body.get("aktif"));
        Sablon s = Sablon.builder()
                .sirketId(sirketId)
                .ad(AbonelikYardimci.kisalt(ad, 150))
                .tur(tur)
                .konu(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("konu")), 250))
                .icerik(AbonelikYardimci.metin(body.get("icerik")))
                .aktif(aktif != null ? aktif : true)
                .build();
        s = sablonRepo.save(s);
        return sablonMap(s);
    }

    @Transactional
    public Map<String, Object> sablonGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Sablon bilgileri zorunludur");
        Sablon s = sablonBul(sirketId, id);
        if (body.containsKey("ad")) {
            String ad = AbonelikYardimci.metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Sablon adi zorunludur");
            s.setAd(AbonelikYardimci.kisalt(ad, 150));
        }
        if (body.containsKey("tur")) s.setTur(kanalDogrula(AbonelikYardimci.metin(body.get("tur"))));
        if (body.containsKey("konu")) s.setKonu(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("konu")), 250));
        if (body.containsKey("icerik")) s.setIcerik(AbonelikYardimci.metin(body.get("icerik")));
        if (body.containsKey("aktif")) {
            Boolean aktif = AbonelikYardimci.mantik(body.get("aktif"));
            if (aktif != null) s.setAktif(aktif);
        }
        s.setGuncellemeTarihi(LocalDateTime.now());
        s = sablonRepo.save(s);
        return sablonMap(s);
    }

    @Transactional
    public Map<String, Object> sablonSil(Long sirketId, Long id) {
        Sablon s = sablonBul(sirketId, id);
        boolean kullaniliyor = kampanyaRepo.existsBySirketIdAndSablonId(sirketId, id)
                || otomasyonRepo.existsBySirketIdAndSablonId(sirketId, id);
        if (kullaniliyor) {
            s.setAktif(false);
            s.setGuncellemeTarihi(LocalDateTime.now());
            sablonRepo.save(s);
        } else {
            sablonRepo.delete(s);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "OK");
        return m;
    }

    private Sablon sablonBul(Long sirketId, Long id) {
        return sablonRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Sablon", id));
    }

    private Map<String, Object> sablonMap(Sablon s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("ad", s.getAd());
        m.put("tur", s.getTur());
        m.put("konu", s.getKonu());
        m.put("icerik", s.getIcerik());
        m.put("aktif", s.getAktif());
        m.put("guncellemeTarihi", s.getGuncellemeTarihi());
        return m;
    }

    // ================================================================ SEGMENTLER

    @Transactional(readOnly = true)
    public List<Map<String, Object>> segmentler(Long sirketId) {
        List<CariHesap> cariler = aktifCariler(sirketId);
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Segment s : segmentRepo.findBySirketIdOrderByIdAsc(sirketId)) {
            sonuc.add(segmentMap(s, cariler, izinler));
        }
        return sonuc;
    }

    @Transactional
    public Map<String, Object> segmentOlustur(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Segment bilgileri zorunludur");
        String ad = AbonelikYardimci.metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Segment adi zorunludur");
        Segment s = Segment.builder()
                .sirketId(sirketId)
                .ad(AbonelikYardimci.kisalt(ad, 150))
                .aciklama(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("aciklama")), 500))
                .minBakiye(AbonelikYardimci.sayi(body.get("minBakiye")))
                .maxBakiye(AbonelikYardimci.sayi(body.get("maxBakiye")))
                .il(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("il")), 50))
                .etiket(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("etiket")), 100))
                .build();
        s = segmentRepo.save(s);
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);
        return segmentMap(s, aktifCariler(sirketId), izinler);
    }

    @Transactional
    public Map<String, Object> segmentGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Segment bilgileri zorunludur");
        Segment s = segmentBul(sirketId, id);
        if (body.containsKey("ad")) {
            String ad = AbonelikYardimci.metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Segment adi zorunludur");
            s.setAd(AbonelikYardimci.kisalt(ad, 150));
        }
        if (body.containsKey("aciklama")) s.setAciklama(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("aciklama")), 500));
        if (body.containsKey("minBakiye")) s.setMinBakiye(AbonelikYardimci.sayi(body.get("minBakiye")));
        if (body.containsKey("maxBakiye")) s.setMaxBakiye(AbonelikYardimci.sayi(body.get("maxBakiye")));
        if (body.containsKey("il")) s.setIl(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("il")), 50));
        if (body.containsKey("etiket")) s.setEtiket(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("etiket")), 100));
        s.setGuncellemeTarihi(LocalDateTime.now());
        s = segmentRepo.save(s);
        return segmentMap(s, aktifCariler(sirketId), izinHaritasi(sirketId));
    }

    @Transactional
    public void segmentSil(Long sirketId, Long id) {
        Segment s = segmentBul(sirketId, id);
        segmentRepo.delete(s);
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> segmentAlicilar(Long sirketId, Long segmentId, String tur, int sayfa, int boyut) {
        Segment segment = segmentBul(sirketId, segmentId);
        String kanal = kanalDogrula(tur);
        List<CariHesap> cariler = aktifCariler(sirketId);
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);
        List<Map<String, Object>> eslesen = new ArrayList<>();
        for (CariHesap c : cariler) {
            if (segmenteUyar(c, segment) && kanalIzinli(c, izinler.get(c.getId()), kanal)) {
                eslesen.add(cariAliciMap(c));
            }
        }
        return sayfala(eslesen, sayfa, boyut);
    }

    private Segment segmentBul(Long sirketId, Long id) {
        return segmentRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Segment", id));
    }

    private Map<String, Object> segmentMap(Segment s, List<CariHesap> cariler, Map<Long, IletisimIzni> izinler) {
        long eposta = 0;
        long sms = 0;
        for (CariHesap c : cariler) {
            if (!segmenteUyar(c, s)) continue;
            IletisimIzni izin = izinler.get(c.getId());
            if (kanalIzinli(c, izin, "EPOSTA")) eposta++;
            if (kanalIzinli(c, izin, "SMS")) sms++;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("ad", s.getAd());
        m.put("aciklama", s.getAciklama());
        m.put("minBakiye", s.getMinBakiye());
        m.put("maxBakiye", s.getMaxBakiye());
        m.put("il", s.getIl());
        m.put("etiket", s.getEtiket());
        m.put("epostaAlici", eposta);
        m.put("smsAlici", sms);
        return m;
    }

    private boolean segmenteUyar(CariHesap c, Segment s) {
        BigDecimal bakiye = c.getBakiye() != null ? c.getBakiye() : BigDecimal.ZERO;
        if (s.getMinBakiye() != null && bakiye.compareTo(s.getMinBakiye()) < 0) return false;
        if (s.getMaxBakiye() != null && bakiye.compareTo(s.getMaxBakiye()) > 0) return false;
        if (s.getIl() != null && !s.getIl().isBlank()) {
            if (c.getIl() == null || !c.getIl().trim().equalsIgnoreCase(s.getIl().trim())) return false;
        }
        if (s.getEtiket() != null && !s.getEtiket().isBlank()) {
            if (c.getEtiketler() == null) return false;
            if (!c.getEtiketler().toLowerCase(Locale.ROOT)
                    .contains(s.getEtiket().trim().toLowerCase(Locale.ROOT))) return false;
        }
        return true;
    }

    private boolean kanalIzinli(CariHesap c, IletisimIzni izin, String kanal) {
        if (c == null || izin == null) return false;
        if (!Boolean.TRUE.equals(izin.getOnay())) return false;
        if (Boolean.TRUE.equals(izin.getAboneliktenCikti())) return false;
        if ("EPOSTA".equals(kanal)) {
            return c.getEmail() != null && !c.getEmail().isBlank();
        }
        if ("SMS".equals(kanal)) {
            return Boolean.TRUE.equals(izin.getIysOnayi())
                    && c.getTelefon() != null && !c.getTelefon().isBlank();
        }
        return false;
    }

    private Map<String, Object> cariAliciMap(CariHesap c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cariId", c.getId());
        m.put("ad", c.getAd());
        m.put("email", c.getEmail());
        m.put("telefon", c.getTelefon());
        m.put("bakiye", c.getBakiye());
        return m;
    }

    // ================================================================ IZINLER

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> izinler(Long sirketId, String q, int sayfa, int boyut) {
        String desen = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);
        List<Map<String, Object>> liste = new ArrayList<>();
        for (CariHesap c : aktifCariler(sirketId)) {
            if (desen != null) {
                boolean eslesir = icerir(c.getAd(), desen) || icerir(c.getEmail(), desen)
                        || icerir(c.getTelefon(), desen);
                if (!eslesir) continue;
            }
            IletisimIzni izin = izinler.get(c.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cariId", c.getId());
            m.put("ad", c.getAd());
            m.put("email", c.getEmail());
            m.put("telefon", c.getTelefon());
            m.put("onay", izin != null && Boolean.TRUE.equals(izin.getOnay()));
            m.put("iysOnayi", izin != null && Boolean.TRUE.equals(izin.getIysOnayi()));
            m.put("aboneliktenCikti", izin != null && Boolean.TRUE.equals(izin.getAboneliktenCikti()));
            m.put("guncellemeTarihi", izin != null ? izin.getGuncellemeTarihi() : null);
            liste.add(m);
        }
        return sayfala(liste, sayfa, boyut);
    }

    @Transactional
    public Map<String, Object> izinGuncelle(Long sirketId, Long cariId, Map<String, Object> body) {
        CariHesap cari = cariRepo.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("Cari hesap", cariId));
        if (!Objects.equals(cari.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Cari hesap bu sirkete ait degil");
        }
        IletisimIzni izin = izinRepo.findBySirketIdAndCariId(sirketId, cariId).orElseGet(() ->
                IletisimIzni.builder()
                        .sirketId(sirketId)
                        .cariId(cariId)
                        .onay(false)
                        .iysOnayi(false)
                        .aboneliktenCikti(false)
                        .build());
        if (body != null) {
            if (body.containsKey("onay")) {
                Boolean onay = AbonelikYardimci.mantik(body.get("onay"));
                if (onay != null) izin.setOnay(onay);
            }
            if (body.containsKey("iysOnayi")) {
                Boolean iys = AbonelikYardimci.mantik(body.get("iysOnayi"));
                if (iys != null) izin.setIysOnayi(iys);
            }
        }
        if (Boolean.TRUE.equals(izin.getOnay())) {
            izin.setAboneliktenCikti(false);
        }
        izin.setGuncellemeTarihi(LocalDateTime.now());
        izin = izinRepo.save(izin);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cariId", izin.getCariId());
        m.put("onay", izin.getOnay());
        m.put("iysOnayi", izin.getIysOnayi());
        m.put("aboneliktenCikti", izin.getAboneliktenCikti());
        return m;
    }

    private Map<Long, IletisimIzni> izinHaritasi(Long sirketId) {
        Map<Long, IletisimIzni> harita = new HashMap<>();
        for (IletisimIzni i : izinRepo.findBySirketId(sirketId)) harita.put(i.getCariId(), i);
        return harita;
    }

    private List<CariHesap> aktifCariler(Long sirketId) {
        List<CariHesap> liste = cariRepo.findBySirketIdAndAktifTrueOrderByAdAsc(sirketId);
        return liste != null ? liste : List.of();
    }

    // ================================================================ KAMPANYALAR

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> kampanyalar(Long sirketId, String durum, String tur, int sayfa, int boyut) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        String durumNorm = durum == null || durum.isBlank() ? null : durum.trim().toUpperCase(Locale.ROOT);
        String turNorm = tur == null || tur.isBlank() ? null : tur.trim().toUpperCase(Locale.ROOT);
        Specification<Kampanya> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (durumNorm != null) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (turNorm != null) kosullar.add(cb.equal(root.get("tur"), turNorm));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Kampanya> sonuc = kampanyaRepo.findAll(spec, pageable);
        Map<Long, Sablon> sablonlar = new HashMap<>();
        for (Sablon sb : sablonRepo.findBySirketIdOrderByIdDesc(sirketId)) sablonlar.put(sb.getId(), sb);
        Map<Long, Segment> segmentler = new HashMap<>();
        for (Segment sg : segmentRepo.findBySirketIdOrderByIdAsc(sirketId)) segmentler.put(sg.getId(), sg);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Kampanya k : sonuc.getContent()) {
            Sablon sb = k.getSablonId() != null ? sablonlar.get(k.getSablonId()) : null;
            Segment sg = k.getSegmentId() != null ? segmentler.get(k.getSegmentId()) : null;
            icerik.add(kampanyaMap(k, sb != null ? sb.getAd() : null, sg != null ? sg.getAd() : null));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> kampanyaOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Kampanya bilgileri zorunludur");
        String ad = AbonelikYardimci.metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Kampanya adi zorunludur");
        String tur = kanalDogrula(AbonelikYardimci.metin(body.get("tur")));
        Long sablonId = AbonelikYardimci.uzun(body.get("sablonId"));
        Long segmentId = AbonelikYardimci.uzun(body.get("segmentId"));
        Sablon sablon = sablonId != null ? sablonBul(sirketId, sablonId) : null;
        if (segmentId != null) segmentBul(sirketId, segmentId);
        String konu = AbonelikYardimci.metin(body.get("konu"));
        String icerik = AbonelikYardimci.metin(body.get("icerik"));
        if (sablon != null) {
            if (konu == null || konu.isBlank()) konu = sablon.getKonu();
            if (icerik == null || icerik.isBlank()) icerik = sablon.getIcerik();
        }
        LocalDateTime planlanan = AbonelikYardimci.tarihSaat(body.get("planlananTarih"));
        Kampanya k = Kampanya.builder()
                .sirketId(sirketId)
                .ad(AbonelikYardimci.kisalt(ad, 150))
                .tur(tur)
                .sablonId(sablonId)
                .segmentId(segmentId)
                .konu(AbonelikYardimci.kisalt(konu, 250))
                .icerik(icerik)
                .planlananTarih(planlanan)
                .durum(planlanan != null ? "PLANLANDI" : "TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .build();
        k = kampanyaRepo.save(k);
        return kampanyaMap(k, sablon != null ? sablon.getAd() : null, segmentAd(sirketId, segmentId));
    }

    @Transactional
    public Map<String, Object> kampanyaGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Kampanya bilgileri zorunludur");
        Kampanya k = kampanyaBul(sirketId, id);
        if (!"TASLAK".equals(k.getDurum()) && !"PLANLANDI".equals(k.getDurum())) {
            throw new BusinessException("Sadece taslak veya planlanmis kampanyalar guncellenebilir");
        }
        if (body.containsKey("ad")) {
            String ad = AbonelikYardimci.metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Kampanya adi zorunludur");
            k.setAd(AbonelikYardimci.kisalt(ad, 150));
        }
        if (body.containsKey("tur")) k.setTur(kanalDogrula(AbonelikYardimci.metin(body.get("tur"))));
        if (body.containsKey("sablonId")) {
            Long sablonId = AbonelikYardimci.uzun(body.get("sablonId"));
            if (sablonId != null) sablonBul(sirketId, sablonId);
            k.setSablonId(sablonId);
        }
        if (body.containsKey("segmentId")) {
            Long segmentId = AbonelikYardimci.uzun(body.get("segmentId"));
            if (segmentId != null) segmentBul(sirketId, segmentId);
            k.setSegmentId(segmentId);
        }
        if (body.containsKey("konu")) k.setKonu(AbonelikYardimci.kisalt(AbonelikYardimci.metin(body.get("konu")), 250));
        if (body.containsKey("icerik")) k.setIcerik(AbonelikYardimci.metin(body.get("icerik")));
        if (k.getSablonId() != null && (k.getKonu() == null || k.getKonu().isBlank()
                || k.getIcerik() == null || k.getIcerik().isBlank())) {
            Sablon sb = sablonRepo.findByIdAndSirketId(k.getSablonId(), sirketId).orElse(null);
            if (sb != null) {
                if (k.getKonu() == null || k.getKonu().isBlank()) k.setKonu(sb.getKonu());
                if (k.getIcerik() == null || k.getIcerik().isBlank()) k.setIcerik(sb.getIcerik());
            }
        }
        if (body.containsKey("planlananTarih")) {
            LocalDateTime planlanan = AbonelikYardimci.tarihSaat(body.get("planlananTarih"));
            k.setPlanlananTarih(planlanan);
            k.setDurum(planlanan != null ? "PLANLANDI" : "TASLAK");
        }
        k.setHataMesaji(null);
        k.setGuncellemeTarihi(LocalDateTime.now());
        k = kampanyaRepo.save(k);
        return kampanyaMap(k, sablonAd(sirketId, k.getSablonId()), segmentAd(sirketId, k.getSegmentId()));
    }

    @Transactional
    public void kampanyaSil(Long sirketId, Long id) {
        Kampanya k = kampanyaBul(sirketId, id);
        if (!"TASLAK".equals(k.getDurum()) && !"PLANLANDI".equals(k.getDurum())
                && !"IPTAL".equals(k.getDurum())) {
            throw new BusinessException("Bu durumdaki kampanya silinemez");
        }
        aliciRepo.deleteByKampanyaIdAndSirketId(k.getId(), sirketId);
        kampanyaRepo.delete(k);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> kampanyaDetay(Long sirketId, Long id) {
        Kampanya k = kampanyaBul(sirketId, id);
        Map<String, Object> kampanya = kampanyaMap(k,
                sablonAd(sirketId, k.getSablonId()), segmentAd(sirketId, k.getSegmentId()));
        List<Map<String, Object>> alicilar = new ArrayList<>();
        for (KampanyaAlici a : aliciRepo.findByKampanyaIdAndSirketIdOrderByIdAsc(k.getId(), sirketId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("ad", a.getAd());
            m.put("eposta", a.getEposta());
            m.put("telefon", a.getTelefon());
            m.put("durum", a.getDurum());
            m.put("hataMesaji", a.getHataMesaji());
            m.put("gonderimTarihi", a.getGonderimTarihi());
            m.put("acilmaTarihi", a.getAcilmaTarihi());
            m.put("tiklamaTarihi", a.getTiklamaTarihi());
            alicilar.add(m);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("kampanya", kampanya);
        sonuc.put("alicilar", alicilar);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> kampanyaIptal(Long sirketId, Long kullaniciId, Long id) {
        Kampanya k = kampanyaBul(sirketId, id);
        if (!"TASLAK".equals(k.getDurum()) && !"PLANLANDI".equals(k.getDurum())) {
            throw new BusinessException("Sadece taslak veya planlanmis kampanyalar iptal edilebilir");
        }
        k.setDurum("IPTAL");
        k.setGuncellemeTarihi(LocalDateTime.now());
        k = kampanyaRepo.save(k);
        return kampanyaMap(k, sablonAd(sirketId, k.getSablonId()), segmentAd(sirketId, k.getSegmentId()));
    }

    @Transactional
    public Map<String, Object> kampanyaGonder(Long sirketId, Long kullaniciId, Long id) {
        Kampanya k = kampanyaBul(sirketId, id);
        if (!"TASLAK".equals(k.getDurum()) && !"PLANLANDI".equals(k.getDurum())) {
            throw new BusinessException("Sadece taslak veya planlanmis kampanyalar gonderilebilir");
        }

        if ("EPOSTA".equals(k.getTur())) {
            if (!emailService.smtpYapilandirilmis()) {
                return kampanyaHataKaydet(sirketId, k, "E-posta sağlayıcısı yapılandırılmadı", 0, 0, 0);
            }
        } else if ("SMS".equals(k.getTur())) {
            if (!smsService.saglayiciTanimliMi()) {
                return kampanyaHataKaydet(sirketId, k, "SMS sağlayıcısı yapılandırılmadı", 0, 0, 0);
            }
        } else {
            throw new BusinessException("Gecersiz kampanya turu: " + k.getTur());
        }

        if (k.getSegmentId() == null) {
            return kampanyaHataKaydet(sirketId, k, "Uygun izinli alıcı bulunamadı", 0, 0, 0);
        }
        Segment segment = segmentRepo.findByIdAndSirketId(k.getSegmentId(), sirketId).orElse(null);
        if (segment == null) {
            return kampanyaHataKaydet(sirketId, k, "Uygun izinli alıcı bulunamadı", 0, 0, 0);
        }
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);
        List<CariHesap> alicilar = new ArrayList<>();
        for (CariHesap c : aktifCariler(sirketId)) {
            if (segmenteUyar(c, segment) && kanalIzinli(c, izinler.get(c.getId()), k.getTur())) {
                alicilar.add(c);
            }
        }
        if (alicilar.isEmpty()) {
            return kampanyaHataKaydet(sirketId, k, "Uygun izinli alıcı bulunamadı", 0, 0, 0);
        }

        aliciRepo.deleteByKampanyaIdAndSirketId(k.getId(), sirketId);
        List<KampanyaAlici> kayitlar = new ArrayList<>();
        for (CariHesap c : alicilar) {
            kayitlar.add(KampanyaAlici.builder()
                    .kampanyaId(k.getId())
                    .sirketId(sirketId)
                    .cariId(c.getId())
                    .ad(c.getAd())
                    .eposta(c.getEmail())
                    .telefon(c.getTelefon())
                    .token(UUID.randomUUID().toString())
                    .durum("BEKLIYOR")
                    .build());
        }
        kayitlar = aliciRepo.saveAll(kayitlar);

        int gonderilen = 0;
        int hata = 0;
        String ilkHata = null;
        for (KampanyaAlici alici : kayitlar) {
            Map<String, String> degiskenler = new HashMap<>();
            degiskenler.put("ad", alici.getAd() != null ? alici.getAd() : "");
            degiskenler.put("eposta", alici.getEposta() != null ? alici.getEposta() : "");
            degiskenler.put("telefon", alici.getTelefon() != null ? alici.getTelefon() : "");

            boolean basarili = false;
            String hataMesaji = null;
            if ("EPOSTA".equals(k.getTur())) {
                String konuHam = k.getKonu() != null && !k.getKonu().isBlank() ? k.getKonu() : k.getAd();
                String konu = degistir(konuHam, degiskenler);
                String govde = degistir(k.getIcerik() != null ? k.getIcerik() : "", degiskenler);
                String html = epostaHtml(govde, alici.getToken());
                try {
                    basarili = emailService.epostaHtmlGonder(alici.getEposta(), konu, html);
                    if (!basarili) hataMesaji = "E-posta gönderilemedi";
                } catch (Exception e) {
                    hataMesaji = e.getMessage() != null ? e.getMessage() : "E-posta gönderilemedi";
                }
            } else {
                String metin = degistir(k.getIcerik() != null ? k.getIcerik() : "", degiskenler);
                try {
                    smsService.gonder(alici.getTelefon(), metin);
                    basarili = true;
                } catch (Exception e) {
                    hataMesaji = e.getMessage() != null ? e.getMessage() : "SMS gönderilemedi";
                }
            }

            if (basarili) {
                alici.setDurum("GONDERILDI");
                alici.setGonderimTarihi(LocalDateTime.now());
                alici.setHataMesaji(null);
                gonderilen++;
            } else {
                alici.setDurum("HATA");
                alici.setHataMesaji(AbonelikYardimci.kisalt(hataMesaji, 500));
                if (ilkHata == null) ilkHata = hataMesaji;
                hata++;
            }
            aliciRepo.save(alici);
        }

        k.setToplamAlici(kayitlar.size());
        k.setGonderilen(gonderilen);
        k.setHataSayisi(hata);
        if (gonderilen > 0) {
            k.setDurum("TAMAMLANDI");
            k.setHataMesaji(null);
        } else {
            k.setDurum("HATA");
            k.setHataMesaji(AbonelikYardimci.kisalt(
                    ilkHata != null ? ilkHata : "Kampanya gonderilemedi", 500));
        }
        k.setGuncellemeTarihi(LocalDateTime.now());
        k = kampanyaRepo.save(k);
        return kampanyaMap(k, sablonAd(sirketId, k.getSablonId()), segmentAd(sirketId, k.getSegmentId()));
    }

    private Map<String, Object> kampanyaHataKaydet(Long sirketId, Kampanya k, String mesaj,
                                                   int toplamAlici, int gonderilen, int hataSayisi) {
        k.setDurum("HATA");
        k.setHataMesaji(AbonelikYardimci.kisalt(mesaj, 500));
        k.setToplamAlici(toplamAlici);
        k.setGonderilen(gonderilen);
        k.setHataSayisi(hataSayisi);
        k.setGuncellemeTarihi(LocalDateTime.now());
        k = kampanyaRepo.save(k);
        return kampanyaMap(k, sablonAd(sirketId, k.getSablonId()), segmentAd(sirketId, k.getSegmentId()));
    }

    private Kampanya kampanyaBul(Long sirketId, Long id) {
        return kampanyaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Kampanya", id));
    }

    private String sablonAd(Long sirketId, Long sablonId) {
        if (sablonId == null) return null;
        return sablonRepo.findByIdAndSirketId(sablonId, sirketId).map(Sablon::getAd).orElse(null);
    }

    private String segmentAd(Long sirketId, Long segmentId) {
        if (segmentId == null) return null;
        return segmentRepo.findByIdAndSirketId(segmentId, sirketId).map(Segment::getAd).orElse(null);
    }

    private Map<String, Object> kampanyaMap(Kampanya k, String sablonAd, String segmentAd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("ad", k.getAd());
        m.put("tur", k.getTur());
        m.put("sablonId", k.getSablonId());
        m.put("sablonAd", sablonAd);
        m.put("segmentId", k.getSegmentId());
        m.put("segmentAd", segmentAd);
        m.put("konu", k.getKonu());
        m.put("icerik", k.getIcerik());
        m.put("planlananTarih", k.getPlanlananTarih());
        m.put("durum", k.getDurum());
        m.put("toplamAlici", k.getToplamAlici());
        m.put("gonderilen", k.getGonderilen());
        m.put("hataSayisi", k.getHataSayisi());
        m.put("hataMesaji", k.getHataMesaji());
        m.put("olusturmaTarihi", k.getOlusturmaTarihi());
        m.put("guncellemeTarihi", k.getGuncellemeTarihi());
        return m;
    }

    // ================================================================ TAKIP

    public byte[] takipAcilma(String token) {
        if (token != null && !token.isBlank()) {
            aliciRepo.findByToken(token).ifPresent(a -> {
                if (a.getAcilmaTarihi() == null) {
                    a.setAcilmaTarihi(LocalDateTime.now());
                    aliciRepo.save(a);
                }
            });
        }
        return TRANSPARAN_GIF;
    }

    @Transactional
    public String takipTiklama(String token, String url) {
        KampanyaAlici alici = aliciRepo.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Kampanya alicisi bulunamadi"));
        if (url == null || url.isBlank()) {
            throw new BusinessException("Yonlendirme adresi zorunludur");
        }
        String temiz = url.trim();
        String kucuk = temiz.toLowerCase(Locale.ROOT);
        if (!kucuk.startsWith("http://") && !kucuk.startsWith("https://")) {
            throw new BusinessException("Gecersiz yonlendirme adresi");
        }
        alici.setTiklamaTarihi(LocalDateTime.now());
        aliciRepo.save(alici);
        return temiz;
    }

    @Transactional
    public void takipAboneliktenCik(String token) {
        KampanyaAlici alici = aliciRepo.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Kampanya alicisi bulunamadi"));
        alici.setAboneliktenCikti(true);
        aliciRepo.save(alici);
        if (alici.getCariId() != null) {
            IletisimIzni izin = izinRepo.findBySirketIdAndCariId(alici.getSirketId(), alici.getCariId())
                    .orElseGet(() -> IletisimIzni.builder()
                            .sirketId(alici.getSirketId())
                            .cariId(alici.getCariId())
                            .onay(false)
                            .iysOnayi(false)
                            .aboneliktenCikti(false)
                            .build());
            izin.setOnay(false);
            izin.setAboneliktenCikti(true);
            izin.setGuncellemeTarihi(LocalDateTime.now());
            izinRepo.save(izin);
        }
    }

    // ================================================================ OTOMASYONLAR

    @Transactional(readOnly = true)
    public List<Map<String, Object>> otomasyonlar(Long sirketId) {
        Map<Long, String> sablonAdlari = new HashMap<>();
        for (Sablon s : sablonRepo.findBySirketIdOrderByIdDesc(sirketId)) sablonAdlari.put(s.getId(), s.getAd());
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Otomasyon o : otomasyonRepo.findBySirketIdOrderByIdDesc(sirketId)) {
            long calismaSayisi = calismaRepo.countByAkisIdAndSirketId(o.getId(), sirketId);
            LocalDateTime sonCalisma = calismaRepo
                    .findFirstByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(o.getId(), sirketId)
                    .map(OtomasyonCalisma::getOlusturmaTarihi).orElse(null);
            sonuc.add(otomasyonMap(o, o.getSablonId() != null ? sablonAdlari.get(o.getSablonId()) : null,
                    calismaSayisi, sonCalisma));
        }
        return sonuc;
    }

    @Transactional
    public Map<String, Object> otomasyonOlustur(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Otomasyon bilgileri zorunludur");
        String ad = AbonelikYardimci.metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Otomasyon adi zorunludur");
        String tetikleyici = tetikleyiciDogrula(AbonelikYardimci.metin(body.get("tetikleyici")));
        String kanal = kanalDogrula(AbonelikYardimci.metin(body.get("kanal")));
        Long sablonId = AbonelikYardimci.uzun(body.get("sablonId"));
        if (sablonId != null) sablonBul(sirketId, sablonId);
        Integer gecikme = gecikmeDogrula(body.get("gecikmeSaat"));
        Boolean aktif = AbonelikYardimci.mantik(body.get("aktif"));
        Otomasyon o = Otomasyon.builder()
                .sirketId(sirketId)
                .ad(AbonelikYardimci.kisalt(ad, 150))
                .aktif(aktif != null ? aktif : true)
                .tetikleyici(tetikleyici)
                .kanal(kanal)
                .sablonId(sablonId)
                .gecikmeSaat(gecikme)
                .build();
        o = otomasyonRepo.save(o);
        return otomasyonMap(o, sablonAd(sirketId, sablonId), 0L, null);
    }

    @Transactional
    public Map<String, Object> otomasyonGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Otomasyon bilgileri zorunludur");
        Otomasyon o = otomasyonBul(sirketId, id);
        if (body.containsKey("ad")) {
            String ad = AbonelikYardimci.metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Otomasyon adi zorunludur");
            o.setAd(AbonelikYardimci.kisalt(ad, 150));
        }
        if (body.containsKey("aktif")) {
            Boolean aktif = AbonelikYardimci.mantik(body.get("aktif"));
            if (aktif != null) o.setAktif(aktif);
        }
        if (body.containsKey("tetikleyici")) o.setTetikleyici(tetikleyiciDogrula(AbonelikYardimci.metin(body.get("tetikleyici"))));
        if (body.containsKey("kanal")) o.setKanal(kanalDogrula(AbonelikYardimci.metin(body.get("kanal"))));
        if (body.containsKey("sablonId")) {
            Long sablonId = AbonelikYardimci.uzun(body.get("sablonId"));
            if (sablonId != null) sablonBul(sirketId, sablonId);
            o.setSablonId(sablonId);
        }
        if (body.containsKey("gecikmeSaat")) o.setGecikmeSaat(gecikmeDogrula(body.get("gecikmeSaat")));
        o.setGuncellemeTarihi(LocalDateTime.now());
        o = otomasyonRepo.save(o);
        long calismaSayisi = calismaRepo.countByAkisIdAndSirketId(o.getId(), sirketId);
        LocalDateTime sonCalisma = calismaRepo
                .findFirstByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(o.getId(), sirketId)
                .map(OtomasyonCalisma::getOlusturmaTarihi).orElse(null);
        return otomasyonMap(o, sablonAd(sirketId, o.getSablonId()), calismaSayisi, sonCalisma);
    }

    @Transactional
    public void otomasyonSil(Long sirketId, Long id) {
        Otomasyon o = otomasyonBul(sirketId, id);
        calismaRepo.deleteByAkisIdAndSirketId(o.getId(), sirketId);
        otomasyonRepo.delete(o);
    }

    @Transactional
    public Map<String, Object> otomasyonCalistir(Long sirketId, Long kullaniciId, Long id) {
        Otomasyon o = otomasyonBul(sirketId, id);
        if (!Boolean.TRUE.equals(o.getAktif())) {
            throw new BusinessException("Otomasyon pasif");
        }
        String saglayiciMesaji = saglayiciMesaji(o.getKanal());
        if (saglayiciMesaji != null) {
            return calistirmaSonucu(0, 0, 0, 1, saglayiciMesaji);
        }
        Sablon sablon = o.getSablonId() != null
                ? sablonRepo.findByIdAndSirketId(o.getSablonId(), sirketId).orElse(null)
                : null;
        if (sablon == null) {
            return calistirmaSonucu(0, 0, 0, 1, "Sablon bulunamadi");
        }

        int gecikme = o.getGecikmeSaat() != null ? o.getGecikmeSaat() : 0;
        int tetiklendi = 0, gonderildi = 0, atlandi = 0, hata = 0;
        LocalDateTime simdi = LocalDateTime.now();
        List<CariHesap> cariler = aktifCariler(sirketId);
        Map<Long, IletisimIzni> izinler = izinHaritasi(sirketId);

        if ("YENI_CARI".equals(o.getTetikleyici())) {
            for (CariHesap c : cariler) {
                if (tetiklendi >= ADAY_LIMITI) break;
                if (c.getOlusturmaTarihi() == null) continue;
                if (c.getOlusturmaTarihi().plusHours(gecikme).isAfter(simdi)) continue;
                if (calismaRepo.existsByAkisIdAndKayitTuruAndKayitId(o.getId(), "CARI", c.getId())) continue;
                tetiklendi++;
                Sonuc s = adayIsle(sirketId, o, sablon, c.getId(), c, "CARI", c.getId(), null,
                        izinler.get(c.getId()));
                if ("GONDERILDI".equals(s.durum)) gonderildi++;
                else if ("ATLANDI".equals(s.durum)) atlandi++;
                else hata++;
            }
        } else if ("VADESI_GECEN_FATURA".equals(o.getTetikleyici())) {
            List<Fatura> faturalar = faturaRepo.vadesiGecenAdaylar(sirketId, Fatura.FaturaDurum.IPTAL);
            for (Fatura f : faturalar) {
                if (tetiklendi >= ADAY_LIMITI) break;
                if (f.getVadeTarihi() == null) continue;
                LocalDateTime vade = f.getVadeTarihi().atStartOfDay().plusHours(gecikme);
                if (vade.isAfter(simdi)) continue;
                if (calismaRepo.existsByAkisIdAndKayitTuruAndKayitId(o.getId(), "FATURA", f.getId())) continue;
                tetiklendi++;
                Long cariId = f.getCariHesap() != null ? f.getCariHesap().getId() : null;
                CariHesap cari = cariId != null ? cariRepo.findById(cariId).orElse(null) : null;
                Sonuc s = adayIsle(sirketId, o, sablon, cariId, cari, "FATURA", f.getId(), f,
                        cariId != null ? izinler.get(cariId) : null);
                if ("GONDERILDI".equals(s.durum)) gonderildi++;
                else if ("ATLANDI".equals(s.durum)) atlandi++;
                else hata++;
            }
        }

        String mesaj = tetiklendi + " aday islendi: " + gonderildi + " gonderildi, "
                + atlandi + " atlandi, " + hata + " hata";
        return calistirmaSonucu(tetiklendi, gonderildi, atlandi, hata, mesaj);
    }

    private Sonuc adayIsle(Long sirketId, Otomasyon o, Sablon sablon, Long cariId, CariHesap cari,
                           String kayitTuru, Long kayitId, Fatura fatura, IletisimIzni izin) {
        if (cari == null || !kanalIzinli(cari, izin, o.getKanal())) {
            calismaKaydet(sirketId, o.getId(), cariId, kayitTuru, kayitId, "ATLANDI",
                    "Izin yok veya iletisim bilgisi eksik");
            return new Sonuc("ATLANDI");
        }
        Map<String, String> degiskenler = new HashMap<>();
        degiskenler.put("ad", cari.getAd() != null ? cari.getAd() : "");
        degiskenler.put("eposta", cari.getEmail() != null ? cari.getEmail() : "");
        degiskenler.put("telefon", cari.getTelefon() != null ? cari.getTelefon() : "");
        degiskenler.put("faturaNo", fatura != null && fatura.getFaturaNumarasi() != null
                ? fatura.getFaturaNumarasi() : "");
        BigDecimal tutar = null;
        if (fatura != null) {
            tutar = fatura.getKalanTutar() != null ? fatura.getKalanTutar() : fatura.getGenelToplam();
        }
        degiskenler.put("tutar", tutar != null ? tutar.toPlainString() : "");

        String konu = degistir(sablon.getKonu() != null && !sablon.getKonu().isBlank()
                ? sablon.getKonu() : sablon.getAd(), degiskenler);
        String govde = degistir(sablon.getIcerik() != null ? sablon.getIcerik() : "", degiskenler);

        boolean basarili;
        String hataMesaji = null;
        if ("EPOSTA".equals(o.getKanal())) {
            String html = htmlKacis(govde).replace("\r\n", "\n").replace("\n", "<br>");
            basarili = false;
            try {
                basarili = emailService.epostaHtmlGonder(cari.getEmail(), konu, html);
                if (!basarili) hataMesaji = "E-posta gönderilemedi";
            } catch (Exception e) {
                hataMesaji = e.getMessage() != null ? e.getMessage() : "E-posta gönderilemedi";
            }
        } else {
            basarili = false;
            try {
                smsService.gonder(cari.getTelefon(), govde);
                basarili = true;
            } catch (Exception e) {
                hataMesaji = e.getMessage() != null ? e.getMessage() : "SMS gönderilemedi";
            }
        }
        if (basarili) {
            calismaKaydet(sirketId, o.getId(), cariId, kayitTuru, kayitId, "GONDERILDI", null);
            return new Sonuc("GONDERILDI");
        }
        calismaKaydet(sirketId, o.getId(), cariId, kayitTuru, kayitId, "HATA", hataMesaji);
        return new Sonuc("HATA");
    }

    private void calismaKaydet(Long sirketId, Long akisId, Long cariId, String kayitTuru, Long kayitId,
                               String durum, String hataMesaji) {
        calismaRepo.save(OtomasyonCalisma.builder()
                .akisId(akisId)
                .sirketId(sirketId)
                .cariId(cariId)
                .kayitTuru(kayitTuru)
                .kayitId(kayitId)
                .durum(durum)
                .hataMesaji(AbonelikYardimci.kisalt(hataMesaji, 500))
                .build());
    }

    private String saglayiciMesaji(String kanal) {
        if ("EPOSTA".equals(kanal)) {
            return emailService.smtpYapilandirilmis() ? null : "E-posta sağlayıcısı yapılandırılmadı";
        }
        if ("SMS".equals(kanal)) {
            return smsService.saglayiciTanimliMi() ? null : "SMS sağlayıcısı yapılandırılmadı";
        }
        return "Gecersiz kanal";
    }

    private Map<String, Object> calistirmaSonucu(int tetiklendi, int gonderildi, int atlandi,
                                                 int hata, String mesaj) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tetiklendi", tetiklendi);
        m.put("gonderildi", gonderildi);
        m.put("atlandi", atlandi);
        m.put("hata", hata);
        m.put("mesaj", mesaj);
        return m;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> otomasyonGecmis(Long sirketId, Long id, int sayfa, int boyut) {
        Otomasyon o = otomasyonBul(sirketId, id);
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b);
        Page<OtomasyonCalisma> sonuc = calismaRepo
                .findByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(o.getId(), sirketId, pageable);
        Map<Long, String> cariAdlari = new HashMap<>();
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (OtomasyonCalisma c : sonuc.getContent()) {
            String cariAd = null;
            if (c.getCariId() != null) {
                cariAd = cariAdlari.computeIfAbsent(c.getCariId(),
                        cid -> cariRepo.findById(cid).map(CariHesap::getAd).orElse(null));
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("cariId", c.getCariId());
            m.put("cariAd", cariAd);
            m.put("kayitTuru", c.getKayitTuru());
            m.put("kayitId", c.getKayitId());
            m.put("durum", c.getDurum());
            m.put("hataMesaji", c.getHataMesaji());
            m.put("olusturmaTarihi", c.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Otomasyon otomasyonBul(Long sirketId, Long id) {
        return otomasyonRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Otomasyon", id));
    }

    private Map<String, Object> otomasyonMap(Otomasyon o, String sablonAd, long calismaSayisi,
                                             LocalDateTime sonCalisma) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("ad", o.getAd());
        m.put("aktif", o.getAktif());
        m.put("tetikleyici", o.getTetikleyici());
        m.put("kanal", o.getKanal());
        m.put("sablonId", o.getSablonId());
        m.put("sablonAd", sablonAd);
        m.put("gecikmeSaat", o.getGecikmeSaat());
        m.put("calismaSayisi", calismaSayisi);
        m.put("sonCalisma", sonCalisma);
        return m;
    }

    private String tetikleyiciDogrula(String tetikleyici) {
        if (tetikleyici == null || tetikleyici.isBlank()) throw new BusinessException("Tetikleyici zorunludur");
        String t = tetikleyici.trim().toUpperCase(Locale.ROOT);
        if (!"YENI_CARI".equals(t) && !"VADESI_GECEN_FATURA".equals(t)) {
            throw new BusinessException("Gecersiz tetikleyici: " + tetikleyici);
        }
        return t;
    }

    private Integer gecikmeDogrula(Object deger) {
        if (deger == null) return 0;
        Long v = AbonelikYardimci.uzun(deger);
        if (v == null) return 0;
        if (v < 0) throw new BusinessException("Gecikme saati negatif olamaz");
        return v.intValue();
    }

    // ================================================================ ZAMANLAYICI

    @Transactional
    public void zamanlananlariGonder(Long sirketId) {
        LocalDateTime simdi = LocalDateTime.now();
        List<Kampanya> planlananlar = kampanyaRepo
                .findBySirketIdAndDurumAndPlanlananTarihLessThanEqualOrderByPlanlananTarihAsc(
                        sirketId, "PLANLANDI", simdi);
        if (planlananlar != null) {
            for (Kampanya k : planlananlar) {
                try {
                    kampanyaGonder(sirketId, null, k.getId());
                } catch (Exception e) {
                    log.warn("Zamanlanmis kampanya gonderilemedi (kampanya={}): {}", k.getId(), e.getMessage());
                }
            }
        }
        List<Otomasyon> otomasyonlar = otomasyonRepo.findBySirketIdAndAktifTrue(sirketId);
        if (otomasyonlar != null) {
            for (Otomasyon o : otomasyonlar) {
                try {
                    otomasyonCalistir(sirketId, null, o.getId());
                } catch (Exception e) {
                    log.warn("Zamanlanmis otomasyon calistirilamadi (otomasyon={}): {}", o.getId(), e.getMessage());
                }
            }
        }
    }

    // ================================================================ YARDIMCILAR

    private String kanalDogrula(String kanal) {
        if (kanal == null || kanal.isBlank()) throw new BusinessException("Kanal/tur zorunludur");
        String k = kanal.trim().toUpperCase(Locale.ROOT);
        if (!"EPOSTA".equals(k) && !"SMS".equals(k)) {
            throw new BusinessException("Gecersiz kanal/tur: " + kanal);
        }
        return k;
    }

    private boolean icerir(String deger, String desen) {
        return deger != null && deger.toLowerCase(Locale.ROOT).contains(desen);
    }

    private <T> Page<T> sayfala(List<T> liste, int sayfa, int boyut) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        int bas = Math.min(s * b, liste.size());
        int bit = Math.min(bas + b, liste.size());
        Pageable pageable = PageRequest.of(s, b);
        return new PageImpl<>(liste.subList(bas, bit), pageable, liste.size());
    }

    static String degistir(String metin, Map<String, String> degiskenler) {
        if (metin == null) return null;
        String sonuc = metin;
        for (Map.Entry<String, String> e : degiskenler.entrySet()) {
            sonuc = sonuc.replace("{{" + e.getKey() + "}}", e.getValue() != null ? e.getValue() : "");
        }
        return sonuc;
    }

    static String htmlKacis(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Duz metni HTML'e cevirir; URL'leri takip linkine sarar, acilma pikseli ve cikis linki ekler. */
    String epostaHtml(String metin, String token) {
        String normalize = metin == null ? "" : metin.replace("\r\n", "\n").replace("\r", "\n");
        StringBuilder sb = new StringBuilder();
        Matcher m = URL_PATTERN.matcher(normalize);
        int son = 0;
        while (m.find()) {
            String once = normalize.substring(son, m.start());
            sb.append(htmlKacis(once).replace("\n", "<br>"));
            String url = m.group(1);
            String takip = "/api/pazarlama/takip/tiklama/" + token + "?url="
                    + URLEncoder.encode(url, StandardCharsets.UTF_8).replace("+", "%20");
            sb.append("<a href=\"").append(takip).append("\">")
                    .append(htmlKacis(url)).append("</a>");
            son = m.end();
        }
        String kalan = normalize.substring(son);
        sb.append(htmlKacis(kalan).replace("\n", "<br>"));
        sb.append("<br><br><a href=\"/api/pazarlama/takip/abonelikten-cik/").append(token)
                .append("\">Abonelikten çık</a>");
        sb.append("<img src=\"/api/pazarlama/takip/acilma/").append(token)
                .append("\" width=\"1\" height=\"1\" alt=\"\">");
        return sb.toString();
    }

    private record Sonuc(String durum) {
    }
}
