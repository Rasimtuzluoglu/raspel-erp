package com.raspel.erp.service.destek;

import com.raspel.erp.entity.destek.CanliAyar;
import com.raspel.erp.entity.destek.CanliMesaj;
import com.raspel.erp.entity.destek.CanliOturum;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.destek.CanliAyarRepository;
import com.raspel.erp.repository.destek.CanliMesajRepository;
import com.raspel.erp.repository.destek.CanliOturumRepository;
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
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Canli Destek: widget ayari, oturumlar, mesajlasma ve public ziyaretci uclari. */
@Service
@RequiredArgsConstructor
@Slf4j
public class CanliDestekService {

    public static final String VARSAYILAN_KARSILAMA = "Merhaba! Size nasıl yardımcı olabiliriz?";

    private final CanliAyarRepository ayarRepo;
    private final CanliOturumRepository oturumRepo;
    private final CanliMesajRepository mesajRepo;
    private final KullaniciRepository kullaniciRepo;

    // ---------------------------------------------------------------- ayar

    @Transactional
    public CanliAyar ayarHazirla(Long sirketId) {
        return ayarRepo.findBySirketId(sirketId).orElseGet(() -> {
            LocalDateTime now = LocalDateTime.now();
            return ayarRepo.save(CanliAyar.builder()
                    .sirketId(sirketId)
                    .widgetAnahtari(UUID.randomUUID().toString())
                    .aktif(true)
                    .karsilamaMesaji(VARSAYILAN_KARSILAMA)
                    .olusturmaTarihi(now)
                    .guncellemeTarihi(now)
                    .build());
        });
    }

    @Transactional
    public Map<String, Object> ayar(Long sirketId) {
        return ayarMap(ayarHazirla(sirketId));
    }

    @Transactional
    public Map<String, Object> ayarGuncelle(Long sirketId, Map<String, Object> body) {
        CanliAyar ayar = ayarHazirla(sirketId);
        if (body != null) {
            if (body.containsKey("aktif")) {
                ayar.setAktif(bool(body.get("aktif")));
            }
            if (body.containsKey("karsilamaMesaji")) {
                String mesaj = metin(body.get("karsilamaMesaji"));
                ayar.setKarsilamaMesaji(mesaj == null || mesaj.isBlank() ? null : limit(mesaj, 500));
            }
            ayar.setGuncellemeTarihi(LocalDateTime.now());
            ayar = ayarRepo.save(ayar);
        }
        return ayarMap(ayar);
    }

    @Transactional
    public Map<String, Object> ayarAnahtarYenile(Long sirketId) {
        CanliAyar ayar = ayarHazirla(sirketId);
        ayar.setWidgetAnahtari(UUID.randomUUID().toString());
        ayar.setGuncellemeTarihi(LocalDateTime.now());
        ayar = ayarRepo.save(ayar);
        return ayarMap(ayar);
    }

    // ---------------------------------------------------------------- oturumlar (ajan)

    @Transactional
    public Page<Map<String, Object>> oturumlar(Long sirketId, String durum, int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        Pageable pageable = PageRequest.of(s, b, Sort.by(
                Sort.Order.desc("sonMesajTarihi"),
                Sort.Order.desc("olusturmaTarihi"),
                Sort.Order.desc("id")));
        String durumNorm = DestekSlaService.normalize(durum);
        Specification<CanliOturum> spec = (root, query, cb) -> {
            List<Predicate> kosullar = new ArrayList<>();
            kosullar.add(cb.equal(root.get("sirketId"), sirketId));
            if (!durumNorm.isBlank()) kosullar.add(cb.equal(root.get("durum"), durumNorm));
            return cb.and(kosullar.toArray(new Predicate[0]));
        };
        Page<CanliOturum> sonuc = oturumRepo.findAll(spec, pageable);
        List<CanliOturum> icerikListe = sonuc.getContent();
        Map<Long, String> adlar = adHaritasi(icerikListe);
        Map<Long, String> sonMesajlar = sonMesajHaritasi(icerikListe);
        List<Map<String, Object>> icerik = new ArrayList<>();
        for (CanliOturum o : icerikListe) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("ziyaretciAd", o.getZiyaretciAd());
            m.put("ziyaretciEposta", o.getZiyaretciEposta());
            m.put("durum", o.getDurum());
            m.put("atananKullaniciId", o.getAtananKullaniciId());
            m.put("atananAd", o.getAtananKullaniciId() != null ? adlar.get(o.getAtananKullaniciId()) : null);
            m.put("sonMesajTarihi", o.getSonMesajTarihi());
            m.put("olusturmaTarihi", o.getOlusturmaTarihi());
            m.put("sonMesaj", sonMesajlar.get(o.getId()));
            icerik.add(m);
        }
        return new PageImpl<>(icerik, pageable, sonuc.getTotalElements());
    }

    @Transactional
    public Map<String, Object> oturumDetay(Long sirketId, Long id) {
        CanliOturum oturum = oturumBul(sirketId, id);
        mesajRepo.ziyaretciMesajlariniOkunduYap(oturum.getId());
        oturum = oturumRepo.findByIdAndSirketId(id, sirketId).orElse(oturum);
        return detaySonuc(oturum);
    }

    @Transactional
    public Map<String, Object> mesajGonder(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Mesaj bilgileri zorunludur");
        String icerik = metin(body.get("icerik"));
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Mesaj icerigi zorunludur");
        CanliOturum oturum = oturumBul(sirketId, id);
        Kullanici kullanici = kullaniciId != null ? kullaniciRepo.findById(kullaniciId).orElse(null) : null;
        LocalDateTime now = LocalDateTime.now();
        if (oturum.getAtananKullaniciId() == null && kullaniciId != null) {
            oturum.setAtananKullaniciId(kullaniciId);
        }
        oturum.setDurum("AKTIF");
        oturum.setSonMesajTarihi(now);
        if (oturum.getOlusturmaTarihi() == null) oturum.setOlusturmaTarihi(now);
        oturumRepo.save(oturum);
        mesajRepo.save(CanliMesaj.builder()
                .oturumId(oturum.getId())
                .sirketId(sirketId)
                .gonderen("AJAN")
                .gonderenAd(kullanici != null ? kullaniciAd(kullanici) : null)
                .icerik(icerik)
                .okundu(true)
                .olusturmaTarihi(now)
                .build());
        return oturumDetay(sirketId, id);
    }

    @Transactional
    public Map<String, Object> kapat(Long sirketId, Long id) {
        CanliOturum oturum = oturumBul(sirketId, id);
        LocalDateTime now = LocalDateTime.now();
        oturum.setDurum("KAPALI");
        oturum.setKapanmaTarihi(now);
        oturumRepo.save(oturum);
        return oturumDetay(sirketId, id);
    }

    // ---------------------------------------------------------------- public

    @Transactional
    public Map<String, Object> publicOturumOlustur(Map<String, Object> body) {
        if (body == null) throw new ResourceNotFoundException("Canli destek ayari bulunamadi");
        String widgetKey = metin(body.get("widgetKey"));
        if (widgetKey == null || widgetKey.isBlank()) {
            throw new ResourceNotFoundException("Canli destek ayari bulunamadi");
        }
        CanliAyar ayar = ayarRepo.findByWidgetAnahtariAndAktifTrue(widgetKey)
                .orElseThrow(() -> new ResourceNotFoundException("Canli destek ayari bulunamadi"));
        if (!bool(body.get("kvkkOnay"))) {
            throw new BusinessException("KVKK onayi zorunludur");
        }
        String ad = metin(body.get("ad"));
        String eposta = metin(body.get("eposta"));
        LocalDateTime now = LocalDateTime.now();
        CanliOturum oturum = oturumRepo.save(CanliOturum.builder()
                .sirketId(ayar.getSirketId())
                .token(UUID.randomUUID().toString())
                .ziyaretciAd(ad == null || ad.isBlank() ? null : limit(ad, 200))
                .ziyaretciEposta(eposta == null || eposta.isBlank() ? null : limit(eposta, 255))
                .kvkkOnay(true)
                .durum("BEKLIYOR")
                .sonMesajTarihi(now)
                .olusturmaTarihi(now)
                .build());
        String karsilama = ayar.getKarsilamaMesaji();
        if (karsilama == null || karsilama.isBlank()) karsilama = VARSAYILAN_KARSILAMA;
        mesajRepo.save(CanliMesaj.builder()
                .oturumId(oturum.getId())
                .sirketId(oturum.getSirketId())
                .gonderen("SISTEM")
                .gonderenAd("Sistem")
                .icerik(karsilama)
                .okundu(true)
                .olusturmaTarihi(now)
                .build());
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("token", oturum.getToken());
        sonuc.put("durum", oturum.getDurum());
        return sonuc;
    }

    @Transactional
    public Map<String, Object> publicOturum(String token) {
        CanliOturum oturum = tokenluOturum(token);
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("durum", oturum.getDurum());
        List<Map<String, Object>> mesajlar = new ArrayList<>();
        for (CanliMesaj m : mesajRepo.findByOturumIdOrderByOlusturmaTarihiAscIdAsc(oturum.getId())) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", m.getId());
            mm.put("gonderen", m.getGonderen());
            mm.put("gonderenAd", m.getGonderenAd());
            mm.put("icerik", m.getIcerik());
            mm.put("olusturmaTarihi", m.getOlusturmaTarihi());
            mesajlar.add(mm);
        }
        sonuc.put("mesajlar", mesajlar);
        return sonuc;
    }

    @Transactional
    public Map<String, Object> publicMesaj(String token, Map<String, Object> body) {
        CanliOturum oturum = tokenluOturum(token);
        if (body == null) throw new BusinessException("Mesaj bilgileri zorunludur");
        String icerik = metin(body.get("icerik"));
        if (icerik == null || icerik.isBlank()) throw new BusinessException("Mesaj icerigi zorunludur");
        LocalDateTime now = LocalDateTime.now();
        mesajRepo.save(CanliMesaj.builder()
                .oturumId(oturum.getId())
                .sirketId(oturum.getSirketId())
                .gonderen("ZIYARETCI")
                .gonderenAd(oturum.getZiyaretciAd())
                .icerik(icerik)
                .okundu(false)
                .olusturmaTarihi(now)
                .build());
        if ("BEKLIYOR".equals(oturum.getDurum())) {
            oturum.setDurum("AKTIF");
        }
        oturum.setSonMesajTarihi(now);
        oturumRepo.save(oturum);
        return publicOturum(token);
    }

    // ---------------------------------------------------------------- yardimcilar

    private CanliOturum oturumBul(Long sirketId, Long id) {
        return oturumRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Canli destek oturumu", id));
    }

    private CanliOturum tokenluOturum(String token) {
        if (token == null || token.isBlank()) {
            throw new ResourceNotFoundException("Canli destek oturumu bulunamadi");
        }
        return oturumRepo.findByToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Canli destek oturumu bulunamadi"));
    }

    private Map<String, Object> detaySonuc(CanliOturum oturum) {
        Map<String, Object> om = new LinkedHashMap<>();
        om.put("id", oturum.getId());
        om.put("ziyaretciAd", oturum.getZiyaretciAd());
        om.put("ziyaretciEposta", oturum.getZiyaretciEposta());
        om.put("durum", oturum.getDurum());
        om.put("atananKullaniciId", oturum.getAtananKullaniciId());
        String atananAd = null;
        if (oturum.getAtananKullaniciId() != null) {
            Kullanici k = kullaniciRepo.findById(oturum.getAtananKullaniciId()).orElse(null);
            atananAd = k != null ? kullaniciAd(k) : null;
        }
        om.put("atananAd", atananAd);
        om.put("olusturmaTarihi", oturum.getOlusturmaTarihi());
        om.put("sonMesajTarihi", oturum.getSonMesajTarihi());
        List<Map<String, Object>> mesajlar = new ArrayList<>();
        for (CanliMesaj m : mesajRepo.findByOturumIdOrderByOlusturmaTarihiAscIdAsc(oturum.getId())) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("id", m.getId());
            mm.put("gonderen", m.getGonderen());
            mm.put("gonderenAd", m.getGonderenAd());
            mm.put("icerik", m.getIcerik());
            mm.put("okundu", Boolean.TRUE.equals(m.getOkundu()));
            mm.put("olusturmaTarihi", m.getOlusturmaTarihi());
            mesajlar.add(mm);
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("oturum", om);
        sonuc.put("mesajlar", mesajlar);
        return sonuc;
    }

    private Map<String, Object> ayarMap(CanliAyar a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("widgetAnahtari", a.getWidgetAnahtari());
        m.put("aktif", Boolean.TRUE.equals(a.getAktif()));
        m.put("karsilamaMesaji", a.getKarsilamaMesaji());
        return m;
    }

    private Map<Long, String> adHaritasi(Collection<CanliOturum> oturumlar) {
        Map<Long, String> sonuc = new HashMap<>();
        if (oturumlar == null || oturumlar.isEmpty()) return sonuc;
        Set<Long> idler = new HashSet<>();
        for (CanliOturum o : oturumlar) {
            if (o.getAtananKullaniciId() != null) idler.add(o.getAtananKullaniciId());
        }
        if (idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepo.findAllById(idler)) {
            sonuc.put(k.getId(), kullaniciAd(k));
        }
        return sonuc;
    }

    private Map<Long, String> sonMesajHaritasi(Collection<CanliOturum> oturumlar) {
        Map<Long, String> sonuc = new HashMap<>();
        if (oturumlar == null || oturumlar.isEmpty()) return sonuc;
        List<Long> idler = new ArrayList<>();
        for (CanliOturum o : oturumlar) idler.add(o.getId());
        for (CanliMesaj m : mesajRepo.findByOturumIdInOrderByOlusturmaTarihiAscIdAsc(idler)) {
            sonuc.put(m.getOturumId(), kisaMetin(m.getIcerik()));
        }
        return sonuc;
    }

    private static String kisaMetin(String icerik) {
        if (icerik == null) return null;
        String tekSatir = icerik.replaceAll("\\s+", " ").trim();
        return tekSatir.length() > 140 ? tekSatir.substring(0, 140) + "..." : tekSatir;
    }

    private static String kullaniciAd(Kullanici k) {
        if (k == null) return null;
        return k.getDisplayName() != null && !k.getDisplayName().isBlank()
                ? k.getDisplayName() : k.getUsername();
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static boolean bool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        return "true".equalsIgnoreCase(String.valueOf(v).trim());
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
