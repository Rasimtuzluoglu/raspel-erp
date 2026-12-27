package com.raspel.erp.service.imza;

import com.raspel.erp.entity.arsiv.ArsivBelgeSurum;
import com.raspel.erp.entity.imza.ImzaKatilimci;
import com.raspel.erp.entity.imza.ImzaOlay;
import com.raspel.erp.entity.imza.ImzaZarf;
import com.raspel.erp.entity.sistem.Belge;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.arsiv.ArsivBelgeSurumRepository;
import com.raspel.erp.repository.imza.ImzaKatilimciRepository;
import com.raspel.erp.repository.imza.ImzaOlayRepository;
import com.raspel.erp.repository.imza.ImzaZarfRepository;
import com.raspel.erp.repository.sistem.BelgeRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.service.sistem.EmailService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class ImzaService {

    private final ImzaZarfRepository zarfRepository;
    private final ImzaKatilimciRepository katilimciRepository;
    private final ImzaOlayRepository olayRepository;
    private final BelgeRepository belgeRepository;
    private final ArsivBelgeSurumRepository surumRepository;
    private final KullaniciRepository kullaniciRepository;
    private final DosyaDepolamaService dosyaDepolamaService;
    private final EmailService emailService;

    private static final int MIN_IMZA_BOYUT = 5 * 1024;
    private static final int MAKS_IMZA_BOYUT = 1024 * 1024;

    public record BelgeDosyasi(byte[] icerik, String contentType, String dosyaAdi) {}

    private record ImzaGorsel(byte[] bytes, String uzanti, String mime) {}

    // ==================================================================
    // Ozet / liste / detay
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("taslak", zarfRepository.countBySirketIdAndDurum(sirketId, "TASLAK"));
        m.put("gonderilen", zarfRepository.countBySirketIdAndDurum(sirketId, "GONDERILDI"));
        m.put("tamamlanan", zarfRepository.countBySirketIdAndDurum(sirketId, "TAMAMLANDI"));
        m.put("iptal", zarfRepository.countBySirketIdAndDurum(sirketId, "IPTAL"));
        m.put("reddedilen", zarfRepository.countBySirketIdAndDurum(sirketId, "REDDEDILDI"));
        m.put("toplam", zarfRepository.countBySirketId(sirketId));
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> zarflar(Long sirketId, String durum, String q, int sayfa, int boyut) {
        int guvenliSayfa = Math.max(sayfa, 0);
        int guvenliBoyut = boyut <= 0 ? 20 : Math.min(boyut, 200);
        String durumFiltre = durum != null && !durum.isBlank() ? durum.trim().toUpperCase(Locale.ROOT) : null;
        String arama = q != null ? q.trim().toLowerCase(new Locale("tr", "TR")) : null;
        List<Long> belgeIdler = new ArrayList<>();
        if (arama != null && !arama.isEmpty()) {
            for (Belge b : belgeRepository.findBySirketId(sirketId)) {
                if (b.getDosyaAdi() != null
                        && b.getDosyaAdi().toLowerCase(new Locale("tr", "TR")).contains(arama)) {
                    belgeIdler.add(b.getId());
                }
            }
        }
        Specification<ImzaZarf> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("sirketId"), sirketId));
            if (durumFiltre != null) ps.add(cb.equal(root.get("durum"), durumFiltre));
            if (arama != null && !arama.isEmpty()) {
                Predicate baslik = cb.like(cb.lower(root.get("baslik")), "%" + arama + "%");
                if (belgeIdler.isEmpty()) {
                    ps.add(baslik);
                } else {
                    ps.add(cb.or(baslik, root.get("belgeId").in(belgeIdler)));
                }
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        PageRequest pr = PageRequest.of(guvenliSayfa, guvenliBoyut,
                Sort.by(Sort.Direction.DESC, "olusturmaTarihi").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<ImzaZarf> page = zarfRepository.findAll(spec, pr);

        Map<Long, Belge> belgeMap = belgeHaritasi(sirketId, page.getContent());
        Map<Long, String> kullaniciMap = kullaniciAdMap(sirketId);
        List<Map<String, Object>> content = new ArrayList<>();
        for (ImzaZarf z : page.getContent()) {
            content.add(zarfOzetMap(z, belgeMap.get(z.getBelgeId()), kullaniciMap));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("content", content);
        m.put("totalElements", page.getTotalElements());
        m.put("totalPages", page.getTotalPages());
        m.put("number", page.getNumber());
        m.put("size", page.getSize());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> zarfDetay(Long sirketId, Long kullaniciId, Long id) {
        ImzaZarf zarf = zarfBul(sirketId, id);
        Belge belge = zarf.getBelgeId() != null
                ? belgeRepository.findByIdAndSirketId(zarf.getBelgeId(), sirketId).orElse(null) : null;
        Map<Long, String> kullaniciMap = kullaniciAdMap(sirketId);
        List<ImzaKatilimci> katilimcilar = katilimciRepository
                .findByZarfIdAndSirketIdOrderBySiraAscIdAsc(zarf.getId(), sirketId);
        Map<Long, String> katilimciAd = new HashMap<>();
        List<Map<String, Object>> katilimciListe = new ArrayList<>();
        boolean gonderildi = "GONDERILDI".equals(zarf.getDurum());
        for (ImzaKatilimci k : katilimcilar) {
            katilimciAd.put(k.getId(), k.getAd());
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("id", k.getId());
            km.put("sira", k.getSira());
            km.put("ad", k.getAd());
            km.put("eposta", k.getEposta());
            km.put("telefon", k.getTelefon());
            km.put("rol", k.getRol());
            km.put("durum", k.getDurum());
            km.put("gonderimTarihi", k.getGonderimTarihi());
            km.put("imzaZamani", k.getImzaZamani());
            km.put("imzaHash", k.getImzaHash());
            km.put("imzaLinki", gonderildi && "GONDERILDI".equals(k.getDurum()) && k.getToken() != null
                    ? "/imza/" + k.getToken() : null);
            katilimciListe.add(km);
        }
        List<Map<String, Object>> olaylar = new ArrayList<>();
        for (ImzaOlay o : olayRepository.findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(zarf.getId(), sirketId)) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.getId());
            om.put("tur", o.getTur());
            om.put("aciklama", o.getAciklama());
            om.put("katilimciAd", o.getKatilimciId() != null ? katilimciAd.get(o.getKatilimciId()) : null);
            om.put("kullaniciAd", o.getKullaniciId() != null ? kullaniciMap.get(o.getKullaniciId()) : null);
            om.put("olusturmaTarihi", o.getOlusturmaTarihi());
            olaylar.add(om);
        }
        Map<String, Object> belgeMap = new LinkedHashMap<>();
        if (belge != null) {
            belgeMap.put("id", belge.getId());
            belgeMap.put("ad", belge.getDosyaAdi());
            belgeMap.put("arsivNo", belge.getArsivNo());
            belgeMap.put("mimeTipi", belge.getMimeTipi());
            belgeMap.put("boyut", belge.getBoyut());
            belgeMap.put("sha256", belge.getSha256());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("zarf", zarfOzetMap(zarf, belge, kullaniciMap));
        m.put("belge", belgeMap);
        m.put("katilimcilar", katilimciListe);
        m.put("olaylar", olaylar);
        return m;
    }

    // ==================================================================
    // Zarf yonetimi
    // ==================================================================

    @Transactional
    public Map<String, Object> zarfOlustur(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Zarf bilgisi zorunludur");
        String baslik = str(body.get("baslik"));
        if (baslik == null || baslik.isBlank()) throw new BusinessException("Zarf başlığı zorunludur");
        baslik = limit(baslik.trim(), 250);
        String aciklama = str(body.get("aciklama"));
        aciklama = aciklama != null ? limit(aciklama.trim(), 1000) : null;

        Long belgeId = longDeger(body.get("belgeId"));
        if (belgeId == null) throw new BusinessException("Belge seçimi zorunludur");
        Belge belge = belgeRepository.findByIdAndSirketId(belgeId, sirketId)
                .orElseThrow(() -> new BusinessException("Belge bulunamadı veya bu şirkete ait değil"));

        LocalDateTime sonTarih = tarihSaatOku(body.get("sonTarih"));
        if (sonTarih == null) sonTarih = LocalDateTime.now().plusDays(7);

        List<ImzaKatilimci> katilimcilar = katilimciListesi(sirketId, null, body.get("katilimcilar"), true);

        ImzaZarf zarf = zarfRepository.save(ImzaZarf.builder()
                .sirketId(sirketId)
                .baslik(baslik)
                .aciklama(aciklama)
                .belgeId(belge.getId())
                .kaynakTuru("ARSIV_BELGE")
                .durum("TASLAK")
                .sonTarih(sonTarih)
                .olusturanKullaniciId(kullaniciId)
                .build());
        for (ImzaKatilimci k : katilimcilar) {
            k.setZarfId(zarf.getId());
            katilimciRepository.save(k);
        }
        olayKaydet(zarf, "OLUSTURULDU", "Zarf oluşturuldu", kullaniciId, null, null);
        return zarfDetay(sirketId, kullaniciId, zarf.getId());
    }

    @Transactional
    public Map<String, Object> zarfGuncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Güncelleme bilgisi zorunludur");
        ImzaZarf zarf = zarfBul(sirketId, id);
        if (!"TASLAK".equals(zarf.getDurum())) {
            throw new BusinessException("Yalnızca taslak zarflar güncellenebilir");
        }
        if (body.get("baslik") != null) {
            String baslik = str(body.get("baslik"));
            if (baslik == null || baslik.isBlank()) throw new BusinessException("Zarf başlığı zorunludur");
            zarf.setBaslik(limit(baslik.trim(), 250));
        }
        if (body.containsKey("aciklama")) {
            String aciklama = str(body.get("aciklama"));
            zarf.setAciklama(aciklama != null ? limit(aciklama.trim(), 1000) : null);
        }
        if (body.get("sonTarih") != null) {
            LocalDateTime sonTarih = tarihSaatOku(body.get("sonTarih"));
            if (sonTarih != null) zarf.setSonTarih(sonTarih);
        }
        if (body.containsKey("katilimcilar") && body.get("katilimcilar") != null) {
            List<ImzaKatilimci> mevcut = katilimciRepository
                    .findByZarfIdAndSirketIdOrderBySiraAscIdAsc(zarf.getId(), sirketId);
            boolean kilitli = mevcut.stream().anyMatch(k -> !"BEKLIYOR".equals(k.getDurum()) || k.getToken() != null);
            if (kilitli) throw new BusinessException("Gönderilmiş zarfın katılımcıları değiştirilemez");
            List<ImzaKatilimci> yeni = katilimciListesi(sirketId, zarf.getId(), body.get("katilimcilar"), true);
            katilimciRepository.deleteAll(mevcut);
            katilimciRepository.flush();
            for (ImzaKatilimci k : yeni) katilimciRepository.save(k);
        }
        zarf.setGuncellemeTarihi(LocalDateTime.now());
        zarfRepository.save(zarf);
        return zarfDetay(sirketId, kullaniciId, zarf.getId());
    }

    @Transactional
    public Map<String, Object> zarfSil(Long sirketId, Long kullaniciId, Long id) {
        ImzaZarf zarf = zarfBul(sirketId, id);
        if (!"TASLAK".equals(zarf.getDurum())) {
            throw new BusinessException("Yalnızca taslak zarflar silinebilir");
        }
        katilimciRepository.deleteByZarfId(zarf.getId());
        olayRepository.deleteByZarfIdAndSirketId(zarf.getId(), sirketId);
        zarfRepository.delete(zarf);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", "SILINDI");
        return m;
    }

    @Transactional
    public Map<String, Object> zarfGonder(Long sirketId, Long kullaniciId, Long id) {
        ImzaZarf zarf = zarfBul(sirketId, id);
        if (!"TASLAK".equals(zarf.getDurum())) {
            throw new BusinessException("Zarf yalnızca TASLAK durumda gönderilebilir");
        }
        List<ImzaKatilimci> katilimcilar = katilimciRepository
                .findByZarfIdAndSirketIdOrderBySiraAscIdAsc(zarf.getId(), sirketId);
        if (katilimcilar.isEmpty()) throw new BusinessException("En az bir katılımcı eklenmelidir");
        LocalDateTime simdi = LocalDateTime.now();
        LocalDateTime gecerlilik = zarf.getSonTarih() != null ? zarf.getSonTarih() : simdi.plusDays(7);
        for (ImzaKatilimci k : katilimcilar) {
            String token = UUID.randomUUID().toString();
            k.setToken(token);
            k.setTokenGecerlilik(gecerlilik);
            k.setDurum("GONDERILDI");
            k.setGonderimTarihi(simdi);
            katilimciRepository.save(k);
            epostaDene(zarf, k, token);
        }
        zarf.setDurum("GONDERILDI");
        zarf.setGuncellemeTarihi(simdi);
        zarfRepository.save(zarf);
        olayKaydet(zarf, "GONDERILDI", "Zarf gönderildi (" + katilimcilar.size() + " katılımcı)",
                kullaniciId, null, null);
        return zarfDetay(sirketId, kullaniciId, zarf.getId());
    }

    @Transactional
    public Map<String, Object> zarfIptal(Long sirketId, Long kullaniciId, Long id) {
        ImzaZarf zarf = zarfBul(sirketId, id);
        if (!"TASLAK".equals(zarf.getDurum()) && !"GONDERILDI".equals(zarf.getDurum())) {
            throw new BusinessException("Bu zarf iptal edilemez");
        }
        zarf.setDurum("IPTAL");
        zarf.setGuncellemeTarihi(LocalDateTime.now());
        zarfRepository.save(zarf);
        olayKaydet(zarf, "IPTAL", "Zarf iptal edildi", kullaniciId, null, null);
        return zarfDetay(sirketId, kullaniciId, zarf.getId());
    }

    // ==================================================================
    // Public (tokenli) uclar
    // ==================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> publicDetay(String token) {
        ImzaKatilimci katilimci = tokenIleKatilimci(token);
        ImzaZarf zarf = zarfBul(katilimci.getSirketId(), katilimci.getZarfId());
        Belge belge = zarf.getBelgeId() != null
                ? belgeRepository.findByIdAndSirketId(zarf.getBelgeId(), zarf.getSirketId()).orElse(null) : null;
        return publicCevap(zarf, katilimci, belge);
    }

    @Transactional(readOnly = true)
    public BelgeDosyasi publicBelge(String token) {
        ImzaKatilimci katilimci = tokenIleKatilimci(token);
        ImzaZarf zarf = zarfBul(katilimci.getSirketId(), katilimci.getZarfId());
        if ("TASLAK".equals(zarf.getDurum())) {
            throw new ResourceNotFoundException("İmza belgesi bulunamadı");
        }
        if (zarf.getBelgeId() == null) throw new ResourceNotFoundException("İmza belgesi bulunamadı");
        Belge belge = belgeRepository.findByIdAndSirketId(zarf.getBelgeId(), zarf.getSirketId())
                .orElseThrow(() -> new ResourceNotFoundException("İmza belgesi bulunamadı"));
        ArsivBelgeSurum surum = zarf.getBelgeId() == null ? null
                : (belge.getGuncelSurumId() != null
                    ? surumRepository.findByIdAndSirketId(belge.getGuncelSurumId(), zarf.getSirketId()).orElse(null)
                    : null);
        if (surum == null) {
            surum = surumRepository.findFirstBySirketIdAndBelgeIdOrderBySurumNoDesc(zarf.getSirketId(), belge.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Belge sürümü bulunamadı"));
        }
        DosyaDepolamaService.DepolananDosya dosya = dosyaDepolamaService.getir(
                surum.getDepolamaKlasoru(), surum.getDepolamaAdi());
        if (dosya == null) throw new ResourceNotFoundException("Belge dosyası bulunamadı");
        String mime = belge.getMimeTipi() != null ? belge.getMimeTipi()
                : (surum.getMimeTipi() != null ? surum.getMimeTipi() : "application/octet-stream");
        String ad = belge.getDosyaAdi() != null ? belge.getDosyaAdi()
                : (surum.getOrijinalAd() != null ? surum.getOrijinalAd() : "belge");
        return new BelgeDosyasi(dosya.icerik(), mime, ad);
    }

    @Transactional
    public Map<String, Object> publicImzala(String token, Map<String, Object> body, String ip) {
        ImzaKatilimci katilimci = tokenIleKatilimci(token);
        ImzaZarf zarf = zarfBul(katilimci.getSirketId(), katilimci.getZarfId());
        String[] durum = durumDegerlendir(zarf, katilimci);
        if (!"true".equals(durum[0])) throw new BusinessException(durum[1]);
        Map<String, Object> b = body != null ? body : Map.of();
        if (!dogruMu(b.get("kvkkOnay"))) {
            throw new BusinessException("KVKK onayı zorunludur");
        }
        ImzaGorsel gorsel = imzaGorseliCoz(b.get("imzaGorseli"));
        Belge belge = zarf.getBelgeId() != null
                ? belgeRepository.findByIdAndSirketId(zarf.getBelgeId(), zarf.getSirketId()).orElse(null) : null;

        String klasor = "imzalar/s" + katilimci.getSirketId();
        String dosyaAdi = UUID.randomUUID().toString().replace("-", "") + gorsel.uzanti();
        dosyaDepolamaService.kaydetBytes(klasor, dosyaAdi, gorsel.bytes(), gorsel.mime());

        LocalDateTime simdi = LocalDateTime.now();
        String belgeKimlik = belge != null && belge.getSha256() != null && !belge.getSha256().isBlank()
                ? belge.getSha256() : String.valueOf(zarf.getBelgeId());
        String hashGirdi = belgeKimlik + "|" + token + "|" + simdi + "|" + sha256Hex(gorsel.bytes());
        String imzaHash = sha256Hex(hashGirdi.getBytes(StandardCharsets.UTF_8));
        String ipTemiz = ip != null && !ip.isBlank() ? limit(ip.trim(), 64) : null;

        katilimci.setDurum("IMZALADI");
        katilimci.setImzaZamani(simdi);
        katilimci.setImzaIp(ipTemiz);
        katilimci.setImzaHash(imzaHash);
        katilimci.setImzaDosya(limit(klasor + "/" + dosyaAdi, 255));
        katilimciRepository.save(katilimci);
        olayKaydet(zarf, "IMZALANDI", katilimci.getAd() + " belgeyi imzaladı",
                null, katilimci.getId(), ipTemiz);

        List<ImzaKatilimci> tum = katilimciRepository
                .findByZarfIdAndSirketIdOrderBySiraAscIdAsc(zarf.getId(), zarf.getSirketId());
        boolean tumuImzalandi = !tum.isEmpty();
        for (ImzaKatilimci k : tum) {
            if (!"IMZACI".equalsIgnoreCase(k.getRol() != null ? k.getRol() : "IMZACI")) continue;
            if (!"IMZALADI".equals(k.getDurum())) {
                tumuImzalandi = false;
                break;
            }
        }
        boolean tamamlandi = false;
        if (tumuImzalandi) {
            zarf.setDurum("TAMAMLANDI");
            zarf.setTamamlanmaTarihi(simdi);
            zarf.setGuncellemeTarihi(simdi);
            zarfRepository.save(zarf);
            olayKaydet(zarf, "TAMAMLANDI", "Zarf tamamlandı", null, null, ipTemiz);
            tamamlandi = true;
        }
        Map<String, Object> m = publicCevap(zarf, katilimci, belge);
        m.put("tamamlandi", tamamlandi);
        return m;
    }

    @Transactional
    public Map<String, Object> publicReddet(String token, Map<String, Object> body, String ip) {
        ImzaKatilimci katilimci = tokenIleKatilimci(token);
        ImzaZarf zarf = zarfBul(katilimci.getSirketId(), katilimci.getZarfId());
        String[] durum = durumDegerlendir(zarf, katilimci);
        if (!"true".equals(durum[0])) throw new BusinessException(durum[1]);
        Map<String, Object> b = body != null ? body : Map.of();
        String neden = str(b.get("neden"));
        neden = neden != null && !neden.isBlank() ? limit(neden.trim(), 500) : null;
        String ipTemiz = ip != null && !ip.isBlank() ? limit(ip.trim(), 64) : null;
        LocalDateTime simdi = LocalDateTime.now();

        katilimci.setDurum("REDDETTI");
        katilimci.setRedNedeni(neden);
        katilimciRepository.save(katilimci);
        zarf.setDurum("REDDEDILDI");
        zarf.setTamamlanmaTarihi(simdi);
        zarf.setGuncellemeTarihi(simdi);
        zarfRepository.save(zarf);
        olayKaydet(zarf, "REDDEDILDI",
                katilimci.getAd() + " belgeyi reddetti" + (neden != null ? ": " + neden : ""),
                null, katilimci.getId(), ipTemiz);

        Belge belge = zarf.getBelgeId() != null
                ? belgeRepository.findByIdAndSirketId(zarf.getBelgeId(), zarf.getSirketId()).orElse(null) : null;
        Map<String, Object> m = publicCevap(zarf, katilimci, belge);
        m.put("reddedildi", true);
        return m;
    }

    // ==================================================================
    // Yardimcilar
    // ==================================================================

    private Map<String, Object> publicCevap(ImzaZarf zarf, ImzaKatilimci katilimci, Belge belge) {
        String[] durum = durumDegerlendir(zarf, katilimci);
        Map<String, Object> zm = new LinkedHashMap<>();
        zm.put("baslik", zarf.getBaslik());
        zm.put("aciklama", zarf.getAciklama());
        zm.put("durum", zarf.getDurum());
        zm.put("sonTarih", zarf.getSonTarih());

        Map<String, Object> bm = new LinkedHashMap<>();
        if (belge != null) {
            bm.put("ad", belge.getDosyaAdi());
            bm.put("mimeTipi", belge.getMimeTipi());
            bm.put("boyut", belge.getBoyut());
            bm.put("arsivNo", belge.getArsivNo());
        }
        Map<String, Object> km = new LinkedHashMap<>();
        km.put("ad", katilimci.getAd());
        km.put("eposta", katilimci.getEposta());
        km.put("sira", katilimci.getSira());
        km.put("durum", katilimci.getDurum());
        km.put("imzaZamani", katilimci.getImzaZamani());
        km.put("imzaHash", katilimci.getImzaHash());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("zarf", zm);
        m.put("belge", bm);
        m.put("katilimci", km);
        m.put("imzalanabilir", "true".equals(durum[0]));
        m.put("durumMesaji", durum[1]);
        return m;
    }

    private String[] durumDegerlendir(ImzaZarf zarf, ImzaKatilimci katilimci) {
        if ("TAMAMLANDI".equals(zarf.getDurum()) || "IMZALADI".equals(katilimci.getDurum())) {
            return new String[]{"false", "Bu belge daha önce imzalandı"};
        }
        if ("IPTAL".equals(zarf.getDurum())) {
            return new String[]{"false", "Zarf iptal edildi"};
        }
        if ("REDDEDILDI".equals(zarf.getDurum()) || "REDDETTI".equals(katilimci.getDurum())) {
            return new String[]{"false", "Belge reddedildi"};
        }
        LocalDateTime simdi = LocalDateTime.now();
        if (zarf.getSonTarih() != null && simdi.isAfter(zarf.getSonTarih())) {
            return new String[]{"false", "İmza süresi doldu"};
        }
        if (katilimci.getTokenGecerlilik() != null && simdi.isAfter(katilimci.getTokenGecerlilik())) {
            return new String[]{"false", "İmza süresi doldu"};
        }
        if (!"GONDERILDI".equals(zarf.getDurum())) {
            return new String[]{"false", "Zarf henüz gönderilmedi"};
        }
        if (!"GONDERILDI".equals(katilimci.getDurum())) {
            if ("BEKLIYOR".equals(katilimci.getDurum())) {
                return new String[]{"false", "Katılımcı henüz bilgilendirilmedi"};
            }
            return new String[]{"false", "Bu belge şu anda imzalanamaz"};
        }
        return new String[]{"true", null};
    }

    private ImzaKatilimci tokenIleKatilimci(String token) {
        if (token == null || token.isBlank()) {
            throw new ResourceNotFoundException("İmza bağlantısı bulunamadı");
        }
        return katilimciRepository.findByToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("İmza bağlantısı bulunamadı"));
    }

    private ImzaZarf zarfBul(Long sirketId, Long id) {
        return zarfRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("İmza zarfı", id));
    }

    private ImzaGorsel imzaGorseliCoz(Object raw) {
        String s = raw != null ? String.valueOf(raw) : "";
        String pngOn = "data:image/png;base64,";
        String jpgOn = "data:image/jpeg;base64,";
        boolean png;
        String b64;
        if (s.startsWith(pngOn)) {
            png = true;
            b64 = s.substring(pngOn.length());
        } else if (s.startsWith(jpgOn)) {
            png = false;
            b64 = s.substring(jpgOn.length());
        } else {
            throw new BusinessException("İmza görseli PNG veya JPEG data URL formatında olmalıdır");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(b64.trim());
        } catch (Exception e) {
            throw new BusinessException("Geçersiz imza görseli");
        }
        if (bytes.length < MIN_IMZA_BOYUT || bytes.length > MAKS_IMZA_BOYUT) {
            throw new BusinessException("İmza görseli boyutu 5 KB ile 1 MB arasında olmalıdır");
        }
        boolean magic;
        if (png) {
            magic = bytes.length >= 4 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50
                    && bytes[2] == 0x4E && bytes[3] == 0x47;
        } else {
            magic = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
        }
        if (!magic) throw new BusinessException("İmza görseli içeriği belirtilen formatla uyumlu değil");
        return new ImzaGorsel(bytes, png ? ".png" : ".jpg", png ? "image/png" : "image/jpeg");
    }

    private List<ImzaKatilimci> katilimciListesi(Long sirketId, Long zarfId, Object raw, boolean zorunlu) {
        if (!(raw instanceof List<?> liste) || liste.isEmpty()) {
            if (zorunlu) throw new BusinessException("En az bir katılımcı eklenmelidir");
            return new ArrayList<>();
        }
        List<ImzaKatilimci> out = new ArrayList<>();
        int sira = 1;
        for (Object o : liste) {
            if (!(o instanceof Map<?, ?> m)) throw new BusinessException("Geçersiz katılımcı kaydı");
            String ad = str(m.get("ad"));
            String eposta = str(m.get("eposta"));
            String telefon = str(m.get("telefon"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Katılımcı adı zorunludur");
            if (eposta == null || eposta.isBlank()) throw new BusinessException("Katılımcı e-postası zorunludur");
            out.add(ImzaKatilimci.builder()
                    .zarfId(zarfId)
                    .sirketId(sirketId)
                    .sira(sira++)
                    .ad(limit(ad.trim(), 200))
                    .eposta(limit(eposta.trim(), 200))
                    .telefon(telefon != null && !telefon.isBlank() ? limit(telefon.trim(), 40) : null)
                    .rol("IMZACI")
                    .durum("BEKLIYOR")
                    .build());
        }
        return out;
    }

    private Map<String, Object> zarfOzetMap(ImzaZarf zarf, Belge belge, Map<Long, String> kullaniciMap) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", zarf.getId());
        m.put("baslik", zarf.getBaslik());
        m.put("aciklama", zarf.getAciklama());
        m.put("belgeId", zarf.getBelgeId());
        m.put("belgeAd", belge != null ? belge.getDosyaAdi() : null);
        m.put("belgeArsivNo", belge != null ? belge.getArsivNo() : null);
        m.put("durum", zarf.getDurum());
        m.put("sonTarih", zarf.getSonTarih());
        m.put("katilimciSayisi", katilimciRepository.countByZarfId(zarf.getId()));
        m.put("imzalananSayisi", katilimciRepository.countByZarfIdAndDurum(zarf.getId(), "IMZALADI"));
        m.put("olusturanAd", zarf.getOlusturanKullaniciId() != null
                ? kullaniciMap.get(zarf.getOlusturanKullaniciId()) : null);
        m.put("olusturmaTarihi", zarf.getOlusturmaTarihi());
        m.put("tamamlanmaTarihi", zarf.getTamamlanmaTarihi());
        return m;
    }

    private Map<Long, Belge> belgeHaritasi(Long sirketId, List<ImzaZarf> zarflar) {
        List<Long> idler = zarflar.stream().map(ImzaZarf::getBelgeId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Belge> map = new HashMap<>();
        if (idler.isEmpty()) return map;
        for (Belge b : belgeRepository.findAllById(idler)) {
            if (sirketId != null && sirketId.equals(b.getSirketId())) map.put(b.getId(), b);
        }
        return map;
    }

    private Map<Long, String> kullaniciAdMap(Long sirketId) {
        Map<Long, String> map = new HashMap<>();
        for (Kullanici k : kullaniciRepository.findBySirketId(sirketId)) {
            map.put(k.getId(), k.getDisplayName() != null && !k.getDisplayName().isBlank()
                    ? k.getDisplayName() : k.getUsername());
        }
        return map;
    }

    private void olayKaydet(ImzaZarf zarf, String tur, String aciklama, Long kullaniciId,
                            Long katilimciId, String ip) {
        olayRepository.save(ImzaOlay.builder()
                .zarfId(zarf.getId())
                .sirketId(zarf.getSirketId())
                .tur(tur)
                .aciklama(limit(aciklama, 500))
                .kullaniciId(kullaniciId)
                .katilimciId(katilimciId)
                .ip(limit(ip, 64))
                .build());
    }

    private void epostaDene(ImzaZarf zarf, ImzaKatilimci katilimci, String token) {
        if (katilimci.getEposta() == null || katilimci.getEposta().isBlank()) return;
        try {
            String html = "<p>Merhaba " + kacisHtml(katilimci.getAd()) + ",</p>"
                    + "<p><b>" + kacisHtml(zarf.getBaslik()) + "</b> belgesi imzanıza sunuldu.</p>"
                    + "<p><a href=\"/imza/" + token + "\">Belgeyi görüntüle ve imzala</a></p>";
            boolean ok = emailService.epostaHtmlGonder(katilimci.getEposta(),
                    "İmza talebi: " + zarf.getBaslik(), html);
            log.info("İmza daveti e-postası {} (zarf={}, katilimci={})",
                    ok ? "gönderildi" : "gönderilemedi (mock)", zarf.getId(), katilimci.getId());
        } catch (Exception e) {
            log.warn("İmza daveti e-postası gönderilemedi (zarf={}, katilimci={}): {}",
                    zarf.getId(), katilimci.getId(), e.getMessage());
        }
    }

    private LocalDateTime tarihSaatOku(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (Exception ignored) { }
        try {
            return LocalDate.parse(s).atTime(23, 59, 59);
        } catch (Exception ignored) { }
        try {
            return java.time.OffsetDateTime.parse(s).toLocalDateTime();
        } catch (Exception ignored) { }
        throw new BusinessException("Geçersiz tarih formatı: " + s);
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(bytes);
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("İmza özeti hesaplanamadı");
        }
    }

    private static boolean dogruMu(Object v) {
        return Boolean.TRUE.equals(v) || (v != null && "true".equalsIgnoreCase(String.valueOf(v)));
    }

    private static Long longDeger(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try {
            String s = String.valueOf(v).trim();
            return s.isEmpty() ? null : Long.valueOf(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String kacisHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
