package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.*;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.istisna.*;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.sistem.WebPushService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/** Istisna eskalasyon politikasi yonetimi ve SLA/gecikme bazli eskalasyon motoru. */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaEskalasyonService {

    private final IstisnaEskalasyonPolitikasiRepository politikaRepo;
    private final IstisnaEskalasyonSeviyesiRepository seviyeRepo;
    private final IstisnaKuraliRepository kuralRepo;
    private final IstisnaKaydiRepository vakaRepo;
    private final IstisnaGecmisiRepository gecmisRepo;
    private final KullaniciRepository kullaniciRepo;
    private final BildirimService bildirimService;
    private final EmailService emailService;
    private final WebPushService webPushService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- seeding

    @Transactional
    public IstisnaEskalasyonPolitikasi varsayilanPolitikaHazirla(Long sirketId) {
        var mevcut = politikaRepo.findBySirketIdAndVarsayilanTrue(sirketId);
        if (mevcut.isPresent()) return mevcut.get();
        List<IstisnaEskalasyonPolitikasi> liste = politikaRepo.findBySirketIdOrderByVarsayilanDescIdAsc(sirketId);
        if (!liste.isEmpty()) {
            IstisnaEskalasyonPolitikasi p = liste.get(0);
            p.setVarsayilan(true);
            return politikaRepo.save(p);
        }
        IstisnaEskalasyonPolitikasi p = politikaRepo.save(IstisnaEskalasyonPolitikasi.builder()
                .sirketId(sirketId).ad("Standart")
                .aciklama("Varsayilan 4 kademeli eskalasyon politikasi (sahipsiz, %75, %100, +4 saat)")
                .varsayilan(true).aktif(true).build());
        seviyeRepo.saveAll(List.of(
                IstisnaEskalasyonSeviyesi.builder().politikaId(p.getId()).seviye(1)
                        .tetikTipi("SAHIPSIZ_YUZDE").tetikDeger(50).hedefTip("SORUMLU_ROL")
                        .onemYukselt(false).bildirimKanali("UYGULAMA")
                        .aciklama("Sahipsiz kalan vakayi rol kuyruguna hatirlat").build(),
                IstisnaEskalasyonSeviyesi.builder().politikaId(p.getId()).seviye(2)
                        .tetikTipi("SURE_YUZDE").tetikDeger(75).hedefTip("SORUMLU")
                        .onemYukselt(false).bildirimKanali("UYGULAMA")
                        .aciklama("SLA %75 - sorumluya hatirlatma").build(),
                IstisnaEskalasyonSeviyesi.builder().politikaId(p.getId()).seviye(3)
                        .tetikTipi("SURE_YUZDE").tetikDeger(100).hedefTip("SORUMLU_VE_ADMIN")
                        .onemYukselt(false).bildirimKanali("UYGULAMA")
                        .aciklama("SLA doldu - sorumlu ve yoneticilere bildirim").build(),
                IstisnaEskalasyonSeviyesi.builder().politikaId(p.getId()).seviye(4)
                        .tetikTipi("GECIKME_DAKIKA").tetikDeger(240).hedefTip("ADMIN")
                        .onemYukselt(true).bildirimKanali("TUMU")
                        .aciklama("SLA +4 saat - ust yonetim eskalasyonu, onem bir kademe yukseltilir").build()
        ));
        return p;
    }

    public boolean politikaVarMi(Long sirketId, Long politikaId) {
        return politikaId != null && politikaRepo.findByIdAndSirketId(politikaId, sirketId).isPresent();
    }

    // ---------------------------------------------------------------- CRUD

    @Transactional
    public List<Map<String, Object>> politikalar(Long sirketId) {
        varsayilanPolitikaHazirla(sirketId);
        List<IstisnaEskalasyonPolitikasi> liste = politikaRepo.findBySirketIdOrderByVarsayilanDescIdAsc(sirketId);
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (IstisnaEskalasyonPolitikasi p : liste) {
            sonuc.add(politikaMap(p));
        }
        return sonuc;
    }

    private Map<String, Object> politikaMap(IstisnaEskalasyonPolitikasi p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("ad", p.getAd());
        m.put("aciklama", p.getAciklama());
        m.put("varsayilan", Boolean.TRUE.equals(p.getVarsayilan()));
        m.put("aktif", Boolean.TRUE.equals(p.getAktif()));
        List<Map<String, Object>> seviyeler = new ArrayList<>();
        for (IstisnaEskalasyonSeviyesi s : seviyeRepo.findByPolitikaIdOrderBySeviyeAscIdAsc(p.getId())) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", s.getId());
            sm.put("seviye", s.getSeviye());
            sm.put("tetikTipi", s.getTetikTipi());
            sm.put("tetikDeger", s.getTetikDeger());
            sm.put("hedefTip", s.getHedefTip());
            sm.put("hedefKullaniciId", s.getHedefKullaniciId());
            sm.put("hedefRol", s.getHedefRol());
            sm.put("onemYukselt", Boolean.TRUE.equals(s.getOnemYukselt()));
            sm.put("bildirimKanali", s.getBildirimKanali());
            sm.put("aciklama", s.getAciklama());
            seviyeler.add(sm);
        }
        m.put("seviyeler", seviyeler);
        m.put("olusturmaTarihi", p.getOlusturmaTarihi());
        m.put("guncellemeTarihi", p.getGuncellemeTarihi());
        return m;
    }

    @Transactional
    public Map<String, Object> politikaKaydet(Long sirketId, Long kullaniciId, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Politika bilgileri zorunludur");
        String ad = metin(body.get("ad"));
        if (ad == null || ad.isBlank()) throw new BusinessException("Politika adi zorunludur");
        if (ad.length() > 200) throw new BusinessException("Politika adi en fazla 200 karakter olabilir");

        IstisnaEskalasyonPolitikasi p = null;
        Long id = sayi(body.get("id"));
        if (id != null) {
            p = politikaRepo.findByIdAndSirketId(id, sirketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Eskalasyon politikasi", id));
        }
        if (p == null) {
            politikaRepo.findBySirketIdAndAd(sirketId, ad).ifPresent(x -> {
                throw new BusinessException("Bu adla bir eskalasyon politikasi zaten var: " + ad);
            });
            p = IstisnaEskalasyonPolitikasi.builder().sirketId(sirketId).ad(ad).build();
        } else {
            var ayniAd = politikaRepo.findBySirketIdAndAd(sirketId, ad);
            if (ayniAd.isPresent() && !ayniAd.get().getId().equals(p.getId())) {
                throw new BusinessException("Bu adla bir eskalasyon politikasi zaten var: " + ad);
            }
            p.setAd(ad);
        }
        boolean mevcutVarsayilan = p.getId() != null && Boolean.TRUE.equals(p.getVarsayilan());
        boolean yeniVarsayilan = body.containsKey("varsayilan") ? bool(body.get("varsayilan")) : mevcutVarsayilan;
        if (mevcutVarsayilan && !yeniVarsayilan) {
            throw new BusinessException("Varsayilan politika kapatilamaz; once baska bir politikayi varsayilan yapin");
        }
        if (body.containsKey("aciklama")) p.setAciklama(IstisnaSabitleri.limit(metin(body.get("aciklama")), 500));
        if (body.containsKey("aktif")) p.setAktif(bool(body.get("aktif")));
        else if (p.getAktif() == null) p.setAktif(true);
        p.setVarsayilan(yeniVarsayilan);

        List<IstisnaEskalasyonSeviyesi> seviyeler = seviyeleriCoz(sirketId, body.get("seviyeler"));
        if (seviyeler.isEmpty()) throw new BusinessException("En az bir eskalasyon seviyesi tanimlanmalidir");

        if (yeniVarsayilan) {
            for (IstisnaEskalasyonPolitikasi diger : politikaRepo.findBySirketIdOrderByVarsayilanDescIdAsc(sirketId)) {
                if (diger.getId() != null && !diger.getId().equals(p.getId()) && Boolean.TRUE.equals(diger.getVarsayilan())) {
                    diger.setVarsayilan(false);
                    politikaRepo.save(diger);
                }
            }
        }
        p.setGuncellemeTarihi(LocalDateTime.now());
        p = politikaRepo.save(p);
        seviyeRepo.deleteByPolitikaId(p.getId());
        seviyeRepo.flush();
        for (IstisnaEskalasyonSeviyesi s : seviyeler) {
            s.setPolitikaId(p.getId());
        }
        seviyeRepo.saveAll(seviyeler);
        audit(sirketId, kullaniciId, id == null ? "ISTISNA_POLITIKA_EKLE" : "ISTISNA_POLITIKA_GUNCELLE",
                p.getId(), "Eskalasyon politikasi kaydedildi: " + p.getAd());
        return politikaMap(p);
    }

    private List<IstisnaEskalasyonSeviyesi> seviyeleriCoz(Long sirketId, Object raw) {
        List<IstisnaEskalasyonSeviyesi> sonuc = new ArrayList<>();
        if (!(raw instanceof Collection<?> liste) || liste.isEmpty()) return sonuc;
        if (liste.size() > 20) throw new BusinessException("En fazla 20 eskalasyon seviyesi tanimlanabilir");
        Set<Integer> kullanilanSeviyeler = new HashSet<>();
        for (Object item : liste) {
            if (!(item instanceof Map<?, ?> m)) throw new BusinessException("Eskalasyon seviyesi formati gecersiz");
            int seviye = sayiInt(m.get("seviye"));
            if (seviye < 1 || seviye > 100) throw new BusinessException("Seviye 1 ile 100 arasinda olmalidir");
            if (!kullanilanSeviyeler.add(seviye)) throw new BusinessException("Ayni seviye numarasi birden fazla kullanilamaz: " + seviye);
            String tetikTipi = IstisnaSabitleri.normalize(metin(m.get("tetikTipi")));
            if (!IstisnaSabitleri.TETIK_TIPLERI.contains(tetikTipi)) {
                throw new BusinessException("Gecersiz tetik tipi: " + tetikTipi);
            }
            int tetikDeger = sayiInt(m.get("tetikDeger"));
            if (tetikDeger < 1 || tetikDeger > 100000) {
                throw new BusinessException("Tetik degeri pozitif olmalidir (seviye " + seviye + ")");
            }
            String hedefTip = IstisnaSabitleri.normalize(metin(m.get("hedefTip")));
            if (!IstisnaSabitleri.HEDEF_TIPLERI.contains(hedefTip)) {
                throw new BusinessException("Gecersiz hedef tipi: " + hedefTip);
            }
            Long hedefKullaniciId = sayi(m.get("hedefKullaniciId"));
            String hedefRol = IstisnaSabitleri.normalize(metin(m.get("hedefRol")));
            if (hedefRol != null && hedefRol.isBlank()) hedefRol = null;
            if ("KULLANICI".equals(hedefTip)) {
                if (hedefKullaniciId == null) throw new BusinessException("Kullanici hedefli seviyede hedef kullanici zorunludur");
                Kullanici k = kullaniciRepo.findById(hedefKullaniciId)
                        .orElseThrow(() -> new BusinessException("Hedef kullanici bulunamadi: " + hedefKullaniciId));
                if (!sirketId.equals(k.getSirketId())) {
                    throw new BusinessException("Hedef kullanici bu sirkete ait degil");
                }
            }
            if ("ROL".equals(hedefTip) && (hedefRol == null || hedefRol.isBlank())) {
                throw new BusinessException("Rol hedefli seviyede hedef rol zorunludur");
            }
            String kanal = IstisnaSabitleri.normalize(metin(m.get("bildirimKanali")));
            if (kanal.isBlank()) kanal = "UYGULAMA";
            if (!IstisnaSabitleri.KANALLAR.contains(kanal)) throw new BusinessException("Gecersiz bildirim kanali: " + kanal);
            sonuc.add(IstisnaEskalasyonSeviyesi.builder()
                    .seviye(seviye).tetikTipi(tetikTipi).tetikDeger(tetikDeger)
                    .hedefTip(hedefTip).hedefKullaniciId(hedefKullaniciId)
                    .hedefRol(IstisnaSabitleri.limit(hedefRol, 40))
                    .onemYukselt(bool(m.get("onemYukselt")))
                    .bildirimKanali(kanal)
                    .aciklama(IstisnaSabitleri.limit(metin(m.get("aciklama")), 500))
                    .build());
        }
        sonuc.sort(Comparator.comparing(IstisnaEskalasyonSeviyesi::getSeviye));
        return sonuc;
    }

    @Transactional
    public void politikaSil(Long sirketId, Long kullaniciId, Long id) {
        IstisnaEskalasyonPolitikasi p = politikaRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Eskalasyon politikasi", id));
        if (Boolean.TRUE.equals(p.getVarsayilan())) {
            throw new BusinessException("Varsayilan eskalasyon politikasi silinemez");
        }
        if (kuralRepo.existsBySirketIdAndEskalasyonPolitikasiId(sirketId, id)) {
            throw new BusinessException("Bu politika bir veya birden fazla kural tarafindan kullaniliyor; once kural atamasini degistirin");
        }
        seviyeRepo.deleteByPolitikaId(id);
        politikaRepo.delete(p);
        audit(sirketId, kullaniciId, "ISTISNA_POLITIKA_SIL", id, "Eskalasyon politikasi silindi: " + p.getAd());
    }

    // ---------------------------------------------------------------- eskalasyon

    @Transactional
    public int degerlendir(Long sirketId) {
        return degerlendir(sirketId, LocalDateTime.now());
    }

    @Transactional
    public int degerlendir(Long sirketId, LocalDateTime simdi) {
        if (sirketId == null) return 0;
        LocalDateTime now = simdi != null ? simdi : LocalDateTime.now();
        List<IstisnaKaydi> vakalar = vakaRepo.findBySirketIdAndDurumIn(sirketId, IstisnaSabitleri.AKTIF_DURUMLAR);
        if (vakalar.isEmpty()) return 0;
        Map<String, IstisnaKurali> kurallar = new HashMap<>();
        for (IstisnaKurali k : kuralRepo.findBySirketIdOrderByKodAsc(sirketId)) kurallar.put(k.getKod(), k);
        IstisnaEskalasyonPolitikasi varsayilan = politikaRepo.findBySirketIdAndVarsayilanTrue(sirketId).orElse(null);
        Map<Long, List<IstisnaEskalasyonSeviyesi>> seviyeCache = new HashMap<>();
        int uygulanan = 0;

        for (IstisnaKaydi vaka : vakalar) {
            if (vaka.getSonTarih() == null) continue;
            try {
                IstisnaKurali kural = vaka.getKuralKodu() != null ? kurallar.get(vaka.getKuralKodu()) : null;
                IstisnaEskalasyonPolitikasi politika = null;
                if (kural != null && kural.getEskalasyonPolitikasiId() != null) {
                    politika = politikaRepo.findByIdAndSirketId(kural.getEskalasyonPolitikasiId(), sirketId).orElse(null);
                }
                if (politika == null) politika = varsayilan;
                if (politika == null || !Boolean.TRUE.equals(politika.getAktif())) continue;
                final Long politikaId = politika.getId();
                List<IstisnaEskalasyonSeviyesi> seviyeler = seviyeCache.computeIfAbsent(politikaId,
                        pid -> seviyeRepo.findByPolitikaIdOrderBySeviyeAscIdAsc(pid));
                boolean degisti = false;
                for (IstisnaEskalasyonSeviyesi sv : seviyeler) {
                    if (sv.getSeviye() == null || vaka.getSonEskalasyonSeviyesi() == null
                            || sv.getSeviye() <= vaka.getSonEskalasyonSeviyesi()) continue;
                    if (!tetikGerceklesti(sv, vaka, now)) continue;
                    eskalasyonUygula(vaka, sv, now);
                    degisti = true;
                    uygulanan++;
                }
                if (degisti) {
                    vaka.setGuncellemeTarihi(now);
                    vakaRepo.save(vaka);
                }
            } catch (Exception e) {
                log.warn("Istisna eskalasyonu uygulanamadi (vaka={}): {}", vaka.getId(), e.getMessage());
            }
        }
        return uygulanan;
    }

    private boolean tetikGerceklesti(IstisnaEskalasyonSeviyesi sv, IstisnaKaydi vaka, LocalDateTime now) {
        String tip = sv.getTetikTipi();
        int deger = sv.getTetikDeger() != null ? sv.getTetikDeger() : 0;
        if (deger <= 0) return false;
        if ("GECIKME_DAKIKA".equals(tip)) {
            return vaka.getSonTarih() != null && now.isAfter(vaka.getSonTarih().plusMinutes(deger));
        }
        LocalDateTime baslangic = vaka.getIlkTespit() != null ? vaka.getIlkTespit() : vaka.getOlusturmaTarihi();
        if (baslangic == null) return false;
        long total = vaka.getSlaDakika() != null && vaka.getSlaDakika() > 0
                ? vaka.getSlaDakika()
                : Math.max(1, Duration.between(baslangic, vaka.getSonTarih()).toMinutes());
        long gecen = Math.max(0, Duration.between(baslangic, now).toMinutes());
        double yuzde = (gecen * 100.0) / total;
        if ("SURE_YUZDE".equals(tip)) return yuzde >= deger;
        if ("SAHIPSIZ_YUZDE".equals(tip)) return vaka.getSorumluKullaniciId() == null && yuzde >= deger;
        return false;
    }

    private void eskalasyonUygula(IstisnaKaydi vaka, IstisnaEskalasyonSeviyesi sv, LocalDateTime now) {
        Long sirketId = vaka.getSirketId();
        int eskiSeviye = vaka.getSonEskalasyonSeviyesi() != null ? vaka.getSonEskalasyonSeviyesi() : 0;
        String eskiOnem = vaka.getOnem();
        List<Kullanici> alicilar = alicilar(vaka, sv);
        String kanal = sv.getBildirimKanali() != null ? sv.getBildirimKanali() : "UYGULAMA";
        String neden = sv.getAciklama() != null && !sv.getAciklama().isBlank()
                ? sv.getAciklama() : ("Eskalasyon seviye " + sv.getSeviye());
        String baslik = "Istisna eskalasyonu: " + vaka.getVakaNo();
        String mesaj = "[" + eskiOnem + "] " + vaka.getBaslik() + " - " + neden
                + " | Son tarih: " + vaka.getSonTarih();
        List<String> aliciAdlari = new ArrayList<>();
        for (Kullanici k : alicilar) {
            aliciAdlari.add(k.getUsername());
            try {
                bildirimService.bildirimGonder(sirketId, "ISTISNA", baslik, mesaj, k.getUsername(), k.getId());
            } catch (Exception e) {
                log.warn("Eskalasyon uygulama bildirimi gonderilemedi ({}): {}", k.getUsername(), e.getMessage());
            }
            if (("EPOSTA".equals(kanal) || "TUMU".equals(kanal)) && k.getEmail() != null && !k.getEmail().isBlank()) {
                try {
                    emailService.emailGonder(k.getEmail(), baslik, mesaj);
                } catch (Exception e) {
                    log.warn("Eskalasyon e-postasi gonderilemedi ({}): {}", k.getUsername(), e.getMessage());
                }
            }
            if ("PUSH".equals(kanal) || "TUMU".equals(kanal)) {
                try {
                    webPushService.gonderKullanici(k.getId(), "ISTISNA", baslik, mesaj, "/istisnalar/" + vaka.getId());
                } catch (Exception e) {
                    log.warn("Eskalasyon push bildirimi gonderilemedi ({}): {}", k.getUsername(), e.getMessage());
                }
            }
        }
        if (Boolean.TRUE.equals(sv.getOnemYukselt())) {
            String yeniOnem = IstisnaSabitleri.yukselt(vaka.getOnem());
            if (!yeniOnem.equals(vaka.getOnem())) vaka.setOnem(yeniOnem);
        }
        vaka.setSonEskalasyonSeviyesi(sv.getSeviye());
        vaka.setSonEskalasyonTarihi(now);

        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("seviye", eskiSeviye);
        eski.put("onem", eskiOnem);
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("seviye", sv.getSeviye());
        yeni.put("onem", vaka.getOnem());
        yeni.put("kanal", kanal);
        yeni.put("alicilar", aliciAdlari);
        gecmisRepo.save(IstisnaGecmisi.builder()
                .istisnaId(vaka.getId()).sirketId(sirketId).kullaniciId(null)
                .islem("ESKALASYON")
                .aciklama(IstisnaSabitleri.limit("Eskalasyon seviye " + sv.getSeviye() + " uygulandi: " + neden
                        + (alicilar.isEmpty() ? " (hedef kullanici bulunamadi)" : ""), 2000))
                .eskiDeger(IstisnaSabitleri.jsonString(objectMapper, eski))
                .yeniDeger(IstisnaSabitleri.jsonString(objectMapper, yeni))
                .olusturmaTarihi(now).build());
        audit(sirketId, null, "ISTISNA_ESKALASYON", vaka.getId(),
                "Eskalasyon seviye " + sv.getSeviye() + " uygulandi: " + vaka.getVakaNo()
                        + (alicilar.isEmpty() ? "" : " (" + alicilar.size() + " alici)"));
    }

    private List<Kullanici> alicilar(IstisnaKaydi vaka, IstisnaEskalasyonSeviyesi sv) {
        Long sirketId = vaka.getSirketId();
        Map<Long, Kullanici> sonuc = new LinkedHashMap<>();
        String tip = sv.getHedefTip() != null ? sv.getHedefTip() : "SORUMLU";
        switch (tip) {
            case "SORUMLU" -> sorumluEkle(vaka, sirketId, sonuc);
            case "SORUMLU_VE_ADMIN" -> {
                sorumluEkle(vaka, sirketId, sonuc);
                rolEkle(sirketId, "ADMIN", sonuc);
            }
            case "SORUMLU_ROL" -> {
                if (vaka.getSorumluKullaniciId() != null) kullaniciEkle(vaka.getSorumluKullaniciId(), sirketId, sonuc);
                if (vaka.getSorumluRol() != null) rolEkle(sirketId, vaka.getSorumluRol(), sonuc);
            }
            case "ROL" -> rolEkle(sirketId, sv.getHedefRol(), sonuc);
            case "KULLANICI" -> kullaniciEkle(sv.getHedefKullaniciId(), sirketId, sonuc);
            case "ADMIN" -> rolEkle(sirketId, "ADMIN", sonuc);
            default -> {
                // bilinmeyen hedef tipi: sorumluya dus
            }
        }
        return new ArrayList<>(sonuc.values());
    }

    private void sorumluEkle(IstisnaKaydi vaka, Long sirketId, Map<Long, Kullanici> sonuc) {
        if (vaka.getSorumluKullaniciId() != null) {
            kullaniciEkle(vaka.getSorumluKullaniciId(), sirketId, sonuc);
        } else if (vaka.getSorumluRol() != null) {
            rolEkle(sirketId, vaka.getSorumluRol(), sonuc);
        }
    }

    private void kullaniciEkle(Long kullaniciId, Long sirketId, Map<Long, Kullanici> sonuc) {
        if (kullaniciId == null || sonuc.containsKey(kullaniciId)) return;
        Kullanici k = kullaniciRepo.findById(kullaniciId).orElse(null);
        if (k == null || !Boolean.TRUE.equals(k.getActive())) return;
        if (k.getSirketId() != null && !sirketId.equals(k.getSirketId())) return;
        sonuc.put(k.getId(), k);
    }

    private void rolEkle(Long sirketId, String rol, Map<Long, Kullanici> sonuc) {
        if (rol == null || rol.isBlank()) return;
        for (Kullanici k : kullaniciRepo.findBySirketIdAndRole(sirketId, rol)) {
            if (Boolean.TRUE.equals(k.getActive()) && !sonuc.containsKey(k.getId())) {
                sonuc.put(k.getId(), k);
            }
        }
    }

    private void audit(Long sirketId, Long kullaniciId, String islem, Long entityId, String aciklama) {
        try {
            auditLogService.logBasit(kullaniciId, sirketId, islem, "IstisnaEskalasyon", entityId,
                    IstisnaSabitleri.limit(aciklama, 500), null, null, null, null, "Istisna", 35);
        } catch (Exception e) {
            log.warn("Istisna eskalasyon audit kaydi yazilamadi: {}", e.getMessage());
        }
    }

    // ---------------------------------------------------------------- parse yardimcilari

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
            return null;
        }
    }

    private static int sayiInt(Object v) {
        Long l = sayi(v);
        return l == null ? 0 : l.intValue();
    }

    private static boolean bool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        return "true".equalsIgnoreCase(String.valueOf(v).trim());
    }
}
