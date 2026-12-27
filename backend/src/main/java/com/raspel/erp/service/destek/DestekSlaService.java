package com.raspel.erp.service.destek;

import com.raspel.erp.entity.destek.SlaPolitika;
import com.raspel.erp.entity.destek.Talep;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.destek.SlaPolitikaRepository;
import com.raspel.erp.repository.destek.TalepRepository;
import com.raspel.erp.service.sistem.BildirimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Destek SLA politikalari (varsayilan seed, guncelleme) ve gecikme bildirim motoru. */
@Service
@RequiredArgsConstructor
@Slf4j
public class DestekSlaService {

    public static final List<String> ONCELIKLER = List.of("DUSUK", "NORMAL", "YUKSEK", "ACIL");
    public static final List<String> ACIK_DURUMLAR = List.of("YENI", "ACIK", "BEKLEMEDE");

    private static final Map<String, int[]> VARSAYILANLAR = new LinkedHashMap<>();
    private static final Map<String, String> VARSAYILAN_ADLAR = new LinkedHashMap<>();

    static {
        VARSAYILANLAR.put("DUSUK", new int[]{480, 4320});
        VARSAYILANLAR.put("NORMAL", new int[]{240, 2880});
        VARSAYILANLAR.put("YUKSEK", new int[]{60, 480});
        VARSAYILANLAR.put("ACIL", new int[]{15, 240});
        VARSAYILAN_ADLAR.put("DUSUK", "Dusuk");
        VARSAYILAN_ADLAR.put("NORMAL", "Normal");
        VARSAYILAN_ADLAR.put("YUKSEK", "Yuksek");
        VARSAYILAN_ADLAR.put("ACIL", "Acil");
    }

    private final SlaPolitikaRepository politikaRepo;
    private final TalepRepository talepRepo;
    private final BildirimService bildirimService;

    public static String normalize(String deger) {
        return deger == null ? "" : deger.trim().toUpperCase(java.util.Locale.ROOT);
    }

    /** Sirket icin eksik SLA onceliklerini varsayilan degerlerle olusturur. */
    @Transactional
    public List<SlaPolitika> politikalariHazirla(Long sirketId) {
        if (sirketId == null) throw new BusinessException("Sirket bilgisi bulunamadi");
        List<SlaPolitika> mevcut = new ArrayList<>(politikaRepo.findBySirketIdOrderByIdAsc(sirketId));
        Map<String, SlaPolitika> harita = new LinkedHashMap<>();
        for (SlaPolitika p : mevcut) {
            if (p.getOncelik() != null) harita.put(normalize(p.getOncelik()), p);
        }
        LocalDateTime now = LocalDateTime.now();
        boolean eklendi = false;
        for (Map.Entry<String, int[]> e : VARSAYILANLAR.entrySet()) {
            if (harita.containsKey(e.getKey())) continue;
            int[] sureler = e.getValue();
            SlaPolitika p = SlaPolitika.builder()
                    .sirketId(sirketId)
                    .ad(VARSAYILAN_ADLAR.get(e.getKey()))
                    .oncelik(e.getKey())
                    .ilkYanitDakika(sureler[0])
                    .cozumDakika(sureler[1])
                    .aktif(true)
                    .olusturmaTarihi(now)
                    .guncellemeTarihi(now)
                    .build();
            p = politikaRepo.save(p);
            mevcut.add(p);
            harita.put(e.getKey(), p);
            eklendi = true;
        }
        if (eklendi) {
            mevcut.sort(Comparator.comparingInt(p -> oncelikSira(p.getOncelik())));
        }
        return mevcut;
    }

    @Transactional
    public SlaPolitika politikaBul(Long sirketId, String oncelik) {
        String norm = normalize(oncelik);
        if (norm.isBlank()) norm = "NORMAL";
        List<SlaPolitika> liste = politikalariHazirla(sirketId);
        SlaPolitika bulunan = null;
        for (SlaPolitika p : liste) {
            if (norm.equals(normalize(p.getOncelik()))) {
                bulunan = p;
                break;
            }
        }
        if (bulunan == null) {
            for (SlaPolitika p : liste) {
                if ("NORMAL".equals(normalize(p.getOncelik()))) {
                    bulunan = p;
                    break;
                }
            }
        }
        if (bulunan == null && !liste.isEmpty()) bulunan = liste.get(0);
        if (bulunan == null) throw new BusinessException("SLA politikasi bulunamadi");
        return bulunan;
    }

    @Transactional
    public List<Map<String, Object>> slaListe(Long sirketId) {
        List<SlaPolitika> liste = politikalariHazirla(sirketId);
        List<SlaPolitika> sirali = new ArrayList<>(liste);
        sirali.sort(Comparator.comparingInt(p -> oncelikSira(p.getOncelik())));
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (SlaPolitika p : sirali) sonuc.add(slaMap(p));
        return sonuc;
    }

    @Transactional
    public List<Map<String, Object>> slaGuncelle(Long sirketId, List<Map<String, Object>> body) {
        politikalariHazirla(sirketId);
        if (body != null) {
            LocalDateTime now = LocalDateTime.now();
            for (Map<String, Object> item : body) {
                if (item == null) continue;
                String oncelik = normalize(metin(item.get("oncelik")));
                if (oncelik.isBlank() || !VARSAYILANLAR.containsKey(oncelik)) {
                    throw new BusinessException("Gecersiz SLA onceligi: " + (oncelik.isBlank() ? "bos" : oncelik));
                }
                SlaPolitika p = politikaRepo.findBySirketIdAndOncelik(sirketId, oncelik)
                        .orElseThrow(() -> new BusinessException("SLA politikasi bulunamadi: " + oncelik));
                if (item.containsKey("ilkYanitDakika") && item.get("ilkYanitDakika") != null) {
                    Integer ilk = sayiInt(item.get("ilkYanitDakika"));
                    if (ilk == null || ilk <= 0) throw new BusinessException("Ilk yanit suresi pozitif olmalidir");
                    p.setIlkYanitDakika(ilk);
                }
                if (item.containsKey("cozumDakika") && item.get("cozumDakika") != null) {
                    Integer cozum = sayiInt(item.get("cozumDakika"));
                    if (cozum == null || cozum <= 0) throw new BusinessException("Cozum suresi pozitif olmalidir");
                    p.setCozumDakika(cozum);
                }
                if (item.containsKey("ad") && metin(item.get("ad")) != null && !metin(item.get("ad")).isBlank()) {
                    p.setAd(metin(item.get("ad")));
                }
                p.setGuncellemeTarihi(now);
                politikaRepo.save(p);
            }
        }
        return slaListe(sirketId);
    }

    public void hedefleriUygula(Talep talep, SlaPolitika politika, LocalDateTime baz) {
        if (talep == null || politika == null) return;
        LocalDateTime taban = baz != null ? baz : LocalDateTime.now();
        talep.setSlaPolitikaId(politika.getId());
        int ilk = politika.getIlkYanitDakika() != null && politika.getIlkYanitDakika() > 0
                ? politika.getIlkYanitDakika() : 240;
        int cozum = politika.getCozumDakika() != null && politika.getCozumDakika() > 0
                ? politika.getCozumDakika() : 2880;
        talep.setIlkYanitHedef(taban.plusMinutes(ilk));
        talep.setCozumHedef(taban.plusMinutes(cozum));
    }

    @Transactional
    public int slaKontrolEt(Long sirketId) {
        return slaKontrolEt(sirketId, LocalDateTime.now());
    }

    @Transactional
    public int slaKontrolEt(Long sirketId, LocalDateTime simdi) {
        if (sirketId == null) return 0;
        LocalDateTime now = simdi != null ? simdi : LocalDateTime.now();
        List<Talep> talepler = talepRepo.findBySirketIdAndDurumIn(sirketId, ACIK_DURUMLAR);
        if (talepler == null || talepler.isEmpty()) return 0;
        int gonderilen = 0;
        for (Talep t : talepler) {
            boolean degisti = false;
            boolean ilkGecikme = t.getIlkYanitTarihi() == null
                    && t.getIlkYanitHedef() != null && now.isAfter(t.getIlkYanitHedef());
            if (ilkGecikme && !Boolean.TRUE.equals(t.getIlkYanitGecikmeBildirildi())) {
                String baslik = "Destek SLA gecikmesi: " + guvenli(t.getTalepNo(), "Talep");
                String mesaj = t.getKonu() + " | Ilk yanit hedefi gecildi (" + t.getIlkYanitHedef()
                        + "), oncelik: " + t.getOncelik();
                bildirimService.bildirimGonder(sirketId, "DESTEK_SLA", baslik, mesaj);
                t.setIlkYanitGecikmeBildirildi(true);
                degisti = true;
                gonderilen++;
            }
            boolean cozumGecikme = t.getCozulmeTarihi() == null
                    && t.getCozumHedef() != null && now.isAfter(t.getCozumHedef());
            if (cozumGecikme && !Boolean.TRUE.equals(t.getCozumGecikmeBildirildi())) {
                String baslik = "Destek SLA gecikmesi: " + guvenli(t.getTalepNo(), "Talep");
                String mesaj = t.getKonu() + " | Cozum hedefi gecildi (" + t.getCozumHedef()
                        + "), oncelik: " + t.getOncelik();
                bildirimService.bildirimGonder(sirketId, "DESTEK_SLA", baslik, mesaj);
                t.setCozumGecikmeBildirildi(true);
                degisti = true;
                gonderilen++;
            }
            if (degisti) {
                t.setGuncellemeTarihi(now);
                talepRepo.save(t);
            }
        }
        return gonderilen;
    }

    private Map<String, Object> slaMap(SlaPolitika p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("ad", p.getAd());
        m.put("oncelik", p.getOncelik());
        m.put("ilkYanitDakika", p.getIlkYanitDakika());
        m.put("cozumDakika", p.getCozumDakika());
        m.put("aktif", Boolean.TRUE.equals(p.getAktif()));
        return m;
    }

    private static int oncelikSira(String oncelik) {
        int idx = ONCELIKLER.indexOf(normalize(oncelik));
        return idx < 0 ? 99 : idx;
    }

    private static String guvenli(String deger, String varsayilan) {
        return deger != null && !deger.isBlank() ? deger : varsayilan;
    }

    private static String metin(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private static Integer sayiInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            String s = String.valueOf(v).trim();
            if (s.isEmpty()) return null;
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
