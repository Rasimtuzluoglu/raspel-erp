package com.raspel.erp.service.tedarik;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.tedarik.CerceveAnlasma;
import com.raspel.erp.entity.tedarik.CerceveAnlasmaKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.tedarik.CerceveAnlasmaKalemRepository;
import com.raspel.erp.repository.tedarik.CerceveAnlasmaRepository;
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
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Cerceve anlasma yonetimi ve kalem kullanim limiti takibi. */
@Service
@RequiredArgsConstructor
public class CerceveAnlasmaService {

    private final CerceveAnlasmaRepository anlasmaRepo;
    private final CerceveAnlasmaKalemRepository kalemRepo;
    private final CariHesapRepository cariRepo;
    private final SeriNoServisi seriNoServisi;

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> liste(Long sirketId, String durum, String q, int sayfa, int boyut) {
        sirketZorunlu(sirketId);
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("olusturmaTarihi"), Sort.Order.desc("id")));
        String durumNorm = normalize(durum);
        String arama = q == null ? null : q.trim();
        Set<Long> eslesenCariIds = new HashSet<>();
        if (arama != null && !arama.isEmpty()) {
            for (CariHesap c : cariRepo.findBySirketIdAndAdContainingIgnoreCase(sirketId, arama)) {
                eslesenCariIds.add(c.getId());
            }
        }
        String desen = desen(q);

        Specification<CerceveAnlasma> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            if (desen != null) {
                List<Predicate> aramaKosul = new ArrayList<>();
                aramaKosul.add(cb.like(cb.lower(root.<String>get("anlasmaNo")), desen, '\\'));
                aramaKosul.add(cb.like(cb.lower(root.<String>get("baslik")), desen, '\\'));
                if (!eslesenCariIds.isEmpty()) aramaKosul.add(root.get("cariId").in(eslesenCariIds));
                kosullar.add(cb.or(aramaKosul.toArray(new Predicate[0])));
            }
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<CerceveAnlasma> sonuc = anlasmaRepo.findAll(spec, pageable);
        List<CerceveAnlasma> anlasmalar = sonuc.getContent();
        if (anlasmalar.isEmpty()) return new PageImpl<>(List.of(), pageable, sonuc.getTotalElements());

        List<Long> ids = anlasmalar.stream().map(CerceveAnlasma::getId).toList();
        Map<Long, List<CerceveAnlasmaKalem>> kalemMap = new HashMap<>();
        for (CerceveAnlasmaKalem k : kalemRepo.findByAnlasmaIdIn(ids)) {
            kalemMap.computeIfAbsent(k.getAnlasmaId(), x -> new ArrayList<>()).add(k);
        }
        Map<Long, String> cariAdlar = cariAdMap(anlasmalar.stream().map(CerceveAnlasma::getCariId).toList());

        List<Map<String, Object>> icerik = new ArrayList<>();
        for (CerceveAnlasma a : anlasmalar) {
            icerik.add(ozetMap(a, cariAdlar.get(a.getCariId()),
                    kalemMap.getOrDefault(a.getId(), List.of())));
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> olustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Cerceve anlasma bilgileri zorunludur");
        Long cariId = sayi(body.get("cariId"));
        if (cariId == null) throw new BusinessException("Cari zorunludur");
        cariBul(sirketId, cariId);
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Baslik zorunludur");
        List<Map<String, Object>> kalemler = mapListesi(body.get("kalemler"));
        if (kalemler.isEmpty()) throw new BusinessException("Cerceve anlasma en az bir kalem icermelidir");

        LocalDateTime now = LocalDateTime.now();
        CerceveAnlasma anlasma = anlasmaRepo.save(CerceveAnlasma.builder()
                .sirketId(sirketId)
                .anlasmaNo(seriNoServisi.cerceveAnlasmaNoUret(sirketId))
                .cariId(cariId)
                .baslik(limit(baslik, 250))
                .aciklama(metin(body.get("aciklama")))
                .baslangicTarihi(tarih(body.get("baslangicTarihi")))
                .bitisTarihi(tarih(body.get("bitisTarihi")))
                .paraBirimi(varsayilanParaBirimi(metin(body.get("paraBirimi"))))
                .limitTutar(ondalik(body.get("limitTutar")))
                .durum("AKTIF")
                .olusturanKullaniciId(kullaniciId)
                .olusturmaTarihi(now)
                .guncellemeTarihi(now)
                .build());
        for (Map<String, Object> km : kalemler) {
            kalemRepo.save(kalemOlustur(anlasma, km, BigDecimal.ZERO, true));
        }
        return detay(sirketId, anlasma.getId());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detay(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        CerceveAnlasma anlasma = anlasmaBul(sirketId, id);
        List<CerceveAnlasmaKalem> kalemler = kalemRepo.findByAnlasmaIdOrderByIdAsc(anlasma.getId());
        String cariAd = cariAdMap(List.of(anlasma.getCariId())).get(anlasma.getCariId());
        Map<String, Object> aMap = ozetMap(anlasma, cariAd, kalemler);
        aMap.put("aciklama", anlasma.getAciklama());

        List<Map<String, Object>> kalemList = new ArrayList<>();
        for (CerceveAnlasmaKalem k : kalemler) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("stokId", k.getStokId());
            km.put("aciklama", k.getAciklama());
            km.put("birim", k.getBirim());
            km.put("birimFiyat", k.getBirimFiyat());
            km.put("kdvOrani", k.getKdvOrani());
            km.put("miktarLimiti", k.getMiktarLimiti());
            km.put("kullanilanMiktar", k.getKullanilanMiktar());
            km.put("aktif", k.getAktif());
            kalemList.add(km);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("anlasma", aMap);
        sonuc.put("kalemler", kalemList);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long id, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Cerceve anlasma bilgileri zorunludur");
        CerceveAnlasma anlasma = anlasmaBul(sirketId, id);
        Long cariId = sayi(body.get("cariId"));
        if (cariId == null) cariId = anlasma.getCariId();
        cariBul(sirketId, cariId);
        String baslik = metin(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Baslik zorunludur");
        List<Map<String, Object>> kalemler = mapListesi(body.get("kalemler"));
        if (kalemler.isEmpty()) throw new BusinessException("Cerceve anlasma en az bir kalem icermelidir");

        LocalDateTime now = LocalDateTime.now();
        anlasma.setCariId(cariId);
        anlasma.setBaslik(limit(baslik, 250));
        anlasma.setAciklama(metin(body.get("aciklama")));
        anlasma.setBaslangicTarihi(tarih(body.get("baslangicTarihi")));
        anlasma.setBitisTarihi(tarih(body.get("bitisTarihi")));
        if (body.containsKey("paraBirimi")) {
            anlasma.setParaBirimi(varsayilanParaBirimi(metin(body.get("paraBirimi"))));
        }
        anlasma.setLimitTutar(ondalik(body.get("limitTutar")));
        anlasma.setGuncellemeTarihi(now);
        // Durum: govdede gecerli bir deger verilmisse guncelle (ör. IPTAL), yoksa koru.
        String yeniDurum = metin(body.get("durum"));
        if (yeniDurum != null) {
            String ust = yeniDurum.toUpperCase(Locale.ROOT);
            if (!java.util.Set.of("AKTIF", "PASIF", "IPTAL").contains(ust)) {
                throw new BusinessException("Gecersiz cerceve anlasma durumu: " + yeniDurum);
            }
            anlasma.setDurum(ust);
        }
        anlasmaRepo.save(anlasma);

        List<CerceveAnlasmaKalem> mevcutlar = kalemRepo.findByAnlasmaIdOrderByIdAsc(anlasma.getId());
        Map<Long, CerceveAnlasmaKalem> idMap = new LinkedHashMap<>();
        Map<String, CerceveAnlasmaKalem> aciklamaMap = new LinkedHashMap<>();
        for (CerceveAnlasmaKalem k : mevcutlar) {
            idMap.put(k.getId(), k);
            if (k.getAciklama() != null) aciklamaMap.putIfAbsent(k.getAciklama().trim().toLowerCase(Locale.ROOT), k);
        }
        Set<Long> kullanilanIdler = new HashSet<>();
        for (Map<String, Object> km : kalemler) {
            Long kalemId = sayi(km.get("id"));
            CerceveAnlasmaKalem mevcut = null;
            if (kalemId != null && idMap.containsKey(kalemId) && !kullanilanIdler.contains(kalemId)) {
                mevcut = idMap.get(kalemId);
            } else {
                String aciklama = metin(km.get("aciklama"));
                if (aciklama != null) {
                    CerceveAnlasmaKalem aday = aciklamaMap.get(aciklama.trim().toLowerCase(Locale.ROOT));
                    if (aday != null && !kullanilanIdler.contains(aday.getId())) mevcut = aday;
                }
            }
            if (mevcut != null) {
                BigDecimal korunanKullanim = nz(mevcut.getKullanilanMiktar());
                boolean korunanAktif = mevcut.getAktif() == null || mevcut.getAktif();
                Boolean istekAktif = km.containsKey("aktif") ? bool(km.get("aktif")) : null;
                CerceveAnlasmaKalem guncel = kalemOlustur(anlasma, km, korunanKullanim,
                        istekAktif != null ? istekAktif : korunanAktif);
                guncel.setId(mevcut.getId());
                kalemRepo.save(guncel);
                kullanilanIdler.add(mevcut.getId());
            } else {
                kalemRepo.save(kalemOlustur(anlasma, km, BigDecimal.ZERO, true));
            }
        }
        for (CerceveAnlasmaKalem eski : mevcutlar) {
            if (!kullanilanIdler.contains(eski.getId())) {
                // Yeni eklenenler de listede oldugu icin burada yalnizca eslesmeyen eski kalemler silinir.
                if (idMap.containsKey(eski.getId())) kalemRepo.delete(eski);
            }
        }
        return detay(sirketId, anlasma.getId());
    }

    @Transactional
    public Map<String, Object> sil(Long sirketId, Long id) {
        sirketZorunlu(sirketId);
        CerceveAnlasma anlasma = anlasmaBul(sirketId, id);
        anlasma.setDurum("IPTAL");
        anlasma.setGuncellemeTarihi(LocalDateTime.now());
        anlasmaRepo.save(anlasma);
        return detay(sirketId, anlasma.getId());
    }

    @Transactional
    public Map<String, Object> kullanimEkle(Long sirketId, Long anlasmaId, Long kalemId, Map<String, Object> body) {
        sirketZorunlu(sirketId);
        if (body == null) throw new BusinessException("Kullanim bilgileri zorunludur");
        CerceveAnlasma anlasma = anlasmaBul(sirketId, anlasmaId);
        if (!"AKTIF".equals(anlasma.getDurum())) {
            throw new BusinessException("Yalnizca aktif cerceve anlasmalarda kullanim girilebilir");
        }
        CerceveAnlasmaKalem kalem = kalemRepo.findByIdAndAnlasmaIdAndSirketId(kalemId, anlasmaId, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Cerceve anlasma kalemi", kalemId));
        if (!Boolean.TRUE.equals(kalem.getAktif())) {
            throw new BusinessException("Pasif kalem icin kullanim girilemez");
        }
        BigDecimal miktar = ondalik(body.get("miktar"));
        if (miktar == null || miktar.signum() <= 0) {
            throw new BusinessException("Kullanim miktari 0'dan buyuk olmalidir");
        }
        BigDecimal mevcut = nz(kalem.getKullanilanMiktar());
        BigDecimal yeni = mevcut.add(miktar);
        if (kalem.getMiktarLimiti() != null && yeni.compareTo(kalem.getMiktarLimiti()) > 0) {
            throw new BusinessException("Cerceve anlasma kalem limiti asiliyor");
        }
        kalem.setKullanilanMiktar(yeni);
        kalemRepo.save(kalem);
        anlasma.setGuncellemeTarihi(LocalDateTime.now());
        anlasmaRepo.save(anlasma);
        return detay(sirketId, anlasmaId);
    }

    // ---------------------------------------------------------------- yardimcilar

    private CerceveAnlasma anlasmaBul(Long sirketId, Long id) {
        return anlasmaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Cerceve anlasma", id));
    }

    private CerceveAnlasmaKalem kalemOlustur(CerceveAnlasma anlasma, Map<String, Object> km,
                                              BigDecimal kullanilanMiktar, boolean varsayilanAktif) {
        BigDecimal birimFiyat = ondalik(km.get("birimFiyat"));
        if (birimFiyat == null) birimFiyat = BigDecimal.ZERO;
        if (birimFiyat.signum() < 0) throw new BusinessException("Birim fiyat negatif olamaz");
        BigDecimal kdv = ondalik(km.get("kdvOrani"));
        if (kdv == null) kdv = new BigDecimal("20");
        if (kdv.signum() < 0 || kdv.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException("KDV orani 0-100 arasinda olmalidir");
        }
        BigDecimal miktarLimiti = ondalik(km.get("miktarLimiti"));
        if (miktarLimiti != null && miktarLimiti.signum() < 0) {
            throw new BusinessException("Miktar limiti negatif olamaz");
        }
        Boolean aktif = km.containsKey("aktif") ? bool(km.get("aktif")) : null;
        String aciklama = metin(km.get("aciklama"));
        return CerceveAnlasmaKalem.builder()
                .anlasmaId(anlasma.getId())
                .sirketId(anlasma.getSirketId())
                .stokId(sayi(km.get("stokId")))
                .aciklama(limit(nullIfBlank(aciklama), 300))
                .birim(limit(nullIfBlank(metin(km.get("birim"))), 20))
                .birimFiyat(birimFiyat)
                .kdvOrani(kdv)
                .miktarLimiti(miktarLimiti)
                .kullanilanMiktar(nz(kullanilanMiktar))
                .aktif(aktif != null ? aktif : varsayilanAktif)
                .build();
    }

    private Map<String, Object> ozetMap(CerceveAnlasma a, String cariAd, List<CerceveAnlasmaKalem> kalemler) {
        BigDecimal kullanilanTutar = BigDecimal.ZERO;
        for (CerceveAnlasmaKalem k : kalemler) {
            BigDecimal km = nz(k.getKullanilanMiktar());
            BigDecimal bf = nz(k.getBirimFiyat());
            kullanilanTutar = kullanilanTutar.add(km.multiply(bf));
        }
        kullanilanTutar = kullanilanTutar.setScale(2, RoundingMode.HALF_UP);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("anlasmaNo", a.getAnlasmaNo());
        m.put("cariId", a.getCariId());
        m.put("cariAd", cariAd);
        m.put("baslik", a.getBaslik());
        m.put("baslangicTarihi", a.getBaslangicTarihi());
        m.put("bitisTarihi", a.getBitisTarihi());
        m.put("paraBirimi", a.getParaBirimi());
        m.put("limitTutar", a.getLimitTutar());
        m.put("durum", a.getDurum());
        m.put("kalemSayisi", kalemler.size());
        m.put("kullanilanTutar", kullanilanTutar);
        return m;
    }

    private void cariBul(Long sirketId, Long cariId) {
        CariHesap cari = cariRepo.findById(cariId)
                .orElseThrow(() -> new BusinessException("Cari bulunamadi: " + cariId));
        if (!Objects.equals(cari.getSirketId(), sirketId)) {
            throw new BusinessException("Cari bu sirkete ait degil: " + cariId);
        }
    }

    private Map<Long, String> cariAdMap(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) return map;
        Set<Long> temiz = new HashSet<>();
        for (Long id : ids) if (id != null) temiz.add(id);
        if (temiz.isEmpty()) return map;
        for (CariHesap c : cariRepo.findAllById(temiz)) map.put(c.getId(), c.getAd());
        return map;
    }

    private static void sirketZorunlu(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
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

    private static Boolean bool(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return null;
        return "true".equals(s) || "1".equals(s) || "evet".equals(s);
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
}
