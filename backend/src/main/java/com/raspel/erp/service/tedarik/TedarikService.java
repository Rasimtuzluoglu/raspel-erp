package com.raspel.erp.service.tedarik;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.tedarik.Rfq;
import com.raspel.erp.entity.tedarik.RfqKalem;
import com.raspel.erp.entity.tedarik.RfqTedarikci;
import com.raspel.erp.entity.tedarik.RfqTeklif;
import com.raspel.erp.entity.tedarik.RfqTeklifKalem;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.tedarik.RfqKalemRepository;
import com.raspel.erp.repository.tedarik.RfqRepository;
import com.raspel.erp.repository.tedarik.RfqTedarikciRepository;
import com.raspel.erp.repository.tedarik.RfqTeklifKalemRepository;
import com.raspel.erp.repository.tedarik.RfqTeklifRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import com.raspel.erp.service.sistem.EmailService;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Tedarik merkezi: RFQ yasam dongusu, tedarikci teklifleri ve public teklif toplama. */
@Service
@RequiredArgsConstructor
@Slf4j
public class TedarikService {

    public static final List<String> TEKLIF_DURUMLARI = List.of("VERILDI", "KAZANDI", "KAYBETTI");

    private final RfqRepository rfqRepo;
    private final RfqKalemRepository rfqKalemRepo;
    private final RfqTedarikciRepository rfqTedarikciRepo;
    private final RfqTeklifRepository rfqTeklifRepo;
    private final RfqTeklifKalemRepository rfqTeklifKalemRepo;
    private final CariHesapRepository cariRepo;
    private final KullaniciRepository kullaniciRepo;
    private final SeriNoServisi seriNoServisi;
    private final EmailService emailService;
    private final SatinalmaSiparisRepository satinalmaSiparisRepo;
    private final SatinalmaSiparisKalemRepository satinalmaSiparisKalemRepo;

    // ---------------------------------------------------------------- cariler

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cariler(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        List<CariHesap> cariler = cariRepo.tedarikciAra(sirketId, desen(q), PageRequest.of(0, 50));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (CariHesap c : cariler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("ad", c.getAd());
            m.put("email", c.getEmail());
            m.put("telefon", c.getTelefon());
            sonuc.add(m);
        }
        return sonuc;
    }

    // ---------------------------------------------------------------- rfq sorgular

    @Transactional(readOnly = true)
    public Map<String, Object> rfqOzet(Long sirketId) {
        sirketZorunlu(sirketId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("taslak", rfqRepo.countBySirketIdAndDurum(sirketId, "TASLAK"));
        m.put("teklifToplaniyor", rfqRepo.countBySirketIdAndDurum(sirketId, "TEKLIF_TOPLANIYOR"));
        m.put("degerlendirme", rfqRepo.countBySirketIdAndDurum(sirketId, "DEGERLENDIRME"));
        m.put("sipariseDonustu", rfqRepo.countBySirketIdAndDurum(sirketId, "SIPARISE_DONUSTU"));
        m.put("iptal", rfqRepo.countBySirketIdAndDurum(sirketId, "IPTAL"));
        m.put("toplam", rfqRepo.countBySirketId(sirketId));
        return m;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> rfqListe(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        String durumNorm = normalize(durum);
        String desen = desen(q);

        Specification<Rfq> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("rfqNo")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Rfq> sonuc = rfqRepo.findAll(spec, pageable);
        List<Rfq> rfqler = sonuc.getContent();
        if (rfqler.isEmpty()) return new PageImpl<>(List.of(), pageable, sonuc.getTotalElements());

        List<Long> ids = rfqler.stream().map(Rfq::getId).toList();
        Map<Long, List<RfqTedarikci>> tedarikciMap = new HashMap<>();
        for (RfqTedarikci t : rfqTedarikciRepo.findByRfqIdIn(ids)) {
            tedarikciMap.computeIfAbsent(t.getRfqId(), k -> new ArrayList<>()).add(t);
        }
        Map<Long, List<RfqTeklif>> teklifMap = new HashMap<>();
        for (RfqTeklif t : rfqTeklifRepo.findByRfqIdIn(ids)) {
            if (TEKLIF_DURUMLARI.contains(t.getDurum())) {
                teklifMap.computeIfAbsent(t.getRfqId(), k -> new ArrayList<>()).add(t);
            }
        }

        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Rfq r : rfqler) {
            List<RfqTeklif> teklifler = teklifMap.getOrDefault(r.getId(), List.of());
            BigDecimal enIyi = null;
            for (RfqTeklif t : teklifler) {
                if (t.getGenelToplam() == null) continue;
                if (!"VERILDI".equals(t.getDurum()) && !"KAZANDI".equals(t.getDurum())) continue;
                if (enIyi == null || t.getGenelToplam().compareTo(enIyi) < 0) enIyi = t.getGenelToplam();
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("rfqNo", r.getRfqNo());
            m.put("baslik", r.getBaslik());
            m.put("durum", r.getDurum());
            m.put("sonTeklifTarihi", r.getSonTeklifTarihi());
            m.put("tedarikciSayisi", tedarikciMap.getOrDefault(r.getId(), List.of()).size());
            m.put("teklifSayisi", teklifler.size());
            m.put("enIyiToplam", enIyi);
            m.put("olusturmaTarihi", r.getOlusturmaTarihi());
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> rfqDetay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Rfq rfq = rfqBul(sirketId, id);
        List<RfqKalem> kalemler = rfqKalemRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        List<RfqTedarikci> tedarikciler = rfqTedarikciRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        List<RfqTeklif> teklifler = rfqTeklifRepo.findByRfqIdAndDurumInOrderByIdAsc(rfq.getId(), TEKLIF_DURUMLARI);

        Set<Long> cariIds = new HashSet<>();
        for (RfqTedarikci t : tedarikciler) if (t.getCariId() != null) cariIds.add(t.getCariId());
        for (RfqTeklif t : teklifler) if (t.getCariId() != null) cariIds.add(t.getCariId());
        Map<Long, String> cariAdlar = cariAdMap(cariIds);

        Map<Long, List<RfqTeklifKalem>> teklifKalemMap = new HashMap<>();
        if (!teklifler.isEmpty()) {
            List<Long> teklifIds = teklifler.stream().map(RfqTeklif::getId).toList();
            for (RfqTeklifKalem tk : rfqTeklifKalemRepo.findByTeklifIdIn(teklifIds)) {
                teklifKalemMap.computeIfAbsent(tk.getTeklifId(), k -> new ArrayList<>()).add(tk);
            }
        }

        Map<String, Object> rMap = new LinkedHashMap<>();
        rMap.put("id", rfq.getId());
        rMap.put("rfqNo", rfq.getRfqNo());
        rMap.put("baslik", rfq.getBaslik());
        rMap.put("aciklama", rfq.getAciklama());
        rMap.put("talepId", rfq.getTalepId());
        rMap.put("sonTeklifTarihi", rfq.getSonTeklifTarihi());
        rMap.put("durum", rfq.getDurum());
        rMap.put("olusturanAd", rfq.getOlusturanKullaniciId() != null
                ? kullaniciAdBul(rfq.getOlusturanKullaniciId()) : null);
        rMap.put("olusturmaTarihi", rfq.getOlusturmaTarihi());
        rMap.put("guncellemeTarihi", rfq.getGuncellemeTarihi());

        List<Map<String, Object>> kalemList = new ArrayList<>();
        for (RfqKalem k : kalemler) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("stokId", k.getStokId());
            km.put("aciklama", k.getAciklama());
            km.put("miktar", k.getMiktar());
            km.put("birim", k.getBirim());
            km.put("hedefFiyat", k.getHedefFiyat());
            kalemList.add(km);
        }

        boolean linkAktif = !"IPTAL".equals(rfq.getDurum()) && !"SIPARISE_DONUSTU".equals(rfq.getDurum());
        List<Map<String, Object>> tedarikciList = new ArrayList<>();
        for (RfqTedarikci t : tedarikciler) {
            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("id", t.getId());
            tm.put("cariId", t.getCariId());
            tm.put("cariAd", cariAdlar.get(t.getCariId()));
            tm.put("durum", t.getDurum());
            tm.put("teklifLinki", linkAktif && t.getToken() != null ? "/tedarik/teklif/" + t.getToken() : null);
            tm.put("gonderimTarihi", t.getGonderimTarihi());
            tm.put("teklifVermeTarihi", t.getTeklifVermeTarihi());
            tedarikciList.add(tm);
        }

        List<Map<String, Object>> teklifList = new ArrayList<>();
        for (RfqTeklif t : teklifler) {
            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("id", t.getId());
            tm.put("rfqTedarikciId", t.getRfqTedarikciId());
            tm.put("cariId", t.getCariId());
            tm.put("cariAd", cariAdlar.get(t.getCariId()));
            tm.put("paraBirimi", t.getParaBirimi());
            tm.put("gecerlilikTarihi", t.getGecerlilikTarihi());
            tm.put("teslimSuresiGun", t.getTeslimSuresiGun());
            tm.put("genelToplam", t.getGenelToplam());
            tm.put("notlar", t.getNotlar());
            tm.put("durum", t.getDurum());
            List<Map<String, Object>> tkList = new ArrayList<>();
            for (RfqTeklifKalem tk : teklifKalemMap.getOrDefault(t.getId(), List.of())) {
                Map<String, Object> tkm = new LinkedHashMap<>();
                tkm.put("id", tk.getId());
                tkm.put("rfqKalemId", tk.getRfqKalemId());
                tkm.put("birimFiyat", tk.getBirimFiyat());
                tkm.put("miktar", tk.getMiktar());
                tkm.put("kdvOrani", tk.getKdvOrani());
                tkm.put("toplam", tk.getToplam());
                tkm.put("markaModel", tk.getMarkaModel());
                tkm.put("teslimSuresiGun", tk.getTeslimSuresiGun());
                tkList.add(tkm);
            }
            tm.put("kalemler", tkList);
            teklifList.add(tm);
        }

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("rfq", rMap);
        sonuc.put("kalemler", kalemList);
        sonuc.put("tedarikciler", tedarikciList);
        sonuc.put("teklifler", teklifList);
        return sonuc;
    }

    // ---------------------------------------------------------------- rfq yazma

    @Transactional
    public Map<String, Object> rfqOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("RFQ bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("RFQ basligi zorunludur");

        List<Map<String, Object>> kalemler = mapListesi(body.get("kalemler"));
        if (kalemler.isEmpty()) throw new BusinessException("RFQ en az bir kalem icermelidir");
        List<Long> cariIdler = cariIdListesi(body.get("tedarikciler"));
        if (cariIdler.isEmpty()) throw new BusinessException("RFQ en az bir tedarikci icermelidir");
        for (Long cariId : cariIdler) cariBul(sirketId, cariId);

        LocalDateTime now = LocalDateTime.now();
        Rfq rfq = rfqRepo.save(Rfq.builder()
                .sirketId(sirketId)
                .rfqNo(seriNoServisi.rfqNoUret(sirketId))
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .talepId(sayi(body.get("talepId")))
                .sonTeklifTarihi(tarih(body.get("sonTeklifTarihi")))
                .durum("TASLAK")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .guncellemeTarihi(now)
                .build());

        kalemleriKaydet(rfq, kalemler, now);
        for (Long cariId : cariIdler) {
            rfqTedarikciRepo.save(RfqTedarikci.builder()
                    .rfqId(rfq.getId())
                    .sirketId(sirketId)
                    .cariId(cariId)
                    .durum("DAVET_EDILDI")
                    .token(UUID.randomUUID().toString())
                    .olusturmaTarihi(now)
                    .build());
        }
        return rfqDetay(sirketId, rfq.getId());
    }

    @Transactional
    public Map<String, Object> rfqGuncelle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("RFQ bilgileri zorunludur");
        Rfq rfq = rfqBul(sirketId, id);
        if (!"TASLAK".equals(rfq.getDurum())) {
            throw new BusinessException("Yalnizca taslak durumundaki RFQ guncellenebilir");
        }
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("RFQ basligi zorunludur");

        List<Map<String, Object>> kalemler = mapListesi(body.get("kalemler"));
        if (kalemler.isEmpty()) throw new BusinessException("RFQ en az bir kalem icermelidir");
        List<Long> cariIdler = cariIdListesi(body.get("tedarikciler"));
        if (cariIdler.isEmpty()) throw new BusinessException("RFQ en az bir tedarikci icermelidir");
        for (Long cariId : cariIdler) cariBul(sirketId, cariId);

        LocalDateTime now = LocalDateTime.now();
        rfq.setBaslik(limit(baslik, 250));
        rfq.setAciklama(metin(body.get("aciklama")));
        rfq.setTalepId(sayi(body.get("talepId")));
        rfq.setSonTeklifTarihi(tarih(body.get("sonTeklifTarihi")));
        rfq.setGuncellemeTarihi(now);
        rfqRepo.save(rfq);

        rfqKalemRepo.deleteByRfqId(rfq.getId());
        rfqKalemRepo.flush();
        kalemleriKaydet(rfq, kalemler, now);

        List<RfqTedarikci> mevcutlar = rfqTedarikciRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        Map<Long, RfqTedarikci> mevcutMap = new LinkedHashMap<>();
        for (RfqTedarikci t : mevcutlar) mevcutMap.putIfAbsent(t.getCariId(), t);
        Set<Long> yeniIdler = new LinkedHashSet<>(cariIdler);
        for (RfqTedarikci t : mevcutlar) {
            if (!yeniIdler.contains(t.getCariId())) rfqTedarikciRepo.delete(t);
        }
        for (Long cariId : yeniIdler) {
            if (mevcutMap.containsKey(cariId)) continue;
            rfqTedarikciRepo.save(RfqTedarikci.builder()
                    .rfqId(rfq.getId())
                    .sirketId(sirketId)
                    .cariId(cariId)
                    .durum("DAVET_EDILDI")
                    .token(UUID.randomUUID().toString())
                    .olusturmaTarihi(now)
                    .build());
        }
        return rfqDetay(sirketId, rfq.getId());
    }

    @Transactional
    public Map<String, Object> rfqSil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Rfq rfq = rfqBul(sirketId, id);
        if (!"TASLAK".equals(rfq.getDurum())) {
            throw new BusinessException("Yalnizca taslak durumundaki RFQ silinebilir");
        }
        rfqKalemRepo.deleteByRfqId(rfq.getId());
        rfqTedarikciRepo.deleteByRfqId(rfq.getId());
        rfqRepo.delete(rfq);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("durum", "SILINDI");
        return sonuc;
    }

    @Transactional
    public Map<String, Object> rfqGonder(Long sirketId, Long kullaniciId, Long id) {
        sirketZorunlu(sirketId);
        Rfq rfq = rfqBul(sirketId, id);
        if ("IPTAL".equals(rfq.getDurum()) || "SIPARISE_DONUSTU".equals(rfq.getDurum())) {
            throw new BusinessException("Iptal edilmis veya siparise donusturulmus RFQ gonderilemez");
        }
        if (!"TASLAK".equals(rfq.getDurum()) && !"TEKLIF_TOPLANIYOR".equals(rfq.getDurum())) {
            throw new BusinessException("RFQ bu durumda gonderilemez: " + rfq.getDurum());
        }
        LocalDateTime now = LocalDateTime.now();
        List<RfqTedarikci> tedarikciler = rfqTedarikciRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        for (RfqTedarikci t : tedarikciler) {
            if (t.getToken() == null || t.getToken().isBlank()) {
                t.setToken(UUID.randomUUID().toString());
            }
            t.setGonderimTarihi(now);
            rfqTedarikciRepo.save(t);
        }
        rfq.setDurum("TEKLIF_TOPLANIYOR");
        rfq.setGuncellemeTarihi(now);
        rfqRepo.save(rfq);

        // Istege bagli bilgilendirme e-postasi; SMTP yoksa sessizce gecilir.
        for (RfqTedarikci t : tedarikciler) {
            try {
                CariHesap cari = cariRepo.findById(t.getCariId()).orElse(null);
                if (cari == null || cari.getEmail() == null || cari.getEmail().isBlank()) continue;
                String link = "/tedarik/teklif/" + t.getToken();
                String html = "<p>Sayin " + (cari.getAd() != null ? cari.getAd() : "") + ",</p>"
                        + "<p><strong>" + rfq.getRfqNo() + "</strong> numarali teklif talebi: "
                        + (rfq.getBaslik() != null ? rfq.getBaslik() : "") + "</p>"
                        + "<p>Teklif vermek icin baglanti: <a href=\"" + link + "\">" + link + "</a></p>";
                emailService.epostaHtmlGonder(cari.getEmail(), "Teklif Talebi: " + rfq.getBaslik(), html);
            } catch (Exception e) {
                log.debug("RFQ tedarikci e-postasi gonderilemedi: {}", e.getMessage());
            }
        }
        return rfqDetay(sirketId, rfq.getId());
    }

    @Transactional
    public Map<String, Object> rfqIptal(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        Rfq rfq = rfqBul(sirketId, id);
        if (!List.of("TASLAK", "TEKLIF_TOPLANIYOR", "DEGERLENDIRME").contains(rfq.getDurum())) {
            throw new BusinessException("RFQ bu durumda iptal edilemez: " + rfq.getDurum());
        }
        rfq.setDurum("IPTAL");
        rfq.setGuncellemeTarihi(LocalDateTime.now());
        rfqRepo.save(rfq);
        return rfqDetay(sirketId, rfq.getId());
    }

    @Transactional
    public Map<String, Object> rfqTeklifSec(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Teklif secimi zorunludur");
        Long teklifId = sayi(body.get("teklifId"));
        if (teklifId == null) throw new BusinessException("teklifId zorunludur");
        Rfq rfq = rfqBul(sirketId, id);
        if ("IPTAL".equals(rfq.getDurum()) || "SIPARISE_DONUSTU".equals(rfq.getDurum())) {
            throw new BusinessException("RFQ bu durumda teklif secilemez: " + rfq.getDurum());
        }
        RfqTeklif secilen = rfqTeklifRepo.findById(teklifId)
                .orElseThrow(() -> new ResourceNotFoundException("Teklif", teklifId));
        if (!Objects.equals(secilen.getRfqId(), rfq.getId())
                || !Objects.equals(secilen.getSirketId(), sirketId)) {
            throw new ResourceNotFoundException("Teklif", teklifId);
        }
        if (!"VERILDI".equals(secilen.getDurum())) {
            throw new BusinessException("Secilecek teklif VERILDI durumunda olmalidir");
        }
        LocalDateTime now = LocalDateTime.now();
        List<RfqTeklif> teklifler = rfqTeklifRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        for (RfqTeklif t : teklifler) {
            if (Objects.equals(t.getId(), secilen.getId())) {
                t.setDurum("KAZANDI");
                t.setGuncellemeTarihi(now);
                rfqTeklifRepo.save(t);
                tedarikciDurumGuncelle(t.getRfqTedarikciId(), "KAZANDI");
            } else if ("VERILDI".equals(t.getDurum())) {
                t.setDurum("KAYBETTI");
                t.setGuncellemeTarihi(now);
                rfqTeklifRepo.save(t);
                tedarikciDurumGuncelle(t.getRfqTedarikciId(), "KAYBETTI");
            }
        }
        rfq.setDurum("DEGERLENDIRME");
        rfq.setGuncellemeTarihi(now);
        rfqRepo.save(rfq);
        return rfqDetay(sirketId, rfq.getId());
    }

    @Transactional
    public Map<String, Object> rfqSipariseDonustur(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        Rfq rfq = rfqBul(sirketId, id);
        if ("IPTAL".equals(rfq.getDurum()) || "SIPARISE_DONUSTU".equals(rfq.getDurum())) {
            throw new BusinessException("RFQ bu durumda siparise donusturulemez: " + rfq.getDurum());
        }
        if (body != null && sayi(body.get("teklifId")) != null) {
            rfqTeklifSec(sirketId, id, body);
            rfq = rfqBul(sirketId, id);
        }
        RfqTeklif kazanan = null;
        for (RfqTeklif t : rfqTeklifRepo.findByRfqIdOrderByIdAsc(rfq.getId())) {
            if ("KAZANDI".equals(t.getDurum())) {
                kazanan = t;
                break;
            }
        }
        if (kazanan == null) throw new BusinessException("Kazanan teklif secilmemis");

        Map<Long, RfqKalem> rfqKalemMap = new HashMap<>();
        for (RfqKalem k : rfqKalemRepo.findByRfqIdOrderByIdAsc(rfq.getId())) rfqKalemMap.put(k.getId(), k);
        List<RfqTeklifKalem> teklifKalemler = rfqTeklifKalemRepo.findByTeklifIdOrderByIdAsc(kazanan.getId());
        if (teklifKalemler.isEmpty()) throw new BusinessException("Kazanan teklifte kalem bulunmamaktadir");

        LocalDateTime now = LocalDateTime.now();
        BigDecimal araToplam = BigDecimal.ZERO;
        BigDecimal kdvToplam = BigDecimal.ZERO;
        List<SatinalmaSiparisKalem> siparisKalemler = new ArrayList<>();
        for (RfqTeklifKalem tk : teklifKalemler) {
            RfqKalem rk = rfqKalemMap.get(tk.getRfqKalemId());
            BigDecimal miktar = rk != null && rk.getMiktar() != null ? rk.getMiktar() : nz(tk.getMiktar());
            BigDecimal birimFiyat = nz(tk.getBirimFiyat());
            BigDecimal kdvOrani = tk.getKdvOrani() != null ? tk.getKdvOrani() : new BigDecimal("20");
            BigDecimal net = miktar.multiply(birimFiyat).setScale(2, RoundingMode.HALF_UP);
            BigDecimal toplam = tk.getToplam() != null ? tk.getToplam() : kdvDahilToplam(miktar, birimFiyat, kdvOrani);
            BigDecimal kdv = toplam.subtract(net);
            if (kdv.signum() < 0) kdv = BigDecimal.ZERO;
            araToplam = araToplam.add(net);
            kdvToplam = kdvToplam.add(kdv);
            siparisKalemler.add(SatinalmaSiparisKalem.builder()
                    .stokId(rk != null ? rk.getStokId() : null)
                    .aciklama(rk != null && rk.getAciklama() != null ? rk.getAciklama() : (rk != null ? null : "Kalem " + tk.getRfqKalemId()))
                    .miktar(miktar)
                    .birim(rk != null ? rk.getBirim() : null)
                    .birimFiyat(birimFiyat)
                    .kdvOrani(kdvOrani)
                    .tutar(net)
                    .teslimAlinanMiktar(BigDecimal.ZERO)
                    .olusturmaTarihi(now)
                    .build());
        }
        araToplam = araToplam.setScale(2, RoundingMode.HALF_UP);
        kdvToplam = kdvToplam.setScale(2, RoundingMode.HALF_UP);
        BigDecimal genelToplam = kazanan.getGenelToplam() != null
                ? kazanan.getGenelToplam() : araToplam.add(kdvToplam);

        String siparisNo = seriNoServisi.satinalmaSiparisNoUret(sirketId);
        SatinalmaSiparis siparis = satinalmaSiparisRepo.save(SatinalmaSiparis.builder()
                .siparisNo(siparisNo)
                .tarih(LocalDate.now())
                .cariHesapId(kazanan.getCariId())
                .talepId(rfq.getTalepId())
                .durum("SIPARIS_VERILDI")
                .araToplam(araToplam)
                .kdv(kdvToplam)
                .genelToplam(genelToplam)
                .aciklama(limit("RFQ: " + rfq.getRfqNo() + " - " + rfq.getBaslik(), 500))
                .sirketId(sirketId)
                .paraBirimi(kazanan.getParaBirimi() != null && !kazanan.getParaBirimi().isBlank()
                        ? kazanan.getParaBirimi() : "TRY")
                .stokIslendi(false)
                .olusturmaTarihi(now)
                .build());
        for (SatinalmaSiparisKalem k : siparisKalemler) {
            k.setSiparisId(siparis.getId());
            satinalmaSiparisKalemRepo.save(k);
        }
        rfq.setDurum("SIPARISE_DONUSTU");
        rfq.setGuncellemeTarihi(now);
        rfqRepo.save(rfq);

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("siparisId", siparis.getId());
        sonuc.put("siparisNo", siparis.getSiparisNo());
        return sonuc;
    }

    // ---------------------------------------------------------------- public teklif

    @Transactional
    public Map<String, Object> publicTeklif(String token) {
        RfqTedarikci davet = tokenluDavet(token);
        Rfq rfq = rfqRepo.findById(davet.getRfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", davet.getRfqId()));
        List<RfqKalem> kalemler = rfqKalemRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        Optional<RfqTeklif> mevcutTeklif = rfqTeklifRepo.findByRfqTedarikciId(davet.getId());

        Map<String, Object> rMap = new LinkedHashMap<>();
        rMap.put("baslik", rfq.getBaslik());
        rMap.put("aciklama", rfq.getAciklama());
        rMap.put("sonTeklifTarihi", rfq.getSonTeklifTarihi());
        rMap.put("durum", rfq.getDurum());

        Map<String, Object> tMap = new LinkedHashMap<>();
        tMap.put("cariAd", cariAdMap(Set.of(davet.getCariId())).get(davet.getCariId()));

        List<Map<String, Object>> kalemList = new ArrayList<>();
        for (RfqKalem k : kalemler) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("aciklama", k.getAciklama());
            km.put("miktar", k.getMiktar());
            km.put("birim", k.getBirim());
            km.put("hedefFiyat", k.getHedefFiyat());
            kalemList.add(km);
        }

        Map<String, Object> teklifMap = null;
        if (mevcutTeklif.isPresent()) {
            RfqTeklif t = mevcutTeklif.get();
            teklifMap = new LinkedHashMap<>();
            teklifMap.put("id", t.getId());
            teklifMap.put("paraBirimi", t.getParaBirimi());
            teklifMap.put("gecerlilikTarihi", t.getGecerlilikTarihi());
            teklifMap.put("teslimSuresiGun", t.getTeslimSuresiGun());
            teklifMap.put("genelToplam", t.getGenelToplam());
            teklifMap.put("notlar", t.getNotlar());
            List<Map<String, Object>> tkList = new ArrayList<>();
            for (RfqTeklifKalem tk : rfqTeklifKalemRepo.findByTeklifIdOrderByIdAsc(t.getId())) {
                Map<String, Object> tkm = new LinkedHashMap<>();
                tkm.put("rfqKalemId", tk.getRfqKalemId());
                tkm.put("birimFiyat", tk.getBirimFiyat());
                tkm.put("kdvOrani", tk.getKdvOrani());
                tkm.put("markaModel", tk.getMarkaModel());
                tkm.put("teslimSuresiGun", tk.getTeslimSuresiGun());
                tkList.add(tkm);
            }
            teklifMap.put("kalemler", tkList);
        }

        String engel = uygunlukEngeli(rfq);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("rfq", rMap);
        sonuc.put("tedarikci", tMap);
        sonuc.put("kalemler", kalemList);
        sonuc.put("teklif", teklifMap);
        sonuc.put("teklifVerilebilir", engel == null);
        sonuc.put("durumMesaji", engel != null ? engel : "Teklif verebilirsiniz");
        return sonuc;
    }

    @Transactional
    public Map<String, Object> publicTeklifVer(String token, Map<String, Object> body) {
        RfqTedarikci davet = tokenluDavet(token);
        Rfq rfq = rfqRepo.findById(davet.getRfqId())
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", davet.getRfqId()));
        String engel = uygunlukEngeli(rfq);
        if (engel != null) throw new BusinessException(engel);
        if (body == null) throw new BusinessException("Teklif bilgileri zorunludur");

        List<RfqKalem> rfqKalemler = rfqKalemRepo.findByRfqIdOrderByIdAsc(rfq.getId());
        Map<Long, RfqKalem> rfqKalemMap = new HashMap<>();
        for (RfqKalem k : rfqKalemler) rfqKalemMap.put(k.getId(), k);

        List<Map<String, Object>> gelenKalemler = mapListesi(body.get("kalemler"));
        Map<Long, Map<String, Object>> gelenMap = new LinkedHashMap<>();
        for (Map<String, Object> km : gelenKalemler) {
            Long rfqKalemId = sayi(km.get("rfqKalemId"));
            if (rfqKalemId == null || !rfqKalemMap.containsKey(rfqKalemId)) {
                throw new BusinessException("Gecersiz rfqKalemId: " + rfqKalemId);
            }
            gelenMap.put(rfqKalemId, km);
        }
        for (RfqKalem rk : rfqKalemler) {
            if (!gelenMap.containsKey(rk.getId())) {
                throw new BusinessException("Tum RFQ kalemleri icin teklif satiri zorunludur");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal genelToplam = BigDecimal.ZERO;
        List<RfqTeklifKalem> teklifKalemler = new ArrayList<>();
        for (RfqKalem rk : rfqKalemler) {
            Map<String, Object> km = gelenMap.get(rk.getId());
            BigDecimal birimFiyat = ondalik(km.get("birimFiyat"));
            if (birimFiyat == null || birimFiyat.signum() < 0) {
                throw new BusinessException("Birim fiyat 0 veya buyuk olmalidir");
            }
            BigDecimal kdv = ondalik(km.get("kdvOrani"));
            if (kdv == null) kdv = new BigDecimal("20");
            if (kdv.signum() < 0 || kdv.compareTo(new BigDecimal("100")) > 0) {
                throw new BusinessException("KDV orani 0-100 arasinda olmalidir");
            }
            BigDecimal miktar = nz(rk.getMiktar());
            BigDecimal toplam = kdvDahilToplam(miktar, birimFiyat, kdv);
            genelToplam = genelToplam.add(toplam);
            teklifKalemler.add(RfqTeklifKalem.builder()
                    .rfqKalemId(rk.getId())
                    .sirketId(rfq.getSirketId())
                    .birimFiyat(birimFiyat)
                    .miktar(miktar)
                    .kdvOrani(kdv)
                    .toplam(toplam)
                    .markaModel(limit(nullIfBlank(metin(km.get("markaModel"))), 150))
                    .teslimSuresiGun(tamSayi(km.get("teslimSuresiGun")))
                    .build());
        }
        genelToplam = genelToplam.setScale(2, RoundingMode.HALF_UP);

        Optional<RfqTeklif> mevcut = rfqTeklifRepo.findByRfqTedarikciId(davet.getId());
        RfqTeklif teklif;
        if (mevcut.isPresent()) {
            teklif = mevcut.get();
            teklif.setParaBirimi(varsayilanParaBirimi(metin(body.get("paraBirimi"))));
            teklif.setGecerlilikTarihi(tarih(body.get("gecerlilikTarihi")));
            teklif.setTeslimSuresiGun(tamSayi(body.get("teslimSuresiGun")));
            teklif.setGenelToplam(genelToplam);
            teklif.setNotlar(limit(nullIfBlank(metin(body.get("notlar"))), 500));
            teklif.setDurum("VERILDI");
            teklif.setGuncellemeTarihi(now);
            teklif = rfqTeklifRepo.save(teklif);
            rfqTeklifKalemRepo.deleteByTeklifId(teklif.getId());
            rfqTeklifKalemRepo.flush();
        } else {
            teklif = rfqTeklifRepo.save(RfqTeklif.builder()
                    .rfqId(rfq.getId())
                    .rfqTedarikciId(davet.getId())
                    .sirketId(rfq.getSirketId())
                    .cariId(davet.getCariId())
                    .paraBirimi(varsayilanParaBirimi(metin(body.get("paraBirimi"))))
                    .gecerlilikTarihi(tarih(body.get("gecerlilikTarihi")))
                    .teslimSuresiGun(tamSayi(body.get("teslimSuresiGun")))
                    .genelToplam(genelToplam)
                    .notlar(limit(nullIfBlank(metin(body.get("notlar"))), 500))
                    .durum("VERILDI")
                    .olusturmaTarihi(now)
                    .guncellemeTarihi(now)
                    .build());
        }
        for (RfqTeklifKalem tk : teklifKalemler) {
            tk.setTeklifId(teklif.getId());
            rfqTeklifKalemRepo.save(tk);
        }
        davet.setDurum("TEKLIF_VERILDI");
        davet.setTeklifVermeTarihi(now);
        rfqTedarikciRepo.save(davet);

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("teklifId", teklif.getId());
        sonuc.put("genelToplam", genelToplam);
        sonuc.put("durum", "VERILDI");
        return sonuc;
    }

    // ---------------------------------------------------------------- yardimcilar

    private Rfq rfqBul(Long sirketId, Long id) {
        return rfqRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ", id));
    }

    private RfqTedarikci tokenluDavet(String token) {
        if (token == null || token.isBlank()) {
            throw new ResourceNotFoundException("Teklif daveti bulunamadi");
        }
        return rfqTedarikciRepo.findByToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Teklif daveti bulunamadi"));
    }

    private String uygunlukEngeli(Rfq rfq) {
        if ("IPTAL".equals(rfq.getDurum())) return "RFQ iptal edilmistir";
        if ("SIPARISE_DONUSTU".equals(rfq.getDurum())) return "RFQ siparise donusturulmustur";
        if ("TASLAK".equals(rfq.getDurum())) return "RFQ henuz gonderilmemistir";
        if (!"TEKLIF_TOPLANIYOR".equals(rfq.getDurum())) return "RFQ teklif toplama asamasi disindadir";
        if (rfq.getSonTeklifTarihi() != null && LocalDate.now().isAfter(rfq.getSonTeklifTarihi())) {
            return "Teklif verme suresi dolmustur";
        }
        return null;
    }

    private void kalemleriKaydet(Rfq rfq, List<Map<String, Object>> kalemler, LocalDateTime now) {
        for (Map<String, Object> km : kalemler) {
            BigDecimal miktar = ondalik(km.get("miktar"));
            if (miktar == null || miktar.signum() <= 0) {
                throw new BusinessException("Kalem miktari 0'dan buyuk olmalidir");
            }
            String aciklama = metin(km.get("aciklama"));
            if (aciklama == null || aciklama.isBlank()) {
                throw new BusinessException("Kalem aciklamasi zorunludur");
            }
            rfqKalemRepo.save(RfqKalem.builder()
                    .rfqId(rfq.getId())
                    .sirketId(rfq.getSirketId())
                    .stokId(sayi(km.get("stokId")))
                    .aciklama(limit(aciklama, 300))
                    .miktar(miktar)
                    .birim(limit(nullIfBlank(metin(km.get("birim"))), 20))
                    .hedefFiyat(ondalik(km.get("hedefFiyat")))
                    .olusturmaTarihi(now)
                    .build());
        }
    }

    private void tedarikciDurumGuncelle(Long rfqTedarikciId, String durum) {
        if (rfqTedarikciId == null) return;
        rfqTedarikciRepo.findById(rfqTedarikciId).ifPresent(t -> {
            t.setDurum(durum);
            rfqTedarikciRepo.save(t);
        });
    }

    private CariHesap cariBul(Long sirketId, Long cariId) {
        CariHesap cari = cariRepo.findById(cariId)
                .orElseThrow(() -> new BusinessException("Cari bulunamadi: " + cariId));
        if (!Objects.equals(cari.getSirketId(), sirketId)) {
            throw new BusinessException("Cari bu sirkete ait degil: " + cariId);
        }
        return cari;
    }

    private Map<Long, String> cariAdMap(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) return map;
        for (CariHesap c : cariRepo.findAllById(ids)) map.put(c.getId(), c.getAd());
        return map;
    }

    private String kullaniciAdBul(Long id) {
        return kullaniciRepo.findById(id).map(k -> k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername()).orElse(null);
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
    }

    private static BigDecimal kdvDahilToplam(BigDecimal miktar, BigDecimal birimFiyat, BigDecimal kdv) {
        BigDecimal carpan = BigDecimal.ONE.add(kdv.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        return miktar.multiply(birimFiyat).multiply(carpan).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String varsayilanParaBirimi(String s) {
        return s == null || s.isBlank() ? "TRY" : limit(s, 10);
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

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> mapListesi(Object v) {
        List<Map<String, Object>> sonuc = new ArrayList<>();
        if (!(v instanceof List<?> liste)) return sonuc;
        for (Object o : liste) {
            if (o instanceof Map<?, ?> m) sonuc.add((Map<String, Object>) m);
        }
        return sonuc;
    }

    private static List<Long> cariIdListesi(Object v) {
        Set<Long> sonuc = new LinkedHashSet<>();
        if (!(v instanceof List<?> liste)) return new ArrayList<>();
        for (Object o : liste) {
            if (o == null) continue;
            if (o instanceof Map<?, ?> m) {
                Object id = m.get("cariId");
                Long cid = sayi(id);
                if (cid != null) sonuc.add(cid);
            } else {
                Long cid = sayi(o);
                if (cid != null) sonuc.add(cid);
            }
        }
        return new ArrayList<>(sonuc);
    }
}
