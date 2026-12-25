package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.IstisnaKuralAdimi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.istisna.IstisnaKuralAdimiRepository;
import com.raspel.erp.repository.istisna.IstisnaKuraliRepository;
import com.raspel.erp.service.sistem.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Istisna kurallari: varsayilan kural/sablon tohumlama, listeleme ve yapilandirma. */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaKuralService {

    private final IstisnaKuraliRepository kuralRepo;
    private final IstisnaKuralAdimiRepository kuralAdimiRepo;
    private final IstisnaEskalasyonService eskalasyonService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    private record Adim(String baslik, String aciklama, boolean zorunlu) {
    }

    // ---------------------------------------------------------------- seeding

    @Transactional
    public List<IstisnaKurali> kurallariHazirla(Long sirketId) {
        List<IstisnaKurali> mevcut = kuralRepo.findBySirketIdOrderByKodAsc(sirketId);
        if (!mevcut.isEmpty()) return mevcut;
        eskalasyonService.varsayilanPolitikaHazirla(sirketId);

        kuralEkle(sirketId, "NEGATIF_STOK", "Negatif stok",
                "Stok karti veya depo bazli miktar sifirin altina dustu.",
                "STOK", "YUKSEK", "PERIYODIK", null, "USER", false, "{}",
                new Adim("Stok kartini ve depo bakiyesini dogrula", null, true),
                new Adim("Son giris/cikis hareketlerini ve irsaliyeleri incele", null, true),
                new Adim("Eksik giris kaydini olustur veya sayim/duzeltme yap", null, true),
                new Adim("Bakiyenin sifir veya uzeri oldugunu dogrula", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "KREDI_LIMITI_ASIMI", "Kredi limiti asimi",
                "Cari borcu tanimli kredi limitini asiyor; fatura veya siparis engellendi ya da onayli asim yapildi.",
                "FINANS", "YUKSEK", "OLAY", null, "MUHASEBE", false, "{\"toleransYuzde\":0}",
                new Adim("Cari ekstresini ve guncel borcu dogrula", null, true),
                new Adim("Tahsilat plani olustur veya limit revizyonu icin onay al", null, true),
                new Adim("Tahsilati kaydet ya da kredi limitini guncelle", null, true),
                new Adim("Bekleyen fatura/siparisi yeniden isle", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "SIPARIS_HAZIRLIK_GECIKMESI", "Siparis zamaninda hazirlanmadi",
                "Siparis, soz verilen hazirlanma tarihini veya varsayilan hazirlik suresini asti.",
                "SIPARIS", "ORTA", "PERIYODIK", null, "USER", false,
                "{\"hazirlikSaat\":24,\"kapsamTur\":\"SATIS\"}",
                new Adim("Gecikme nedenini tespit et (stok/onay/uretim)", null, true),
                new Adim("Eksik kalem veya tedarigi tamamla", null, true),
                new Adim("Siparisi hazirla ve sevk et", null, true),
                new Adim("Musteriyi gecikme hakkinda bilgilendir", null, false),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "TEDARIK_TESLIMAT_GECIKMESI", "Tedarikci teslimati gecikti",
                "Satinalma siparisi, beklenen teslim tarihini veya varsayilan tedarik suresini asti.",
                "TEDARIK", "ORTA", "PERIYODIK", null, "USER", false,
                "{\"varsayilanTedarikGun\":7}",
                new Adim("Tedarikci ile teslim tarihini teyit et", null, true),
                new Adim("Alternatif tedarik veya planlama yap", null, true),
                new Adim("Teslimati al veya siparisi iptal et", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "KASA_BANKA_UYUSMAZLIGI", "Kasa ve banka hareketleri uyusmuyor",
                "Kasa-banka transferinin karsilikli bacagi eksik ya da banka ekstresinde eslesmemis satir var.",
                "MUTABAKAT", "YUKSEK", "PERIYODIK", null, "MUHASEBE", false,
                "{\"gun\":7,\"tolerans\":0.01}",
                new Adim("Karsilikli kasa/banka hareketlerini bul", null, true),
                new Adim("Kaynak belge veya transfer bagini dogrula", null, true),
                new Adim("Eksik hareketi olustur ya da eslestirmeyi tamamla", null, true),
                new Adim("Mutabakati dogrula", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "YUKSEK_ISKONTO", "Beklenmeyen yuksek iskonto",
                "Faturada uygulanan efektif iskonto orani veya tutari kural esigini asti.",
                "FINANS", "ORTA", "OLAY", null, "MUHASEBE", false,
                "{\"maxIskontoYuzde\":20,\"minIskontoTutar\":5000,\"gun\":30}",
                new Adim("Iskonto gerekcesini ve onayini kontrol et", null, true),
                new Adim("Hatali hesaplamayi duzelt veya faturayi yeniden duzenle", null, true),
                new Adim("Yetkisiz iskontoysa onay surecini baslat", null, true),
                new Adim("Kural esigini veya iskonto yetkisini gozden gecir", null, false),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "SENKRONIZASYON_HATASI", "Senkronizasyon hatasi",
                "Entegrasyon veya senkronizasyon islemi hata verdi.",
                "ENTEGRASYON", "YUKSEK", "OLAY", null, "ADMIN", true, "{}",
                new Adim("Hata kaynagini ve entegrasyon baglantisini incele", null, true),
                new Adim("Baglanti, kimlik veya veri hatasini duzelt", null, true),
                new Adim("Senkronizasyonu yeniden calistir", null, true),
                new Adim("Islemin basarili oldugunu dogrula", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "KASA_SAYIM_FARKI", "Kasa sayim farki",
                "Kasa vardiyasi kapanisinda sayilan nakit beklenen tutardan farkli cikti.",
                "FINANS", "ORTA", "PERIYODIK", null, "MUHASEBE", false, "{}",
                new Adim("Sayim farkini ve kupur dagilimini incele", null, true),
                new Adim("Fark nedenini tespit et (eksik/fazla tahsilat, kayit hatasi)", null, true),
                new Adim("Gerekli duzeltme veya yoklama kaydini isle", null, true),
                new Adim("Vakayi kapat", null, false));

        kuralEkle(sirketId, "TESLIMAT_GECIKMESI", "Musteri teslimati gecikti",
                "Beklenen teslim tarihi gecmis ancak teslimat halen tamamlanmamis.",
                "TESLIMAT", "ORTA", "PERIYODIK", null, "USER", false, "{}",
                new Adim("Teslimati ve soforu kontrol et", null, true),
                new Adim("Musteri ile iletisime gec ve yeni teslim plani olustur", null, true),
                new Adim("Teslimati tamamla veya yeniden planla", null, true),
                new Adim("Vakayi kapat", null, false));

        return kuralRepo.findBySirketIdOrderByKodAsc(sirketId);
    }

    private void kuralEkle(Long sirketId, String kod, String ad, String aciklama, String kategori,
                           String onem, String tespitTipi, Integer slaDakika, String rol,
                           boolean otomatikKapat, String kosulJson, Adim... adimlar) {
        IstisnaKurali k = kuralRepo.save(IstisnaKurali.builder()
                .sirketId(sirketId).kod(kod).ad(ad).aciklama(aciklama).kategori(kategori)
                .aktif(true).varsayilanOnem(onem).tespitTipi(tespitTipi)
                .slaDakika(slaDakika).ilkSorumluRol(rol)
                .otomatikKapat(otomatikKapat).tekrarBirlestir(true)
                .kosulJson(kosulJson).build());
        int sira = 1;
        for (Adim a : adimlar) {
            kuralAdimiRepo.save(IstisnaKuralAdimi.builder()
                    .kuralId(k.getId()).sira(sira++).baslik(a.baslik())
                    .aciklama(a.aciklama()).zorunlu(a.zorunlu()).build());
        }
    }

    // ---------------------------------------------------------------- sorgular

    @Transactional(readOnly = true)
    public IstisnaKurali kuralBul(Long sirketId, String kod) {
        return kuralRepo.findBySirketIdAndKod(sirketId, kod).orElse(null);
    }

    @Transactional
    public List<Map<String, Object>> liste(Long sirketId) {
        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (IstisnaKurali k : kurallariHazirla(sirketId)) {
            sonuc.add(kuralMap(k));
        }
        return sonuc;
    }

    public Map<String, Object> kuralMap(IstisnaKurali k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("kod", k.getKod());
        m.put("ad", k.getAd());
        m.put("aciklama", k.getAciklama());
        m.put("kategori", k.getKategori());
        m.put("aktif", Boolean.TRUE.equals(k.getAktif()));
        m.put("varsayilanOnem", k.getVarsayilanOnem());
        m.put("tespitTipi", k.getTespitTipi());
        m.put("slaDakika", k.getSlaDakika());
        m.put("ilkSorumluRol", k.getIlkSorumluRol());
        m.put("eskalasyonPolitikasiId", k.getEskalasyonPolitikasiId());
        m.put("otomatikKapat", Boolean.TRUE.equals(k.getOtomatikKapat()));
        m.put("tekrarBirlestir", Boolean.TRUE.equals(k.getTekrarBirlestir()));
        m.put("kosul", IstisnaSabitleri.jsonMap(objectMapper, k.getKosulJson()));
        List<Map<String, Object>> adimlar = new ArrayList<>();
        for (IstisnaKuralAdimi a : kuralAdimiRepo.findByKuralIdOrderBySiraAscIdAsc(k.getId())) {
            Map<String, Object> am = new LinkedHashMap<>();
            am.put("id", a.getId());
            am.put("sira", a.getSira());
            am.put("baslik", a.getBaslik());
            am.put("aciklama", a.getAciklama());
            am.put("zorunlu", Boolean.TRUE.equals(a.getZorunlu()));
            adimlar.add(am);
        }
        m.put("adimlar", adimlar);
        m.put("olusturmaTarihi", k.getOlusturmaTarihi());
        m.put("guncellemeTarihi", k.getGuncellemeTarihi());
        return m;
    }

    // ---------------------------------------------------------------- guncelleme

    @Transactional
    public Map<String, Object> guncelle(Long sirketId, Long kullaniciId, Long id, Map<String, Object> body) {
        if (body == null) throw new BusinessException("Kural bilgileri zorunludur");
        IstisnaKurali k = kuralRepo.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Istisna kurali", id));
        Map<String, Object> eski = new LinkedHashMap<>();
        eski.put("aktif", k.getAktif());
        eski.put("varsayilanOnem", k.getVarsayilanOnem());
        eski.put("slaDakika", k.getSlaDakika());
        eski.put("ilkSorumluRol", k.getIlkSorumluRol());
        eski.put("otomatikKapat", k.getOtomatikKapat());
        eski.put("tekrarBirlestir", k.getTekrarBirlestir());

        if (body.containsKey("ad")) {
            String ad = metin(body.get("ad"));
            if (ad == null || ad.isBlank()) throw new BusinessException("Kural adi bos olamaz");
            k.setAd(IstisnaSabitleri.limit(ad, 200));
        }
        if (body.containsKey("aciklama")) k.setAciklama(IstisnaSabitleri.limit(metin(body.get("aciklama")), 500));
        if (body.containsKey("aktif")) k.setAktif(bool(body.get("aktif")));
        if (body.containsKey("varsayilanOnem")) {
            String onem = IstisnaSabitleri.normalize(metin(body.get("varsayilanOnem")));
            if (!IstisnaSabitleri.ONEMLER.contains(onem)) throw new BusinessException("Gecersiz onem seviyesi: " + onem);
            k.setVarsayilanOnem(onem);
        }
        if (body.containsKey("slaDakika")) {
            Object v = body.get("slaDakika");
            if (v == null || String.valueOf(v).isBlank()) {
                k.setSlaDakika(null);
            } else {
                int dakika = tamsayi(v, "SLA");
                if (dakika < 1 || dakika > 43200) throw new BusinessException("SLA 1 ile 43200 dakika arasinda olmalidir");
                k.setSlaDakika(dakika);
            }
        }
        if (body.containsKey("ilkSorumluRol")) {
            String rol = IstisnaSabitleri.normalize(metin(body.get("ilkSorumluRol")));
            k.setIlkSorumluRol(rol == null || rol.isBlank() ? null : IstisnaSabitleri.limit(rol, 40));
        }
        if (body.containsKey("eskalasyonPolitikasiId")) {
            Long pid = sayi(body.get("eskalasyonPolitikasiId"));
            if (pid != null && !eskalasyonService.politikaVarMi(sirketId, pid)) {
                throw new BusinessException("Eskalasyon politikasi bulunamadi: " + pid);
            }
            k.setEskalasyonPolitikasiId(pid);
        }
        if (body.containsKey("otomatikKapat")) k.setOtomatikKapat(bool(body.get("otomatikKapat")));
        if (body.containsKey("tekrarBirlestir")) k.setTekrarBirlestir(bool(body.get("tekrarBirlestir")));
        if (body.containsKey("kosul")) {
            Object v = body.get("kosul");
            if (v == null) {
                k.setKosulJson("{}");
            } else if (v instanceof Map<?, ?>) {
                String json = IstisnaSabitleri.jsonString(objectMapper, v);
                if (json == null || json.length() > 4000) throw new BusinessException("Kural kosulu cok buyuk veya gecersiz");
                k.setKosulJson(json);
            } else {
                throw new BusinessException("Kural kosulu JSON nesnesi olmalidir");
            }
        }

        List<IstisnaKuralAdimi> yeniAdimlar = null;
        if (body.containsKey("adimlar")) {
            yeniAdimlar = adimlariCoz(id, body.get("adimlar"));
        }
        k.setGuncellemeTarihi(LocalDateTime.now());
        IstisnaKurali kaydedilen = kuralRepo.save(k);
        if (yeniAdimlar != null) {
            kuralAdimiRepo.deleteByKuralId(id);
            kuralAdimiRepo.flush();
            kuralAdimiRepo.saveAll(yeniAdimlar);
        }
        Map<String, Object> yeni = new LinkedHashMap<>();
        yeni.put("aktif", kaydedilen.getAktif());
        yeni.put("varsayilanOnem", kaydedilen.getVarsayilanOnem());
        yeni.put("slaDakika", kaydedilen.getSlaDakika());
        yeni.put("ilkSorumluRol", kaydedilen.getIlkSorumluRol());
        yeni.put("otomatikKapat", kaydedilen.getOtomatikKapat());
        yeni.put("tekrarBirlestir", kaydedilen.getTekrarBirlestir());
        Map<String, Object> detay = new LinkedHashMap<>();
        detay.put("eski", eski);
        detay.put("yeni", yeni);
        try {
            auditLogService.logBasit(kullaniciId, sirketId, "ISTISNA_KURAL_GUNCELLE", "IstisnaKurali", id,
                    IstisnaSabitleri.limit("Istisna kurali guncellendi: " + kaydedilen.getKod(), 500),
                    IstisnaSabitleri.jsonString(objectMapper, detay), null, null, null, "Istisna", 35);
        } catch (Exception e) {
            log.warn("Istisna kurali audit kaydi yazilamadi: {}", e.getMessage());
        }
        return kuralMap(kaydedilen);
    }

    private List<IstisnaKuralAdimi> adimlariCoz(Long kuralId, Object raw) {
        List<IstisnaKuralAdimi> sonuc = new ArrayList<>();
        if (raw == null) return sonuc;
        if (!(raw instanceof Collection<?> liste)) throw new BusinessException("Adimlar liste formatinda olmalidir");
        if (liste.size() > 20) throw new BusinessException("En fazla 20 cozum adimi tanimlanabilir");
        int sira = 1;
        for (Object item : liste) {
            if (!(item instanceof Map<?, ?> m)) throw new BusinessException("Cozum adimi formati gecersiz");
            String baslik = metin(m.get("baslik"));
            if (baslik == null || baslik.isBlank()) throw new BusinessException("Cozum adimi basligi bos olamaz");
            sonuc.add(IstisnaKuralAdimi.builder()
                    .kuralId(kuralId).sira(sira++)
                    .baslik(IstisnaSabitleri.limit(baslik, 300))
                    .aciklama(IstisnaSabitleri.limit(metin(m.get("aciklama")), 1000))
                    .zorunlu(bool(m.get("zorunlu")))
                    .build());
        }
        return sonuc;
    }

    @SuppressWarnings("unused")
    private static BigDecimal ondalik(Object v) {
        if (v == null) return null;
        try {
            return new BigDecimal(String.valueOf(v).replace(',', '.'));
        } catch (Exception e) {
            return null;
        }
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
            return null;
        }
    }

    private static int tamsayi(Object v, String alan) {
        Long l = sayi(v);
        if (l == null) throw new BusinessException(alan + " degeri tamsayi olmalidir");
        return l.intValue();
    }

    private static boolean bool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        return "true".equalsIgnoreCase(String.valueOf(v).trim());
    }
}
