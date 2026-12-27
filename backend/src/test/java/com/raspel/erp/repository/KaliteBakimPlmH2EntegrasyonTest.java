package com.raspel.erp.repository;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.bakim.BakimService;
import com.raspel.erp.service.kalite.KaliteService;
import com.raspel.erp.service.plm.PlmService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class KaliteBakimPlmH2EntegrasyonTest {

    @Autowired private KaliteService kaliteService;
    @Autowired private BakimService bakimService;
    @Autowired private PlmService plmService;
    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private StokRepository stokRepo;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger sayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        sayac.set(0);
        int yil = Year.now().getValue();
        when(seriNoServisi.kalitePlanNoUret(anyLong())).thenAnswer(inv ->
                "KP-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.ncrNoUret(anyLong())).thenAnswer(inv ->
                "NCR-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.ekipmanNoUret(anyLong())).thenAnswer(inv ->
                "EKP-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.bakimEmriNoUret(anyLong())).thenAnswer(inv ->
                "BKM-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.degisiklikTalepNoUret(anyLong())).thenAnswer(inv ->
                "ECR-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    private Stok stok(Long sirketId, String kod, String ad) {
        return stokRepo.save(Stok.builder()
                .sirketId(sirketId).stokKodu(kod).ad(ad)
                .fiyat(BigDecimal.ZERO).miktar(BigDecimal.ZERO).build());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object o) {
        return (Map<String, Object>) o;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> liste(Map<String, Object> sonuc, String key) {
        return (List<Map<String, Object>>) sonuc.get(key);
    }

    private long id(Object o) {
        return ((Number) o).longValue();
    }

    private BigDecimal dec(Object o) {
        return new BigDecimal(String.valueOf(o)).setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }

    // ---------------------------------------------------------------- kalite

    @Test
    void kalitePlanKayitNcrVeTenantYasamDongusu() {
        Long s1 = 99501L;
        Long s2 = 99502L;
        Kullanici admin = kullanici(s1, "Kalite Admin", "ADMIN");
        Kullanici sorumlu = kullanici(s1, "Kalite Sorumlusu", "USER");

        // Plan olusturma dogrulamalari
        assertThrows(BusinessException.class, () -> kaliteService.planOlustur(s1, admin.getId(),
                body("ad", "Bos plan", "noktalar", List.of())));
        assertThrows(BusinessException.class, () -> kaliteService.planOlustur(s1, admin.getId(),
                body("ad", " ", "noktalar", List.of(body("ad", "Nokta")))));
        assertThrows(BusinessException.class, () -> kaliteService.planOlustur(s1, admin.getId(),
                body("ad", "Ters tolerans", "noktalar", List.of(
                        body("ad", "Boy", "toleransMin", 12, "toleransMax", 10)))));

        List<Map<String, Object>> noktalar = new ArrayList<>();
        noktalar.add(body("ad", "Boy", "kontrolTuru", "OLCUM", "toleransMin", 10, "toleransMax", 12, "birim", "mm"));
        noktalar.add(body("ad", "Gorsel kontrol", "kontrolTuru", "GORSEL"));
        Map<String, Object> planSonuc = kaliteService.planOlustur(s1, admin.getId(),
                body("ad", "Mamul kontrol plani", "aciklama", "Ilk plan", "noktalar", noktalar));
        Map<String, Object> plan = map(planSonuc.get("plan"));
        long planId = id(plan.get("id"));
        String planNo = String.valueOf(plan.get("planNo"));
        assertTrue(planNo.matches("KP-\\d{4}-\\d{6}"), planNo);
        assertEquals("AKTIF", plan.get("durum"));
        List<Map<String, Object>> planNoktalari = liste(planSonuc, "noktalar");
        assertEquals(2, planNoktalari.size());
        assertEquals(0, ((Number) planNoktalari.get(0).get("sira")).intValue());
        assertEquals(1, ((Number) planNoktalari.get(1).get("sira")).intValue());
        long nokta1Id = id(planNoktalari.get(0).get("id"));
        long nokta2Id = id(planNoktalari.get(1).get("id"));
        assertEquals("OLCUM", planNoktalari.get(0).get("kontrolTuru"));
        assertEquals(Boolean.TRUE, planNoktalari.get(0).get("zorunlu"));
        assertEquals(Boolean.TRUE, planNoktalari.get(0).get("aktif"));

        // Plan guncelle: mevcut nokta id korunur, olmayan pasiflesir, yeni nokta eklenir
        List<Map<String, Object>> yeniNoktalar = new ArrayList<>();
        yeniNoktalar.add(body("id", nokta1Id, "ad", "Boy guncel", "kontrolTuru", "OLCUM",
                "toleransMin", 10, "toleransMax", 12));
        yeniNoktalar.add(body("ad", "Yeni test", "kontrolTuru", "TEST"));
        Map<String, Object> guncel = kaliteService.planGuncelle(s1, admin.getId(), planId,
                body("ad", "Mamul kontrol plani v2", "noktalar", yeniNoktalar));
        assertEquals("Mamul kontrol plani v2", map(guncel.get("plan")).get("ad"));
        List<Map<String, Object>> guncelNoktalar = liste(guncel, "noktalar");
        assertEquals(3, guncelNoktalar.size());
        Map<String, Object> n1 = guncelNoktalar.stream().filter(n -> id(n.get("id")) == nokta1Id).findFirst().orElseThrow();
        Map<String, Object> n2 = guncelNoktalar.stream().filter(n -> id(n.get("id")) == nokta2Id).findFirst().orElseThrow();
        assertEquals("Boy guncel", n1.get("ad"));
        assertEquals(Boolean.TRUE, n1.get("aktif"));
        assertEquals(Boolean.FALSE, n2.get("aktif"));
        assertEquals(2, guncelNoktalar.stream().filter(n -> Boolean.TRUE.equals(n.get("aktif"))).count());

        // Kayitlar: otomatik UYGUN / UYGUNSUZ, toleranssiz noktada body.sonuc
        Map<String, Object> k1 = kaliteService.kayitOlustur(s1, admin.getId(),
                body("planId", planId, "noktaId", nokta1Id, "lotNo", "LOT-1", "ornekAdet", 5, "olcumDeger", 11));
        assertEquals("UYGUN", k1.get("sonuc"));
        assertEquals("Boy guncel", k1.get("noktaAd"));
        assertEquals("Kalite Admin", k1.get("kaydedenAd"));
        long kayit1Id = id(k1.get("id"));

        Map<String, Object> k2 = kaliteService.kayitOlustur(s1, admin.getId(),
                body("planId", planId, "noktaId", nokta1Id, "olcumDeger", 15, "sonuc", "UYGUN"));
        assertEquals("UYGUNSUZ", k2.get("sonuc"));

        Map<String, Object> k3 = kaliteService.kayitOlustur(s1, admin.getId(),
                body("planId", planId, "noktaId", nokta2Id, "olcumDeger", 5, "sonuc", "BEKLIYOR"));
        assertEquals("BEKLIYOR", k3.get("sonuc"));

        // Varsayilan sonuc UYGUN + yabanci sirket plani reddedilir
        Map<String, Object> k4 = kaliteService.kayitOlustur(s1, admin.getId(),
                body("planId", planId, "lotNo", "LOT-4"));
        assertEquals("UYGUN", k4.get("sonuc"));
        assertThrows(ResourceNotFoundException.class, () -> kaliteService.kayitOlustur(s2, admin.getId(),
                body("planId", planId)));
        assertThrows(BusinessException.class, () -> kaliteService.kayitOlustur(s1, admin.getId(),
                body("planId", planId, "noktaId", 999999L)));

        // Ozet: 2 UYGUN / 1 UYGUNSUZ -> 66.67
        Map<String, Object> ozet = kaliteService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("planSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("aktifPlan")).longValue());
        assertEquals(4L, ((Number) ozet.get("kayitSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("uygunsuzKayit")).longValue());
        assertEquals(new BigDecimal("66.67"), new BigDecimal(String.valueOf(ozet.get("uygunOran"))));
        assertNull(kaliteService.ozet(s2).get("uygunOran"));

        // Kayit listeleme / filtre
        Page<Map<String, Object>> kayitlar = kaliteService.kayitlar(s1, planId, "UYGUNSUZ", 0, 20);
        assertEquals(1, kayitlar.getTotalElements());
        assertEquals("Mamul kontrol plani v2", kayitlar.getContent().get(0).get("planAd"));
        assertTrue(kaliteService.kayitlar(s2, null, null, 0, 20).getContent().isEmpty());

        // Kayitli plan silinemez; kayit silinince (hepsi silinmeden) yine engel, hepsi silinince silinir
        assertThrows(BusinessException.class, () -> kaliteService.planSil(s1, planId));
        kaliteService.kayitSil(s1, kayit1Id);
        assertThrows(BusinessException.class, () -> kaliteService.planSil(s1, planId));
        assertThrows(ResourceNotFoundException.class, () -> kaliteService.kayitSil(s2, id(k2.get("id"))));
        kaliteService.kayitSil(s1, id(k2.get("id")));
        kaliteService.kayitSil(s1, id(k3.get("id")));
        kaliteService.kayitSil(s1, id(k4.get("id")));
        assertEquals("SILINDI", kaliteService.planSil(s1, planId).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> kaliteService.planDetay(s1, planId));

        // Tenant izolasyonu
        Map<String, Object> gizliPlan = kaliteService.planOlustur(s1, admin.getId(),
                body("ad", "Gizli plan", "noktalar", List.of(body("ad", "Nokta"))));
        long gizliPlanId = id(map(gizliPlan.get("plan")).get("id"));
        assertThrows(ResourceNotFoundException.class, () -> kaliteService.planDetay(s2, gizliPlanId));
        assertTrue(kaliteService.planlar(s2, null, null, 0, 20).getContent().isEmpty());
        assertEquals(1, kaliteService.planlar(s1, "AKTIF", "Gizli", 0, 20).getTotalElements());

        // NCR yasam dongusu
        assertThrows(BusinessException.class, () -> kaliteService.ncrOlustur(s1, admin.getId(),
                body("baslik", "Gecersiz kaynak", "kaynak", "XYZ")));
        Map<String, Object> ncr = kaliteService.ncrOlustur(s1, admin.getId(), body(
                "baslik", "Yuzey cizigi", "aciklama", "Cizik tespit edildi", "kaynak", "KALITE",
                "uretimEmriId", 77, "urunId", 88, "cariId", 99, "kokNeden", "Tasima",
                "duzelticiFaaliyet", "Kaplama", "onleyiciFaaliyet", "Egitim",
                "sorumluKullaniciId", sorumlu.getId(), "hedefTarih", LocalDate.now().plusDays(7).toString()));
        long ncrId = id(ncr.get("id"));
        assertTrue(String.valueOf(ncr.get("ncrNo")).matches("NCR-\\d{4}-\\d{6}"));
        assertEquals("ACIK", ncr.get("durum"));
        assertEquals("KALITE", ncr.get("kaynak"));
        assertEquals("Kalite Sorumlusu", ncr.get("sorumluAd"));
        assertEquals("Kalite Admin", ncr.get("olusturanAd"));

        Map<String, Object> ncrGuncel = kaliteService.ncrGuncelle(s1, admin.getId(), ncrId, body(
                "baslik", "Yuzey cizigi v2", "kaynak", "URETIM", "sorumluKullaniciId", sorumlu.getId(),
                "kokNeden", "Tasima hatasi", "hedefTarih", LocalDate.now().plusDays(10).toString()));
        assertEquals("Yuzey cizigi v2", ncrGuncel.get("baslik"));
        assertEquals("URETIM", ncrGuncel.get("kaynak"));
        assertEquals("ACIK", ncrGuncel.get("durum"));

        // Gecersiz gecis: ACIK -> KAPALI
        assertThrows(BusinessException.class, () -> kaliteService.ncrDurumDegistir(s1, admin.getId(), ncrId,
                body("durum", "KAPALI")));
        assertEquals("INCELEME", kaliteService.ncrDurumDegistir(s1, admin.getId(), ncrId,
                body("durum", "INCELEME")).get("durum"));
        assertEquals("DUZELTME", kaliteService.ncrDurumDegistir(s1, admin.getId(), ncrId,
                body("durum", "DUZELTME")).get("durum"));
        Map<String, Object> kapali = kaliteService.ncrDurumDegistir(s1, admin.getId(), ncrId, body("durum", "KAPALI"));
        assertEquals("KAPALI", kapali.get("durum"));
        assertNotNull(kapali.get("kapanmaTarihi"));
        assertThrows(BusinessException.class, () -> kaliteService.ncrGuncelle(s1, admin.getId(), ncrId,
                body("baslik", "Duzenleme")));
        assertThrows(BusinessException.class, () -> kaliteService.ncrDurumDegistir(s1, admin.getId(), ncrId,
                body("durum", "IPTAL")));

        // Ikinci NCR iptal akisi
        Map<String, Object> ncr2 = kaliteService.ncrOlustur(s1, admin.getId(), body("baslik", "Iptal edilecek NCR"));
        assertEquals("DIGER", ncr2.get("kaynak"));
        assertEquals("IPTAL", kaliteService.ncrDurumDegistir(s1, admin.getId(), id(ncr2.get("id")),
                body("durum", "IPTAL")).get("durum"));

        Map<String, Object> ozet2 = kaliteService.ozet(s1);
        assertEquals(0L, ((Number) ozet2.get("ncrAcik")).longValue());
        assertEquals(2L, ((Number) ozet2.get("ncrToplam")).longValue());
        Page<Map<String, Object>> ncrListe = kaliteService.ncrListe(s1, "KAPALI", "Yuzey", 0, 20);
        assertEquals(1, ncrListe.getTotalElements());
        assertEquals("Kalite Sorumlusu", ncrListe.getContent().get(0).get("sorumluAd"));
        assertTrue(kaliteService.ncrListe(s2, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> kaliteService.ncrDetay(s2, ncrId));
        assertEquals(2, kaliteService.kullanicilar(s1).size());
    }

    // ---------------------------------------------------------------- bakim

    @Test
    void bakimEkipmanEmirKalemArizaVeTenantYasamDongusu() {
        Long s1 = 99511L;
        Long s2 = 99512L;
        Kullanici admin = kullanici(s1, "Bakim Admin", "ADMIN");
        Kullanici teknisyen = kullanici(s1, "Bakim Teknisyeni", "USER");

        LocalDate bugun = LocalDate.now();
        Map<String, Object> ekipmanSonuc = bakimService.ekipmanOlustur(s1, admin.getId(), body(
                "ad", "CNC Tezgahi", "kategori", "Uretim", "marka", "Mazak", "model", "X1",
                "seriNo", "SN-1", "lokasyon", "Atolye A", "sorumluKullaniciId", teknisyen.getId(),
                "alisTarihi", bugun.toString(), "garantiBitis", bugun.plusYears(1).toString(),
                "periyodikGun", 30, "aciklama", "Ana tezgah"));
        Map<String, Object> ekipman = map(ekipmanSonuc.get("ekipman"));
        long ekipmanId = id(ekipman.get("id"));
        assertTrue(String.valueOf(ekipman.get("ekipmanKodu")).matches("EKP-\\d{4}-\\d{6}"));
        assertEquals("AKTIF", ekipman.get("durum"));
        assertEquals(bugun.plusDays(30), ekipman.get("sonrakiBakimTarihi"));
        assertTrue(liste(ekipmanSonuc, "emirler").isEmpty());
        assertTrue(liste(ekipmanSonuc, "arizalar").isEmpty());

        // Guncelleme: periyodikGun degisince sonrakiBakimTarihi yeniden hesaplanir
        Map<String, Object> guncel = bakimService.ekipmanGuncelle(s1, admin.getId(), ekipmanId, body(
                "ad", "CNC Tezgahi 2", "periyodikGun", 5));
        Map<String, Object> guncelEkipman = map(guncel.get("ekipman"));
        assertEquals("CNC Tezgahi 2", guncelEkipman.get("ad"));
        assertEquals(String.valueOf(ekipman.get("ekipmanKodu")), guncelEkipman.get("ekipmanKodu"));
        assertEquals(bugun.plusDays(5), guncelEkipman.get("sonrakiBakimTarihi"));
        assertEquals(1L, ((Number) bakimService.ozet(s1).get("buHaftaBakim")).longValue());
        Map<String, Object> sifir = bakimService.ekipmanGuncelle(s1, admin.getId(), ekipmanId, body(
                "ad", "CNC Tezgahi 2", "periyodikGun", 0));
        assertNull(map(sifir.get("ekipman")).get("sonrakiBakimTarihi"));
        bakimService.ekipmanGuncelle(s1, admin.getId(), ekipmanId, body(
                "ad", "CNC Tezgahi 2", "periyodikGun", 30, "alisTarihi", bugun.toString()));

        // Ekipman listeleme / arama / tenant
        Page<Map<String, Object>> ekipmanlar = bakimService.ekipmanlar(s1, "AKTIF", "CNC", 0, 20);
        assertEquals(1, ekipmanlar.getTotalElements());
        assertEquals(Boolean.FALSE, ekipmanlar.getContent().get(0).get("bakimGecikti"));
        assertTrue(bakimService.ekipmanlar(s2, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> bakimService.ekipmanDetay(s2, ekipmanId));

        // Bakim emri olusturma
        assertThrows(BusinessException.class, () -> bakimService.emirOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", " ")));
        assertThrows(ResourceNotFoundException.class, () -> bakimService.emirOlustur(s2, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Yabanci")));
        Map<String, Object> emirSonuc = bakimService.emirOlustur(s1, admin.getId(), body(
                "ekipmanId", ekipmanId, "baslik", "Periyodik bakim", "aciklama", "30 gunluk",
                "tur", "PERIYODIK", "oncelik", "YUKSEK", "planlananTarih", bugun.minusDays(2).toString(),
                "atananKullaniciId", teknisyen.getId()));
        Map<String, Object> emir = map(emirSonuc.get("emir"));
        long emirId = id(emir.get("id"));
        assertTrue(String.valueOf(emir.get("emirNo")).matches("BKM-\\d{4}-\\d{6}"));
        assertEquals("ACIK", emir.get("durum"));
        assertEquals("YUKSEK", emir.get("oncelik"));
        assertEquals("Bakim Teknisyeni", emir.get("atananAd"));
        assertEquals("CNC Tezgahi 2", map(emirSonuc.get("ekipman")).get("ad"));

        // Gecikmis emir ozeti
        Map<String, Object> ozet = bakimService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("ekipmanSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("aktifEkipman")).longValue());
        assertEquals(1L, ((Number) ozet.get("acikEmir")).longValue());
        assertEquals(1L, ((Number) ozet.get("gecikmisEmir")).longValue());

        // Kalem ekle / sil / maliyet
        assertThrows(BusinessException.class, () -> bakimService.kalemEkle(s1, emirId,
                body("aciklama", "Negatif", "miktar", 0, "birimFiyat", 10)));
        Map<String, Object> kalemli = bakimService.kalemEkle(s1, emirId,
                body("aciklama", "Yag filtresi", "miktar", 2, "birimFiyat", 50));
        assertEquals(new BigDecimal("100.00"), dec(map(kalemli.get("emir")).get("maliyet")));
        kalemli = bakimService.kalemEkle(s1, emirId,
                body("tur", "ISGUCU", "aciklama", "Isclik", "miktar", 3, "birimFiyat", 25.5));
        assertEquals(new BigDecimal("176.50"), dec(map(kalemli.get("emir")).get("maliyet")));
        List<Map<String, Object>> kalemler = liste(kalemli, "kalemler");
        assertEquals(2, kalemler.size());
        assertEquals(new BigDecimal("76.50"), dec(kalemler.get(1).get("toplam")));
        long ikinciKalemId = id(kalemler.get(1).get("id"));
        Map<String, Object> kalemsiz = bakimService.kalemSil(s1, emirId, ikinciKalemId);
        assertEquals(new BigDecimal("100.00"), dec(map(kalemsiz.get("emir")).get("maliyet")));
        assertThrows(ResourceNotFoundException.class, () -> bakimService.kalemSil(s2, emirId, ikinciKalemId));
        bakimService.kalemEkle(s1, emirId,
                body("tur", "ISGUCU", "aciklama", "Isclik", "miktar", 3, "birimFiyat", 25.5));

        // Gecersiz gecis
        assertThrows(BusinessException.class, () -> bakimService.emirDurum(s1, admin.getId(), emirId,
                body("durum", "TAMAMLANDI")));

        // ACIK -> PLANLANDI -> DEVAM_EDEN -> TAMAMLANDI
        Map<String, Object> planli = bakimService.emirDurum(s1, admin.getId(), emirId, body("durum", "PLANLANDI"));
        assertEquals("PLANLANDI", map(planli.get("emir")).get("durum"));
        Map<String, Object> devam = bakimService.emirDurum(s1, admin.getId(), emirId, body("durum", "DEVAM_EDEN"));
        assertNotNull(map(devam.get("emir")).get("baslangicTarihi"));
        assertEquals("BAKIMDA", map(devam.get("ekipman")).get("durum"));
        Map<String, Object> tamam = bakimService.emirDurum(s1, admin.getId(), emirId, body("durum", "TAMAMLANDI"));
        Map<String, Object> tamamEmir = map(tamam.get("emir"));
        assertEquals("TAMAMLANDI", tamamEmir.get("durum"));
        assertNotNull(tamamEmir.get("tamamlanmaTarihi"));
        assertEquals(new BigDecimal("176.50"), dec(tamamEmir.get("maliyet")));
        Map<String, Object> tamamEkipman = map(tamam.get("ekipman"));
        assertEquals("AKTIF", tamamEkipman.get("durum"));
        assertEquals(bugun, tamamEkipman.get("sonBakimTarihi"));
        assertEquals(bugun.plusDays(30), tamamEkipman.get("sonrakiBakimTarihi"));
        assertEquals(new BigDecimal("176.50"), dec(bakimService.ozet(s1).get("toplamMaliyet")));

        // Tamamlanmis emre kalem eklenemez/silinemez
        assertThrows(BusinessException.class, () -> bakimService.kalemEkle(s1, emirId,
                body("aciklama", "Sonradan", "miktar", 1, "birimFiyat", 10)));
        assertThrows(BusinessException.class, () -> bakimService.kalemSil(s1, emirId, 1L));

        // Ikinci emir: planlanan gecmis, iptal edilebilir; acik emir varken ekipman silinemez
        Map<String, Object> emir2Sonuc = bakimService.emirOlustur(s1, admin.getId(), body(
                "ekipmanId", ekipmanId, "baslik", "Onleyici bakim", "tur", "ONLEYICI",
                "planlananTarih", bugun.minusDays(1).toString()));
        long emir2Id = id(map(emir2Sonuc.get("emir")).get("id"));
        assertEquals("ACIK", map(emir2Sonuc.get("emir")).get("durum"));
        assertEquals(1L, ((Number) bakimService.ozet(s1).get("gecikmisEmir")).longValue());
        assertThrows(BusinessException.class, () -> bakimService.ekipmanSil(s1, ekipmanId));

        // ACIK -> PLANLANDI -> IPTAL
        bakimService.emirDurum(s1, admin.getId(), emir2Id, body("durum", "PLANLANDI"));
        Map<String, Object> iptal = bakimService.emirDurum(s1, admin.getId(), emir2Id, body("durum", "IPTAL"));
        assertEquals("IPTAL", map(iptal.get("emir")).get("durum"));
        assertEquals("AKTIF", map(iptal.get("ekipman")).get("durum"));

        // Emir listeleme / filtre / tenant
        Page<Map<String, Object>> emirler = bakimService.emirler(s1, "TAMAMLANDI", "PERIYODIK", "CNC", 0, 20);
        assertEquals(1, emirler.getTotalElements());
        assertEquals("CNC Tezgahi 2", emirler.getContent().get(0).get("ekipmanAd"));
        assertTrue(bakimService.emirler(s2, null, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> bakimService.emirDetay(s2, emirId));

        // Ariza: olustur, bakim emri bagla, BAKIMDA, COZULDU
        Map<String, Object> ariza = bakimService.arizaOlustur(s1, admin.getId(), body(
                "ekipmanId", ekipmanId, "baslik", "Sogutma arizasi", "aciklama", "Fan calismiyor",
                "oncelik", "ACIL", "bildiren", "Operator", "atananKullaniciId", teknisyen.getId()));
        long arizaId = id(ariza.get("id"));
        assertEquals("ACIK", ariza.get("durum"));
        assertEquals("ARIZALI", ekipman(ekipmanId, s1, bakimService).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> bakimService.arizaOlustur(s2, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Yabanci")));
        assertEquals(1L, ((Number) bakimService.ozet(s1).get("arizaliEkipman")).longValue());
        assertThrows(BusinessException.class, () -> bakimService.ekipmanSil(s1, ekipmanId));

        Map<String, Object> bagli = bakimService.arizaBakimEmri(s1, admin.getId(), arizaId);
        long arizaEmriId = id(bagli.get("emirId"));
        assertTrue(String.valueOf(bagli.get("emirNo")).matches("BKM-\\d{4}-\\d{6}"));
        assertThrows(BusinessException.class, () -> bakimService.arizaBakimEmri(s1, admin.getId(), arizaId));
        Map<String, Object> arizaDetay = bakimService.arizaDetay(s1, arizaId);
        Map<String, Object> bagliEmir = map(arizaDetay.get("bakimEmri"));
        assertEquals(arizaEmriId, id(bagliEmir.get("id")));
        assertEquals("ARIZA", map(bakimService.emirDetay(s1, arizaEmriId).get("emir")).get("tur"));
        assertEquals("Sogutma arizasi", map(bakimService.emirDetay(s1, arizaEmriId).get("emir")).get("baslik"));

        // Gecersiz ariza gecisi: ACIK -> TAMAMLANDI
        assertThrows(BusinessException.class, () -> bakimService.arizaDurum(s1, admin.getId(), arizaId,
                body("durum", "TAMAMLANDI")));
        Map<String, Object> bakimda = bakimService.arizaDurum(s1, admin.getId(), arizaId, body("durum", "BAKIMDA"));
        assertEquals("BAKIMDA", map(bakimda.get("ariza")).get("durum"));
        assertEquals("BAKIMDA", map(bakimda.get("ekipman")).get("durum"));
        Map<String, Object> cozuldu = bakimService.arizaDurum(s1, admin.getId(), arizaId,
                body("durum", "COZULDU", "cozum", "Fan degistirildi"));
        assertEquals("COZULDU", map(cozuldu.get("ariza")).get("durum"));
        assertNotNull(map(cozuldu.get("ariza")).get("cozumTarihi"));
        assertEquals("Fan degistirildi", map(cozuldu.get("ariza")).get("cozum"));
        assertEquals("AKTIF", map(cozuldu.get("ekipman")).get("durum"));
        assertThrows(BusinessException.class, () -> bakimService.arizaDurum(s1, admin.getId(), arizaId,
                body("durum", "BAKIMDA")));

        // Ayni ekipmanda ikinci acik ariza varken cozum ekipmani AKTIF yapmaz
        Map<String, Object> ariza2 = bakimService.arizaOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Ikinci ariza"));
        Map<String, Object> ariza3 = bakimService.arizaOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Ucuncu ariza"));
        Map<String, Object> a2Coz = bakimService.arizaDurum(s1, admin.getId(), id(ariza2.get("id")),
                body("durum", "COZULDU"));
        assertEquals("ARIZALI", map(a2Coz.get("ekipman")).get("durum"));
        Map<String, Object> a3Coz = bakimService.arizaDurum(s1, admin.getId(), id(ariza3.get("id")),
                body("durum", "COZULDU"));
        assertEquals("AKTIF", map(a3Coz.get("ekipman")).get("durum"));

        // ACIK -> IPTAL ariza akisi
        Map<String, Object> ariza4 = bakimService.arizaOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Iptal edilecek ariza"));
        Map<String, Object> a4Iptal = bakimService.arizaDurum(s1, admin.getId(), id(ariza4.get("id")),
                body("durum", "IPTAL"));
        assertEquals("IPTAL", map(a4Iptal.get("ariza")).get("durum"));
        assertEquals("AKTIF", map(a4Iptal.get("ekipman")).get("durum"));

        Page<Map<String, Object>> arizalar = bakimService.arizalar(s1, "COZULDU", "CNC", 0, 20);
        assertEquals(3, arizalar.getTotalElements());
        assertTrue(bakimService.arizalar(s2, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> bakimService.arizaDetay(s2, arizaId));

        // Ariza kaynakli acik bakim emrini iptal et, sonra ekipman HURDA yapilir
        assertThrows(BusinessException.class, () -> bakimService.ekipmanSil(s1, ekipmanId));
        bakimService.emirDurum(s1, admin.getId(), arizaEmriId, body("durum", "IPTAL"));
        Map<String, Object> hurda = bakimService.ekipmanSil(s1, ekipmanId);
        assertEquals("HURDA", hurda.get("durum"));
        assertThrows(BusinessException.class, () -> bakimService.emirOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Hurdaya emir")));
        assertThrows(BusinessException.class, () -> bakimService.arizaOlustur(s1, admin.getId(),
                body("ekipmanId", ekipmanId, "baslik", "Hurdaya ariza")));
        assertEquals(2, bakimService.kullanicilar(s1).size());
    }

    private Map<String, Object> ekipman(long ekipmanId, Long sirketId, BakimService servis) {
        return map(servis.ekipmanDetay(sirketId, ekipmanId).get("ekipman"));
    }

    // ---------------------------------------------------------------- plm

    @Test
    void plmRevizyonTalepDokumanVeTenantYasamDongusu() {
        Long s1 = 99521L;
        Long s2 = 99522L;
        Kullanici admin = kullanici(s1, "Plm Admin", "ADMIN");
        Kullanici sorumlu = kullanici(s1, "Plm Sorumlusu", "USER");
        Stok urun = stok(s1, "URN-001", "Ana Urun");
        Stok hammadde = stok(s1, "HM-001", "Celik Sac");
        Stok urunB = stok(s1, "URN-002", "Ikinci Urun");
        Stok urun2 = stok(s2, "URN-X", "Yabanci Urun");

        // Urun arama
        List<Map<String, Object>> urunler = plmService.urunler(s1, null);
        assertTrue(urunler.stream().anyMatch(u -> id(u.get("id")) == urun.getId()));
        assertTrue(urunler.stream().noneMatch(u -> id(u.get("id")) == urun2.getId()));
        assertEquals(1, plmService.urunler(s1, "URN-001").size());
        assertEquals("URN-001", plmService.urunler(s1, "URN-001").get(0).get("kod"));

        // Revizyon olusturma dogrulamalari
        assertThrows(BusinessException.class, () -> plmService.revizyonOlustur(s1, admin.getId(),
                body("urunId", urun.getId(), "revizyonKodu", "Z", "ad", "Bos BOM", "kalemler", List.of())));
        assertThrows(BusinessException.class, () -> plmService.revizyonOlustur(s1, admin.getId(),
                body("urunId", urun2.getId(), "revizyonKodu", "Z", "ad", "Yabanci urun",
                        "kalemler", List.of(body("miktar", 1)))));
        assertThrows(BusinessException.class, () -> plmService.revizyonOlustur(s1, admin.getId(),
                body("urunId", urun.getId(), "revizyonKodu", "Z", "ad", "Sifir miktar",
                        "kalemler", List.of(body("miktar", 0)))));

        List<Map<String, Object>> kalemler = new ArrayList<>();
        kalemler.add(body("hammaddeId", hammadde.getId(), "miktar", 2, "birim", "ADET"));
        kalemler.add(body("aciklama", "Vida", "miktar", 4, "fireOrani", 5));
        Map<String, Object> revSonuc = plmService.revizyonOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "revizyonKodu", "A", "ad", "Revizyon A",
                "aciklama", "Ilk revizyon", "kalemler", kalemler));
        Map<String, Object> rev = map(revSonuc.get("revizyon"));
        long revId = id(rev.get("id"));
        assertEquals("TASLAK", rev.get("durum"));
        assertEquals("Ana Urun", rev.get("urunAd"));
        List<Map<String, Object>> revKalemler = liste(revSonuc, "kalemler");
        assertEquals(2, revKalemler.size());
        assertEquals("Celik Sac", revKalemler.get(0).get("hammaddeAd"));
        assertEquals(0, ((Number) revKalemler.get(0).get("sira")).intValue());
        assertEquals(new BigDecimal("5.00"), dec(revKalemler.get(1).get("fireOrani")));

        assertThrows(BusinessException.class, () -> plmService.revizyonOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "revizyonKodu", "A", "ad", "Tekrar",
                "kalemler", List.of(body("miktar", 1)))));

        // Guncelleme (TASLAK): kalemler yeniden yazilir
        Map<String, Object> revGuncel = plmService.revizyonGuncelle(s1, admin.getId(), revId, body(
                "urunId", urun.getId(), "revizyonKodu", "A", "ad", "Revizyon A guncel",
                "kalemler", List.of(body("hammaddeId", hammadde.getId(), "miktar", 3))));
        assertEquals("Revizyon A guncel", map(revGuncel.get("revizyon")).get("ad"));
        assertEquals(1, liste(revGuncel, "kalemler").size());
        assertEquals(new BigDecimal("3.00"), dec(liste(revGuncel, "kalemler").get(0).get("miktar")));

        // TASLAK -> ONAYDA -> AKTIF
        assertEquals("ONAYDA", map(plmService.revizyonDurum(s1, admin.getId(), revId, body("durum", "ONAYDA"))
                .get("revizyon")).get("durum"));
        Map<String, Object> aktifRev = plmService.revizyonDurum(s1, admin.getId(), revId, body("durum", "AKTIF"));
        assertEquals("AKTIF", map(aktifRev.get("revizyon")).get("durum"));
        assertEquals(LocalDate.now(), map(aktifRev.get("revizyon")).get("gecerlilikTarihi"));
        assertThrows(BusinessException.class, () -> plmService.revizyonGuncelle(s1, admin.getId(), revId, body(
                "urunId", urun.getId(), "revizyonKodu", "A", "ad", "Aktif duzenleme",
                "kalemler", List.of(body("miktar", 1)))));

        // Ikinci revizyon AKTIF olunca ilk AKTIF ARSIV olur
        Map<String, Object> rev2Sonuc = plmService.revizyonOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "revizyonKodu", "B", "ad", "Revizyon B",
                "kalemler", List.of(body("hammaddeId", hammadde.getId(), "miktar", 1))));
        long rev2Id = id(map(rev2Sonuc.get("revizyon")).get("id"));
        plmService.revizyonDurum(s1, admin.getId(), rev2Id, body("durum", "ONAYDA"));
        assertEquals("AKTIF", map(plmService.revizyonDurum(s1, admin.getId(), rev2Id, body("durum", "AKTIF"))
                .get("revizyon")).get("durum"));
        assertEquals("ARSIV", map(plmService.revizyonDetay(s1, revId).get("revizyon")).get("durum"));
        assertThrows(BusinessException.class, () -> plmService.revizyonDurum(s1, admin.getId(), rev2Id,
                body("durum", "ONAYDA")));
        assertThrows(BusinessException.class, () -> plmService.revizyonDurum(s1, admin.getId(), revId,
                body("durum", "AKTIF")));

        // Ucuncu revizyon (TASLAK) degisiklik talebiyle AKTIF yapilacak
        Map<String, Object> rev3Sonuc = plmService.revizyonOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "revizyonKodu", "C", "ad", "Revizyon C",
                "kalemler", List.of(body("hammaddeId", hammadde.getId(), "miktar", 5))));
        long rev3Id = id(map(rev3Sonuc.get("revizyon")).get("id"));
        // Farkli urune ait revizyon (uyumsuzluk testleri icin)
        Map<String, Object> digerUrunRevSonuc = plmService.revizyonOlustur(s1, admin.getId(), body(
                "urunId", urunB.getId(), "revizyonKodu", "X", "ad", "Ikinci urun revizyonu",
                "kalemler", List.of(body("miktar", 1))));
        long digerUrunRevId = id(map(digerUrunRevSonuc.get("revizyon")).get("id"));

        // Degisiklik talebi
        Map<String, Object> talep = plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Malzeme degisikligi", "aciklama", "Sac kalinligi", "kaynak", "KALITE",
                "urunId", urun.getId(), "mevcutRevizyonId", rev2Id, "hedefRevizyonId", rev3Id,
                "gerekce", "Maliyet", "etkiAnalizi", "Stok etkisi", "oncelik", "YUKSEK",
                "sorumluKullaniciId", sorumlu.getId(), "hedefTarih", LocalDate.now().plusDays(14).toString()));
        long talepId = id(talep.get("id"));
        assertTrue(String.valueOf(talep.get("talepNo")).matches("ECR-\\d{4}-\\d{6}"));
        assertEquals("ACIK", talep.get("durum"));
        assertEquals("Ana Urun", talep.get("urunAd"));
        assertEquals("B", talep.get("mevcutRevizyonKodu"));
        assertEquals("C", talep.get("hedefRevizyonKodu"));
        assertEquals("Plm Sorumlusu", talep.get("sorumluAd"));
        assertEquals("Plm Admin", talep.get("olusturanAd"));

        assertThrows(BusinessException.class, () -> plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Gecersiz kaynak", "urunId", urun.getId(), "hedefRevizyonId", rev3Id,
                "kaynak", "YANLIS")));
        // Baska urune ait revizyon urunle uyumsuzdur
        assertThrows(BusinessException.class, () -> plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Uyumsuz revizyon", "urunId", urun.getId(), "hedefRevizyonId", digerUrunRevId)));
        assertThrows(BusinessException.class, () -> plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Yabanci urun", "urunId", urun2.getId(), "hedefRevizyonId", rev3Id)));

        // Guncelleme + durum akisi ACIK -> INCELEME -> ONAYDA -> ONAYLANDI -> UYGULANDI
        Map<String, Object> talepGuncel = plmService.talepGuncelle(s1, admin.getId(), talepId, body(
                "baslik", "Malzeme degisikligi v2", "kaynak", "MUHENDISLIK", "urunId", urun.getId(),
                "mevcutRevizyonId", rev2Id, "hedefRevizyonId", rev3Id, "etkiAnalizi", "Guncel etki",
                "oncelik", "NORMAL", "sorumluKullaniciId", sorumlu.getId()));
        assertEquals("Malzeme degisikligi v2", talepGuncel.get("baslik"));
        assertEquals("MUHENDISLIK", talepGuncel.get("kaynak"));
        assertThrows(BusinessException.class, () -> plmService.talepDurum(s1, admin.getId(), talepId,
                body("durum", "ONAYLANDI")));
        assertEquals("INCELEME", plmService.talepDurum(s1, admin.getId(), talepId, body("durum", "INCELEME"))
                .get("durum"));
        assertEquals("ONAYDA", plmService.talepDurum(s1, admin.getId(), talepId, body("durum", "ONAYDA"))
                .get("durum"));
        Map<String, Object> onaylandi = plmService.talepDurum(s1, admin.getId(), talepId,
                body("durum", "ONAYLANDI", "onayNotu", "Onaylandi"));
        assertEquals("ONAYLANDI", onaylandi.get("durum"));
        assertEquals(admin.getId(), id(onaylandi.get("onaylayanKullaniciId")));
        assertEquals("Plm Admin", onaylandi.get("onaylayanAd"));
        assertNotNull(onaylandi.get("onayTarihi"));
        // onayNotu etkiAnalizi'ne eklenmez
        assertEquals("Guncel etki", onaylandi.get("etkiAnalizi"));
        assertThrows(BusinessException.class, () -> plmService.talepGuncelle(s1, admin.getId(), talepId,
                body("baslik", "Donmus talep", "urunId", urun.getId())));
        Map<String, Object> uygulandi = plmService.talepDurum(s1, admin.getId(), talepId, body("durum", "UYGULANDI"));
        assertEquals("UYGULANDI", uygulandi.get("durum"));
        // Hedef revizyon AKTIF, diger AKTIF (rev2) ARSIV
        Map<String, Object> rev3Aktif = plmService.revizyonDetay(s1, rev3Id);
        assertEquals("AKTIF", map(rev3Aktif.get("revizyon")).get("durum"));
        assertEquals(LocalDate.now(), map(rev3Aktif.get("revizyon")).get("gecerlilikTarihi"));
        assertEquals("ARSIV", map(plmService.revizyonDetay(s1, rev2Id).get("revizyon")).get("durum"));
        assertThrows(BusinessException.class, () -> plmService.talepDurum(s1, admin.getId(), talepId,
                body("durum", "IPTAL")));

        // Hedef revizyonu olmayan talep UYGULANDI olamaz
        Map<String, Object> talep2 = plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Hedefsiz talep", "urunId", urun.getId()));
        long talep2Id = id(talep2.get("id"));
        for (String d : List.of("INCELEME", "ONAYDA", "ONAYLANDI")) {
            plmService.talepDurum(s1, admin.getId(), talep2Id, body("durum", d));
        }
        assertThrows(BusinessException.class, () -> plmService.talepDurum(s1, admin.getId(), talep2Id,
                body("durum", "UYGULANDI")));

        // REDDEDILDI akisi
        Map<String, Object> talep3 = plmService.talepOlustur(s1, admin.getId(), body(
                "baslik", "Reddedilecek talep", "urunId", urun.getId()));
        long talep3Id = id(talep3.get("id"));
        plmService.talepDurum(s1, admin.getId(), talep3Id, body("durum", "INCELEME"));
        plmService.talepDurum(s1, admin.getId(), talep3Id, body("durum", "ONAYDA"));
        assertEquals("REDDEDILDI", plmService.talepDurum(s1, admin.getId(), talep3Id, body("durum", "REDDEDILDI"))
                .get("durum"));
        assertThrows(BusinessException.class, () -> plmService.talepDurum(s1, admin.getId(), talep3Id,
                body("durum", "UYGULANDI")));

        // Talep listeleme + tenant
        Page<Map<String, Object>> talepler = plmService.talepler(s1, "UYGULANDI", "Malzeme", 0, 20);
        assertEquals(1, talepler.getTotalElements());
        assertEquals("Ana Urun", talepler.getContent().get(0).get("urunAd"));
        assertTrue(plmService.talepler(s2, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> plmService.talepDetay(s2, talepId));
        assertThrows(ResourceNotFoundException.class, () -> plmService.revizyonDetay(s2, revId));

        // Teknik dokumanlar
        assertThrows(BusinessException.class, () -> plmService.dokumanOlustur(s1, admin.getId(), body(
                "urunId", urun2.getId(), "kod", "TD-001", "ad", "Yabanci")));
        Map<String, Object> dokuman = plmService.dokumanOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "kod", "TD-001", "ad", "Teknik Resim",
                "tip", "TEKNIK_RESIM", "revizyonId", rev3Id, "belgeId", 55, "aciklama", "Ilk surum"));
        long dokumanId = id(dokuman.get("id"));
        assertEquals(1, ((Number) dokuman.get("versiyon")).intValue());
        assertEquals("TASLAK", dokuman.get("durum"));
        assertEquals("Ana Urun", dokuman.get("urunAd"));
        assertThrows(BusinessException.class, () -> plmService.dokumanOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "kod", "TD-001", "ad", "Tekrar")));
        assertThrows(BusinessException.class, () -> plmService.dokumanOlustur(s1, admin.getId(), body(
                "urunId", urun.getId(), "kod", "TD-002", "ad", "Yanlis revizyon", "revizyonId", digerUrunRevId)));

        Map<String, Object> dokumanGuncel = plmService.dokumanGuncelle(s1, admin.getId(), dokumanId, body(
                "ad", "Teknik Resim v1.1", "tip", "SEME", "aciklama", "Guncellendi", "belgeId", 56));
        assertEquals("Teknik Resim v1.1", dokumanGuncel.get("ad"));
        assertEquals("SEME", dokumanGuncel.get("tip"));
        assertEquals(1, ((Number) dokumanGuncel.get("versiyon")).intValue());
        assertEquals("TD-001", dokumanGuncel.get("kod"));

        // TASLAK -> YAYINDA, yeni versiyonlar
        assertEquals("YAYINDA", plmService.dokumanDurum(s1, admin.getId(), dokumanId, body("durum", "YAYINDA"))
                .get("durum"));
        Map<String, Object> v2 = plmService.dokumanYeniVersiyon(s1, admin.getId(), dokumanId,
                body("aciklama", "Ikinci surum"));
        long v2Id = id(v2.get("id"));
        assertEquals(2, ((Number) v2.get("versiyon")).intValue());
        assertEquals("TASLAK", v2.get("durum"));
        assertEquals(dokumanId, id(v2.get("oncekiDokumanId")));
        assertEquals("Teknik Resim v1.1", v2.get("ad"));
        assertEquals("SEME", v2.get("tip"));
        assertEquals("Ikinci surum", v2.get("aciklama"));
        assertEquals(dokumanId, id(v2.get("oncekiDokumanId")));

        Map<String, Object> v3 = plmService.dokumanYeniVersiyon(s1, admin.getId(), v2Id,
                body("ad", "Teknik Resim v3", "tip", "KULLANMA_KILAVUZU"));
        long v3Id = id(v3.get("id"));
        assertEquals(3, ((Number) v3.get("versiyon")).intValue());
        assertEquals("Teknik Resim v3", v3.get("ad"));
        assertEquals("KULLANMA_KILAVUZU", v3.get("tip"));

        // v3 YAYINDA olunca onceki YAYINDA (v1) ARSIV olur
        assertEquals("YAYINDA", plmService.dokumanDurum(s1, admin.getId(), v3Id, body("durum", "YAYINDA"))
                .get("durum"));
        assertEquals("ARSIV", plmService.dokumanDetay(s1, dokumanId).get("durum"));
        assertThrows(BusinessException.class, () -> plmService.dokumanDurum(s1, admin.getId(), dokumanId,
                body("durum", "YAYINDA")));

        List<Map<String, Object>> gecmis = plmService.dokumanGecmis(s1, dokumanId);
        assertEquals(3, gecmis.size());
        assertEquals(3, ((Number) gecmis.get(0).get("versiyon")).intValue());
        assertEquals(1, ((Number) gecmis.get(2).get("versiyon")).intValue());

        // Silme: sadece TASLAK
        assertThrows(BusinessException.class, () -> plmService.dokumanSil(s1, dokumanId));
        assertEquals("SILINDI", plmService.dokumanSil(s1, v2Id).get("durum"));
        assertEquals(2, plmService.dokumanGecmis(s1, dokumanId).size());

        // Dokuman listeleme + tenant
        Page<Map<String, Object>> dokumanlar = plmService.dokumanlar(s1, urun.getId(), "KULLANMA_KILAVUZU",
                "YAYINDA", "TD-001", 0, 20);
        assertEquals(1, dokumanlar.getTotalElements());
        assertEquals("Ana Urun", dokumanlar.getContent().get(0).get("urunAd"));
        assertTrue(plmService.dokumanlar(s2, null, null, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> plmService.dokumanDetay(s2, v3Id));

        // Ozet
        Map<String, Object> ozet = plmService.ozet(s1);
        assertEquals(4L, ((Number) ozet.get("revizyonSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("aktifRevizyon")).longValue());
        assertEquals(0L, ((Number) ozet.get("talepAcik")).longValue());
        assertEquals(0L, ((Number) ozet.get("talepOnayda")).longValue());
        assertEquals(3L, ((Number) ozet.get("talepToplam")).longValue());
        assertEquals(2L, ((Number) ozet.get("dokumanSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("yayindaDokuman")).longValue());
        assertEquals(2, plmService.kullanicilar(s1).size());
    }
}
