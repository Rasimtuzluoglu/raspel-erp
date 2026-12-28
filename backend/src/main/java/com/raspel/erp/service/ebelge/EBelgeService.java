package com.raspel.erp.service.ebelge;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.ebelge.EBelgeAyar;
import com.raspel.erp.entity.ebelge.EBelgeGonderim;
import com.raspel.erp.entity.ebelge.EDefter;
import com.raspel.erp.entity.ebelge.ESmm;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ebelge.EBelgeAyarRepository;
import com.raspel.erp.repository.ebelge.EBelgeGonderimRepository;
import com.raspel.erp.repository.ebelge.EDefterRepository;
import com.raspel.erp.repository.ebelge.ESmmRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.sistem.EntegrasyonHazirlikService;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** e-Belge (e-Defter + e-SMM) yonetimi, entegrator ayarlari ve gonderim kayitlari. */
@Service
@RequiredArgsConstructor
@Slf4j
public class EBelgeService {

    public static final Set<String> ORTAMLAR = Set.of("TEST", "CANLI");
    public static final Set<String> DEFTER_TURLERI = Set.of("YEVMIYE", "KEBIR", "ENVANTER");
    public static final Set<String> EDEFTER_DURUMLARI = Set.of("TASLAK", "GONDERILDI");
    public static final Set<String> ESMM_DURUMLARI = Set.of("TASLAK", "GONDERILDI", "IPTAL");
    public static final String BELGE_EDEFTER = "EDEFTER";
    public static final String BELGE_ESMM = "ESMM";

    private final EBelgeAyarRepository ayarRepo;
    private final EDefterRepository edefterRepo;
    private final ESmmRepository esmmRepo;
    private final EBelgeGonderimRepository gonderimRepo;
    private final CariHesapRepository cariRepo;
    private final EBelgeAdapter eBelgeAdapter;
    private final EntegrasyonHazirlikService entegrasyonHazirlikService;
    private final SeriNoServisi seriNoServisi;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- ayar

    @Transactional(readOnly = true)
    public Map<String, Object> ayarGet(Long sirketId) {
        sirketZorunlu(sirketId);
        EBelgeAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        return ayarMap(ayar);
    }

    @Transactional
    public Map<String, Object> ayarKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        Map<String, Object> b = body != null ? body : new LinkedHashMap<>();
        EBelgeAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        boolean yeni = ayar == null;
        LocalDateTime now = LocalDateTime.now();
        if (yeni) {
            ayar = EBelgeAyar.builder()
                    .sirketId(sirketId)
                    .ortam("TEST")
                    .aktif(true)
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .version(0L)
                    .build();
        }
        if (b.containsKey("entegratorAdi")) {
            String deger = str(b.get("entegratorAdi"));
            if (deger != null && deger.length() > 150) {
                throw new BusinessException("Entegrator adi en fazla 150 karakter olabilir");
            }
            ayar.setEntegratorAdi(deger);
        }
        if (b.containsKey("apiUrl")) {
            ayar.setApiUrl(apiUrlDogrula(str(b.get("apiUrl"))));
        }
        String yeniAnahtar = str(b.get("apiAnahtar"));
        if (yeniAnahtar != null && !yeniAnahtar.isEmpty()) {
            if (yeniAnahtar.length() > 500) {
                throw new BusinessException("API anahtari en fazla 500 karakter olabilir");
            }
            ayar.setApiAnahtar(yeniAnahtar);
        } else if (Boolean.TRUE.equals(boolDeger(b.get("apiAnahtarTemizle")))) {
            ayar.setApiAnahtar(null);
        }
        if (b.containsKey("ortam")) {
            String ortam = str(b.get("ortam"));
            if (ortam == null || ortam.isEmpty()) {
                if (yeni) ayar.setOrtam("TEST");
            } else {
                ortam = ortam.toUpperCase(Locale.ROOT);
                if (!ORTAMLAR.contains(ortam)) throw new BusinessException("Gecersiz ortam: " + ortam);
                ayar.setOrtam(ortam);
            }
        }
        if (b.containsKey("aktif") && b.get("aktif") != null) {
            Boolean aktif = boolDeger(b.get("aktif"));
            if (aktif != null) ayar.setAktif(aktif);
        }
        if (!yeni) ayar.setGuncellemeTarihi(now);
        ayar = ayarRepo.save(ayar);
        return ayarMap(ayar);
    }

    private Map<String, Object> ayarMap(EBelgeAyar ayar) {
        String uygulamaUrl = entegrasyonHazirlikService.getEBelgeUrl();
        boolean uygulamaTanimli = dolu(uygulamaUrl);
        Map<String, Object> m = new LinkedHashMap<>();
        if (ayar == null) {
            m.put("entegratorAdi", null);
            m.put("apiUrl", null);
            m.put("apiAnahtarTanimli", false);
            m.put("apiAnahtarMaskeli", null);
            m.put("ortam", "TEST");
            m.put("aktif", true);
            m.put("saglayiciTanimli", uygulamaTanimli);
            m.put("uygulamaUrlTanimli", uygulamaTanimli);
            m.put("guncellemeTarihi", null);
            return m;
        }
        boolean anahtarVar = dolu(ayar.getApiAnahtar());
        m.put("entegratorAdi", ayar.getEntegratorAdi());
        m.put("apiUrl", ayar.getApiUrl());
        m.put("apiAnahtarTanimli", anahtarVar);
        m.put("apiAnahtarMaskeli", anahtarVar ? maskele(ayar.getApiAnahtar()) : null);
        m.put("ortam", ayar.getOrtam() != null ? ayar.getOrtam() : "TEST");
        m.put("aktif", ayar.getAktif() == null || ayar.getAktif());
        m.put("saglayiciTanimli", eBelgeAdapter.saglayiciTanimliMi(ayar));
        m.put("uygulamaUrlTanimli", uygulamaTanimli);
        m.put("guncellemeTarihi", ayar.getGuncellemeTarihi());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        sirketZorunlu(sirketId);
        EBelgeAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        BigDecimal tahsil = esmmRepo.toplamTahsilEdilecek(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("edefterSayisi", edefterRepo.countBySirketId(sirketId));
        m.put("taslakEdefter", edefterRepo.countBySirketIdAndDurum(sirketId, "TASLAK"));
        m.put("gonderilenEdefter", edefterRepo.countBySirketIdAndDurum(sirketId, "GONDERILDI"));
        m.put("esmmSayisi", esmmRepo.countBySirketId(sirketId));
        m.put("taslakEsmm", esmmRepo.countBySirketIdAndDurum(sirketId, "TASLAK"));
        m.put("gonderilenEsmm", esmmRepo.countBySirketIdAndDurum(sirketId, "GONDERILDI"));
        m.put("toplamTahsilEdilecek", tahsil != null ? tahsil : BigDecimal.ZERO);
        m.put("basariliGonderim", gonderimRepo.countBySirketIdAndDurum(sirketId, "BASARILI"));
        m.put("hataliGonderim", gonderimRepo.countBySirketIdAndDurum(sirketId, "HATA"));
        m.put("saglayiciTanimli", eBelgeAdapter.saglayiciTanimliMi(ayar));
        return m;
    }

    // ---------------------------------------------------------------- e-defter

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> edefterler(Long sirketId, String durum, Integer donemYil, String q,
                                                 int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String durumNorm = null;
        if (dolu(durum)) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!EDEFTER_DURUMLARI.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        String desen = desen(q);
        String sonDurum = durumNorm;
        Specification<EDefter> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (donemYil != null) kosullar.add(cb.equal(root.get("donemYil"), donemYil));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("defterNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("aciklama")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        Page<EDefter> sonuc = edefterRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (EDefter d : sonuc.getContent()) icerik.add(edefterListeMap(d));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> edefterOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("e-Defter bilgileri zorunludur");
        Integer yil = tamsayi(body.get("donemYil"));
        if (yil == null || yil < 2020 || yil > 2100) {
            throw new BusinessException("Donem yili 2020 ile 2100 arasinda olmalidir");
        }
        Integer ay = tamsayi(body.get("donemAy"));
        if (ay == null || ay < 1 || ay > 12) {
            throw new BusinessException("Donem ayi 1 ile 12 arasinda olmalidir");
        }
        String defterTuru = str(body.get("defterTuru"));
        if (!dolu(defterTuru)) {
            defterTuru = "YEVMIYE";
        } else {
            defterTuru = defterTuru.toUpperCase(Locale.ROOT);
            if (!DEFTER_TURLERI.contains(defterTuru)) {
                throw new BusinessException("Gecersiz defter turu: " + defterTuru);
            }
        }
        if (edefterRepo.existsBySirketIdAndDonemYilAndDonemAyAndDefterTuru(sirketId, yil, ay, defterTuru)) {
            throw new BusinessException("Bu donem ve defter turu icin e-Defter zaten mevcut");
        }
        String aciklama = str(body.get("aciklama"));
        if (aciklama != null && aciklama.length() > 500) {
            throw new BusinessException("Aciklama en fazla 500 karakter olabilir");
        }
        MuhasebeOzet ozet = muhasebeOzeti(sirketId, yil, ay);
        LocalDateTime now = LocalDateTime.now();
        EDefter defter = EDefter.builder()
                .sirketId(sirketId)
                .defterNo(seriNoServisi.edefterNoUret(sirketId))
                .donemYil(yil)
                .donemAy(ay)
                .defterTuru(defterTuru)
                .durum("TASLAK")
                .toplamBorc(ozet.borc)
                .toplamAlacak(ozet.alacak)
                .kayitSayisi(ozet.kayitSayisi)
                .aciklama(aciklama)
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build();
        defter = edefterRepo.save(defter);
        return edefterDetayMap(sirketId, defter);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> edefterDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        EDefter defter = edefterBul(sirketId, id);
        return edefterDetayMap(sirketId, defter);
    }

    @Transactional
    public Map<String, Object> edefterGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        EDefter defter = edefterBul(sirketId, id);
        if (!"TASLAK".equals(defter.getDurum())) {
            throw new BusinessException("Sadece taslak e-Defter duzenlenebilir");
        }
        if (body != null && body.containsKey("aciklama")) {
            String aciklama = str(body.get("aciklama"));
            if (aciklama != null && aciklama.length() > 500) {
                throw new BusinessException("Aciklama en fazla 500 karakter olabilir");
            }
            defter.setAciklama(aciklama);
        }
        defter.setGuncellemeTarihi(LocalDateTime.now());
        edefterRepo.save(defter);
        return edefterDetayMap(sirketId, defter);
    }

    @Transactional
    public Map<String, Object> edefterSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        EDefter defter = edefterBul(sirketId, id);
        if (!"TASLAK".equals(defter.getDurum())) {
            throw new BusinessException("Sadece taslak e-Defter silinebilir");
        }
        gonderimRepo.deleteBySirketIdAndBelgeTuruAndBelgeId(sirketId, BELGE_EDEFTER, id);
        edefterRepo.delete(defter);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    /** Bilincli olarak @Transactional DEGIL: hata kaydi ve belge hata mesaji ayri commit olsun. */
    public Map<String, Object> edefterGonder(Long sirketId, Long kullaniciId, Long id) {
        sirketZorunlu(sirketId);
        EDefter defter = edefterBul(sirketId, id);
        if (!"TASLAK".equals(defter.getDurum())) {
            throw new BusinessException("Sadece taslak e-Defter gonderilebilir");
        }
        String istekNo = "EB-" + UUID.randomUUID().toString().substring(0, 8);
        EBelgeAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("defterNo", defter.getDefterNo());
        payload.put("donemYil", defter.getDonemYil());
        payload.put("donemAy", defter.getDonemAy());
        payload.put("defterTuru", defter.getDefterTuru());
        payload.put("kayitSayisi", defter.getKayitSayisi());
        payload.put("toplamBorc", defter.getToplamBorc());
        payload.put("toplamAlacak", defter.getToplamAlacak());
        payload.put("aciklama", defter.getAciklama());
        String entegratorAdi = efektifEntegratorAdi(ayar);
        LocalDateTime now = LocalDateTime.now();
        try {
            String yanit = eBelgeAdapter.gonderEdefter(ayar, payload);
            EBelgeGonderim gonderim = gonderimRepo.save(EBelgeGonderim.builder()
                    .sirketId(sirketId)
                    .belgeTuru(BELGE_EDEFTER)
                    .belgeId(defter.getId())
                    .istekNo(istekNo)
                    .durum("BASARILI")
                    .mesaj("Gonderim basarili")
                    .entegratorAdi(entegratorAdi)
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .build());
            defter.setDurum("GONDERILDI");
            defter.setGonderimTarihi(now);
            defter.setEntegratorYanit(limit(yanit, 8000));
            defter.setHataMesaji(null);
            defter.setGuncellemeTarihi(now);
            edefterRepo.save(defter);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("edefter", edefterFullMap(defter));
            m.put("gonderim", gonderimMap(gonderim));
            return m;
        } catch (Exception e) {
            String mesaj = e.getMessage() != null && !e.getMessage().isBlank()
                    ? e.getMessage() : "e-Defter gonderilemedi";
            EBelgeGonderim gonderim = gonderimRepo.save(EBelgeGonderim.builder()
                    .sirketId(sirketId)
                    .belgeTuru(BELGE_EDEFTER)
                    .belgeId(defter.getId())
                    .istekNo(istekNo)
                    .durum("HATA")
                    .mesaj(limit(mesaj, 4000))
                    .entegratorAdi(entegratorAdi)
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .build());
            defter.setHataMesaji(limit(mesaj, 4000));
            defter.setGuncellemeTarihi(now);
            edefterRepo.save(defter);
            log.warn("e-Defter gonderilemedi (sirket={}, defter={}): {}", sirketId, defter.getId(), mesaj);
            if (e instanceof BusinessException be) throw be;
            throw new BusinessException(mesaj);
        }
    }

    private Map<String, Object> edefterDetayMap(Long sirketId, EDefter defter) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("edefter", edefterFullMap(defter));
        List<Map<String, Object>> gonderimler = new ArrayList<>();
        for (EBelgeGonderim g : gonderimRepo.findBySirketIdAndBelgeTuruAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(
                sirketId, BELGE_EDEFTER, defter.getId())) {
            Map<String, Object> gm = new LinkedHashMap<>();
            gm.put("id", g.getId());
            gm.put("istekNo", g.getIstekNo());
            gm.put("durum", g.getDurum());
            gm.put("mesaj", g.getMesaj());
            gm.put("entegratorAdi", g.getEntegratorAdi());
            gm.put("olusturmaTarihi", g.getOlusturmaTarihi());
            gonderimler.add(gm);
        }
        m.put("gonderimler", gonderimler);
        return m;
    }

    private Map<String, Object> edefterListeMap(EDefter d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("defterNo", d.getDefterNo());
        m.put("donemYil", d.getDonemYil());
        m.put("donemAy", d.getDonemAy());
        m.put("defterTuru", d.getDefterTuru());
        m.put("durum", d.getDurum());
        m.put("kayitSayisi", d.getKayitSayisi());
        m.put("toplamBorc", d.getToplamBorc());
        m.put("toplamAlacak", d.getToplamAlacak());
        m.put("olusturmaTarihi", d.getOlusturmaTarihi());
        m.put("gonderimTarihi", d.getGonderimTarihi());
        return m;
    }

    private Map<String, Object> edefterFullMap(EDefter d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("defterNo", d.getDefterNo());
        m.put("donemYil", d.getDonemYil());
        m.put("donemAy", d.getDonemAy());
        m.put("defterTuru", d.getDefterTuru());
        m.put("durum", d.getDurum());
        m.put("kayitSayisi", d.getKayitSayisi());
        m.put("toplamBorc", d.getToplamBorc());
        m.put("toplamAlacak", d.getToplamAlacak());
        m.put("aciklama", d.getAciklama());
        m.put("gonderimTarihi", d.getGonderimTarihi());
        m.put("entegratorYanit", d.getEntegratorYanit());
        m.put("hataMesaji", d.getHataMesaji());
        m.put("olusturanKullaniciId", d.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", d.getOlusturmaTarihi());
        m.put("guncellemeTarihi", d.getGuncellemeTarihi());
        return m;
    }

    private record MuhasebeOzet(int kayitSayisi, BigDecimal borc, BigDecimal alacak) {
    }

    private MuhasebeOzet muhasebeOzeti(Long sirketId, int yil, int ay) {
        LocalDate baslangic = LocalDate.of(yil, ay, 1);
        LocalDate bitis = baslangic.plusMonths(1);
        String sql = "SELECT COUNT(DISTINCT f.id), COALESCE(SUM(k.borc),0), COALESCE(SUM(k.alacak),0) "
                + "FROM muhasebe.muhasebe_fisi f "
                + "LEFT JOIN muhasebe.muhasebe_fis_kalem k ON k.fis_id = f.id "
                + "WHERE f.sirket_id = ? AND f.durum <> 'IPTAL' AND f.tarih >= ? AND f.tarih < ?";
        try {
            return jdbcTemplate.query(sql, rs -> {
                if (rs.next()) {
                    BigDecimal borc = rs.getBigDecimal(2);
                    BigDecimal alacak = rs.getBigDecimal(3);
                    return new MuhasebeOzet(rs.getInt(1),
                            borc != null ? borc : BigDecimal.ZERO,
                            alacak != null ? alacak : BigDecimal.ZERO);
                }
                return new MuhasebeOzet(0, BigDecimal.ZERO, BigDecimal.ZERO);
            }, sirketId, java.sql.Date.valueOf(baslangic), java.sql.Date.valueOf(bitis));
        } catch (Exception e) {
            log.warn("Muhasebe ozeti alinamadi (sirket={}, {}/{}): {}", sirketId, yil, ay, e.getMessage());
            return new MuhasebeOzet(0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    private EDefter edefterBul(Long sirketId, Long id) {
        return edefterRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("EDefter", id));
    }

    // ---------------------------------------------------------------- e-SMM

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> esmmler(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String durumNorm = null;
        if (dolu(durum)) {
            durumNorm = durum.trim().toUpperCase(Locale.ROOT);
            if (!ESMM_DURUMLARI.contains(durumNorm)) throw new BusinessException("Gecersiz durum: " + durum);
        }
        String desen = desen(q);
        String sonDurum = durumNorm;
        Specification<ESmm> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (sonDurum != null) kosullar.add(cb.equal(root.get("durum"), sonDurum));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("smmNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("musteriAd")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("tarih"), Sort.Order.desc("id")));
        Page<ESmm> sonuc = esmmRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (ESmm e : sonuc.getContent()) icerik.add(esmmListeMap(e));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> esmmOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        EsmmVeri veri = esmmVerisiCoz(sirketId, body, null);
        LocalDateTime now = LocalDateTime.now();
        ESmm esmm = ESmm.builder()
                .sirketId(sirketId)
                .smmNo(seriNoServisi.esmmNoUret(sirketId))
                .musteriCariId(veri.musteriCariId)
                .musteriAd(veri.musteriAd)
                .musteriVergiNo(veri.musteriVergiNo)
                .musteriAdres(veri.musteriAdres)
                .tarih(veri.tarih)
                .kalemlerJson(veri.kalemlerJson)
                .brutTutar(veri.brutTutar)
                .kdvOrani(veri.kdvOrani)
                .kdvTutar(veri.kdvTutar)
                .netTutar(veri.netTutar)
                .stopajOrani(veri.stopajOrani)
                .stopajTutar(veri.stopajTutar)
                .tahsilEdilecek(veri.tahsilEdilecek)
                .aciklama(veri.aciklama)
                .durum("TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .version(0L)
                .build();
        esmm = esmmRepo.save(esmm);
        return esmmDetayMap(sirketId, esmm);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> esmmDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        return esmmDetayMap(sirketId, esmmBul(sirketId, id));
    }

    @Transactional
    public Map<String, Object> esmmGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        ESmm esmm = esmmBul(sirketId, id);
        if (!"TASLAK".equals(esmm.getDurum())) {
            throw new BusinessException("Sadece taslak e-SMM duzenlenebilir");
        }
        EsmmVeri veri = esmmVerisiCoz(sirketId, body, esmm);
        esmm.setMusteriCariId(veri.musteriCariId);
        esmm.setMusteriAd(veri.musteriAd);
        esmm.setMusteriVergiNo(veri.musteriVergiNo);
        esmm.setMusteriAdres(veri.musteriAdres);
        esmm.setTarih(veri.tarih);
        esmm.setKalemlerJson(veri.kalemlerJson);
        esmm.setBrutTutar(veri.brutTutar);
        esmm.setKdvOrani(veri.kdvOrani);
        esmm.setKdvTutar(veri.kdvTutar);
        esmm.setNetTutar(veri.netTutar);
        esmm.setStopajOrani(veri.stopajOrani);
        esmm.setStopajTutar(veri.stopajTutar);
        esmm.setTahsilEdilecek(veri.tahsilEdilecek);
        esmm.setAciklama(veri.aciklama);
        esmm.setGuncellemeTarihi(LocalDateTime.now());
        esmmRepo.save(esmm);
        return esmmDetayMap(sirketId, esmm);
    }

    @Transactional
    public Map<String, Object> esmmSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        ESmm esmm = esmmBul(sirketId, id);
        if (!"TASLAK".equals(esmm.getDurum())) {
            throw new BusinessException("Sadece taslak e-SMM silinebilir");
        }
        gonderimRepo.deleteBySirketIdAndBelgeTuruAndBelgeId(sirketId, BELGE_ESMM, id);
        esmmRepo.delete(esmm);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    @Transactional
    public Map<String, Object> esmmDurum(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Durum bilgileri zorunludur");
        String durum = str(body.get("durum"));
        durum = durum == null ? "" : durum.toUpperCase(Locale.ROOT);
        if (!"IPTAL".equals(durum)) throw new BusinessException("Gecersiz durum: " + durum);
        ESmm esmm = esmmBul(sirketId, id);
        if (!"TASLAK".equals(esmm.getDurum())) {
            throw new BusinessException("Sadece taslak e-SMM iptal edilebilir");
        }
        esmm.setDurum("IPTAL");
        esmm.setGuncellemeTarihi(LocalDateTime.now());
        esmmRepo.save(esmm);
        return esmmDetayMap(sirketId, esmm);
    }

    /** Bilincli olarak @Transactional DEGIL: hata kaydi ve belge hata mesaji ayri commit olsun. */
    public Map<String, Object> esmmGonder(Long sirketId, Long kullaniciId, Long id) {
        sirketZorunlu(sirketId);
        ESmm esmm = esmmBul(sirketId, id);
        if (!"TASLAK".equals(esmm.getDurum())) {
            throw new BusinessException("Sadece taslak e-SMM gonderilebilir");
        }
        String istekNo = "ES-" + UUID.randomUUID().toString().substring(0, 8);
        EBelgeAyar ayar = ayarRepo.findBySirketId(sirketId).orElse(null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("smmNo", esmm.getSmmNo());
        payload.put("musteriAd", esmm.getMusteriAd());
        payload.put("musteriVergiNo", esmm.getMusteriVergiNo());
        payload.put("musteriAdres", esmm.getMusteriAdres());
        payload.put("tarih", esmm.getTarih() != null ? esmm.getTarih().toString() : null);
        payload.put("kalemler", kalemlerOku(esmm.getKalemlerJson()));
        payload.put("brutTutar", esmm.getBrutTutar());
        payload.put("kdvOrani", esmm.getKdvOrani());
        payload.put("kdvTutar", esmm.getKdvTutar());
        payload.put("netTutar", esmm.getNetTutar());
        payload.put("stopajOrani", esmm.getStopajOrani());
        payload.put("stopajTutar", esmm.getStopajTutar());
        payload.put("tahsilEdilecek", esmm.getTahsilEdilecek());
        payload.put("aciklama", esmm.getAciklama());
        String entegratorAdi = efektifEntegratorAdi(ayar);
        LocalDateTime now = LocalDateTime.now();
        try {
            String yanit = eBelgeAdapter.gonderEsmm(ayar, payload);
            EBelgeGonderim gonderim = gonderimRepo.save(EBelgeGonderim.builder()
                    .sirketId(sirketId)
                    .belgeTuru(BELGE_ESMM)
                    .belgeId(esmm.getId())
                    .istekNo(istekNo)
                    .durum("BASARILI")
                    .mesaj("Gonderim basarili")
                    .entegratorAdi(entegratorAdi)
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .build());
            esmm.setDurum("GONDERILDI");
            esmm.setGonderimTarihi(now);
            esmm.setEntegratorYanit(limit(yanit, 8000));
            esmm.setHataMesaji(null);
            esmm.setGuncellemeTarihi(now);
            esmmRepo.save(esmm);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("esmm", esmmFullMap(esmm));
            m.put("gonderim", gonderimMap(gonderim));
            return m;
        } catch (Exception e) {
            String mesaj = e.getMessage() != null && !e.getMessage().isBlank()
                    ? e.getMessage() : "e-SMM gonderilemedi";
            gonderimRepo.save(EBelgeGonderim.builder()
                    .sirketId(sirketId)
                    .belgeTuru(BELGE_ESMM)
                    .belgeId(esmm.getId())
                    .istekNo(istekNo)
                    .durum("HATA")
                    .mesaj(limit(mesaj, 4000))
                    .entegratorAdi(entegratorAdi)
                    .olusturanKullaniciId(kullaniciId)
                    .olusturmaTarihi(now)
                    .build());
            esmm.setHataMesaji(limit(mesaj, 4000));
            esmm.setGuncellemeTarihi(now);
            esmmRepo.save(esmm);
            log.warn("e-SMM gonderilemedi (sirket={}, smm={}): {}", sirketId, esmm.getId(), mesaj);
            if (e instanceof BusinessException be) throw be;
            throw new BusinessException(mesaj);
        }
    }

    private record EsmmVeri(Long musteriCariId, String musteriAd, String musteriVergiNo, String musteriAdres,
                            LocalDate tarih, String kalemlerJson, BigDecimal brutTutar, BigDecimal kdvOrani,
                            BigDecimal kdvTutar, BigDecimal netTutar, BigDecimal stopajOrani,
                            BigDecimal stopajTutar, BigDecimal tahsilEdilecek, String aciklama) {
    }

    private EsmmVeri esmmVerisiCoz(Long sirketId, Map<String, Object> body, ESmm mevcut) {
        if (body == null) throw new BusinessException("e-SMM bilgileri zorunludur");
        Long cariId = tamsayiLong(body.get("musteriCariId"));
        if (cariId == null) throw new BusinessException("Cari hesap bulunamadi");
        CariHesap cari = cariRepo.findById(cariId).orElse(null);
        if (cari == null || !sirketId.equals(cari.getSirketId())) {
            throw new BusinessException("Cari hesap bulunamadi");
        }
        String musteriAd = str(body.get("musteriAd"));
        if (!dolu(musteriAd)) {
            if (mevcut != null && dolu(mevcut.getMusteriAd())) {
                musteriAd = mevcut.getMusteriAd();
            } else {
                musteriAd = cari.getAd();
            }
        }
        if (!dolu(musteriAd)) throw new BusinessException("Musteri adi zorunludur");
        if (musteriAd.length() > 250) throw new BusinessException("Musteri adi en fazla 250 karakter olabilir");

        String vergiNo = str(body.get("musteriVergiNo"));
        if (dolu(vergiNo)) {
            if (vergiNo.length() > 20) throw new BusinessException("Musteri vergi numarasi en fazla 20 karakter olabilir");
        } else if (mevcut != null && dolu(mevcut.getMusteriVergiNo())) {
            vergiNo = mevcut.getMusteriVergiNo();
        } else {
            vergiNo = dolu(cari.getVergiNumarasi()) ? limit(cari.getVergiNumarasi().trim(), 20) : null;
        }

        String adres = str(body.get("musteriAdres"));
        if (!dolu(adres)) {
            adres = mevcut != null ? mevcut.getMusteriAdres() : null;
        }
        if (adres != null && adres.length() > 500) {
            throw new BusinessException("Musteri adresi en fazla 500 karakter olabilir");
        }

        LocalDate tarih;
        if (body.get("tarih") != null && !String.valueOf(body.get("tarih")).isBlank()) {
            String t = String.valueOf(body.get("tarih")).trim();
            try {
                tarih = LocalDate.parse(t);
            } catch (DateTimeParseException e) {
                throw new BusinessException("Gecersiz tarih: " + t);
            }
        } else if (mevcut != null && mevcut.getTarih() != null) {
            tarih = mevcut.getTarih();
        } else {
            tarih = LocalDate.now();
        }

        Object rawKalemler = body.get("kalemler");
        if (!(rawKalemler instanceof List<?> kalemListe) || kalemListe.isEmpty()) {
            throw new BusinessException("En az bir kalem zorunludur");
        }
        List<Map<String, Object>> kalemler = new ArrayList<>();
        BigDecimal brut = BigDecimal.ZERO;
        for (Object item : kalemListe) {
            if (!(item instanceof Map<?, ?> km)) throw new BusinessException("Kalem formati gecersiz");
            String aciklama = str(km.get("aciklama"));
            if (!dolu(aciklama)) throw new BusinessException("Kalem aciklamasi zorunludur");
            if (aciklama.length() > 300) throw new BusinessException("Kalem aciklamasi en fazla 300 karakter olabilir");
            BigDecimal miktar = ondalik(km.get("miktar"), "Kalem miktari sayisal olmalidir");
            if (miktar == null) throw new BusinessException("Kalem miktari zorunludur");
            if (miktar.signum() <= 0) throw new BusinessException("Kalem miktari 0'dan buyuk olmalidir");
            BigDecimal birimFiyat = ondalik(km.get("birimFiyat"), "Kalem birim fiyati sayisal olmalidir");
            if (birimFiyat == null) throw new BusinessException("Kalem birim fiyati zorunludur");
            if (birimFiyat.signum() < 0) throw new BusinessException("Kalem birim fiyati negatif olamaz");
            BigDecimal tutar = miktar.multiply(birimFiyat).setScale(2, RoundingMode.HALF_UP);
            brut = brut.add(miktar.multiply(birimFiyat));
            Map<String, Object> kalem = new LinkedHashMap<>();
            kalem.put("aciklama", aciklama);
            kalem.put("miktar", miktar);
            kalem.put("birimFiyat", birimFiyat);
            kalem.put("tutar", tutar);
            kalemler.add(kalem);
        }
        BigDecimal brutTutar = brut.setScale(2, RoundingMode.HALF_UP);

        BigDecimal kdvOrani = oranCoz(body.get("kdvOrani"), new BigDecimal("20"), "KDV orani");
        BigDecimal stopajOrani = oranCoz(body.get("stopajOrani"), BigDecimal.ZERO, "Stopaj orani");
        BigDecimal kdvTutar = brutTutar.multiply(kdvOrani)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal netTutar = brutTutar.add(kdvTutar);
        BigDecimal stopajTutar = brutTutar.multiply(stopajOrani)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal tahsilEdilecek = netTutar.subtract(stopajTutar);

        String aciklama = null;
        if (body.containsKey("aciklama")) {
            aciklama = str(body.get("aciklama"));
        } else if (mevcut != null) {
            aciklama = mevcut.getAciklama();
        }
        if (aciklama != null && aciklama.length() > 500) {
            throw new BusinessException("Aciklama en fazla 500 karakter olabilir");
        }
        String kalemlerJson;
        try {
            kalemlerJson = objectMapper.writeValueAsString(kalemler);
        } catch (Exception e) {
            throw new BusinessException("Kalemler kaydedilemedi");
        }
        return new EsmmVeri(cariId, musteriAd, vergiNo, adres, tarih, kalemlerJson,
                brutTutar, kdvOrani, kdvTutar, netTutar, stopajOrani, stopajTutar, tahsilEdilecek, aciklama);
    }

    private BigDecimal oranCoz(Object deger, BigDecimal varsayilan, String etiket) {
        BigDecimal oran = deger == null ? varsayilan : ondalik(deger, etiket + " sayisal olmalidir");
        if (oran == null) oran = varsayilan;
        if (oran.compareTo(BigDecimal.ZERO) < 0 || oran.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException(etiket + " 0 ile 100 arasinda olmalidir");
        }
        return oran.setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, Object> esmmDetayMap(Long sirketId, ESmm esmm) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("esmm", esmmFullMap(esmm));
        List<Map<String, Object>> gonderimler = new ArrayList<>();
        for (EBelgeGonderim g : gonderimRepo.findBySirketIdAndBelgeTuruAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(
                sirketId, BELGE_ESMM, esmm.getId())) {
            Map<String, Object> gm = new LinkedHashMap<>();
            gm.put("id", g.getId());
            gm.put("istekNo", g.getIstekNo());
            gm.put("durum", g.getDurum());
            gm.put("mesaj", g.getMesaj());
            gm.put("entegratorAdi", g.getEntegratorAdi());
            gm.put("olusturmaTarihi", g.getOlusturmaTarihi());
            gonderimler.add(gm);
        }
        m.put("gonderimler", gonderimler);
        return m;
    }

    private Map<String, Object> esmmListeMap(ESmm e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("smmNo", e.getSmmNo());
        m.put("musteriCariId", e.getMusteriCariId());
        m.put("musteriAd", e.getMusteriAd());
        m.put("tarih", e.getTarih());
        m.put("brutTutar", e.getBrutTutar());
        m.put("kdvTutar", e.getKdvTutar());
        m.put("netTutar", e.getNetTutar());
        m.put("stopajTutar", e.getStopajTutar());
        m.put("tahsilEdilecek", e.getTahsilEdilecek());
        m.put("durum", e.getDurum());
        m.put("gonderimTarihi", e.getGonderimTarihi());
        m.put("olusturmaTarihi", e.getOlusturmaTarihi());
        return m;
    }

    private Map<String, Object> esmmFullMap(ESmm e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("smmNo", e.getSmmNo());
        m.put("musteriCariId", e.getMusteriCariId());
        m.put("musteriAd", e.getMusteriAd());
        m.put("musteriVergiNo", e.getMusteriVergiNo());
        m.put("musteriAdres", e.getMusteriAdres());
        m.put("tarih", e.getTarih());
        m.put("kalemler", kalemlerOku(e.getKalemlerJson()));
        m.put("brutTutar", e.getBrutTutar());
        m.put("kdvOrani", e.getKdvOrani());
        m.put("kdvTutar", e.getKdvTutar());
        m.put("netTutar", e.getNetTutar());
        m.put("stopajOrani", e.getStopajOrani());
        m.put("stopajTutar", e.getStopajTutar());
        m.put("tahsilEdilecek", e.getTahsilEdilecek());
        m.put("aciklama", e.getAciklama());
        m.put("durum", e.getDurum());
        m.put("gonderimTarihi", e.getGonderimTarihi());
        m.put("entegratorYanit", e.getEntegratorYanit());
        m.put("hataMesaji", e.getHataMesaji());
        m.put("olusturanKullaniciId", e.getOlusturanKullaniciId());
        m.put("olusturmaTarihi", e.getOlusturmaTarihi());
        m.put("guncellemeTarihi", e.getGuncellemeTarihi());
        return m;
    }

    private List<Map<String, Object>> kalemlerOku(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("e-SMM kalemleri cozulemedi: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private ESmm esmmBul(Long sirketId, Long id) {
        return esmmRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("ESmm", id));
    }

    // ---------------------------------------------------------------- gonderimler

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> gonderimler(Long sirketId, String belgeTuru, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        String tur = dolu(belgeTuru) ? belgeTuru.trim().toUpperCase(Locale.ROOT) : null;
        Specification<EBelgeGonderim> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (tur != null) kosullar.add(cb.equal(root.get("belgeTuru"), tur));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Pageable pageable = sayfaAyarla(sayfa, boyut, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        Page<EBelgeGonderim> sonuc = gonderimRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (EBelgeGonderim g : sonuc.getContent()) icerik.add(gonderimMap(g));
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    private Map<String, Object> gonderimMap(EBelgeGonderim g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("belgeTuru", g.getBelgeTuru());
        m.put("belgeId", g.getBelgeId());
        m.put("istekNo", g.getIstekNo());
        m.put("durum", g.getDurum());
        m.put("mesaj", g.getMesaj());
        m.put("entegratorAdi", g.getEntegratorAdi());
        m.put("olusturmaTarihi", g.getOlusturmaTarihi());
        return m;
    }

    // ---------------------------------------------------------------- cariler

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cariler(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        List<CariHesap> cariler = cariRepo.aramaAdaylari(sirketId, desen(q), PageRequest.of(0, 50));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (CariHesap c : cariler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("ad", c.getAd());
            m.put("vergiNo", c.getVergiNumarasi());
            m.put("email", c.getEmail());
            m.put("telefon", c.getTelefon());
            sonuc.add(m);
        }
        return sonuc;
    }

    private String efektifEntegratorAdi(EBelgeAyar ayar) {
        if (ayar != null && dolu(ayar.getEntegratorAdi())) return ayar.getEntegratorAdi();
        if (dolu(entegrasyonHazirlikService.getEBelgeUrl())) return "Uygulama Ayarı";
        return null;
    }

    // ---------------------------------------------------------------- yardimcilar

    private String apiUrlDogrula(String url) {
        if (url == null || url.isBlank()) return null;
        String t = url.trim();
        if (!t.startsWith("http://") && !t.startsWith("https://")) {
            throw new BusinessException("API URL http:// veya https:// ile baslamalidir");
        }
        if (t.length() > 300) throw new BusinessException("API URL en fazla 300 karakter olabilir");
        return t;
    }

    private static String maskele(String anahtar) {
        if (anahtar == null || anahtar.isBlank()) return null;
        String son = anahtar.length() <= 4 ? anahtar : anahtar.substring(anahtar.length() - 4);
        return "****" + son;
    }

    private static String str(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    private static Boolean boolDeger(Object o) {
        if (o == null) return null;
        if (o instanceof Boolean b) return b;
        String s = String.valueOf(o).trim();
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        return null;
    }

    private static Integer tamsayi(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(o).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Long tamsayiLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static BigDecimal ondalik(Object o, String hata) {
        if (o == null) return null;
        if (o instanceof BigDecimal bd) return bd;
        try {
            return new BigDecimal(String.valueOf(o).trim().replace(',', '.'));
        } catch (Exception e) {
            throw new BusinessException(hata);
        }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static boolean dolu(String s) {
        return s != null && !s.isBlank();
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi zorunludur");
    }

    private static String desen(String q) {
        if (q == null || q.isBlank()) return null;
        String t = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }

    private static Pageable sayfaAyarla(int sayfa, int boyut, Sort sort) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        return PageRequest.of(s, b, sort);
    }
}
