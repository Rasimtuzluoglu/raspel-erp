package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.*;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.AjandaGorev;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.AjandaGorevRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.*;
import com.raspel.erp.service.sistem.BildirimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Musteri zekasi motoru: davranis, siklik, ortalama sepet, LTV, karlilik,
 * segmentasyon, kisisel ritme dayali risk sinyali, oneriler, temsilci ve
 * teklif donusum analitikleri.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrmAnalitikService {

    private final CariHesapRepository cariHesapRepository;
    private final FaturaRepository faturaRepository;
    private final FaturaKalemRepository faturaKalemRepository;
    private final TeklifRepository teklifRepository;
    private final CrmMusteriMetrikRepository metrikRepository;
    private final CrmRiskSinyaliRepository riskSinyaliRepository;
    private final CrmMusteriProfilRepository profilRepository;
    private final CrmOzelGunRepository ozelGunRepository;
    private final CrmZiyaretRepository ziyaretRepository;
    private final CrmSikayetRepository sikayetRepository;
    private final CrmAnketRepository anketRepository;
    private final CrmAnketCevapRepository anketCevapRepository;
    private final CrmUrunIliskisiRepository urunIliskisiRepository;
    private final AjandaGorevRepository ajandaGorevRepository;
    private final KullaniciRepository kullaniciRepository;
    private final StokRepository stokRepository;
    private final BildirimService bildirimService;

    private static final int MIN_ALISVERIS = 3;
    private static final int RISK_MAKS_ARALIK = 6;
    private static final int RISK_COOLDOWN_GUN = 14;
    private static final int RISK_GOREV_VADE_GUN = 3;
    private static final List<String> RISK_ACIK = List.of("ACIK", "GOREVLENDIRILDI");
    private static final String KAYNAK_RISK = "CRM_RISK";
    private static final String KAYNAK_DOGUM = "CRM_DOGUM_GUNU";
    private static final String KAYNAK_OZEL = "CRM_OZEL_GUN";

    // ==================================================================
    // Toplu analiz / snapshot / risk sinyali / gorev
    // ==================================================================

    @Transactional
    public void analizEt(Long sirketId) {
        if (sirketId == null) return;
        List<CariHesap> cariler = cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId);
        if (cariler == null || cariler.isEmpty()) return;
        LocalDate bugun = LocalDate.now();
        LocalDateTime simdi = LocalDateTime.now();

        Map<Long, List<Alim>> alimMap = new HashMap<>();
        for (Map<String, Object> r : faturaRepository.crmFaturaSatirlari(sirketId)) {
            Long cariId = sayi(r.get("cariId"));
            LocalDate tarih = tarih(r.get("tarih"));
            BigDecimal tutar = para(r.get("tutar"));
            if (cariId == null || tarih == null) continue;
            alimMap.computeIfAbsent(cariId, k -> new ArrayList<>()).add(new Alim(tarih, tutar));
        }
        Map<Long, Maliyet> maliyetMap = maliyetOzeti(faturaKalemRepository.crmMaliyetOzeti(sirketId));

        Map<Long, CrmMusteriMetrik> metrikMap = new HashMap<>();
        for (CrmMusteriMetrik m : metrikRepository.findBySirketId(sirketId)) {
            metrikMap.put(m.getCariHesapId(), m);
        }
        List<CrmRiskSinyali> tumSinyaller = riskSinyaliRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        Map<Long, CrmRiskSinyali> aktifSinyaller = new HashMap<>();
        Map<Long, CrmRiskSinyali> sonSinyaller = new HashMap<>();
        for (CrmRiskSinyali s : tumSinyaller) {
            if (s.getDurum() != null && RISK_ACIK.contains(s.getDurum())) {
                aktifSinyaller.putIfAbsent(s.getCariHesapId(), s);
            }
            sonSinyaller.putIfAbsent(s.getCariHesapId(), s);
        }
        Set<Long> kullaniciIdleri = new HashSet<>();
        for (CariHesap c : cariler) if (c.getTemsilciId() != null) kullaniciIdleri.add(c.getTemsilciId());
        Map<Long, String> kullaniciAdlari = kullaniciAdlari(kullaniciIdleri);

        for (CariHesap cari : cariler) {
            List<Alim> alimlar = alimMap.getOrDefault(cari.getId(), List.of());
            Hesaplanan h = hesapla(cari, alimlar, maliyetMap.get(cari.getId()), bugun);

            CrmRiskSinyali aktif = aktifSinyaller.get(cari.getId());
            if (aktif != null && h.sonAlisverisTarihi != null
                    && (aktif.getSonAlisverisTarihi() == null
                    || h.sonAlisverisTarihi.isAfter(aktif.getSonAlisverisTarihi()))) {
                sinyalKapat(aktif, "KAPANDI_ALISVERIS", "Musteri yeniden alisveris yapti");
                aktif = null;
            } else if (aktif != null && "DUSUK".equals(h.riskSeviyesi)) {
                sinyalKapat(aktif, "KAPANDI", "Risk sinyali kosullari ortadan kalkti");
                aktif = null;
            }
            CrmRiskSinyali sinyal = aktif;
            if (sinyal != null) {
                sinyal.setSeviye(h.riskSeviyesi);
                sinyal.setSkor(h.riskSkoru);
                sinyal.setGuven(h.riskGuveni);
                sinyal.setGecikmeOrani(h.gecikmeOrani);
                sinyal.setGecenGun(h.gecenGun);
                sinyal.setBeklenenAralikGun(h.beklenenAralikGun);
                sinyal.setSonAlisverisTarihi(h.sonAlisverisTarihi);
                sinyal.setGerekceler(birlestir(h.riskGerekceleri));
                sinyal = riskSinyaliRepository.save(sinyal);
            } else if ("ORTA".equals(h.riskSeviyesi) || "YUKSEK".equals(h.riskSeviyesi)) {
                CrmRiskSinyali son = sonSinyaller.get(cari.getId());
                boolean cooldown = son != null && son.getKapanisTarihi() != null
                        && !RISK_ACIK.contains(son.getDurum())
                        && son.getKapanisTarihi().plusDays(RISK_COOLDOWN_GUN).isAfter(simdi)
                        && !"KAPANDI_ALISVERIS".equals(son.getDurum());
                if (!cooldown) {
                    sinyal = riskSinyaliRepository.save(CrmRiskSinyali.builder()
                            .sirketId(sirketId).cariHesapId(cari.getId()).temsilciId(cari.getTemsilciId())
                            .tur("ALISVERIS_RITMI").seviye(h.riskSeviyesi).skor(h.riskSkoru)
                            .guven(h.riskGuveni).gecikmeOrani(h.gecikmeOrani).gecenGun(h.gecenGun)
                            .beklenenAralikGun(h.beklenenAralikGun).sonAlisverisTarihi(h.sonAlisverisTarihi)
                            .gerekceler(birlestir(h.riskGerekceleri)).durum("ACIK")
                            .tespitTarihi(simdi).build());
                }
            }
            boolean acikGorevVar = false;
            if (sinyal != null && "YUKSEK".equals(sinyal.getSeviye()) && sinyal.getGorevId() == null) {
                AjandaGorev gorev = riskGoreviOlustur(sirketId, cari, h, sinyal);
                if (gorev != null) {
                    sinyal.setGorevId(gorev.getId());
                    sinyal.setDurum("GOREVLENDIRILDI");
                    sinyal = riskSinyaliRepository.save(sinyal);
                }
            }
            if (sinyal != null && sinyal.getGorevId() != null) {
                AjandaGorev g = ajandaGorevRepository.findById(sinyal.getGorevId()).orElse(null);
                acikGorevVar = g != null && "BEKLIYOR".equals(g.getDurum());
            }

            CrmMusteriMetrik m = metrikMap.getOrDefault(cari.getId(), CrmMusteriMetrik.builder()
                    .sirketId(sirketId).cariHesapId(cari.getId()).build());
            m.setTemsilciId(cari.getTemsilciId());
            m.setSonAlisverisTarihi(h.sonAlisverisTarihi);
            m.setGecenGun(h.gecenGun);
            m.setFaturaSayisi(h.faturaSayisi);
            m.setAlisverisSayisi(h.alisverisSayisi);
            m.setToplamCiro(h.toplamCiro);
            m.setToplamMaliyet(h.toplamMaliyet);
            m.setBrutKar(h.brutKar);
            m.setKarMarjiYuzde(h.karMarjiYuzde);
            m.setMaliyetVerisiTam(h.maliyetVerisiTam);
            m.setOrtalamaSiparisTutari(h.ortalamaSiparisTutari);
            m.setMedyanSiparisTutari(h.medyanSiparisTutari);
            m.setOrtalamaAlisverisAraligiGun(h.beklenenAralikGun);
            m.setAralikDegiskenligiYuzde(h.aralikDegiskenligiYuzde);
            m.setAylikSiparisSikligi(h.aylikSiparisSikligi);
            m.setSon90SiparisSayisi(h.son90SiparisSayisi);
            m.setOnceki90SiparisSayisi(h.onceki90SiparisSayisi);
            m.setSiparisTrendYuzde(h.siparisTrendYuzde);
            m.setLtvGerceklesen(h.ltvGerceklesen);
            m.setLtvTahmini12Ay(h.ltvTahmini12Ay);
            m.setRiskSeviyesi(h.riskSeviyesi);
            m.setRiskSkoru(h.riskSkoru);
            m.setRiskGuveni(h.riskGuveni);
            m.setRiskGerekceleri(birlestir(h.riskGerekceleri));
            m.setGecikmeOrani(h.gecikmeOrani);
            m.setBeklenenAralikGun(h.beklenenAralikGun);
            m.setAktifRiskSinyaliId(sinyal != null ? sinyal.getId() : null);
            m.setAcikRiskGoreviVar(acikGorevVar);
            m.setSegment(h.segment);
            m.setSegmentGerekce(h.segmentGerekce);
            m.setBakiye(cari.getBakiye());
            m.setKrediLimiti(cari.getKrediLimiti());
            m.setHesaplamaTarihi(simdi);
            metrikRepository.save(m);
        }
    }

    @Transactional
    public void urunIliskileriniYenile(Long sirketId) {
        if (sirketId == null) return;
        List<Map<String, Object>> satirlar = faturaKalemRepository
                .crmUrunBirliktelikSatirlari(sirketId, LocalDate.now().minusDays(365));
        Map<Long, Set<Long>> faturaUrunleri = new HashMap<>();
        if (satirlar != null) {
            for (Map<String, Object> r : satirlar) {
                Long faturaId = sayi(r.get("faturaId"));
                Long stokId = sayi(r.get("stokId"));
                if (faturaId == null || stokId == null) continue;
                faturaUrunleri.computeIfAbsent(faturaId, k -> new HashSet<>()).add(stokId);
            }
        }
        Map<Long, Long> destek = new HashMap<>();
        Map<String, Long> ciftler = new HashMap<>();
        for (Set<Long> urunler : faturaUrunleri.values()) {
            List<Long> liste = new ArrayList<>(urunler);
            for (Long u : liste) destek.merge(u, 1L, Long::sum);
            for (int i = 0; i < liste.size(); i++) {
                for (int j = i + 1; j < liste.size(); j++) {
                    long a = Math.min(liste.get(i), liste.get(j));
                    long b = Math.max(liste.get(i), liste.get(j));
                    ciftler.merge(a + ":" + b, 1L, Long::sum);
                }
            }
        }
        urunIliskisiRepository.deleteBySirketId(sirketId);
        List<Map.Entry<String, Long>> enIyi = new ArrayList<>(ciftler.entrySet());
        enIyi.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        List<CrmUrunIliskisi> kayitlar = new ArrayList<>();
        for (Map.Entry<String, Long> e : enIyi.stream().limit(5000).toList()) {
            String[] p = e.getKey().split(":");
            long a = Long.parseLong(p[0]);
            long b = Long.parseLong(p[1]);
            long adet = e.getValue();
            long aDestek = Math.max(1L, destek.getOrDefault(a, 1L));
            BigDecimal guven = BigDecimal.valueOf(adet).divide(BigDecimal.valueOf(aDestek), 4, RoundingMode.HALF_UP);
            kayitlar.add(CrmUrunIliskisi.builder()
                    .sirketId(sirketId).urunAId(a).urunBId(b).birlikteAdet((int) adet).guven(guven).build());
        }
        if (!kayitlar.isEmpty()) urunIliskisiRepository.saveAll(kayitlar);
    }

    @Transactional
    public void ozelGunGorevleriniOlustur(Long sirketId) {
        if (sirketId == null) return;
        LocalDate bugun = LocalDate.now();
        List<CariHesap> cariler = cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId);
        Map<Long, CariHesap> cariMap = new HashMap<>();
        for (CariHesap c : cariler) cariMap.put(c.getId(), c);
        // Ayni yillik olay icin yil donumunde mükerrer gorev olusmasin; 340 gunluk pencere.
        LocalDateTime pencereBas = LocalDateTime.now().minusDays(340);
        for (CrmMusteriProfil profil : profilRepository.findBySirketId(sirketId)) {
            CariHesap cari = cariMap.get(profil.getCariHesapId());
            if (cari == null || profil.getDogumAyi() == null || profil.getDogumGunu() == null) continue;
            LocalDate dogum = sonrakiTarih(profil.getDogumAyi(), profil.getDogumGunu(), bugun);
            LocalDate hatirlatma = dogum.minusDays(3);
            if (!bugun.isBefore(hatirlatma) && !bugun.isAfter(dogum)
                    && !ajandaGorevRepository.existsBySirketIdAndKaynakTurAndKaynakIdAndOlusturmaTarihiGreaterThanEqual(
                    sirketId, KAYNAK_DOGUM, cari.getId(), pencereBas)) {
                String baslik = "Dogum gunu: " + cari.getAd() + " (" + iki(profil.getDogumGunu()) + "." + iki(profil.getDogumAyi()) + ")";
                belirliGunGoreviOlustur(sirketId, cari, KAYNAK_DOGUM, cari.getId(), baslik,
                        "Musteri dogum gunu yaklasiyor. Icerik: musteriye ic hatirlatma; otomatik musteri mesaji gonderilmez.",
                        dogum, "ORTA");
            }
        }
        for (CrmOzelGun g : ozelGunRepository.findBySirketIdAndAktifTrue(sirketId)) {
            CariHesap cari = cariMap.get(g.getCariHesapId());
            if (cari == null) continue;
            LocalDate tarih = sonrakiTarih(g.getAy(), g.getGun(), bugun);
            int kacGun = g.getHatirlatmaGunOnce() == null ? 3 : Math.max(0, Math.min(30, g.getHatirlatmaGunOnce()));
            LocalDate hatirlatma = tarih.minusDays(kacGun);
            if (!bugun.isBefore(hatirlatma) && !bugun.isAfter(tarih)
                    && !ajandaGorevRepository.existsBySirketIdAndKaynakTurAndKaynakIdAndOlusturmaTarihiGreaterThanEqual(
                    sirketId, KAYNAK_OZEL, g.getId(), pencereBas)) {
                String baslik = "Ozel gun: " + g.getAd() + " - " + cari.getAd() + " (" + iki(g.getGun()) + "." + iki(g.getAy()) + ")";
                belirliGunGoreviOlustur(sirketId, cari, KAYNAK_OZEL, g.getId(), baslik,
                        "Musteriye ait ozel gun yaklasiyor: " + g.getAd(), tarih, "ORTA");
            }
        }
    }

    @Transactional
    public CrmOzetDTO yenile(Long sirketId) {
        analizEt(sirketId);
        urunIliskileriniYenile(sirketId);
        ozelGunGorevleriniOlustur(sirketId);
        return ozet(sirketId);
    }

    private void belirliGunGoreviOlustur(Long sirketId, CariHesap cari, String kaynakTur, Long kaynakId,
                                         String baslik, String aciklama, LocalDate tarih, String oncelik) {
        Kullanici hedef = sorumluKullanici(cari, sirketId);
        if (hedef == null) return;
        String kisaBaslik = baslik.length() > 200 ? baslik.substring(0, 200) : baslik;
        AjandaGorev gorev = ajandaGorevRepository.save(AjandaGorev.builder()
                .kullaniciId(hedef.getId()).sirketId(sirketId)
                .baslik(kisaBaslik).aciklama(aciklama)
                .bitisTarihi(tarih).oncelik(oncelik).durum("BEKLIYOR")
                .kaynakTur(kaynakTur).kaynakId(kaynakId).build());
        bildirimGonder(sirketId, hedef, kisaBaslik, "Musteri zekasi hatirlatmasi: " + tarih);
    }

    private AjandaGorev riskGoreviOlustur(Long sirketId, CariHesap cari, Hesaplanan h, CrmRiskSinyali sinyal) {
        Kullanici hedef = sorumluKullanici(cari, sirketId);
        if (hedef == null) return null;
        String baslik = "Kayip riski sinyali: " + cari.getAd() + " - " + h.gecenGun + " gundur alisveris yok";
        if (baslik.length() > 200) baslik = baslik.substring(0, 200);
        String aciklama = "Bu bir gecmis veriye dayali risk sinyalidir; kesin kayip degildir.\n"
                + "Beklenen alisveris araligi: ~" + yuzdeStr(h.beklenenAralikGun, 1) + " gun; gecen: "
                + h.gecenGun + " gun; gecikme: " + yuzdeStr(h.gecikmeOrani, 2) + "x\n"
                + "Gerekceler: " + String.join(" | ", h.riskGerekceleri) + "\n"
                + "Son alisveris: " + h.sonAlisverisTarihi + " | Toplam ciro: " + paraStr(h.toplamCiro)
                + " | Gerceklesen LTV (brut kar): " + paraStr(h.ltvGerceklesen) + "\n"
                + "Oneri: Musteriyi arayin, ihtiyacini sorun veya guncel bir teklif hazirlayin.";
        if (aciklama.length() > 1000) aciklama = aciklama.substring(0, 1000);
        AjandaGorev gorev = ajandaGorevRepository.save(AjandaGorev.builder()
                .kullaniciId(hedef.getId()).sirketId(sirketId).baslik(baslik).aciklama(aciklama)
                .bitisTarihi(LocalDate.now().plusDays(RISK_GOREV_VADE_GUN))
                .oncelik("YUKSEK").durum("BEKLIYOR")
                .kaynakTur(KAYNAK_RISK).kaynakId(sinyal.getId()).build());
        bildirimGonder(sirketId, hedef, baslik, "Musteri zekasi risk sinyali: " + cari.getAd());
        return gorev;
    }

    private void bildirimGonder(Long sirketId, Kullanici hedef, String baslik, String mesaj) {
        try {
            if (bildirimService != null) {
                if (hedef.getUsername() != null) {
                    bildirimService.bildirimGonder(sirketId, "CRM", baslik, mesaj, hedef.getUsername());
                } else {
                    bildirimService.bildirimGonder(sirketId, "CRM", baslik, mesaj, null, hedef.getId());
                }
            }
        } catch (Exception e) {
            log.warn("CRM bildirimi gonderilemedi: {}", e.getMessage());
        }
    }

    private Kullanici sorumluKullanici(CariHesap cari, Long sirketId) {
        if (cari.getTemsilciId() != null) {
            Kullanici k = kullaniciRepository.findById(cari.getTemsilciId()).orElse(null);
            if (k != null && !Boolean.FALSE.equals(k.getActive()) && kullaniciSirkette(k, sirketId)) return k;
        }
        List<Kullanici> adminler = kullaniciRepository.findBySirketIdAndRole(sirketId, "ADMIN");
        if (adminler != null) {
            for (Kullanici k : adminler) {
                if (k != null && !Boolean.FALSE.equals(k.getActive())) return k;
            }
        }
        List<Kullanici> sirketKullanicilari = kullaniciRepository.findBySirketId(sirketId);
        if (sirketKullanicilari != null) {
            for (Kullanici k : sirketKullanicilari) {
                if (k != null && !Boolean.FALSE.equals(k.getActive())) return k;
            }
        }
        return null;
    }

    private boolean kullaniciSirkette(Kullanici k, Long sirketId) {
        return (k.getSirketId() != null && k.getSirketId().equals(sirketId))
                || (k.getUsername() != null && kullaniciRepository.sirketUyeligiVarMi(k.getUsername(), sirketId));
    }

    private void sinyalKapat(CrmRiskSinyali sinyal, String durum, String neden) {
        sinyal.setDurum(durum);
        sinyal.setKapanisTarihi(LocalDateTime.now());
        sinyal.setKapanisNedeni(neden);
        riskSinyaliRepository.save(sinyal);
        if (sinyal.getGorevId() != null) {
            AjandaGorev g = ajandaGorevRepository.findById(sinyal.getGorevId()).orElse(null);
            if (g != null && "BEKLIYOR".equals(g.getDurum())) {
                if ("KAPANDI_ALISVERIS".equals(durum)) {
                    g.setDurum("TAMAMLANDI");
                    String ek = "\n[Sistem] Musteri yeniden alisveris yaptigi icin risk gorevi otomatik tamamlandi.";
                    g.setAciklama(eklentiEkle(g.getAciklama(), ek));
                } else if ("KAPANDI".equals(durum)) {
                    g.setDurum("IPTAL");
                    g.setAciklama(eklentiEkle(g.getAciklama(), "\n[Sistem] Risk sinyali kosullari ortadan kalkti."));
                }
                ajandaGorevRepository.save(g);
            }
        }
    }

    // ==================================================================
    // Musteri hesaplama
    // ==================================================================

    private Hesaplanan hesapla(CariHesap cari, List<Alim> alimlar, Maliyet maliyet, LocalDate bugun) {
        Hesaplanan h = new Hesaplanan();
        List<Alim> sirali = new ArrayList<>(alimlar != null ? alimlar : List.of());
        sirali.sort(Comparator.comparing(Alim::tarih));
        h.faturaSayisi = sirali.size();
        BigDecimal ciro = BigDecimal.ZERO;
        List<BigDecimal> tutarlar = new ArrayList<>();
        TreeMap<LocalDate, Boolean> gunler = new TreeMap<>();
        int son90 = 0;
        int onceki90 = 0;
        LocalDate son90Bas = bugun.minusDays(89);
        LocalDate onceki90Bas = bugun.minusDays(179);
        LocalDate onceki90Bit = bugun.minusDays(90);
        for (Alim a : sirali) {
            ciro = ciro.add(a.tutar);
            tutarlar.add(a.tutar);
            gunler.put(a.tarih, true);
            if (!a.tarih.isAfter(bugun)) {
                if (!a.tarih.isBefore(son90Bas)) son90++;
                else if (!a.tarih.isBefore(onceki90Bas) && !a.tarih.isAfter(onceki90Bit)) onceki90++;
            }
        }
        h.toplamCiro = para(ciro);
        h.alisverisSayisi = gunler.size();
        h.son90SiparisSayisi = son90;
        h.onceki90SiparisSayisi = onceki90;
        h.siparisTrendYuzde = onceki90 > 0
                ? BigDecimal.valueOf((son90 - onceki90) * 100.0 / onceki90).setScale(2, RoundingMode.HALF_UP)
                : (son90 > 0 ? BigDecimal.valueOf(100) : BigDecimal.ZERO);
        if (!sirali.isEmpty()) {
            LocalDate ilk = sirali.get(0).tarih;
            LocalDate son = sirali.get(sirali.size() - 1).tarih;
            h.ilkAlisverisTarihi = ilk;
            h.sonAlisverisTarihi = son;
            h.gecenGun = (int) Math.max(0, ChronoUnit.DAYS.between(son, bugun));
        }
        if (!tutarlar.isEmpty()) {
            h.ortalamaSiparisTutari = para(ciro.divide(BigDecimal.valueOf(tutarlar.size()), 4, RoundingMode.HALF_UP));
            h.medyanSiparisTutari = para(medyanDecimal(tutarlar));
        }
        h.toplamMaliyet = maliyet != null ? para(maliyet.maliyet) : BigDecimal.ZERO;
        h.brutKar = para(h.toplamCiro.subtract(h.toplamMaliyet));
        h.karMarjiYuzde = h.toplamCiro.signum() > 0
                ? h.brutKar.multiply(BigDecimal.valueOf(100)).divide(h.toplamCiro, 2, RoundingMode.HALF_UP)
                : null;
        h.maliyetVerisiTam = maliyet != null && maliyet.kalemSayisi > 0 && maliyet.maliyetsizKalem == 0;
        if (h.ilkAlisverisTarihi != null) {
            long ay = ChronoUnit.MONTHS.between(h.ilkAlisverisTarihi.withDayOfMonth(1), bugun.withDayOfMonth(1)) + 1;
            h.aktifAy = (int) Math.max(1L, Math.min(ay, 120L));
            h.aylikSiparisSikligi = BigDecimal.valueOf(h.faturaSayisi)
                    .divide(BigDecimal.valueOf(h.aktifAy), 2, RoundingMode.HALF_UP);
        }
        // LTV: gerceklesen brut kar + 12 aylik ortalama bazli tahmin
        h.ltvGerceklesen = h.brutKar;
        h.ltvTahmini12Ay = h.aktifAy > 0
                ? h.brutKar.divide(BigDecimal.valueOf(h.aktifAy), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(12)).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Kisisel ritim: benzersiz alisveris gunleri arasindaki araliklar
        List<Long> araliklar = new ArrayList<>();
        LocalDate onceki = null;
        for (LocalDate g : gunler.keySet()) {
            if (onceki != null) araliklar.add(Math.max(1, ChronoUnit.DAYS.between(onceki, g)));
            onceki = g;
        }
        if (!araliklar.isEmpty()) {
            List<Long> kullanilan = araliklar.size() > RISK_MAKS_ARALIK
                    ? araliklar.subList(araliklar.size() - RISK_MAKS_ARALIK, araliklar.size())
                    : araliklar;
            double ort = kullanilan.stream().mapToLong(Long::longValue).average().orElse(1);
            List<Double> sorted = kullanilan.stream().map(Long::doubleValue).sorted().toList();
            double medyan = medyanDouble(sorted);
            h.beklenenAralikGun = BigDecimal.valueOf(Math.max(1, medyan)).setScale(2, RoundingMode.HALF_UP);
            if (ort > 0) {
                double varyans = sorted.stream().mapToDouble(x -> Math.pow(x - ort, 2)).average().orElse(0);
                double std = Math.sqrt(varyans);
                h.aralikDegiskenligiYuzde = BigDecimal.valueOf(std / ort * 100.0).setScale(2, RoundingMode.HALF_UP);
            }
            int gapSayisi = kullanilan.size();
            h.riskGuveni = gapSayisi >= 4 && h.aralikDegiskenligiYuzde != null
                    && h.aralikDegiskenligiYuzde.compareTo(BigDecimal.valueOf(35)) <= 0
                    ? "YUKSEK" : gapSayisi >= 2 ? "ORTA" : "DUSUK";
        } else {
            h.riskGuveni = "DUSUK";
        }
        List<String> gerekceler = new ArrayList<>();
        h.riskSeviyesi = "DUSUK";
        h.riskSkoru = 0;
        if (h.alisverisSayisi < MIN_ALISVERIS || h.sonAlisverisTarihi == null || h.beklenenAralikGun == null) {
            gerekceler.add("Risk analizi icin en az " + MIN_ALISVERIS + " tamamlanmis alisveris gerekir.");
            if (h.sonAlisverisTarihi != null) gerekceler.add("Son alisveristen bu yana " + h.gecenGun + " gun gecti.");
        } else {
            double beklenen = h.beklenenAralikGun.doubleValue();
            double oran = h.gecenGun / beklenen;
            h.gecikmeOrani = BigDecimal.valueOf(oran).setScale(2, RoundingMode.HALF_UP);
            int skor = oran >= 3.0 ? 85 : oran >= 2.0 ? 60 + (int) Math.round((oran - 2.0) * 10) : oran >= 1.5 ? 35 : 10;
            if (h.siparisTrendYuzde != null) {
                if (h.siparisTrendYuzde.compareTo(BigDecimal.valueOf(-40)) <= 0) skor += 10;
                else if (h.siparisTrendYuzde.compareTo(BigDecimal.valueOf(-20)) <= 0) skor += 5;
            }
            skor = Math.max(0, Math.min(100, skor));
            h.riskSkoru = skor;
            String seviye = oran >= 3.0 ? "YUKSEK" : oran >= 2.0 ? "ORTA" : "DUSUK";
            // YUKSEK risk icin en az 21 gun gecmis olmasi gerekir; kisa ritimde 3x erken uyari ORTA kalir.
            if ("YUKSEK".equals(seviye) && h.gecenGun < 21) {
                seviye = h.gecenGun >= 14 ? "ORTA" : "DUSUK";
            }
            if ("ORTA".equals(seviye) && h.gecenGun >= 21 && oran >= 2.0
                    && (h.toplamCiro.compareTo(BigDecimal.valueOf(100000)) >= 0
                    || (h.siparisTrendYuzde != null && h.siparisTrendYuzde.compareTo(BigDecimal.valueOf(-40)) <= 0))) {
                seviye = "YUKSEK";
            }
            if (h.gecenGun < 14 && "ORTA".equals(seviye)) seviye = "DUSUK";
            h.riskSeviyesi = seviye;
            gerekceler.add("Son alisveristen bu yana " + h.gecenGun + " gun gecti.");
            gerekceler.add("Son " + Math.min(RISK_MAKS_ARALIK, Math.max(1, araliklar.size()))
                    + " alisveris araliginin medyani ~" + yuzdeStr(h.beklenenAralikGun, 1)
                    + " gun; gecikme orani " + yuzdeStr(h.gecikmeOrani, 2) + "x.");
            if (h.siparisTrendYuzde != null && h.siparisTrendYuzde.compareTo(BigDecimal.valueOf(-20)) <= 0) {
                gerekceler.add("Son 90 gundeki siparis sayisi onceki 90 gune gore %"
                        + h.siparisTrendYuzde.abs().setScale(0, RoundingMode.HALF_UP) + " azaldi.");
            }
            if (!"DUSUK".equals(seviye)) {
                gerekceler.add("Bu bir gecmis veriye dayali risk sinyalidir; kesin kayip degildir.");
            }
        }
        h.riskGerekceleri = gerekceler;

        // Segmentasyon (risk ve karlilikla birlikte, aciklanabilir kurallar)
        BigDecimal borc = cari.getBakiye() != null && cari.getBakiye().signum() < 0
                ? cari.getBakiye().negate() : BigDecimal.ZERO;
        BigDecimal riskLimiti = cari.getKrediLimiti() != null && cari.getKrediLimiti().signum() > 0
                ? cari.getKrediLimiti() : BigDecimal.valueOf(10000);
        boolean borcluRiskli = borc.signum() > 0 && borc.compareTo(riskLimiti) >= 0;
        if (h.sonAlisverisTarihi == null) {
            h.segment = "GELISMEDE";
            h.segmentGerekce = "Kayitli musteri, henuz kesilmis satis faturasi yok.";
        } else if (borcluRiskli) {
            h.segment = "BORCLU_RISKLI";
            h.segmentGerekce = "Net borc " + paraStr(borc) + " (risk esigi " + paraStr(riskLimiti) + ")";
        } else if (("ORTA".equals(h.riskSeviyesi) || "YUKSEK".equals(h.riskSeviyesi)) && h.gecenGun != null && h.gecenGun <= 180) {
            h.segment = "SESSIZ_RISKLI";
            h.segmentGerekce = h.riskGerekceleri.get(0) + " " + h.riskGerekceleri.get(1);
        } else if (h.gecenGun != null && h.gecenGun > 180) {
            h.segment = "PASIF";
            h.segmentGerekce = "Son 6 aydir (" + h.gecenGun + " gun) satis yok.";
        } else if (h.toplamCiro.compareTo(BigDecimal.valueOf(100000)) >= 0
                && h.faturaSayisi >= 6 && h.gecenGun != null && h.gecenGun <= 60) {
            h.segment = "SAMPION";
            h.segmentGerekce = "Yuksek ciro, duzenli alisveris ve yakin temas.";
        } else if (h.toplamCiro.compareTo(BigDecimal.valueOf(100000)) >= 0 && h.brutKar.signum() > 0) {
            h.segment = "VIP_KARLI";
            h.segmentGerekce = "Yillik donemde yuksek ciro ve pozitif brut kar.";
        } else if (h.faturaSayisi >= 4 && h.gecenGun != null && h.gecenGun <= 90) {
            h.segment = "SADIK";
            h.segmentGerekce = h.faturaSayisi + " fatura ve son 90 gunde alisveris.";
        } else if (h.ilkAlisverisTarihi != null && h.gecenGun != null && h.gecenGun <= 30
                && h.faturaSayisi <= 2 && ChronoUnit.DAYS.between(h.ilkAlisverisTarihi, bugun) <= 30) {
            h.segment = "YENI";
            h.segmentGerekce = "Ilk alisveris son 30 gun icinde.";
        } else if ((h.faturaSayisi >= 3 || h.toplamCiro.compareTo(BigDecimal.valueOf(25000)) >= 0)
                && h.gecenGun != null && h.gecenGun <= 90) {
            h.segment = "POTANSIYEL";
            h.segmentGerekce = "Artan islem hacmi, sadik segment esigine yakin.";
        } else if (h.gecenGun != null && h.gecenGun <= 90) {
            h.segment = "AKTIF";
            h.segmentGerekce = "Son 90 gun icinde alisveris var.";
        } else {
            h.segment = "UYUYAN";
            h.segmentGerekce = "Son alisveris 91-180 gun once.";
        }
        return h;
    }

    // ==================================================================
    // Okuma / DTO
    // ==================================================================

    @Transactional
    public List<CrmMusteriMetrikDTO> metrikListesi(Long sirketId) {
        if (sirketId == null) return List.of();
        List<CrmMusteriMetrik> metrikler = metrikRepository.findBySirketId(sirketId);
        if (metrikler.isEmpty()) {
            analizEt(sirketId);
            metrikler = metrikRepository.findBySirketId(sirketId);
        }
        if (metrikler.isEmpty()) return List.of();
        Map<Long, CariHesap> cariMap = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId)) cariMap.put(c.getId(), c);
        Set<Long> kullaniciIdleri = new HashSet<>();
        for (CrmMusteriMetrik m : metrikler) if (m.getTemsilciId() != null) kullaniciIdleri.add(m.getTemsilciId());
        for (CariHesap c : cariMap.values()) if (c.getTemsilciId() != null) kullaniciIdleri.add(c.getTemsilciId());
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdleri);
        List<CrmMusteriMetrikDTO> sonuc = new ArrayList<>();
        for (CrmMusteriMetrik m : metrikler) {
            CariHesap c = cariMap.get(m.getCariHesapId());
            if (c == null) continue;
            sonuc.add(metrikDTO(m, c, adlar));
        }
        return sonuc;
    }

    @Transactional
    public CrmMusteriListesiDTO musteriler(Long sirketId, String q, String segment, String risk,
                                           Long temsilciId, Integer sayfa, Integer boyut) {
        List<CrmMusteriMetrikDTO> tumu = metrikListesi(sirketId);
        String arama = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        String segF = segment == null || segment.isBlank() ? null : segment.trim().toUpperCase(Locale.ROOT);
        String riskF = risk == null || risk.isBlank() ? null : risk.trim().toUpperCase(Locale.ROOT);
        List<CrmMusteriMetrikDTO> filtreli = tumu.stream().filter(m -> {
            if (segF != null && !segF.equals(m.getSegment())) return false;
            if (riskF != null && !riskF.equals(m.getRiskSeviyesi())) return false;
            if (temsilciId != null && !Objects.equals(m.getTemsilciId(), temsilciId)) return false;
            if (arama != null) {
                String metin = ((m.getCariAd() != null ? m.getCariAd() : "") + " "
                        + (m.getTemsilciAd() != null ? m.getTemsilciAd() : "")).toLowerCase(Locale.ROOT);
                if (!metin.contains(arama)) return false;
            }
            return true;
        }).sorted(Comparator
                .comparing((CrmMusteriMetrikDTO m) -> riskSirasi(m.getRiskSeviyesi()))
                .thenComparing(CrmMusteriMetrikDTO::getRiskSkoru, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CrmMusteriMetrikDTO::getCariAd, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        int s = sayfa == null || sayfa < 0 ? 0 : sayfa;
        int b = boyut == null || boyut <= 0 ? 25 : Math.min(boyut, 200);
        int bas = Math.min(filtreli.size(), s * b);
        int son = Math.min(filtreli.size(), bas + b);
        Instant hesaplama = tumu.stream().map(CrmMusteriMetrikDTO::getHesaplamaTarihi)
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        return CrmMusteriListesiDTO.builder()
                .icerik(new ArrayList<>(filtreli.subList(bas, son)))
                .toplam((long) filtreli.size()).sayfa(s).boyut(b).hesaplamaTarihi(hesaplama).build();
    }

    @Transactional
    public CrmMusteriZekasiDTO musteriZekasi(Long sirketId, Long cariId, CrmMusteriOperasyonService operasyon) {
        if (sirketId == null || cariId == null) throw new BusinessException("Musteri belirtilmedi");
        CariHesap cari = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!sirketId.equals(cari.getSirketId())) throw new BusinessException("Bu musteriye erisim yetkiniz yok");
        CrmMusteriMetrik metrik = metrikRepository.findBySirketIdAndCariHesapId(sirketId, cariId).orElse(null);
        if (metrik == null) {
            analizEt(sirketId);
            metrik = metrikRepository.findBySirketIdAndCariHesapId(sirketId, cariId).orElse(null);
        }
        Map<Long, String> adlar = kullaniciAdlari(cari.getTemsilciId() != null
                ? Set.of(cari.getTemsilciId()) : Set.of());
        CrmMusteriMetrikDTO metrikDTO = metrik != null ? metrikDTO(metrik, cari, adlar)
                : CrmMusteriMetrikDTO.builder().cariHesapId(cariId).cariAd(cari.getAd()).build();

        CrmMusteriProfilDTO profil = operasyon != null
                ? operasyon.profil(sirketId, cariId)
                : CrmMusteriProfilDTO.builder().cariHesapId(cariId).ozelGunler(List.of()).build();

        List<CrmRiskSinyali> aktifler = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdAndDurumIn(sirketId, cariId, RISK_ACIK);
        List<CrmRiskSinyali> acikSinyaller = cariId == null ? List.of() : riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(sirketId, cariId);
        CrmRiskSinyali aktif = aktifler != null && !aktifler.isEmpty() ? aktifler.get(0) : null;
        CrmRiskSinyaliDTO aktifDTO = aktif != null
                ? sinyalDTO(aktif, Map.of(cariId, cari), adlar, gorevMap(Set.of(aktif.getGorevId() != null ? aktif.getGorevId() : -1L)))
                : null;

        List<CrmGorevOzetDTO> acikGorevler = new ArrayList<>();
        Map<Long, AjandaGorev> gorevMap = new HashMap<>();
        if (aktif != null && aktif.getGorevId() != null) {
            ajandaGorevRepository.findById(aktif.getGorevId()).ifPresent(g -> gorevMap.put(g.getId(), g));
        }
        for (AjandaGorev g : ajandaGorevRepository
                .findBySirketIdAndKaynakTurAndKaynakIdAndDurum(sirketId, KAYNAK_DOGUM, cariId, "BEKLIYOR")) {
            gorevMap.put(g.getId(), g);
        }
        for (CrmOzelGun og : ozelGunRepository.findBySirketIdAndCariHesapIdOrderByAyAscGunAsc(sirketId, cariId)) {
            for (AjandaGorev g : ajandaGorevRepository
                    .findBySirketIdAndKaynakTurAndKaynakIdAndDurum(sirketId, KAYNAK_OZEL, og.getId(), "BEKLIYOR")) {
                gorevMap.put(g.getId(), g);
            }
        }
        for (AjandaGorev g : gorevMap.values()) {
            if (!"BEKLIYOR".equals(g.getDurum())) continue;
            acikGorevler.add(CrmGorevOzetDTO.builder()
                    .id(g.getId()).baslik(g.getBaslik()).aciklama(g.getAciklama())
                    .bitisTarihi(g.getBitisTarihi()).oncelik(g.getOncelik()).durum(g.getDurum())
                    .kaynakTur(g.getKaynakTur()).kaynakId(g.getKaynakId())
                    .olusturmaTarihi(g.getOlusturmaTarihi())
                    .build());
        }

        return CrmMusteriZekasiDTO.builder()
                .cariHesapId(cari.getId()).cariAd(cari.getAd())
                .telefon(cari.getTelefon()).email(cari.getEmail())
                .temsilciId(cari.getTemsilciId())
                .temsilciAd(cari.getTemsilciId() != null ? adlar.get(cari.getTemsilciId()) : cari.getTemsilciAd())
                .bakiye(cari.getBakiye()).krediLimiti(cari.getKrediLimiti())
                .aktif(cari.getAktif()).etiketler(cari.getEtiketler())
                .segment(metrikDTO.getSegment())
                .profil(profil)
                .metrik(metrikDTO)
                .aktifRiskSinyali(aktifDTO)
                .acikGorevler(acikGorevler)
                .oneriler(oneriler(sirketId, cariId))
                .build();
    }

    @Transactional
    public CrmOzetDTO ozet(Long sirketId) {
        List<CrmMusteriMetrikDTO> metrikler = metrikListesi(sirketId);
        List<CrmRiskSinyaliDTO> sinyaller = riskSinyalleri(sirketId, null, 10);
        LocalDate bugun = LocalDate.now();
        LocalDateTime simdi = LocalDateTime.now();
        int riskliYuksek = (int) metrikler.stream().filter(m -> "YUKSEK".equals(m.getRiskSeviyesi())).count();
        int riskliOrta = (int) metrikler.stream().filter(m -> "ORTA".equals(m.getRiskSeviyesi())).count();
        BigDecimal toplamCiro = metrikler.stream().map(m -> nz(m.getToplamCiro())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal brutKar = metrikler.stream().map(m -> nz(m.getBrutKar())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal toplamAdet = BigDecimal.valueOf(metrikler.stream().mapToLong(m -> m.getFaturaSayisi() != null ? m.getFaturaSayisi() : 0).sum());
        BigDecimal ortSepet = toplamAdet.signum() > 0
                ? toplamCiro.divide(toplamAdet, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        List<CrmZiyaret> ziyaretler = ziyaretRepository.findBySirketIdOrderByPlanlananTarihAsc(sirketId);
        int bugunZiyaret = 0;
        int gecikmisZiyaret = 0;
        if (ziyaretler != null) {
            for (CrmZiyaret z : ziyaretler) {
                if (!"PLANLANDI".equals(z.getDurum()) || z.getPlanlananTarih() == null) continue;
                if (z.getPlanlananTarih().toLocalDate().equals(bugun)) bugunZiyaret++;
                else if (z.getPlanlananTarih().isBefore(simdi)) gecikmisZiyaret++;
            }
        }
        List<CrmSikayet> sikayetler = sikayetRepository.findBySirketIdOrderByAcilisTarihiDesc(sirketId);
        int acikSikayet = (int) (sikayetler == null ? 0 : sikayetler.stream()
                .filter(s -> "ACIK".equals(s.getDurum()) || "INCELENIYOR".equals(s.getDurum())).count());
        CrmMemnuniyetOzetDTO memnuniyet = memnuniyet(sirketId, null, null, null, null, 5);
        LocalDate yilBasi = LocalDate.of(bugun.getYear(), 1, 1);
        CrmTeklifDonusumDTO donusum = teklifDonusum(sirketId, yilBasi, bugun, null);
        long acikRiskGorevi = 0;
        try {
            acikRiskGorevi = ajandaGorevRepository.countBySirketIdAndKaynakTurAndDurum(sirketId, KAYNAK_RISK, "BEKLIYOR");
        } catch (Exception ignored) {
        }
        List<CrmMusteriMetrikDTO> aranacaklar = metrikler.stream()
                .filter(m -> "YUKSEK".equals(m.getRiskSeviyesi()) || "ORTA".equals(m.getRiskSeviyesi()))
                .sorted(Comparator.comparing(CrmMusteriMetrikDTO::getRiskSkoru, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(10).toList();
        return CrmOzetDTO.builder()
                .musteriSayisi(metrikler.size())
                .riskliYuksekSayisi(riskliYuksek).riskliOrtaSayisi(riskliOrta)
                .acikRiskGoreviSayisi((int) acikRiskGorevi)
                .acikSikayetSayisi(acikSikayet)
                .bugunZiyaretSayisi(bugunZiyaret).gecikmisZiyaretSayisi(gecikmisZiyaret)
                .nps(memnuniyet.getNps()).csat(memnuniyet.getCsat()).anketCevapSayisi(memnuniyet.getCevapSayisi())
                .teklifDonusumOrani(donusum.getDonusumOrani())
                .toplamCiro(toplamCiro).brutKar(brutKar).ortalamaSiparisTutari(ortSepet)
                .segmentOzetleri(segmentOzetleri(metrikler))
                .riskSinyalleri(sinyaller)
                .bugunAranacaklar(aranacaklar)
                .yaklasanOzelGunler(yaklasanOzelGunler(sirketId, 30))
                .hesaplamaTarihi(metrikler.stream().map(CrmMusteriMetrikDTO::getHesaplamaTarihi)
                        .filter(Objects::nonNull).max(Comparator.naturalOrder())
                        .orElse(simdi.atZone(ZoneId.systemDefault()).toInstant()))
                .build();
    }

    @Transactional
    public List<CrmSegmentOzetDTO> segmentOzetleri(Long sirketId) {
        return segmentOzetleri(metrikListesi(sirketId));
    }

    private List<CrmSegmentOzetDTO> segmentOzetleri(List<CrmMusteriMetrikDTO> metrikler) {
        Map<String, List<CrmMusteriMetrikDTO>> grup = metrikler.stream()
                .collect(Collectors.groupingBy(m -> m.getSegment() != null ? m.getSegment() : "GELISMEDE"));
        List<CrmSegmentOzetDTO> sonuc = new ArrayList<>();
        for (Map.Entry<String, List<CrmMusteriMetrikDTO>> e : grup.entrySet()) {
            BigDecimal ciro = e.getValue().stream().map(m -> nz(m.getToplamCiro())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal kar = e.getValue().stream().map(m -> nz(m.getBrutKar())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal ltv = e.getValue().stream().map(m -> nz(m.getLtvGerceklesen())).reduce(BigDecimal.ZERO, BigDecimal::add);
            int riskli = (int) e.getValue().stream()
                    .filter(m -> "YUKSEK".equals(m.getRiskSeviyesi()) || "ORTA".equals(m.getRiskSeviyesi())).count();
            sonuc.add(CrmSegmentOzetDTO.builder()
                    .segment(e.getKey()).adet(e.getValue().size())
                    .toplamCiro(ciro).brutKar(kar)
                    .ortalamaLtv(e.getValue().isEmpty() ? BigDecimal.ZERO
                            : ltv.divide(BigDecimal.valueOf(e.getValue().size()), 2, RoundingMode.HALF_UP))
                    .riskliSayisi(riskli).build());
        }
        sonuc.sort(Comparator.comparing(CrmSegmentOzetDTO::getAdet, Comparator.reverseOrder()));
        return sonuc;
    }

    @Transactional
    public List<CrmKarlilikSatirDTO> karlilik(Long sirketId, LocalDate baslangic, LocalDate bitis,
                                              Long temsilciId, Integer limit) {
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : LocalDate.of(bugun.getYear(), 1, 1);
        LocalDate bit = bitis != null ? bitis : bugun;
        Map<Long, BigDecimal> ciro = new HashMap<>();
        Map<Long, Integer> adet = new HashMap<>();
        for (Map<String, Object> r : faturaRepository.crmFaturaSatirlariBetween(sirketId, bas, bit)) {
            Long cariId = sayi(r.get("cariId"));
            if (cariId == null) continue;
            ciro.merge(cariId, para(r.get("tutar")), BigDecimal::add);
            adet.merge(cariId, 1, Integer::sum);
        }
        Map<Long, Maliyet> maliyet = maliyetOzeti(faturaKalemRepository.crmMaliyetOzetiBetween(sirketId, bas, bit));
        Set<Long> cariIdler = new HashSet<>(ciro.keySet());
        Map<Long, CariHesap> cariler = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariler.put(c.getId(), c);
        Set<Long> repIdler = new HashSet<>();
        for (CariHesap c : cariler.values()) if (c.getTemsilciId() != null) repIdler.add(c.getTemsilciId());
        Map<Long, String> repAdlari = kullaniciAdlari(repIdler);
        List<CrmKarlilikSatirDTO> satirlar = new ArrayList<>();
        for (Long cariId : cariIdler) {
            CariHesap c = cariler.get(cariId);
            if (c == null) continue;
            if (temsilciId != null && !Objects.equals(c.getTemsilciId(), temsilciId)) continue;
            BigDecimal ciroV = para(ciro.get(cariId));
            Maliyet m = maliyet.get(cariId);
            BigDecimal maliyetV = m != null ? para(m.maliyet) : BigDecimal.ZERO;
            BigDecimal kar = para(ciroV.subtract(maliyetV));
            int fAdet = adet.getOrDefault(cariId, 0);
            satirlar.add(CrmKarlilikSatirDTO.builder()
                    .cariHesapId(cariId).cariAd(c.getAd())
                    .temsilciId(c.getTemsilciId())
                    .temsilciAd(c.getTemsilciId() != null ? repAdlari.get(c.getTemsilciId()) : c.getTemsilciAd())
                    .faturaSayisi(fAdet).toplamCiro(ciroV).toplamMaliyet(maliyetV).brutKar(kar)
                    .karMarjiYuzde(ciroV.signum() > 0
                            ? kar.multiply(BigDecimal.valueOf(100)).divide(ciroV, 2, RoundingMode.HALF_UP) : null)
                    .maliyetVerisiTam(m != null && m.kalemSayisi > 0 && m.maliyetsizKalem == 0)
                    .ortalamaSiparisTutari(fAdet > 0 ? ciroV.divide(BigDecimal.valueOf(fAdet), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO)
                    .build());
        }
        satirlar.sort(Comparator.comparing(CrmKarlilikSatirDTO::getBrutKar, Comparator.reverseOrder()));
        int lim = limit == null || limit <= 0 ? 200 : Math.min(limit, 1000);
        return satirlar.stream().limit(lim).toList();
    }

    @Transactional
    public List<CrmTemsilciPerformansDTO> temsilciler(Long sirketId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : LocalDate.of(bugun.getYear(), 1, 1);
        LocalDate bit = bitis != null ? bitis : bugun;
        List<CariHesap> cariler = cariHesapRepository.findBySirketIdOrderByAdAsc(sirketId);
        Map<Long, CariHesap> cariMap = new HashMap<>();
        for (CariHesap c : cariler) cariMap.put(c.getId(), c);
        List<CrmMusteriMetrik> metrikler = metrikRepository.findBySirketId(sirketId);
        if (metrikler.isEmpty()) {
            analizEt(sirketId);
            metrikler = metrikRepository.findBySirketId(sirketId);
        }
        Map<Long, TemsilciToplam> toplamlar = new HashMap<>();
        Set<Long> tumCariIdler = cariMap.keySet();
        // Musteri sayilari (mevcut portfoy)
        for (CrmMusteriMetrik m : metrikler) {
            CariHesap c = cariMap.get(m.getCariHesapId());
            if (c == null) continue;
            TemsilciToplam t = toplam(toplamlar, c.getTemsilciId());
            t.musteriSayisi++;
            if ("YUKSEK".equals(m.getRiskSeviyesi()) || "ORTA".equals(m.getRiskSeviyesi())) t.riskliMusteriSayisi++;
        }
        // Ilk alisveris tarihleri (yeni musteri)
        Map<Long, LocalDate> ilkAlim = new HashMap<>();
        for (Map<String, Object> r : faturaRepository.crmFaturaSatirlari(sirketId)) {
            Long cariId = sayi(r.get("cariId"));
            LocalDate tarih = tarih(r.get("tarih"));
            if (cariId == null || tarih == null) continue;
            ilkAlim.merge(cariId, tarih, (a, b) -> a.isBefore(b) ? a : b);
        }
        // Donem satislari
        for (Map<String, Object> r : faturaRepository.crmFaturaSatirlariBetween(sirketId, bas, bit)) {
            Long cariId = sayi(r.get("cariId"));
            CariHesap c = cariMap.get(cariId);
            if (c == null) continue;
            TemsilciToplam t = toplam(toplamlar, c.getTemsilciId());
            t.toplamCiro = t.toplamCiro.add(para(r.get("tutar")));
        }
        Map<Long, Maliyet> maliyet = maliyetOzeti(faturaKalemRepository.crmMaliyetOzetiBetween(sirketId, bas, bit));
        for (Map.Entry<Long, Maliyet> e : maliyet.entrySet()) {
            CariHesap c = cariMap.get(e.getKey());
            if (c == null) continue;
            toplam(toplamlar, c.getTemsilciId()).toplamMaliyet =
                    toplam(toplamlar, c.getTemsilciId()).toplamMaliyet.add(para(e.getValue().maliyet));
        }
        for (CariHesap c : cariler) {
            LocalDate ilk = ilkAlim.get(c.getId());
            if (ilk != null && !ilk.isBefore(bas) && !ilk.isAfter(bit)) {
                toplam(toplamlar, c.getTemsilciId()).yeniMusteriSayisi++;
            }
        }
        // Risk gorevleri (kaynak=gorev.kullaniciId)
        LocalDateTime basZ = bas.atStartOfDay();
        LocalDateTime bitZ = bit.atTime(java.time.LocalTime.MAX);
        for (AjandaGorev g : ajandaGorevRepository.findBySirketIdAndKaynakTur(sirketId, KAYNAK_RISK)) {
            if (g.getOlusturmaTarihi() == null || g.getOlusturmaTarihi().isBefore(basZ)
                    || g.getOlusturmaTarihi().isAfter(bitZ)) continue;
            TemsilciToplam t = toplam(toplamlar, g.getKullaniciId());
            t.riskGoreviSayisi++;
            if ("TAMAMLANDI".equals(g.getDurum())) t.tamamlananRiskGoreviSayisi++;
        }
        // Ziyaretler
        List<CrmZiyaret> ziyaretler = ziyaretRepository.findBySirketIdOrderByPlanlananTarihAsc(sirketId);
        if (ziyaretler != null) {
            for (CrmZiyaret z : ziyaretler) {
                if (z.getPlanlananTarih() == null) continue;
                LocalDate zd = z.getPlanlananTarih().toLocalDate();
                if (zd.isBefore(bas) || zd.isAfter(bit)) continue;
                Long rep = z.getTemsilciId();
                if (rep == null) {
                    CariHesap c = cariMap.get(z.getCariHesapId());
                    rep = c != null ? c.getTemsilciId() : null;
                }
                TemsilciToplam t = toplam(toplamlar, rep);
                t.planlananZiyaretSayisi++;
                if ("TAMAMLANDI".equals(z.getDurum())) t.tamamlananZiyaretSayisi++;
            }
        }
        // Teklif donusumu
        List<Teklif> teklifler = teklifRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (teklifler != null) {
            for (Teklif tk : teklifler) {
                if ("TASLAK".equals(tk.getDurum()) || "IPTAL".equals(tk.getDurum())) continue;
                CariHesap c = tk.getCariHesapId() != null ? cariMap.get(tk.getCariHesapId()) : null;
                TemsilciToplam t = toplam(toplamlar, c != null ? c.getTemsilciId() : null);
                t.teklifSayisi++;
                if ("SIPARISE_DONUSTU".equals(tk.getDurum()) || "FATURALASTI".equals(tk.getDurum())) t.donusanTeklifSayisi++;
            }
        }
        // Acik sikayetler
        List<CrmSikayet> sikayetler = sikayetRepository.findBySirketIdOrderByAcilisTarihiDesc(sirketId);
        if (sikayetler != null) {
            for (CrmSikayet s : sikayetler) {
                if (!"ACIK".equals(s.getDurum()) && !"INCELENIYOR".equals(s.getDurum())) continue;
                Long rep = s.getAtananKullaniciId();
                if (rep == null) {
                    CariHesap c = cariMap.get(s.getCariHesapId());
                    rep = c != null ? c.getTemsilciId() : null;
                }
                toplam(toplamlar, rep).acikSikayetSayisi++;
            }
        }
        // Memnuniyet cevaplari
        List<CrmAnketCevap> cevaplar = anketCevapRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        Map<Long, CrmAnket> anketMap = new HashMap<>();
        for (CrmAnket a : anketRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId)) anketMap.put(a.getId(), a);
        if (cevaplar != null) {
            for (CrmAnketCevap cevap : cevaplar) {
                if (cevap.getOlusturmaTarihi() == null) continue;
                LocalDate cd = cevap.getOlusturmaTarihi().toLocalDate();
                if (cd.isBefore(bas) || cd.isAfter(bit)) continue;
                CariHesap c = cevap.getCariHesapId() != null ? cariMap.get(cevap.getCariHesapId()) : null;
                TemsilciToplam t = toplam(toplamlar, c != null ? c.getTemsilciId() : null);
                CrmAnket anket = anketMap.get(cevap.getAnketId());
                if (anket != null && "CSAT".equalsIgnoreCase(anket.getTur())) {
                    t.csatToplam += cevap.getPuan() != null ? cevap.getPuan() : 0;
                    t.csatSayi++;
                } else {
                    if (cevap.getPuan() != null && cevap.getPuan() >= 9) t.npsArtiran++;
                    else if (cevap.getPuan() != null && cevap.getPuan() <= 6) t.npsAzaltan++;
                    t.npsSayi++;
                }
            }
        }
        Set<Long> repIdler = new HashSet<>();
        for (Long id : toplamlar.keySet()) if (id != null) repIdler.add(id);
        Map<Long, String> adlar = kullaniciAdlari(repIdler);
        List<CrmTemsilciPerformansDTO> sonuc = new ArrayList<>();
        for (Map.Entry<Long, TemsilciToplam> e : toplamlar.entrySet()) {
            Long repId = e.getKey();
            TemsilciToplam t = e.getValue();
            BigDecimal brutKar = para(t.toplamCiro.subtract(t.toplamMaliyet));
            sonuc.add(CrmTemsilciPerformansDTO.builder()
                    .temsilciId(repId)
                    .temsilciAd(repId != null ? adlar.getOrDefault(repId, "Kullanici #" + repId) : "Atanmamis")
                    .musteriSayisi(t.musteriSayisi).riskliMusteriSayisi(t.riskliMusteriSayisi)
                    .toplamCiro(para(t.toplamCiro)).brutKar(brutKar)
                    .karMarjiYuzde(t.toplamCiro.signum() > 0
                            ? brutKar.multiply(BigDecimal.valueOf(100)).divide(t.toplamCiro, 2, RoundingMode.HALF_UP) : null)
                    .yeniMusteriSayisi(t.yeniMusteriSayisi)
                    .riskGoreviSayisi(t.riskGoreviSayisi).tamamlananRiskGoreviSayisi(t.tamamlananRiskGoreviSayisi)
                    .riskGorevTamamlamaOrani(t.riskGoreviSayisi > 0
                            ? oranYuzde(t.tamamlananRiskGoreviSayisi, t.riskGoreviSayisi) : BigDecimal.ZERO)
                    .planlananZiyaretSayisi(t.planlananZiyaretSayisi).tamamlananZiyaretSayisi(t.tamamlananZiyaretSayisi)
                    .teklifSayisi(t.teklifSayisi).donusanTeklifSayisi(t.donusanTeklifSayisi)
                    .teklifDonusumOrani(t.teklifSayisi > 0 ? oranYuzde(t.donusanTeklifSayisi, t.teklifSayisi) : BigDecimal.ZERO)
                    .acikSikayetSayisi(t.acikSikayetSayisi)
                    .ortalamaNps(t.npsSayi > 0
                            ? BigDecimal.valueOf((t.npsArtiran - t.npsAzaltan) * 100.0 / t.npsSayi).setScale(2, RoundingMode.HALF_UP)
                            : null)
                    .ortalamaCsat(t.csatSayi > 0
                            ? BigDecimal.valueOf(t.csatToplam).divide(BigDecimal.valueOf(t.csatSayi), 2, RoundingMode.HALF_UP)
                            : null)
                    .build());
        }
        sonuc.sort(Comparator.comparing(CrmTemsilciPerformansDTO::getToplamCiro,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return sonuc;
    }

    @Transactional
    public CrmTeklifDonusumDTO teklifDonusum(Long sirketId, LocalDate baslangic, LocalDate bitis, Long temsilciId) {
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : LocalDate.of(bugun.getYear(), 1, 1);
        LocalDate bit = bitis != null ? bitis : bugun;
        List<Teklif> teklifler = teklifRepository.findBySirketIdAndTarihBetween(sirketId, bas, bit);
        if (teklifler == null) teklifler = List.of();
        Set<Long> cariIdler = new HashSet<>();
        for (Teklif t : teklifler) if (t.getCariHesapId() != null) cariIdler.add(t.getCariHesapId());
        Map<Long, CariHesap> cariler = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariler.put(c.getId(), c);
        List<Teklif> filtreli = new ArrayList<>();
        for (Teklif t : teklifler) {
            CariHesap c = t.getCariHesapId() != null ? cariler.get(t.getCariHesapId()) : null;
            if (temsilciId != null && (c == null || !Objects.equals(c.getTemsilciId(), temsilciId))) continue;
            filtreli.add(t);
        }
        DonusumHesap genel = donusumHesapla(filtreli);
        Map<Long, List<Teklif>> repGruplari = new HashMap<>();
        for (Teklif t : filtreli) {
            CariHesap c = t.getCariHesapId() != null ? cariler.get(t.getCariHesapId()) : null;
            repGruplari.computeIfAbsent(c != null ? c.getTemsilciId() : null, k -> new ArrayList<>()).add(t);
        }
        Set<Long> repIdleri = new HashSet<>();
        for (Long id : repGruplari.keySet()) if (id != null) repIdleri.add(id);
        Map<Long, String> adlar = kullaniciAdlari(repIdleri);
        List<CrmTeklifDonusumSatirDTO> satirlar = new ArrayList<>();
        for (Map.Entry<Long, List<Teklif>> e : repGruplari.entrySet()) {
            DonusumHesap d = donusumHesapla(e.getValue());
            satirlar.add(CrmTeklifDonusumSatirDTO.builder()
                    .temsilciId(e.getKey())
                    .temsilciAd(e.getKey() != null ? adlar.getOrDefault(e.getKey(), "Kullanici #" + e.getKey()) : "Atanmamis")
                    .gonderilen(d.gonderilen).donusan(d.donusan).donusumOrani(d.donusumOrani)
                    .ortalamaDonusumGun(d.ortalamaDonusumGun).build());
        }
        satirlar.sort(Comparator.comparing(CrmTeklifDonusumSatirDTO::getGonderilen, Comparator.reverseOrder()));
        return CrmTeklifDonusumDTO.builder()
                .baslangic(bas).bitis(bit)
                .toplamTeklifSayisi(genel.toplam).gonderilenTeklifSayisi(genel.gonderilen)
                .donusanTeklifSayisi(genel.donusan).donusumOrani(genel.donusumOrani)
                .tutarBazliDonusumOrani(genel.tutarBazliOran).ortalamaDonusumGun(genel.ortalamaDonusumGun)
                .temsilciler(satirlar).build();
    }

    @Transactional
    public CrmMemnuniyetOzetDTO memnuniyet(Long sirketId, LocalDate baslangic, LocalDate bitis,
                                           Long temsilciId, Long cariId, Integer limit) {
        return memnuniyetHesap(sirketId, baslangic, bitis, temsilciId, cariId, limit);
    }

    private CrmMemnuniyetOzetDTO memnuniyetHesap(Long sirketId, LocalDate baslangic, LocalDate bitis,
                                                Long temsilciId, Long cariId, Integer limit) {
        List<CrmAnketCevap> ham = new ArrayList<>();
        if (cariId != null) {
            ham.addAll(anketCevapRepository.findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(sirketId, cariId));
        } else {
            ham.addAll(anketCevapRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId));
        }
        Set<Long> cariIdler = new HashSet<>();
        for (CrmAnketCevap c : ham) if (c.getCariHesapId() != null) cariIdler.add(c.getCariHesapId());
        Map<Long, CariHesap> cariler = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariler.put(c.getId(), c);
        List<CrmAnketCevap> filtreli = new ArrayList<>();
        for (CrmAnketCevap c : ham) {
            if (c.getOlusturmaTarihi() != null) {
                LocalDate d = c.getOlusturmaTarihi().toLocalDate();
                if (baslangic != null && d.isBefore(baslangic)) continue;
                if (bitis != null && d.isAfter(bitis)) continue;
            }
            if (temsilciId != null) {
                CariHesap cari = c.getCariHesapId() != null ? cariler.get(c.getCariHesapId()) : null;
                if (cari == null || !Objects.equals(cari.getTemsilciId(), temsilciId)) continue;
            }
            filtreli.add(c);
        }
        int npsSayi = 0, promoters = 0, detractors = 0, csatSayi = 0;
        double csatToplam = 0;
        Map<Long, CrmAnket> anketMap = new HashMap<>();
        for (CrmAnket a : anketRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId)) anketMap.put(a.getId(), a);
        Set<Long> repIdler = new HashSet<>();
        for (CrmAnketCevap c : filtreli) {
            CrmAnket a = anketMap.get(c.getAnketId());
            if (a != null && "CSAT".equalsIgnoreCase(a.getTur())) {
                csatSayi++;
                csatToplam += c.getPuan() != null ? c.getPuan() : 0;
            } else {
                npsSayi++;
                if (c.getPuan() != null && c.getPuan() >= 9) promoters++;
                else if (c.getPuan() != null && c.getPuan() <= 6) detractors++;
            }
        }
        int limitV = limit == null || limit <= 0 ? 20 : Math.min(limit, 100);
        List<CrmAnketCevap> son = filtreli.stream().limit(limitV).toList();
        Set<Long> sonCariIdler = new HashSet<>();
        for (CrmAnketCevap c : son) if (c.getCariHesapId() != null) sonCariIdler.add(c.getCariHesapId());
        Map<Long, String> cariAdlari = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(sonCariIdler)) cariAdlari.put(c.getId(), c.getAd());
        List<CrmAnketCevapDTO> sonDTO = son.stream().map(c -> {
            CrmAnket a = anketMap.get(c.getAnketId());
            return CrmAnketCevapDTO.builder()
                    .id(c.getId()).anketId(c.getAnketId()).anketBaslik(a != null ? a.getBaslik() : null)
                    .anketTur(a != null ? a.getTur() : null).cariHesapId(c.getCariHesapId())
                    .cariHesapAd(c.getCariHesapId() != null ? cariAdlari.get(c.getCariHesapId()) : null)
                    .puan(c.getPuan()).yorum(c.getYorum()).olusturmaTarihi(c.getOlusturmaTarihi()).build();
        }).toList();
        BigDecimal nps = npsSayi > 0
                ? BigDecimal.valueOf((promoters - detractors) * 100.0 / npsSayi).setScale(2, RoundingMode.HALF_UP)
                : null;
        BigDecimal csat = csatSayi > 0
                ? BigDecimal.valueOf(csatToplam / csatSayi).setScale(2, RoundingMode.HALF_UP) : null;
        return CrmMemnuniyetOzetDTO.builder()
                .nps(nps).csat(csat).cevapSayisi(filtreli.size())
                .npsCevapSayisi(npsSayi).csatCevapSayisi(csatSayi).sonCevaplar(sonDTO).build();
    }

    @Transactional
    public List<CrmRiskSinyaliDTO> riskSinyalleri(Long sirketId, String durum, Integer limit) {
        List<CrmRiskSinyali> liste;
        if (durum != null && !durum.isBlank()) {
            liste = riskSinyaliRepository.findBySirketIdAndDurumInOrderByTespitTarihiDesc(
                    sirketId, List.of(durum.trim().toUpperCase()));
        } else {
            liste = riskSinyaliRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        }
        int lim = limit == null || limit <= 0 ? 100 : Math.min(limit, 500);
        if (liste.size() > lim) liste = liste.subList(0, lim);
        if (liste.isEmpty()) return List.of();
        Set<Long> cariIdler = new HashSet<>();
        Set<Long> kullaniciIdler = new HashSet<>();
        Set<Long> gorevIdler = new HashSet<>();
        for (CrmRiskSinyali s : liste) {
            cariIdler.add(s.getCariHesapId());
            if (s.getTemsilciId() != null) kullaniciIdler.add(s.getTemsilciId());
            if (s.getGorevId() != null) gorevIdler.add(s.getGorevId());
        }
        Map<Long, CariHesap> cariler = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariler.put(c.getId(), c);
        Set<Long> gorevKullaniciIdler = new HashSet<>();
        Map<Long, AjandaGorev> gorevler = new HashMap<>();
        for (AjandaGorev g : ajandaGorevRepository.findAllById(gorevIdler)) {
            gorevler.put(g.getId(), g);
            if (g.getKullaniciId() != null) gorevKullaniciIdler.add(g.getKullaniciId());
        }
        kullaniciIdler.addAll(gorevKullaniciIdler);
        Map<Long, String> adlar = kullaniciAdlari(kullaniciIdler);
        return liste.stream().map(s -> sinyalDTO(s, cariler, adlar, gorevler)).toList();
    }

    @Transactional
    public CrmRiskSinyaliDTO riskYoksay(Long sirketId, Long id, String neden, Long kullaniciId) {
        CrmRiskSinyali sinyal = riskSinyaliRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Risk sinyali", id));
        if (!RISK_ACIK.contains(sinyal.getDurum())) return riskSinyaliTekDTO(sirketId, sinyal);
        sinyal.setDurum("YOKSAYILDI");
        sinyal.setKapanisTarihi(LocalDateTime.now());
        String nedenMetni = neden != null && !neden.isBlank()
                ? neden.trim() : "Kullanici tarafindan yoksayildi";
        if (nedenMetni.length() > 300) nedenMetni = nedenMetni.substring(0, 300);
        sinyal.setKapanisNedeni(nedenMetni);
        sinyal = riskSinyaliRepository.save(sinyal);
        if (sinyal.getGorevId() != null) {
            AjandaGorev g = ajandaGorevRepository.findById(sinyal.getGorevId()).orElse(null);
            if (g != null && "BEKLIYOR".equals(g.getDurum())) {
                g.setDurum("IPTAL");
                g.setAciklama(eklentiEkle(g.getAciklama(), "\n[Sistem] Risk sinyali kullanici tarafindan yoksayildi."));
                ajandaGorevRepository.save(g);
            }
        }
        final Long sinyalId = sinyal.getId();
        final Long cariId = sinyal.getCariHesapId();
        metrikRepository.findBySirketIdAndCariHesapId(sirketId, cariId).ifPresent(m -> {
            if (Objects.equals(m.getAktifRiskSinyaliId(), sinyalId)) {
                m.setAktifRiskSinyaliId(null);
                m.setAcikRiskGoreviVar(false);
                metrikRepository.save(m);
            }
        });
        return riskSinyaliTekDTO(sirketId, sinyal);
    }

    private CrmRiskSinyaliDTO riskSinyaliTekDTO(Long sirketId, CrmRiskSinyali s) {
        Map<Long, CariHesap> cariler = new HashMap<>();
        if (s.getCariHesapId() != null) cariHesapRepository.findById(s.getCariHesapId()).ifPresent(c -> cariler.put(c.getId(), c));
        Map<Long, String> adlar = kullaniciAdlari(s.getTemsilciId() != null ? Set.of(s.getTemsilciId()) : Set.of());
        Map<Long, AjandaGorev> gorevler = new HashMap<>();
        if (s.getGorevId() != null) ajandaGorevRepository.findById(s.getGorevId()).ifPresent(g -> gorevler.put(g.getId(), g));
        return sinyalDTO(s, cariler, adlar, gorevler);
    }

    private CrmRiskSinyaliDTO sinyalDTO(CrmRiskSinyali s, Map<Long, CariHesap> cariler,
                                        Map<Long, String> adlar, Map<Long, AjandaGorev> gorevler) {
        CariHesap cari = cariler.get(s.getCariHesapId());
        AjandaGorev gorev = s.getGorevId() != null ? gorevler.get(s.getGorevId()) : null;
        return CrmRiskSinyaliDTO.builder()
                .id(s.getId()).cariHesapId(s.getCariHesapId()).cariAd(cari != null ? cari.getAd() : null)
                .temsilciId(s.getTemsilciId())
                .temsilciAd(s.getTemsilciId() != null ? adlar.get(s.getTemsilciId()) : null)
                .tur(s.getTur()).seviye(s.getSeviye()).skor(s.getSkor()).guven(s.getGuven())
                .gecikmeOrani(s.getGecikmeOrani()).gecenGun(s.getGecenGun())
                .beklenenAralikGun(s.getBeklenenAralikGun()).sonAlisverisTarihi(s.getSonAlisverisTarihi())
                .gerekceler(metinListesi(s.getGerekceler())).durum(s.getDurum())
                .tespitTarihi(s.getTespitTarihi()).kapanisTarihi(s.getKapanisTarihi())
                .kapanisNedeni(s.getKapanisNedeni()).gorevId(s.getGorevId())
                .gorevDurum(gorev != null ? gorev.getDurum() : null)
                .gorevBaslik(gorev != null ? gorev.getBaslik() : null)
                .gorevBitisTarihi(gorev != null ? gorev.getBitisTarihi() : null)
                .olusturmaTarihi(s.getOlusturmaTarihi()).build();
    }

    @Transactional
    public List<CrmUrunOneriDTO> oneriler(Long sirketId, Long cariId) {
        CariHesap cari = cariHesapRepository.findById(cariId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariId));
        if (!sirketId.equals(cari.getSirketId())) throw new BusinessException("Bu musteriye erisim yetkiniz yok");
        List<Map<String, Object>> gecmisSatirlar = faturaKalemRepository.crmMusteriUrunGecmisi(sirketId, cariId);
        Map<Long, UrunGecmis> gecmis = new HashMap<>();
        if (gecmisSatirlar != null) {
            for (Map<String, Object> r : gecmisSatirlar) {
                Long stokId = sayi(r.get("stokId"));
                if (stokId == null) continue;
                gecmis.put(stokId, new UrunGecmis(stokId,
                        tarih(r.get("ilkTarih")), tarih(r.get("sonTarih")),
                        sayiInt(r.get("faturaSayisi")), para(r.get("toplamAdet"))));
            }
        }
        Map<Long, CrmUrunOneriDTO> oneriler = new LinkedHashMap<>();
        if (!gecmis.isEmpty()) {
            List<CrmUrunIliskisi> iliskiler = urunIliskisiRepository
                    .iliskileriGetir(sirketId, gecmis.keySet());
            if ((iliskiler == null || iliskiler.isEmpty()) && !gecmisSatirlar.isEmpty()) {
                // Iliski tablosu henuz olusturulmadiysa ilk istekte uret.
                try {
                    urunIliskileriniYenile(sirketId);
                    iliskiler = urunIliskisiRepository
                            .iliskileriGetir(sirketId, gecmis.keySet());
                } catch (Exception ignored) {
                }
            }
            if (iliskiler != null) {
                for (CrmUrunIliskisi i : iliskiler) {
                    Long kaynakId;
                    Long hedefId;
                    if (gecmis.containsKey(i.getUrunAId())) {
                        kaynakId = i.getUrunAId();
                        hedefId = i.getUrunBId();
                    } else if (gecmis.containsKey(i.getUrunBId())) {
                        kaynakId = i.getUrunBId();
                        hedefId = i.getUrunAId();
                    } else {
                        continue;
                    }
                    if (hedefId == null || gecmis.containsKey(hedefId)) continue;
                    if (gecmis.get(kaynakId) == null) continue;
                    int skor = 60 + Math.min(30, i.getBirlikteAdet() * 5);
                    String gerekce = "Daha once aldigi urunlerle birlikte tercih ediliyor ("
                            + i.getBirlikteAdet() + " faturada birlikte).";
                    oneriler.putIfAbsent(hedefId, CrmUrunOneriDTO.builder()
                            .stokId(hedefId).skor(skor).kaynak("BIRLIKTE")
                            .gerekce(gerekce).build());
                }
            }
            // Tekrar alma periyodu yaklasan urunler
            LocalDate bugun = LocalDate.now();
            for (UrunGecmis u : gecmis.values()) {
                if (u.faturaSayisi < 2 || u.ilkTarih == null || u.sonTarih == null) continue;
                long gunFark = Math.max(1, ChronoUnit.DAYS.between(u.ilkTarih, u.sonTarih));
                double ortalamaAralik = Math.max(1, gunFark / (double) (u.faturaSayisi - 1));
                long gecen = ChronoUnit.DAYS.between(u.sonTarih, bugun);
                LocalDate tahmini = u.sonTarih.plusDays((long) Math.round(ortalamaAralik));
                if (gecen >= ortalamaAralik * 0.8) {
                    oneriler.putIfAbsent(u.stokId, CrmUrunOneriDTO.builder()
                            .stokId(u.stokId).skor(75).kaynak("BIREYSEL")
                            .tahminiYenidenAlimTarihi(tahmini)
                            .gerekce("Ortalama ~" + Math.round(ortalamaAralik) + " gunde bir aliyor; "
                                    + (gecen >= ortalamaAralik ? "yeniden alma zamani geldi." : "yeniden alma zamani yaklasiyor."))
                            .build());
                }
            }
        }
        if (oneriler.size() < 5) {
            List<Map<String, Object>> populer = faturaKalemRepository.crmPopulerUrunler(
                    sirketId, LocalDate.now().minusDays(365), PageRequest.of(0, 10));
            if (populer != null) {
                for (Map<String, Object> r : populer) {
                    Long stokId = sayi(r.get("stokId"));
                    if (stokId == null || gecmis.containsKey(stokId) || oneriler.containsKey(stokId)) continue;
                    oneriler.put(stokId, CrmUrunOneriDTO.builder()
                            .stokId(stokId).skor(40).kaynak("POPULER")
                            .gerekce("Son 12 ayda en cok tercih edilen urunlerden; musteri henuz almadi.")
                            .build());
                    if (oneriler.size() >= 5) break;
                }
            }
        }
        List<CrmUrunOneriDTO> sonuc = oneriler.values().stream()
                .sorted(Comparator.comparing(CrmUrunOneriDTO::getSkor, Comparator.reverseOrder()))
                .limit(5).collect(Collectors.toCollection(ArrayList::new));
        Set<Long> stokIdler = new HashSet<>();
        for (CrmUrunOneriDTO o : sonuc) if (o.getStokId() != null) stokIdler.add(o.getStokId());
        Map<Long, String> urunAdlari = new HashMap<>();
        for (Stok s : stokRepository.findAllById(stokIdler)) urunAdlari.put(s.getId(), s.getAd());
        for (CrmUrunOneriDTO o : sonuc) {
            o.setUrunAd(urunAdlari.getOrDefault(o.getStokId(), "Urun #" + o.getStokId()));
        }
        return sonuc;
    }

    @Transactional
    public List<CrmOzelGunYaklasanDTO> yaklasanOzelGunler(Long sirketId, int gunAraligi) {
        LocalDate bugun = LocalDate.now();
        List<CrmHesapOzel> olaylar = new ArrayList<>();
        List<CrmMusteriProfil> profiller = profilRepository.findBySirketId(sirketId);
        Set<Long> cariIdler = new HashSet<>();
        for (CrmMusteriProfil p : profiller) cariIdler.add(p.getCariHesapId());
        List<CrmOzelGun> ozelGunler = ozelGunRepository.findBySirketIdAndAktifTrue(sirketId);
        for (CrmOzelGun g : ozelGunler) cariIdler.add(g.getCariHesapId());
        Map<Long, String> cariAdlari = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdler)) cariAdlari.put(c.getId(), c.getAd());
        for (CrmMusteriProfil p : profiller) {
            if (p.getDogumAyi() == null || p.getDogumGunu() == null) continue;
            LocalDate tarih = sonrakiTarih(p.getDogumAyi(), p.getDogumGunu(), bugun);
            long kalan = ChronoUnit.DAYS.between(bugun, tarih);
            if (kalan >= 0 && kalan <= gunAraligi) {
                olaylar.add(new CrmHesapOzel(p.getCariHesapId(), cariAdlari.get(p.getCariHesapId()),
                        "DOGUM_GUNU", "Dogum gunu", tarih, (int) kalan));
            }
        }
        for (CrmOzelGun g : ozelGunler) {
            LocalDate tarih = sonrakiTarih(g.getAy(), g.getGun(), bugun);
            long kalan = ChronoUnit.DAYS.between(bugun, tarih);
            if (kalan >= 0 && kalan <= gunAraligi) {
                olaylar.add(new CrmHesapOzel(g.getCariHesapId(), cariAdlari.get(g.getCariHesapId()),
                        "OZEL_GUN", g.getAd(), tarih, (int) kalan));
            }
        }
        return olaylar.stream()
                .sorted(Comparator.comparing(CrmHesapOzel::tarih))
                .limit(20)
                .map(o -> CrmOzelGunYaklasanDTO.builder()
                        .cariHesapId(o.cariHesapId()).cariAd(o.cariAd()).tur(o.tur())
                        .ad(o.ad()).tarih(o.tarih()).kalanGun(o.kalanGun()).build())
                .toList();
    }

    /** /api/churn geriye uyumlu yaniti (yeni motor uzerinden). */
    @Transactional
    public List<com.raspel.erp.dto.sistem.ChurnRiskDTO> churnUyumluAnaliz(Long sirketId) {
        List<CrmMusteriMetrikDTO> metrikler = metrikListesi(sirketId);
        List<com.raspel.erp.dto.sistem.ChurnRiskDTO> sonuc = new ArrayList<>();
        for (CrmMusteriMetrikDTO m : metrikler) {
            if (m.getSonAlisverisTarihi() == null || m.getFaturaSayisi() == null || m.getFaturaSayisi() == 0) continue;
            String oneri = m.getRiskGerekceleri() == null || m.getRiskGerekceleri().isEmpty()
                    ? "Musteri aktif gorunuyor." : String.join(" ", m.getRiskGerekceleri());
            sonuc.add(com.raspel.erp.dto.sistem.ChurnRiskDTO.builder()
                    .cariId(m.getCariHesapId()).cariAd(m.getCariAd())
                    .seviye(m.getRiskSeviyesi()).skor(m.getRiskSkoru() != null ? m.getRiskSkoru() : 0)
                    .sonIslemGunOnce(m.getGecenGun())
                    .toplamIslemSayisi((long) (m.getFaturaSayisi() + 0))
                    .toplamCiro(m.getToplamCiro()).oneri(oneri)
                    .riskGuveni(m.getRiskGuveni())
                    .guven(m.getRiskGuveni())
                    .beklenenAralikGun(m.getBeklenenAralikGun())
                    .gecikmeOrani(m.getGecikmeOrani())
                    .riskGerekceleri(m.getRiskGerekceleri())
                    .build());
        }
        sonuc.sort(Comparator.comparingInt(com.raspel.erp.dto.sistem.ChurnRiskDTO::getSkor).reversed());
        return sonuc;
    }

    // ==================================================================
    // Yardimci veri yapilari ve donusumler
    // ==================================================================

    private CrmMusteriMetrikDTO metrikDTO(CrmMusteriMetrik m, CariHesap c, Map<Long, String> adlar) {
        String repAd = c.getTemsilciId() != null ? adlar.get(c.getTemsilciId()) : c.getTemsilciAd();
        return CrmMusteriMetrikDTO.builder()
                .cariHesapId(m.getCariHesapId()).cariAd(c.getAd())
                .temsilciId(c.getTemsilciId()).temsilciAd(repAd)
                .segment(m.getSegment()).segmentGerekce(m.getSegmentGerekce())
                .sonAlisverisTarihi(m.getSonAlisverisTarihi()).gecenGun(m.getGecenGun())
                .faturaSayisi(m.getFaturaSayisi()).alisverisSayisi(m.getAlisverisSayisi())
                .toplamCiro(m.getToplamCiro()).toplamMaliyet(m.getToplamMaliyet())
                .brutKar(m.getBrutKar()).karMarjiYuzde(m.getKarMarjiYuzde())
                .maliyetVerisiTam(m.getMaliyetVerisiTam())
                .ortalamaSiparisTutari(m.getOrtalamaSiparisTutari()).medyanSiparisTutari(m.getMedyanSiparisTutari())
                .ortalamaAlisverisAraligiGun(m.getOrtalamaAlisverisAraligiGun())
                .aralikDegiskenligiYuzde(m.getAralikDegiskenligiYuzde())
                .aylikSiparisSikligi(m.getAylikSiparisSikligi())
                .son90SiparisSayisi(m.getSon90SiparisSayisi()).onceki90SiparisSayisi(m.getOnceki90SiparisSayisi())
                .siparisTrendYuzde(m.getSiparisTrendYuzde())
                .ltvGerceklesen(m.getLtvGerceklesen()).ltvTahmini12Ay(m.getLtvTahmini12Ay())
                .riskSeviyesi(m.getRiskSeviyesi()).riskSkoru(m.getRiskSkoru()).riskGuveni(m.getRiskGuveni())
                .riskGerekceleri(metinListesi(m.getRiskGerekceleri()))
                .gecikmeOrani(m.getGecikmeOrani()).beklenenAralikGun(m.getBeklenenAralikGun())
                .aktifRiskSinyaliId(m.getAktifRiskSinyaliId()).acikRiskGoreviVar(m.getAcikRiskGoreviVar())
                .bakiye(c.getBakiye()).krediLimiti(c.getKrediLimiti())
                .hesaplamaTarihi(m.getHesaplamaTarihi() != null
                        ? m.getHesaplamaTarihi().atZone(ZoneId.systemDefault()).toInstant() : null)
                .build();
    }

    private Map<Long, Maliyet> maliyetOzeti(List<Map<String, Object>> satirlar) {
        Map<Long, Maliyet> sonuc = new HashMap<>();
        if (satirlar == null) return sonuc;
        for (Map<String, Object> r : satirlar) {
            Long cariId = sayi(r.get("cariId"));
            if (cariId == null) continue;
            sonuc.put(cariId, new Maliyet(para(r.get("maliyet")),
                    (int) (sayi(r.get("kalemSayisi")) != null ? sayi(r.get("kalemSayisi")) : 0),
                    (int) (sayi(r.get("maliyetsizKalem")) != null ? sayi(r.get("maliyetsizKalem")) : 0)));
        }
        return sonuc;
    }

    private DonusumHesap donusumHesapla(List<Teklif> liste) {
        int toplam = liste.size();
        int gonderilen = 0;
        int donusan = 0;
        BigDecimal toplamTutar = BigDecimal.ZERO;
        BigDecimal donusanTutar = BigDecimal.ZERO;
        long gunToplam = 0;
        int gunSayi = 0;
        for (Teklif t : liste) {
            if ("TASLAK".equals(t.getDurum()) || "IPTAL".equals(t.getDurum())) continue;
            gonderilen++;
            BigDecimal tutar = nz(t.getGenelToplam());
            toplamTutar = toplamTutar.add(tutar);
            if ("SIPARISE_DONUSTU".equals(t.getDurum()) || "FATURALASTI".equals(t.getDurum())) {
                donusan++;
                donusanTutar = donusanTutar.add(tutar);
                LocalDateTime donusum = t.getDonusumTarihi() != null ? t.getDonusumTarihi() : t.getGuncellemeTarihi();
                LocalDate basTarih = t.getTarih();
                if (donusum != null && basTarih != null) {
                    long gun = Math.max(0, ChronoUnit.DAYS.between(basTarih, donusum.toLocalDate()));
                    gunToplam += gun;
                    gunSayi++;
                }
            }
        }
        return new DonusumHesap(toplam, gonderilen, donusan,
                gonderilen > 0 ? oranYuzde(donusan, gonderilen) : BigDecimal.ZERO,
                toplamTutar.signum() > 0
                        ? donusanTutar.multiply(BigDecimal.valueOf(100)).divide(toplamTutar, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO,
                gunSayi > 0 ? BigDecimal.valueOf(gunToplam / (double) gunSayi).setScale(2, RoundingMode.HALF_UP) : null);
    }

    private TemsilciToplam toplam(Map<Long, TemsilciToplam> map, Long temsilciId) {
        return map.computeIfAbsent(temsilciId, k -> new TemsilciToplam());
    }

    private Map<Long, AjandaGorev> gorevMap(Set<Long> ids) {
        Map<Long, AjandaGorev> m = new HashMap<>();
        if (ids == null || ids.isEmpty()) return m;
        for (AjandaGorev g : ajandaGorevRepository.findAllById(ids)) m.put(g.getId(), g);
        return m;
    }

    private Map<Long, String> kullaniciAdlari(Set<Long> idler) {
        Map<Long, String> sonuc = new HashMap<>();
        if (idler == null || idler.isEmpty()) return sonuc;
        for (Kullanici k : kullaniciRepository.findAllById(idler)) sonuc.put(k.getId(), k.getDisplayName());
        return sonuc;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static BigDecimal para(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal para(Object v) {
        if (v instanceof BigDecimal b) return b;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private static BigDecimal oranYuzde(long pay, long payda) {
        return BigDecimal.valueOf(pay * 100.0 / payda).setScale(2, RoundingMode.HALF_UP);
    }

    private static Long sayi(Object v) {
        if (v instanceof Number n) return n.longValue();
        if (v instanceof String s && !s.isBlank()) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private static int sayiInt(Object v) {
        Long l = sayi(v);
        return l != null ? l.intValue() : 0;
    }

    private static LocalDate tarih(Object v) {
        if (v instanceof LocalDate ld) return ld;
        if (v instanceof java.sql.Date d) return d.toLocalDate();
        if (v instanceof LocalDateTime ldt) return ldt.toLocalDate();
        if (v instanceof java.util.Date d) return new java.util.Date(d.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        if (v instanceof String s && !s.isBlank()) {
            try { return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s); } catch (Exception ignored) {}
        }
        return null;
    }

    private static double medyanDouble(List<Double> sorted) {
        if (sorted == null || sorted.isEmpty()) return 0;
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    private static BigDecimal medyanDecimal(List<BigDecimal> liste) {
        List<BigDecimal> sorted = new ArrayList<>(liste);
        sorted.sort(Comparator.naturalOrder());
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2)).divide(BigDecimal.valueOf(2), 4, RoundingMode.HALF_UP);
    }

    private static String birlestir(List<String> liste) {
        if (liste == null || liste.isEmpty()) return "";
        return String.join("\n", liste);
    }

    private static List<String> metinListesi(String metin) {
        if (metin == null || metin.isBlank()) return List.of();
        return Arrays.stream(metin.split("\n")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static String eklentiEkle(String mevcut, String ek) {
        String temel = mevcut != null ? mevcut : "";
        String sonuc = temel + ek;
        return sonuc.length() > 2000 ? sonuc.substring(0, 2000) : sonuc;
    }

    private static String paraStr(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP).toPlainString() + " TL";
    }

    private static String yuzdeStr(BigDecimal v, int scale) {
        if (v == null) return "-";
        return v.setScale(scale, RoundingMode.HALF_UP).toPlainString();
    }

    private static String iki(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private static LocalDate sonrakiTarih(int ay, int gun, LocalDate bugun) {
        int yil = bugun.getYear();
        int guvenliAy = Math.max(1, Math.min(12, ay));
        int guvenliGun = Math.max(1, Math.min(gun, YearMonth.of(yil, guvenliAy).lengthOfMonth()));
        LocalDate tarih = LocalDate.of(yil, guvenliAy, guvenliGun);
        if (tarih.isBefore(bugun)) {
            int sonrakiYil = yil + 1;
            guvenliGun = Math.max(1, Math.min(gun, YearMonth.of(sonrakiYil, guvenliAy).lengthOfMonth()));
            tarih = LocalDate.of(sonrakiYil, guvenliAy, guvenliGun);
        }
        return tarih;
    }

    private static int riskSirasi(String seviye) {
        if ("YUKSEK".equals(seviye)) return 0;
        if ("ORTA".equals(seviye)) return 1;
        return 2;
    }

    private record Alim(LocalDate tarih, BigDecimal tutar) {}
    private record Maliyet(BigDecimal maliyet, int kalemSayisi, int maliyetsizKalem) {}
    private record UrunGecmis(Long stokId, LocalDate ilkTarih, LocalDate sonTarih, int faturaSayisi, BigDecimal toplamAdet) {}
    private record DonusumHesap(int toplam, int gonderilen, int donusan, BigDecimal donusumOrani,
                                BigDecimal tutarBazliOran, BigDecimal ortalamaDonusumGun) {}
    private record CrmHesapOzel(Long cariHesapId, String cariAd, String tur, String ad, LocalDate tarih, int kalanGun) {}

    private static class Hesaplanan {
        LocalDate ilkAlisverisTarihi;
        LocalDate sonAlisverisTarihi;
        Integer gecenGun;
        int faturaSayisi;
        int alisverisSayisi;
        BigDecimal toplamCiro = BigDecimal.ZERO;
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        BigDecimal brutKar = BigDecimal.ZERO;
        BigDecimal karMarjiYuzde;
        boolean maliyetVerisiTam;
        BigDecimal ortalamaSiparisTutari = BigDecimal.ZERO;
        BigDecimal medyanSiparisTutari = BigDecimal.ZERO;
        BigDecimal beklenenAralikGun;
        BigDecimal aralikDegiskenligiYuzde;
        BigDecimal aylikSiparisSikligi;
        int aktifAy;
        int son90SiparisSayisi;
        int onceki90SiparisSayisi;
        BigDecimal siparisTrendYuzde;
        BigDecimal ltvGerceklesen = BigDecimal.ZERO;
        BigDecimal ltvTahmini12Ay = BigDecimal.ZERO;
        String riskSeviyesi = "DUSUK";
        int riskSkoru;
        String riskGuveni = "DUSUK";
        BigDecimal gecikmeOrani;
        List<String> riskGerekceleri = new ArrayList<>();
        String segment = "GELISMEDE";
        String segmentGerekce;
    }

    private static class TemsilciToplam {
        int musteriSayisi;
        int riskliMusteriSayisi;
        BigDecimal toplamCiro = BigDecimal.ZERO;
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        int yeniMusteriSayisi;
        int riskGoreviSayisi;
        int tamamlananRiskGoreviSayisi;
        int planlananZiyaretSayisi;
        int tamamlananZiyaretSayisi;
        int teklifSayisi;
        int donusanTeklifSayisi;
        int acikSikayetSayisi;
        int npsSayi;
        int npsArtiran;
        int npsAzaltan;
        int csatSayi;
        int csatToplam;
    }
}
