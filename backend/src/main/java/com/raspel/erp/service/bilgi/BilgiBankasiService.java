package com.raspel.erp.service.bilgi;

import com.raspel.erp.entity.bilgi.Makale;
import com.raspel.erp.entity.bilgi.MakaleRevizyon;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.bilgi.MakaleRepository;
import com.raspel.erp.repository.bilgi.MakaleRevizyonRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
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
import java.util.Set;

/** Bilgi Bankasi / Wiki: makale yasam dongusu, surum gecmisi ve arama. */
@Service
@RequiredArgsConstructor
@Slf4j
public class BilgiBankasiService {

    public static final List<String> DURUMLAR = List.of("TASLAK", "YAYINDA", "ARSIV");
    public static final List<String> GORUNURLUKLER = List.of("SIRKET", "HERKESE_ACIK");
    public static final String VARSAYILAN_ILK_REVIZYON = "Ilk surum";

    private final MakaleRepository makaleRepo;
    private final MakaleRevizyonRepository revizyonRepo;
    private final KullaniciRepository kullaniciRepo;

    @Transactional
    public Page<Map<String, Object>> makaleler(Long sirketId, String durum, String kategori,
                                               String q, int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("guncellemeTarihi"),
                Sort.Order.desc("olusturmaTarihi"),
                Sort.Order.desc("id")));
        String durumNorm = normalize(durum);
        if (!durumNorm.isBlank() && !DURUMLAR.contains(durumNorm)) {
            throw new BusinessException("Gecersiz durum: " + durumNorm);
        }
        String kategoriTemiz = kategori != null && !kategori.isBlank() ? kategori.trim() : null;
        String desen = desen(q);
        Specification<Makale> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (kategoriTemiz != null) {
                kosullar.add(cb.equal(cb.lower(root.<String>get("kategori")),
                        kategoriTemiz.toLowerCase(Locale.ROOT)));
            }
            if (desen != null) {
                kosullar.add(cb.or(
                        cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("icerik")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("ozet")), desen, '\\'),
                        cb.like(cb.lower(root.<String>get("etiketler")), desen, '\\')));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<Makale> sonuc = makaleRepo.findAll(spec, pageable);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (Makale m : sonuc.getContent()) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", m.getId());
            mm.put("baslik", m.getBaslik());
            mm.put("ozet", m.getOzet());
            mm.put("kategori", m.getKategori());
            mm.put("etiketler", m.getEtiketler());
            mm.put("durum", m.getDurum());
            mm.put("gorunurluk", m.getGorunurluk());
            mm.put("guncellemeTarihi", m.getGuncellemeTarihi());
            mm.put("olusturmaTarihi", m.getOlusturmaTarihi());
            mm.put("goruntulenme", m.getGoruntulenme());
            icerik.add(mm);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> makaleDetay(Long sirketId, Long id) {
        return detayHesapla(sirketId, id, true);
    }

    private Map<String, Object> detayHesapla(Long sirketId, Long id, boolean goruntulenmeArtir) {
        Makale m = makaleBul(sirketId, id);
        if (goruntulenmeArtir && "YAYINDA".equals(m.getDurum())) {
            int mevcut = m.getGoruntulenme() != null ? m.getGoruntulenme() : 0;
            m.setGoruntulenme(mevcut + 1);
            m = makaleRepo.save(m);
        }
        List<MakaleRevizyon> revizyonlar = revizyonRepo.findByMakaleIdOrderBySurumNoDescIdDesc(m.getId());
        Set<Long> kullaniciIdleri = new HashSet<>();
        if (m.getOlusturanId() != null) kullaniciIdleri.add(m.getOlusturanId());
        if (m.getGuncelleyenId() != null) kullaniciIdleri.add(m.getGuncelleyenId());
        for (MakaleRevizyon r : revizyonlar) {
            if (r.getOlusturanId() != null) kullaniciIdleri.add(r.getOlusturanId());
        }
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdleri);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("baslik", m.getBaslik());
        map.put("ozet", m.getOzet());
        map.put("icerik", m.getIcerik());
        map.put("kategori", m.getKategori());
        map.put("etiketler", m.getEtiketler());
        map.put("durum", m.getDurum());
        map.put("gorunurluk", m.getGorunurluk());
        map.put("olusturanAd", m.getOlusturanId() != null ? adlar.get(m.getOlusturanId()) : null);
        map.put("guncelleyenAd", m.getGuncelleyenId() != null ? adlar.get(m.getGuncelleyenId()) : null);
        map.put("olusturmaTarihi", m.getOlusturmaTarihi());
        map.put("guncellemeTarihi", m.getGuncellemeTarihi());
        map.put("yayinTarihi", m.getYayinTarihi());
        map.put("goruntulenme", m.getGoruntulenme());
        List<Map<String, Object>> revList = new ArrayList<>();
        for (MakaleRevizyon r : revizyonlar) {
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("id", r.getId());
            rm.put("surumNo", r.getSurumNo());
            rm.put("baslik", r.getBaslik());
            rm.put("degisiklikNotu", r.getDegisiklikNotu());
            rm.put("olusturanAd", r.getOlusturanId() != null ? adlar.get(r.getOlusturanId()) : null);
            rm.put("olusturmaTarihi", r.getOlusturmaTarihi());
            revList.add(rm);
        }
        map.put("revizyonlar", revList);
        return map;
    }

    @Transactional
    public Map<String, Object> makaleOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Makale bilgileri zorunludur");
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Makale basligi zorunludur");
        String durum = normalize(metin(body.get("durum")));
        if (durum.isBlank()) durum = "TASLAK";
        if (!DURUMLAR.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
        String gorunurluk = normalize(metin(body.get("gorunurluk")));
        if (gorunurluk.isBlank()) gorunurluk = "SIRKET";
        if (!GORUNURLUKLER.contains(gorunurluk)) {
            throw new BusinessException("Gecersiz gorunurluk: " + gorunurluk);
        }
        String icerik = metinIcerik(body.get("icerik"));
        String ozet = nullIfBlank(metin(body.get("ozet")));
        String kategori = nullIfBlank(metin(body.get("kategori")));
        String etiketler = etiketDegeri(body.get("etiketler"));
        LocalDateTime now = LocalDateTime.now();
        Makale makale = Makale.builder()
                .sirketId(sirketId)
                .baslik(limit(baslik, 300))
                .ozet(limit(ozet, 1000))
                .icerik(icerik)
                .kategori(limit(kategori, 60))
                .etiketler(etiketler)
                .durum(durum)
                .gorunurluk(gorunurluk)
                .olusturanId(kullaniciId)
                .guncelleyenId(kullaniciId)
                .olusturmaTarihi(now)
                .guncellemeTarihi(now)
                .yayinTarihi("YAYINDA".equals(durum) ? now : null)
                .goruntulenme(0)
                .build();
        makale = makaleRepo.save(makale);
        String not = metin(body.get("degisiklikNotu"));
        revizyonRepo.save(MakaleRevizyon.builder()
                .makaleId(makale.getId())
                .sirketId(sirketId)
                .surumNo(1)
                .baslik(makale.getBaslik())
                .icerik(makale.getIcerik())
                .degisiklikNotu(limit(not == null || not.isBlank() ? VARSAYILAN_ILK_REVIZYON : not, 500))
                .olusturanId(kullaniciId)
                .olusturmaTarihi(now)
                .build());
        return detayHesapla(sirketId, makale.getId(), false);
    }

    @Transactional
    public Map<String, Object> makaleGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Makale bilgileri zorunludur");
        Makale makale = makaleBul(sirketId, id);
        String eskiDurum = makale.getDurum();
        LocalDateTime now = LocalDateTime.now();
        if (body.containsKey("baslik")) {
            String baslik = metin(body.get("baslik"));
            if (baslik == null || baslik.isBlank()) throw new BusinessException("Makale basligi zorunludur");
            makale.setBaslik(limit(baslik, 300));
        }
        if (body.containsKey("icerik")) {
            makale.setIcerik(metinIcerik(body.get("icerik")));
        }
        if (body.containsKey("ozet")) {
            makale.setOzet(limit(nullIfBlank(metin(body.get("ozet"))), 1000));
        }
        if (body.containsKey("kategori")) {
            makale.setKategori(limit(nullIfBlank(metin(body.get("kategori"))), 60));
        }
        if (body.containsKey("etiketler")) {
            makale.setEtiketler(etiketDegeri(body.get("etiketler")));
        }
        if (body.containsKey("durum")) {
            String durum = normalize(metin(body.get("durum")));
            if (!DURUMLAR.contains(durum)) throw new BusinessException("Gecersiz durum: " + durum);
            makale.setDurum(durum);
        }
        if (body.containsKey("gorunurluk")) {
            String gorunurluk = normalize(metin(body.get("gorunurluk")));
            if (!GORUNURLUKLER.contains(gorunurluk)) {
                throw new BusinessException("Gecersiz gorunurluk: " + gorunurluk);
            }
            makale.setGorunurluk(gorunurluk);
        }
        if ("YAYINDA".equals(makale.getDurum())
                && (!"YAYINDA".equals(eskiDurum) || makale.getYayinTarihi() == null)) {
            makale.setYayinTarihi(now);
        }
        makale.setGuncelleyenId(kullaniciId);
        makale.setGuncellemeTarihi(now);
        makale = makaleRepo.save(makale);

        int oncekiSurum = revizyonRepo.findTopByMakaleIdOrderBySurumNoDescIdDesc(makale.getId())
                .map(MakaleRevizyon::getSurumNo).orElse(0);
        String degisiklikNotu = metin(body.get("degisiklikNotu"));
        revizyonRepo.save(MakaleRevizyon.builder()
                .makaleId(makale.getId())
                .sirketId(sirketId)
                .surumNo(oncekiSurum + 1)
                .baslik(makale.getBaslik())
                .icerik(makale.getIcerik())
                .degisiklikNotu(limit(nullIfBlank(degisiklikNotu), 500))
                .olusturanId(kullaniciId)
                .olusturmaTarihi(now)
                .build());
        return detayHesapla(sirketId, makale.getId(), false);
    }

    @Transactional
    public Map<String, Object> makaleSil(Long sirketId, Long id) {
        Makale makale = makaleBul(sirketId, id);
        makale.setDurum("ARSIV");
        makale.setGuncellemeTarihi(LocalDateTime.now());
        makaleRepo.save(makale);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("durum", "ARSIV");
        return sonuc;
    }

    // ---------------------------------------------------------------- yardimcilar

    private Makale makaleBul(Long sirketId, Long id) {
        return makaleRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Makale", id));
    }

    private Map<Long, String> kullaniciAdlari(Collection<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) {
            String ad = k.getDisplayName() != null && !k.getDisplayName().isBlank()
                    ? k.getDisplayName() : k.getUsername();
            sonuc.put(k.getId(), ad);
        }
        return sonuc;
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

    private static String metinIcerik(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v);
        return s;
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String nullIfBlank(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
