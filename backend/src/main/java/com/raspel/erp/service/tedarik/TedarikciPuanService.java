package com.raspel.erp.service.tedarik;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.tedarik.Rfq;
import com.raspel.erp.entity.tedarik.RfqTedarikci;
import com.raspel.erp.entity.tedarik.TedarikciPuan;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.tedarik.RfqRepository;
import com.raspel.erp.repository.tedarik.RfqTedarikciRepository;
import com.raspel.erp.repository.tedarik.TedarikciPuanRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

/** Tedarikci performans (puan) yonetimi ve tedarikci ozeti. */
@Service
@RequiredArgsConstructor
public class TedarikciPuanService {

    private final TedarikciPuanRepository puanRepo;
    private final RfqTedarikciRepository rfqTedarikciRepo;
    private final RfqRepository rfqRepo;
    private final SatinalmaSiparisRepository siparisRepo;
    private final CariHesapRepository cariRepo;
    private final KullaniciRepository kullaniciRepo;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> tedarikciler(Long sirketId, String q) {
        sirketZorunlu(sirketId);
        List<SatinalmaSiparis> siparisler = siparisRepo.findBySirketId(sirketId);
        List<RfqTedarikci> davetler = rfqTedarikciRepo.findBySirketId(sirketId);
        List<TedarikciPuan> puanlar = puanRepo.findBySirketId(sirketId);

        Map<Long, Long> siparisSayilari = new HashMap<>();
        for (SatinalmaSiparis s : siparisler) {
            if (s.getCariHesapId() != null) {
                siparisSayilari.merge(s.getCariHesapId(), 1L, Long::sum);
            }
        }
        Map<Long, Set<Long>> rfqSetleri = new HashMap<>();
        Map<Long, Set<Long>> kazanilanRfqSetleri = new HashMap<>();
        for (RfqTedarikci t : davetler) {
            if (t.getCariId() == null) continue;
            rfqSetleri.computeIfAbsent(t.getCariId(), x -> new HashSet<>()).add(t.getRfqId());
            if ("KAZANDI".equals(t.getDurum())) {
                kazanilanRfqSetleri.computeIfAbsent(t.getCariId(), x -> new HashSet<>()).add(t.getRfqId());
            }
        }
        Map<Long, List<TedarikciPuan>> puanGruplari = new HashMap<>();
        for (TedarikciPuan p : puanlar) {
            if (p.getCariId() != null) {
                puanGruplari.computeIfAbsent(p.getCariId(), x -> new ArrayList<>()).add(p);
            }
        }
        Set<Long> evren = new HashSet<>();
        evren.addAll(siparisSayilari.keySet());
        evren.addAll(rfqSetleri.keySet());
        if (evren.isEmpty()) return List.of();

        String arama = q == null ? null : q.trim().toLowerCase(Locale.ROOT);
        List<CariHesap> cariler = new ArrayList<>();
        for (CariHesap c : cariRepo.findAllById(evren)) {
            if (!Objects.equals(c.getSirketId(), sirketId)) continue;
            if (arama != null && !arama.isEmpty()
                    && (c.getAd() == null || !c.getAd().toLowerCase(Locale.ROOT).contains(arama))) {
                continue;
            }
            cariler.add(c);
        }
        cariler.sort((a, b) -> {
            String aa = a.getAd() == null ? "" : a.getAd();
            String bb = b.getAd() == null ? "" : b.getAd();
            return aa.compareToIgnoreCase(bb);
        });

        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (CariHesap c : cariler) {
            if (sonuc.size() >= 100) break;
            List<TedarikciPuan> liste = puanGruplari.getOrDefault(c.getId(), List.of());
            BigDecimal ortalama = null;
            if (!liste.isEmpty()) {
                BigDecimal toplam = BigDecimal.ZERO;
                for (TedarikciPuan p : liste) {
                    if (p.getPuan() != null) toplam = toplam.add(BigDecimal.valueOf(p.getPuan()));
                }
                ortalama = toplam.divide(BigDecimal.valueOf(liste.size()), 2, RoundingMode.HALF_UP);
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cariId", c.getId());
            m.put("ad", c.getAd());
            m.put("rfqSayisi", rfqSetleri.getOrDefault(c.getId(), Set.of()).size());
            m.put("kazanilanRfq", (long) kazanilanRfqSetleri.getOrDefault(c.getId(), Set.of()).size());
            m.put("siparisSayisi", siparisSayilari.getOrDefault(c.getId(), 0L));
            m.put("ortalamaPuan", ortalama);
            m.put("puanSayisi", (long) liste.size());
            sonuc.add(m);
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> puanlar(Long sirketId, Long cariId, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        Page<TedarikciPuan> sayfaSonuc = cariId != null
                ? puanRepo.findBySirketIdAndCariId(sirketId, cariId, pageable)
                : puanRepo.findBySirketId(sirketId, pageable);
        List<TedarikciPuan> icerik = sayfaSonuc.getContent();
        if (icerik.isEmpty()) return new PageImpl<>(List.of(), pageable, sayfaSonuc.getTotalElements());

        Map<Long, String> cariAdlar = cariAdMap(icerik.stream().map(TedarikciPuan::getCariId).toList());
        Map<Long, String> rfqNolar = new HashMap<>();
        Set<Long> rfqIds = new HashSet<>();
        for (TedarikciPuan p : icerik) if (p.getRfqId() != null) rfqIds.add(p.getRfqId());
        if (!rfqIds.isEmpty()) {
            for (Rfq r : rfqRepo.findAllById(rfqIds)) rfqNolar.put(r.getId(), r.getRfqNo());
        }
        Map<Long, String> kullaniciAdlar = new HashMap<>();
        Set<Long> kullaniciIds = new HashSet<>();
        for (TedarikciPuan p : icerik) {
            if (p.getOlusturanKullaniciId() != null) kullaniciIds.add(p.getOlusturanKullaniciId());
        }
        if (!kullaniciIds.isEmpty()) {
            for (Kullanici k : kullaniciRepo.findAllById(kullaniciIds)) {
                kullaniciAdlar.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank()
                        ? k.getDisplayName() : k.getUsername());
            }
        }

        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (TedarikciPuan p : icerik) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("cariId", p.getCariId());
            m.put("cariAd", cariAdlar.get(p.getCariId()));
            m.put("rfqId", p.getRfqId());
            m.put("rfqNo", p.getRfqId() != null ? rfqNolar.get(p.getRfqId()) : null);
            m.put("puan", p.getPuan());
            m.put("not", p.getPuanNotu());
            m.put("olusturanAd", p.getOlusturanKullaniciId() != null
                    ? kullaniciAdlar.get(p.getOlusturanKullaniciId()) : null);
            m.put("olusturmaTarihi", p.getOlusturmaTarihi());
            sonuc.add(m);
        }
        return new PageImpl<>(sonuc, pageable, sayfaSonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> puanOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Puan bilgileri zorunludur");
        Long cariId = sayi(body.get("cariId"));
        if (cariId == null) throw new BusinessException("Cari zorunludur");
        CariHesap cari = cariRepo.findById(cariId)
                .orElseThrow(() -> new BusinessException("Cari bulunamadi: " + cariId));
        if (!Objects.equals(cari.getSirketId(), sirketId)) {
            throw new BusinessException("Cari bu sirkete ait degil: " + cariId);
        }
        Long rfqId = sayi(body.get("rfqId"));
        Rfq rfq = null;
        if (rfqId != null) {
            rfq = rfqRepo.findById(rfqId)
                    .orElseThrow(() -> new ResourceNotFoundException("RFQ", rfqId));
            if (!Objects.equals(rfq.getSirketId(), sirketId)) {
                throw new ResourceNotFoundException("RFQ", rfqId);
            }
        }
        Integer puan = tamSayi(body.get("puan"));
        if (puan == null || puan < 1 || puan > 5) {
            throw new BusinessException("Puan 1-5 arasinda olmalidir");
        }
        String not = metin(body.get("not"));
        LocalDateTime now = LocalDateTime.now();
        TedarikciPuan kayit = puanRepo.save(TedarikciPuan.builder()
                .sirketId(sirketId)
                .cariId(cariId)
                .rfqId(rfqId)
                .puan(puan)
                .puanNotu(not == null || not.length() <= 500 ? not : not.substring(0, 500))
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .build());

        String kullaniciAd = null;
        if (kullaniciId != null) {
            kullaniciAd = kullaniciRepo.findById(kullaniciId).map(k ->
                    k.getDisplayName() != null && !k.getDisplayName().isBlank()
                            ? k.getDisplayName() : k.getUsername()).orElse(null);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", kayit.getId());
        m.put("cariId", kayit.getCariId());
        m.put("cariAd", cari.getAd());
        m.put("rfqId", kayit.getRfqId());
        m.put("rfqNo", rfq != null ? rfq.getRfqNo() : null);
        m.put("puan", kayit.getPuan());
        m.put("not", kayit.getPuanNotu());
        m.put("olusturanAd", kullaniciAd);
        m.put("olusturmaTarihi", kayit.getOlusturmaTarihi());
        return m;
    }

    private Map<Long, String> cariAdMap(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        Set<Long> temiz = new HashSet<>();
        for (Long id : ids) if (id != null) temiz.add(id);
        if (temiz.isEmpty()) return map;
        for (CariHesap c : cariRepo.findAllById(temiz)) map.put(c.getId(), c.getAd());
        return map;
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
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
}
