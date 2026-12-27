package com.raspel.erp.service.abonelik;

import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.entity.abonelik.Abonelik;
import com.raspel.erp.entity.abonelik.AbonelikFatura;
import com.raspel.erp.entity.abonelik.Olay;
import com.raspel.erp.entity.abonelik.Plan;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.abonelik.AbonelikFaturaRepository;
import com.raspel.erp.repository.abonelik.AbonelikRepository;
import com.raspel.erp.repository.abonelik.OlayRepository;
import com.raspel.erp.repository.abonelik.PlanRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.ticaret.FaturaService;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Abonelik yonetimi: planlar, abonelikler, durum gecisleri ve periyodik fatura uretimi. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AbonelikService {

    public static final Set<String> PERIYOTLAR = Set.of("HAFTALIK", "AYLIK", "CEYREKLIK", "YILLIK");
    public static final Set<String> DURUMLAR = Set.of("AKTIF", "DURAKLATILDI", "IPTAL", "BITTI");

    private final PlanRepository planRepo;
    private final AbonelikRepository abonelikRepo;
    private final AbonelikFaturaRepository faturaRepo;
    private final OlayRepository olayRepo;
    private final CariHesapRepository cariRepo;
    private final FaturaService faturaService;
    private final SeriNoServisi seriNoServisi;

    // ---------------------------------------------------------------- ozet

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        long aktif = abonelikRepo.countBySirketIdAndDurum(sirketId, "AKTIF");
        long duraklatilan = abonelikRepo.countBySirketIdAndDurum(sirketId, "DURAKLATILDI");
        long iptal = abonelikRepo.countBySirketIdAndDurum(sirketId, "IPTAL");
        long planSayisi = planRepo.countBySirketId(sirketId);

        BigDecimal mrr = BigDecimal.ZERO;
        for (Abonelik a : abonelikRepo.findBySirketIdAndDurum(sirketId, "AKTIF")) {
            mrr = mrr.add(aylikEsdeger(a.getFiyat(), a.getPeriyot()));
        }
        mrr = mrr.setScale(2, RoundingMode.HALF_UP);
        BigDecimal yillikGelir = mrr.multiply(BigDecimal.valueOf(12)).setScale(2, RoundingMode.HALF_UP);

        LocalDate bugun = LocalDate.now();
        List<Abonelik> yaklasan = abonelikRepo.yaklasanlar(sirketId, "AKTIF", bugun, bugun.plusDays(30));

        YearMonth ay = YearMonth.now();
        LocalDateTime ayBas = ay.atDay(1).atStartOfDay();
        LocalDateTime ayBit = ay.plusMonths(1).atDay(1).atStartOfDay();
        long buAyFatura = faturaRepo.countBySirketIdAndOlusturmaTarihiBetween(sirketId, ayBas, ayBit);
        BigDecimal buAyTutar = faturaRepo.buAyTutar(sirketId, ayBas, ayBit);
        if (buAyTutar == null) buAyTutar = BigDecimal.ZERO;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aktif", aktif);
        m.put("duraklatilan", duraklatilan);
        m.put("iptal", iptal);
        m.put("planSayisi", planSayisi);
        m.put("mrr", mrr);
        m.put("yillikGelir", yillikGelir);
        m.put("yaklasan30", (long) yaklasan.size());
        m.put("buAyFatura", buAyFatura);
        m.put("buAyTutar", buAyTutar);
        return m;
    }

    private BigDecimal aylikEsdeger(BigDecimal fiyat, String periyot) {
        if (fiyat == null) return BigDecimal.ZERO;
        String p = periyot == null ? "AYLIK" : periyot.toUpperCase(Locale.ROOT);
        return switch (p) {
            case "HAFTALIK" -> fiyat.multiply(new BigDecimal("4.33"));
            case "CEYREKLIK" -> fiyat.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
            case "YILLIK" -> fiyat.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
            default -> fiyat;
        };
    }

    // ---------------------------------------------------------------- planlar

    @Transactional(readOnly = true)
    public List<Map<String, Object>> planlar(Long sirketId) {
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (Plan p : planRepo.findBySirketIdOrderByIdAsc(sirketId)) {
            sonuc.add(planMap(p, abonelikRepo.countBySirketIdAndPlanId(sirketId, p.getId())));
        }
        return sonuc;
    }

    @Transactional
    public Map<String, Object> planOlustur(Long sirketId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Plan bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Plan adi zorunludur");
        String periyot = periyotDogrula(metin(body.get("periyot")));
        BigDecimal tutar = sayi(body.get("tutar"));
        if (tutar == null) throw new BusinessException("Plan tutari zorunludur");
        if (tutar.signum() < 0) throw new BusinessException("Plan tutari negatif olamaz");
        BigDecimal kdv = sayi(body.get("kdvOrani"));
        if (kdv == null) kdv = new BigDecimal("20");
        if (kdv.signum() < 0 || kdv.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException("KDV orani 0-100 araliginda olmalidir");
        }
        String paraBirimi = metin(body.get("paraBirimi"));
        if (paraBirimi == null || paraBirimi.isBlank()) paraBirimi = "TRY";
        Boolean aktif = mantik(body.get("aktif"));

        Plan p = Plan.builder()
                .sirketId(sirketId)
                .ad(kisalt(ad, 200))
                .aciklama(kisalt(metin(body.get("aciklama")), 500))
                .tutar(tutar)
                .paraBirimi(kisalt(paraBirimi.toUpperCase(Locale.ROOT), 10))
                .periyot(periyot)
                .kdvOrani(kdv)
                .aktif(aktif != null ? aktif : true)
                .build();
        p = planRepo.save(p);
        return planMap(p, 0L);
    }

    @Transactional
    public Map<String, Object> planGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Plan bilgileri zorunludur");
        Plan p = planBul(sirketId, id);
        if (body.containsKey("ad")) {
            String ad = metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Plan adi zorunludur");
            p.setAd(kisalt(ad, 200));
        }
        if (body.containsKey("aciklama")) p.setAciklama(kisalt(metin(body.get("aciklama")), 500));
        if (body.containsKey("tutar")) {
            BigDecimal tutar = sayi(body.get("tutar"));
            if (tutar == null) throw new BusinessException("Plan tutari zorunludur");
            if (tutar.signum() < 0) throw new BusinessException("Plan tutari negatif olamaz");
            p.setTutar(tutar);
        }
        if (body.containsKey("paraBirimi")) {
            String paraBirimi = metin(body.get("paraBirimi"));
            p.setParaBirimi(paraBirimi == null || paraBirimi.isBlank()
                    ? "TRY" : kisalt(paraBirimi.toUpperCase(Locale.ROOT), 10));
        }
        if (body.containsKey("periyot")) p.setPeriyot(periyotDogrula(metin(body.get("periyot"))));
        if (body.containsKey("kdvOrani")) {
            BigDecimal kdv = sayi(body.get("kdvOrani"));
            if (kdv != null && (kdv.signum() < 0 || kdv.compareTo(new BigDecimal("100")) > 0)) {
                throw new BusinessException("KDV orani 0-100 araliginda olmalidir");
            }
            p.setKdvOrani(kdv != null ? kdv : new BigDecimal("20"));
        }
        if (body.containsKey("aktif")) {
            Boolean aktif = mantik(body.get("aktif"));
            if (aktif != null) p.setAktif(aktif);
        }
        p.setGuncellemeTarihi(LocalDateTime.now());
        p = planRepo.save(p);
        return planMap(p, abonelikRepo.countBySirketIdAndPlanId(sirketId, p.getId()));
    }

    @Transactional
    public void planSil(Long sirketId, Long id) {
        Plan p = planBul(sirketId, id);
        long abone = abonelikRepo.countBySirketIdAndPlanId(sirketId, p.getId());
        if (abone > 0) {
            throw new BusinessException("Plana bagli abonelikler oldugu icin plan silinemez");
        }
        planRepo.delete(p);
    }

    private String periyotDogrula(String periyot) {
        if (periyot == null || periyot.isBlank()) throw new BusinessException("Periyot zorunludur");
        String p = periyot.trim().toUpperCase(Locale.ROOT);
        if (!PERIYOTLAR.contains(p)) throw new BusinessException("Gecersiz periyot: " + periyot);
        return p;
    }

    private Plan planBul(Long sirketId, Long id) {
        return planRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", id));
    }

    private Map<String, Object> planMap(Plan p, long aboneSayisi) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("ad", p.getAd());
        m.put("aciklama", p.getAciklama());
        m.put("tutar", p.getTutar());
        m.put("paraBirimi", p.getParaBirimi());
        m.put("periyot", p.getPeriyot());
        m.put("kdvOrani", p.getKdvOrani());
        m.put("aktif", p.getAktif());
        m.put("aboneSayisi", aboneSayisi);
        return m;
    }

    // ---------------------------------------------------------------- abonelikler

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> abonelikler(Long sirketId, String durum, String q, Long planId,
                                                 int sayfa, int boyut) {
        int s = Math.max(sayfa, 0);
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        String durumNorm = durum == null || durum.isBlank() ? null : durum.trim().toUpperCase(Locale.ROOT);
        String desen = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";

        List<Long> eslesenCariIdleri = List.of();
        if (desen != null) {
            String qKucuk = q.trim().toLowerCase(Locale.ROOT);
            eslesenCariIdleri = cariRepo.findBySirketIdOrderByAdAsc(sirketId).stream()
                    .filter(c -> c.getAd() != null && c.getAd().toLowerCase(Locale.ROOT).contains(qKucuk))
                    .map(CariHesap::getId).toList();
        }
        List<Long> cariIdler = eslesenCariIdleri;

        Specification<Abonelik> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (durumNorm != null) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (planId != null) kosullar.add(cb.equal(root.get("planId"), planId));
            if (desen != null) {
                Predicate aboneNoPred = cb.like(cb.lower(root.<String>get("aboneNo")), desen, '\\');
                if (cariIdler.isEmpty()) {
                    kosullar.add(aboneNoPred);
                } else {
                    kosullar.add(cb.or(aboneNoPred, root.<Long>get("cariId").in(cariIdler)));
                }
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Abonelik> sonuc = abonelikRepo.findAll(spec, pageable);
        Map<Long, Plan> planlar = new HashMap<>();
        for (Plan p : planRepo.findBySirketIdOrderByIdAsc(sirketId)) planlar.put(p.getId(), p);
        Map<Long, String> cariAdlar = cariAdHaritasi(sonuc.getContent());
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Abonelik a : sonuc.getContent()) {
            icerik.add(abonelikMap(a, cariAdlar.get(a.getCariId()),
                    planlar.get(a.getPlanId()) != null ? planlar.get(a.getPlanId()).getAd() : null));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> abonelikOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Abonelik bilgileri zorunludur");
        Long cariId = uzun(body.get("cariId"));
        if (cariId == null) throw new BusinessException("Cari secimi zorunludur");
        Long planId = uzun(body.get("planId"));
        if (planId == null) throw new BusinessException("Plan secimi zorunludur");

        CariHesap cari = cariRepo.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("Cari hesap", cariId));
        if (!Objects.equals(cari.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Cari hesap bu sirkete ait degil");
        }
        Plan plan = planBul(sirketId, planId);

        LocalDate baslangic = tarih(body.get("baslangicTarihi"));
        if (baslangic == null) throw new BusinessException("Baslangic tarihi zorunludur");
        LocalDate bitis = tarih(body.get("bitisTarihi"));
        if (bitis != null && bitis.isBefore(baslangic)) {
            throw new BusinessException("Bitis tarihi baslangic tarihinden once olamaz");
        }
        BigDecimal fiyat = sayi(body.get("fiyat"));
        if (fiyat == null) fiyat = plan.getTutar();
        if (fiyat != null && fiyat.signum() < 0) throw new BusinessException("Fiyat negatif olamaz");
        Boolean otomatik = mantik(body.get("otomatikYenile"));

        Abonelik a = Abonelik.builder()
                .sirketId(sirketId)
                .aboneNo(seriNoServisi.abonelikNoUret(sirketId))
                .cariId(cariId)
                .planId(planId)
                .baslangicTarihi(baslangic)
                .bitisTarihi(bitis)
                .sonrakiFaturaTarihi(baslangic)
                .durum("AKTIF")
                .otomatikYenile(otomatik != null ? otomatik : true)
                .fiyat(fiyat)
                .periyot(plan.getPeriyot())
                .kdvOrani(plan.getKdvOrani())
                .paraBirimi(plan.getParaBirimi() != null ? plan.getParaBirimi() : "TRY")
                .notlar(kisalt(metin(body.get("notlar")), 1000))
                .olusturanKullaniciId(kullaniciId)
                .build();
        a = abonelikRepo.save(a);
        olayKaydet(sirketId, a.getId(), "OLUSTURULDU", "Abonelik olusturuldu", kullaniciId);
        return abonelikMap(a, cari.getAd(), plan.getAd());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> abonelikDetay(Long sirketId, Long id) {
        Abonelik a = abonelikBul(sirketId, id);
        Plan plan = a.getPlanId() != null ? planRepo.findById(a.getPlanId()).orElse(null) : null;
        CariHesap cari = a.getCariId() != null ? cariRepo.findById(a.getCariId()).orElse(null) : null;
        Map<String, Object> ab = abonelikMap(a,
                cari != null && Objects.equals(cari.getSirketId(), sirketId) ? cari.getAd() : null,
                plan != null && Objects.equals(plan.getSirketId(), sirketId) ? plan.getAd() : null);

        List<Map<String, Object>> faturalar = new ArrayList<>();
        for (AbonelikFatura f : faturaRepo.findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(sirketId, id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("faturaId", f.getFaturaId());
            m.put("faturaNumarasi", f.getFaturaNumarasi());
            m.put("donemBaslangic", f.getDonemBaslangic());
            m.put("donemBitis", f.getDonemBitis());
            m.put("tutar", f.getTutar());
            m.put("durum", f.getDurum());
            m.put("hataMesaji", f.getHataMesaji());
            m.put("olusturmaTarihi", f.getOlusturmaTarihi());
            faturalar.add(m);
        }

        List<Map<String, Object>> olaylar = new ArrayList<>();
        for (Olay o : olayRepo.findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(sirketId, id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("tur", o.getTur());
            m.put("aciklama", o.getAciklama());
            m.put("olusturmaTarihi", o.getOlusturmaTarihi());
            olaylar.add(m);
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("abonelik", ab);
        m.put("faturalar", faturalar);
        m.put("olaylar", olaylar);
        return m;
    }

    @Transactional
    public Map<String, Object> abonelikGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) body = Map.of();
        Abonelik a = abonelikBul(sirketId, id);
        if (body.containsKey("planId")) {
            Long yeniPlanId = uzun(body.get("planId"));
            if (yeniPlanId != null && !Objects.equals(yeniPlanId, a.getPlanId())) {
                Plan p = planBul(sirketId, yeniPlanId);
                a.setPlanId(p.getId());
                a.setPeriyot(p.getPeriyot());
                a.setKdvOrani(p.getKdvOrani());
                a.setParaBirimi(p.getParaBirimi() != null ? p.getParaBirimi() : "TRY");
            }
        }
        if (body.containsKey("fiyat")) {
            BigDecimal fiyat = sayi(body.get("fiyat"));
            if (fiyat != null) {
                if (fiyat.signum() < 0) throw new BusinessException("Fiyat negatif olamaz");
                a.setFiyat(fiyat);
            }
        }
        if (body.containsKey("otomatikYenile")) {
            Boolean otomatik = mantik(body.get("otomatikYenile"));
            if (otomatik != null) a.setOtomatikYenile(otomatik);
        }
        if (body.containsKey("bitisTarihi")) {
            LocalDate bitis = tarih(body.get("bitisTarihi"));
            if (bitis != null && a.getBaslangicTarihi() != null && bitis.isBefore(a.getBaslangicTarihi())) {
                throw new BusinessException("Bitis tarihi baslangic tarihinden once olamaz");
            }
            a.setBitisTarihi(bitis);
        }
        if (body.containsKey("notlar")) a.setNotlar(kisalt(metin(body.get("notlar")), 1000));
        a.setGuncellemeTarihi(LocalDateTime.now());
        a = abonelikRepo.save(a);
        return abonelikOzetMap(sirketId, a);
    }

    @Transactional
    public Map<String, Object> duraklat(Long sirketId, Long kullaniciId, Long id) {
        Abonelik a = abonelikBul(sirketId, id);
        if (!"AKTIF".equals(a.getDurum())) {
            throw new BusinessException("Sadece aktif abonelikler duraklatilabilir");
        }
        a.setDurum("DURAKLATILDI");
        a.setGuncellemeTarihi(LocalDateTime.now());
        a = abonelikRepo.save(a);
        olayKaydet(sirketId, a.getId(), "DURAKLATILDI", "Abonelik duraklatildi", kullaniciId);
        return abonelikOzetMap(sirketId, a);
    }

    @Transactional
    public Map<String, Object> devam(Long sirketId, Long kullaniciId, Long id) {
        Abonelik a = abonelikBul(sirketId, id);
        if (!"DURAKLATILDI".equals(a.getDurum())) {
            throw new BusinessException("Sadece duraklatilmis abonelikler devam ettirilebilir");
        }
        a.setDurum("AKTIF");
        a.setGuncellemeTarihi(LocalDateTime.now());
        a = abonelikRepo.save(a);
        olayKaydet(sirketId, a.getId(), "DEVAM_ETTIRILDI", "Abonelik devam ettirildi", kullaniciId);
        return abonelikOzetMap(sirketId, a);
    }

    @Transactional
    public Map<String, Object> iptal(Long sirketId, Long kullaniciId, Long id) {
        Abonelik a = abonelikBul(sirketId, id);
        if (!"AKTIF".equals(a.getDurum()) && !"DURAKLATILDI".equals(a.getDurum())) {
            throw new BusinessException("Bu abonelik iptal edilemez");
        }
        a.setDurum("IPTAL");
        a.setGuncellemeTarihi(LocalDateTime.now());
        a = abonelikRepo.save(a);
        olayKaydet(sirketId, a.getId(), "IPTAL_EDILDI", "Abonelik iptal edildi", kullaniciId);
        return abonelikOzetMap(sirketId, a);
    }

    // ---------------------------------------------------------------- fatura uretimi

    public Map<String, Object> faturaUret(Long sirketId, Long kullaniciId, Long id) {
        Abonelik a = abonelikBul(sirketId, id);
        if ("IPTAL".equals(a.getDurum())) {
            throw new BusinessException("Iptal edilmis abonelik icin fatura uretilemez");
        }
        if (a.getCariId() == null) throw new BusinessException("Abonelikte cari hesap tanimli degil");

        LocalDate donemBaslangic = a.getSonrakiFaturaTarihi() != null
                ? a.getSonrakiFaturaTarihi() : LocalDate.now();
        LocalDate sonraki = sonrakiTarih(donemBaslangic, a.getPeriyot());
        LocalDate donemBitis = sonraki.minusDays(1);
        String planAd = a.getPlanId() != null
                ? planRepo.findById(a.getPlanId()).map(Plan::getAd).orElse("Abonelik") : "Abonelik";
        BigDecimal fiyat = a.getFiyat() != null ? a.getFiyat() : BigDecimal.ZERO;
        String aciklama = "Abonelik: " + planAd + " (" + donemBaslangic + " - " + donemBitis + ")";

        FaturaKalemDTO kalem = FaturaKalemDTO.builder()
                .aciklama(aciklama)
                .adet(BigDecimal.ONE)
                .birimFiyat(fiyat)
                .kdvOrani(a.getKdvOrani())
                .iskontoOrani(BigDecimal.ZERO)
                .stokId(null)
                .build();
        FaturaDTO dto = FaturaDTO.builder()
                .cariHesapId(a.getCariId())
                .tur("SATIS")
                .durum("KESILDI")
                .tarih(LocalDate.now())
                .paraBirimi(a.getParaBirimi() != null ? a.getParaBirimi() : "TRY")
                .aciklama(aciklama)
                .kalemler(List.of(kalem))
                .build();

        try {
            FaturaDTO olusan = faturaService.faturaOlustur(dto, sirketId, kullaniciId, "Abonelik");
            Long faturaId = olusan != null ? olusan.getId() : null;
            String faturaNo = olusan != null ? olusan.getFaturaNumarasi() : null;

            a.setSonrakiFaturaTarihi(sonraki);
            a.setGuncellemeTarihi(LocalDateTime.now());
            abonelikRepo.save(a);

            AbonelikFatura af = AbonelikFatura.builder()
                    .sirketId(sirketId)
                    .abonelikId(a.getId())
                    .faturaId(faturaId)
                    .faturaNumarasi(kisalt(faturaNo, 50))
                    .donemBaslangic(donemBaslangic)
                    .donemBitis(donemBitis)
                    .tutar(fiyat)
                    .durum("OLUSTURULDU")
                    .build();
            faturaRepo.save(af);
            olayKaydet(sirketId, a.getId(), "FATURA_OLUSTURULDU",
                    "Fatura olusturuldu: " + (faturaNo != null ? faturaNo : "?"), kullaniciId);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("faturaId", faturaId);
            m.put("faturaNumarasi", faturaNo);
            m.put("tutar", fiyat);
            m.put("donemBaslangic", donemBaslangic);
            m.put("donemBitis", donemBitis);
            m.put("sonrakiFaturaTarihi", sonraki);
            return m;
        } catch (Exception e) {
            String mesaj = e.getMessage() != null ? e.getMessage() : "Bilinmeyen hata";
            try {
                AbonelikFatura af = AbonelikFatura.builder()
                        .sirketId(sirketId)
                        .abonelikId(a.getId())
                        .donemBaslangic(donemBaslangic)
                        .donemBitis(donemBitis)
                        .tutar(fiyat)
                        .durum("HATA")
                        .hataMesaji(kisalt(mesaj, 500))
                        .build();
                faturaRepo.save(af);
                olayKaydet(sirketId, a.getId(), "HATA", "Fatura uretilemedi: " + mesaj, kullaniciId);
            } catch (Exception kayitHata) {
                log.warn("Abonelik fatura hata kaydi yazilamadi (abonelik={}): {}", a.getId(), kayitHata.getMessage());
            }
            throw new BusinessException("Fatura olusturulamadi: " + mesaj);
        }
    }

    private LocalDate sonrakiTarih(LocalDate tarih, String periyot) {
        if (tarih == null) return LocalDate.now();
        String p = periyot == null ? "AYLIK" : periyot.toUpperCase(Locale.ROOT);
        return switch (p) {
            case "HAFTALIK" -> tarih.plusWeeks(1);
            case "CEYREKLIK" -> tarih.plusMonths(3);
            case "YILLIK" -> tarih.plusYears(1);
            default -> tarih.plusMonths(1);
        };
    }

    /** Zamanlanmis tarama: vadesi gelen otomatik yenilenen abonelikler icin fatura uretir. */
    public void vadesiGelenleriIsle(Long sirketId) {
        LocalDate bugun = LocalDate.now();
        List<Abonelik> bitenler = abonelikRepo
                .findBySirketIdAndDurumAndOtomatikYenileFalseAndBitisTarihiLessThan(sirketId, "AKTIF", bugun);
        if (bitenler != null) {
            for (Abonelik a : bitenler) {
                try {
                    a.setDurum("BITTI");
                    a.setGuncellemeTarihi(LocalDateTime.now());
                    abonelikRepo.save(a);
                    olayKaydet(sirketId, a.getId(), "BITTI", "Abonelik bitis tarihi gecti", null);
                } catch (Exception e) {
                    log.warn("Abonelik bitirilemedi (abonelik={}): {}", a.getId(), e.getMessage());
                }
            }
        }
        List<Abonelik> vadesiGelen = abonelikRepo
                .findBySirketIdAndDurumAndOtomatikYenileTrueAndSonrakiFaturaTarihiLessThanEqual(
                        sirketId, "AKTIF", bugun);
        if (vadesiGelen != null) {
            for (Abonelik a : vadesiGelen) {
                try {
                    faturaUret(sirketId, null, a.getId());
                } catch (Exception e) {
                    log.warn("Otomatik abonelik faturasi uretilemedi (abonelik={}): {}", a.getId(), e.getMessage());
                }
            }
        }
    }

    // ---------------------------------------------------------------- cariler

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cariler(Long sirketId, String q) {
        String desen = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        List<CariHesap> cariler = cariRepo.findBySirketIdAndAktifTrueOrderByAdAsc(sirketId);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        if (cariler == null) return sonuc;
        for (CariHesap c : cariler) {
            if (sonuc.size() >= 50) break;
            if (desen != null) {
                boolean eslesir = (c.getAd() != null && c.getAd().toLowerCase(Locale.ROOT).contains(desen))
                        || (c.getEmail() != null && c.getEmail().toLowerCase(Locale.ROOT).contains(desen))
                        || (c.getTelefon() != null && c.getTelefon().toLowerCase(Locale.ROOT).contains(desen));
                if (!eslesir) continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("ad", c.getAd());
            m.put("email", c.getEmail());
            m.put("telefon", c.getTelefon());
            m.put("bakiye", c.getBakiye());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- yardimcilar

    private Abonelik abonelikBul(Long sirketId, Long id) {
        return abonelikRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Abonelik", id));
    }

    private void olayKaydet(Long sirketId, Long abonelikId, String tur, String aciklama, Long kullaniciId) {
        olayRepo.save(Olay.builder()
                .sirketId(sirketId)
                .abonelikId(abonelikId)
                .tur(tur)
                .aciklama(kisalt(aciklama, 500))
                .kullaniciId(kullaniciId)
                .build());
    }

    private Map<String, Object> abonelikOzetMap(Long sirketId, Abonelik a) {
        Plan plan = a.getPlanId() != null ? planRepo.findById(a.getPlanId()).orElse(null) : null;
        CariHesap cari = a.getCariId() != null ? cariRepo.findById(a.getCariId()).orElse(null) : null;
        return abonelikMap(a,
                cari != null && Objects.equals(cari.getSirketId(), sirketId) ? cari.getAd() : null,
                plan != null && Objects.equals(plan.getSirketId(), sirketId) ? plan.getAd() : null);
    }

    private Map<String, Object> abonelikMap(Abonelik a, String cariAd, String planAd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("aboneNo", a.getAboneNo());
        m.put("cariId", a.getCariId());
        m.put("cariAd", cariAd);
        m.put("planId", a.getPlanId());
        m.put("planAd", planAd);
        m.put("baslangicTarihi", a.getBaslangicTarihi());
        m.put("bitisTarihi", a.getBitisTarihi());
        m.put("sonrakiFaturaTarihi", a.getSonrakiFaturaTarihi());
        m.put("durum", a.getDurum());
        m.put("otomatikYenile", a.getOtomatikYenile());
        m.put("fiyat", a.getFiyat());
        m.put("periyot", a.getPeriyot());
        m.put("kdvOrani", a.getKdvOrani());
        m.put("paraBirimi", a.getParaBirimi());
        m.put("notlar", a.getNotlar());
        m.put("olusturmaTarihi", a.getOlusturmaTarihi());
        return m;
    }

    private Map<Long, String> cariAdHaritasi(List<Abonelik> liste) {
        List<Long> idler = liste.stream().map(Abonelik::getCariId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> harita = new HashMap<>();
        if (idler.isEmpty()) return harita;
        for (CariHesap c : cariRepo.findAllById(idler)) {
            harita.put(c.getId(), c.getAd());
        }
        return harita;
    }

    static String metin(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    static String kisalt(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    static String kacisLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    static BigDecimal sayi(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal bd) return bd;
        if (v instanceof Number n) return new BigDecimal(n.toString());
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz sayisal deger: " + v);
        }
    }

    static Long uzun(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz sayisal deger: " + v);
        }
    }

    static Boolean mantik(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        if ("true".equalsIgnoreCase(s)) return true;
        if ("false".equalsIgnoreCase(s)) return false;
        throw new BusinessException("Gecersiz mantiksal deger: " + v);
    }

    static LocalDate tarih(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate ld) return ld;
        if (v instanceof java.sql.Date sd) return sd.toLocalDate();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz tarih: " + v);
        }
    }

    static LocalDateTime tarihSaat(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime ldt) return ldt;
        if (v instanceof LocalDate ld) return ld.atStartOfDay();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        if (s.length() == 10) return LocalDate.parse(s).atStartOfDay();
        if (s.endsWith("Z")) s = s.substring(0, s.length() - 1);
        s = s.replace(' ', 'T');
        try {
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            try {
                return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s).atStartOfDay();
            } catch (Exception ex) {
                throw new BusinessException("Gecersiz tarih/saat: " + v);
            }
        }
    }
}
