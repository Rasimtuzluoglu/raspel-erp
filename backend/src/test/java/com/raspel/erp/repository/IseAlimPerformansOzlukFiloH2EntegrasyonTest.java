package com.raspel.erp.repository;

import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.filo.FiloService;
import com.raspel.erp.service.isealim.IseAlimService;
import com.raspel.erp.service.ozluk.OzlukService;
import com.raspel.erp.service.performans.PerformansService;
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
import java.time.YearMonth;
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
class IseAlimPerformansOzlukFiloH2EntegrasyonTest {

    @Autowired private IseAlimService iseAlimService;
    @Autowired private PerformansService performansService;
    @Autowired private OzlukService ozlukService;
    @Autowired private FiloService filoService;
    @Autowired private PersonelRepository personelRepo;
    @Autowired private KullaniciRepository kullaniciRepo;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger sayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        sayac.set(0);
        int yil = Year.now().getValue();
        when(seriNoServisi.ilanNoUret(anyLong())).thenAnswer(inv ->
                "ILN-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.performansDonemNoUret(anyLong())).thenAnswer(inv ->
                "PRF-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.ozlukDosyaNoUret(anyLong())).thenAnswer(inv ->
                "OZL-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    private Personel personel(Long sirketId, String ad, String soyad, boolean aktif) {
        return personelRepo.save(Personel.builder()
                .sirketId(sirketId).ad(ad).soyad(soyad)
                .iseGirisTarihi(LocalDate.of(2024, 1, 15))
                .departman("Uretim").pozisyon("Uzman").rol("USER")
                .aktif(aktif).build());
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

    // ================================================================ ATS

    @Test
    void iseAlimIlanBasvuruMulakatTeklifIseAlYasamDongusu() {
        Long s1 = 99601L;
        Long s2 = 99602L;
        Kullanici admin = kullanici(s1, "Ise Alim Admin", "ADMIN");
        Kullanici mulakatci = kullanici(s1, "Mulakatci Kisi", "USER");

        // Ilan dogrulamalari
        assertThrows(BusinessException.class, () -> iseAlimService.ilanOlustur(s1, admin.getId(),
                body("baslik", " ")));
        assertThrows(BusinessException.class, () -> iseAlimService.ilanOlustur(s1, admin.getId(),
                body("baslik", "Ters maas", "maasAlt", 50000, "maasUst", 40000)));
        assertThrows(BusinessException.class, () -> iseAlimService.ilanOlustur(s1, admin.getId(),
                body("baslik", "Bad", "calismaSekli", "UZAKTAN")));
        assertThrows(BusinessException.class, () -> iseAlimService.ilanOlustur(s1, admin.getId(),
                body("baslik", "Bad", "deneyimSeviyesi", "STAJYER")));

        Map<String, Object> ilanSonuc = iseAlimService.ilanOlustur(s1, admin.getId(), body(
                "baslik", "KÄ±demli Java Gelistirici",
                "departman", "Yazilim",
                "pozisyon", "Kidemli Gelistirici",
                "aciklama", "Backend gelistirme",
                "konum", "Istanbul",
                "calismaSekli", "TAM_ZAMANLI",
                "deneyimSeviyesi", "UZMAN",
                "maasAlt", 80000,
                "maasUst", 120000,
                "acilisTarihi", "2026-01-01",
                "kapanisTarihi", "2026-02-28"));
        Map<String, Object> ilan = map(ilanSonuc.get("ilan"));
        long ilanId = id(ilan.get("id"));
        String ilanNo = String.valueOf(ilan.get("ilanNo"));
        assertTrue(ilanNo.matches("ILN-\\d{4}-\\d{6}"), ilanNo);
        assertEquals("TASLAK", ilan.get("durum"));
        assertEquals("TAM_ZAMANLI", ilan.get("calismaSekli"));
        assertEquals("UZMAN", ilan.get("deneyimSeviyesi"));
        assertEquals(80000, dec(ilan.get("maasAlt")).intValue());
        assertTrue(liste(ilanSonuc, "basvurular").isEmpty());
        Map<String, Object> istatistik = map(ilanSonuc.get("istatistik"));
        assertEquals(0, ((Number) istatistik.get("basvuru")).intValue());

        // Durum gecisleri
        assertThrows(BusinessException.class, () -> iseAlimService.ilanDurum(s1, admin.getId(), ilanId,
                body("durum", "KAPALI")));
        iseAlimService.ilanDurum(s1, admin.getId(), ilanId, body("durum", "YAYINDA"));
        assertThrows(BusinessException.class, () -> iseAlimService.ilanDurum(s1, admin.getId(), ilanId,
                body("durum", "TASLAK")));
        iseAlimService.ilanDurum(s1, admin.getId(), ilanId, body("durum", "KAPALI"));
        iseAlimService.ilanDurum(s1, admin.getId(), ilanId, body("durum", "YAYINDA"));

        // Guncelleme durumu degistirmez
        Map<String, Object> guncel = iseAlimService.ilanGuncelle(s1, admin.getId(), ilanId,
                body("baslik", "Kidemli Java Gelistirici v2", "departman", "Yazilim",
                        "pozisyon", "Kidemli Gelistirici", "konum", "Ankara"));
        assertEquals("Kidemli Java Gelistirici v2", map(guncel.get("ilan")).get("baslik"));
        assertEquals("YAYINDA", map(guncel.get("ilan")).get("durum"));

        // Ilan listeleme + arama
        Page<Map<String, Object>> ilanlar = iseAlimService.ilanlar(s1, "YAYINDA", "java", 0, 20);
        assertEquals(1, ilanlar.getTotalElements());
        assertEquals(0, ((Number) ilanlar.getContent().get(0).get("basvuruSayisi")).intValue());
        assertTrue(iseAlimService.ilanlar(s2, null, null, 0, 20).getContent().isEmpty());

        // Basvuru dogrulamalari
        assertThrows(BusinessException.class, () -> iseAlimService.basvuruOlustur(s1, admin.getId(),
                body("adayAd", "Ali")));
        assertThrows(ResourceNotFoundException.class, () -> iseAlimService.basvuruOlustur(s2, admin.getId(),
                body("ilanId", ilanId, "adayAd", "Ali", "adaySoyad", "Veli", "email", "a@b.com")));
        assertThrows(BusinessException.class, () -> iseAlimService.basvuruOlustur(s1, admin.getId(),
                body("ilanId", ilanId, "adayAd", "Ali", "adaySoyad", "Veli", "email", " ")));

        Map<String, Object> b1Sonuc = iseAlimService.basvuruOlustur(s1, admin.getId(), body(
                "ilanId", ilanId,
                "adayAd", "Ali",
                "adaySoyad", "Veli",
                "email", "ali.veli@example.com",
                "telefon", "05550001122",
                "tcKimlik", "11111111111",
                "dogumTarihi", "1990-05-10",
                "ozgecmis", "10 yil deneyim",
                "kaynak", "linkedin",
                "notlar", "Ilk basvuru"));
        Map<String, Object> b1 = map(b1Sonuc.get("basvuru"));
        long basvuruId = id(b1.get("id"));
        assertEquals("YENI", b1.get("durum"));
        assertEquals("Kidemli Java Gelistirici v2", b1.get("ilanBaslik"));
        assertEquals("Ali Veli", b1.get("adSoyad"));
        assertEquals("LINKEDIN", b1.get("kaynak"));
        assertTrue(liste(b1Sonuc, "mulakatlar").isEmpty());
        assertNull(b1Sonuc.get("teklif"));

        // Basvuru listeleme: ad-soyad birlesik arama
        Page<Map<String, Object>> basvurular = iseAlimService.basvurular(s1, ilanId, "YENI", "ali veli", 0, 20);
        assertEquals(1, basvurular.getTotalElements());
        Map<String, Object> satir = basvurular.getContent().get(0);
        assertEquals("Ali Veli", satir.get("adSoyad"));
        assertEquals("Kidemli Java Gelistirici v2", satir.get("ilanBaslik"));
        assertEquals(0, ((Number) satir.get("mulakatSayisi")).intValue());
        assertEquals(Boolean.FALSE, satir.get("teklifVar"));

        // Basvuru guncelleme (durum degismez)
        Map<String, Object> b1Guncel = iseAlimService.basvuruGuncelle(s1, admin.getId(), basvuruId, body(
                "adayAd", "Ali", "adaySoyad", "Veli", "email", "ali.veli@example.com",
                "telefon", "05550001123", "puan", 80, "notlar", "Guncel not"));
        assertEquals(80, ((Number) map(b1Guncel.get("basvuru")).get("puan")).intValue());
        assertEquals("YENI", map(b1Guncel.get("basvuru")).get("durum"));

        // Mulakat
        assertThrows(BusinessException.class, () -> iseAlimService.mulakatEkle(s1, admin.getId(), basvuruId,
                body("tur", "VIDEO", "planlananTarih", "2026-01-10T10:00:00")));
        Map<String, Object> m1Sonuc = iseAlimService.mulakatEkle(s1, admin.getId(), basvuruId, body(
                "tur", "TEKNIK",
                "planlananTarih", "2026-01-10T10:00:00",
                "sureDk", 45,
                "konum", "Online",
                "mulakatciKullaniciId", mulakatci.getId(),
                "notlar", "Teknik mulakat"));
        List<Map<String, Object>> mulakatlar = liste(m1Sonuc, "mulakatlar");
        assertEquals(1, mulakatlar.size());
        Map<String, Object> m1 = mulakatlar.get(0);
        long mulakatId = id(m1.get("id"));
        assertEquals("TEKNIK", m1.get("tur"));
        assertEquals("PLANLANDI", m1.get("durum"));
        assertEquals("Mulakatci Kisi", m1.get("mulakatciAd"));
        assertEquals(45, ((Number) m1.get("sureDk")).intValue());

        assertThrows(BusinessException.class, () -> iseAlimService.mulakatGuncelle(s1, admin.getId(), mulakatId,
                body("puan", 6)));
        Map<String, Object> m1Guncel = iseAlimService.mulakatGuncelle(s1, admin.getId(), mulakatId, body(
                "durum", "TAMAMLANDI", "degerlendirme", "Iyi", "puan", 4));
        assertEquals("TAMAMLANDI", liste(m1Guncel, "mulakatlar").get(0).get("durum"));
        assertEquals(4, ((Number) liste(m1Guncel, "mulakatlar").get(0).get("puan")).intValue());

        // Basvuru durum yasam dongusu
        assertThrows(BusinessException.class, () -> iseAlimService.basvuruDurum(s1, admin.getId(), basvuruId,
                body("durum", "ISE_ALINDI")));
        iseAlimService.basvuruDurum(s1, admin.getId(), basvuruId, body("durum", "ELEME"));
        iseAlimService.basvuruDurum(s1, admin.getId(), basvuruId, body("durum", "MULAKAT"));
        iseAlimService.basvuruDurum(s1, admin.getId(), basvuruId, body("durum", "TEKLIF"));
        assertThrows(BusinessException.class, () -> iseAlimService.basvuruDurum(s1, admin.getId(), basvuruId,
                body("durum", "YENI")));

        // Teklif
        Map<String, Object> t1Sonuc = iseAlimService.teklifOlustur(s1, admin.getId(), basvuruId, body(
                "maas", 95000, "paraBirimi", "TRY", "baslangicTarihi", "2026-03-01",
                "sonGecerlilik", "2026-02-15", "notlar", "Teklif notu"));
        Map<String, Object> t1 = map(t1Sonuc.get("teklif"));
        long teklifId = id(t1.get("id"));
        assertEquals("Kidemli Gelistirici", t1.get("pozisyon"));
        assertEquals("HAZIRLANDI", t1.get("durum"));
        assertEquals(95000, dec(t1.get("maas")).intValue());
        assertThrows(BusinessException.class, () -> iseAlimService.teklifOlustur(s1, admin.getId(), basvuruId,
                body("maas", 1)));
        assertThrows(BusinessException.class, () -> iseAlimService.teklifOlustur(s1, admin.getId(), basvuruId,
                body("maas", -5)));
        assertThrows(BusinessException.class, () -> iseAlimService.teklifDurum(s1, admin.getId(), teklifId,
                body("durum", "KABUL_EDILDI")));
        iseAlimService.teklifDurum(s1, admin.getId(), teklifId, body("durum", "GONDERILDI"));
        Map<String, Object> t1Guncel = iseAlimService.teklifGuncelle(s1, admin.getId(), teklifId,
                body("pozisyon", "Kidemli Gelistirici", "maas", 100000, "paraBirimi", "TRY"));
        assertEquals(100000, dec(map(t1Guncel.get("teklif")).get("maas")).intValue());
        iseAlimService.teklifDurum(s1, admin.getId(), teklifId, body("durum", "KABUL_EDILDI"));
        assertThrows(BusinessException.class, () -> iseAlimService.teklifGuncelle(s1, admin.getId(), teklifId,
                body("maas", 1)));

        // Ise al: personel olusur, basvuru ISE_ALINDI, teklif zaten KABUL_EDILDI
        Map<String, Object> iseAlSonuc = iseAlimService.iseAl(s1, admin.getId(), basvuruId, body(
                "iseGirisTarihi", "2026-03-02", "telefon", "05559998877", "adres", "Istanbul"));
        long personelId = id(iseAlSonuc.get("personelId"));
        assertEquals(basvuruId, id(iseAlSonuc.get("basvuruId")));
        assertEquals("Ali Veli", iseAlSonuc.get("personelAd"));
        assertEquals("ISE_ALINDI", iseAlSonuc.get("durum"));
        Personel personel = personelRepo.findById(personelId).orElseThrow();
        assertEquals("Ali", personel.getAd());
        assertEquals("Veli", personel.getSoyad());
        assertEquals("11111111111", personel.getTcKimlik());
        assertEquals(LocalDate.of(1990, 5, 10), personel.getDogumTarihi());
        assertEquals(LocalDate.of(2026, 3, 2), personel.getIseGirisTarihi());
        assertEquals("Yazilim", personel.getDepartman());
        assertEquals("Kidemli Gelistirici", personel.getPozisyon());
        assertEquals("USER", personel.getRol());
        assertEquals(0, dec(personel.getMaas()).compareTo(new BigDecimal("100000")));
        assertEquals("05559998877", personel.getTelefon());
        assertEquals("ali.veli@example.com", personel.getEmail());
        assertEquals("Istanbul", personel.getAdres());
        assertEquals(Boolean.TRUE, personel.getAktif());
        assertEquals(s1, personel.getSirketId());
        Map<String, Object> b1Detay = iseAlimService.basvuruDetay(s1, basvuruId);
        assertEquals("ISE_ALINDI", map(b1Detay.get("basvuru")).get("durum"));
        assertEquals("KABUL_EDILDI", map(b1Detay.get("teklif")).get("durum"));
        assertThrows(BusinessException.class, () -> iseAlimService.iseAl(s1, admin.getId(), basvuruId,
                body()));

        // Ayni TC ile ikinci basvuru ise alinamaz
        Map<String, Object> b2Sonuc = iseAlimService.basvuruOlustur(s1, admin.getId(), body(
                "ilanId", ilanId, "adayAd", "Veli", "adaySoyad", "Ali",
                "email", "veli.ali@example.com", "tcKimlik", "11111111111"));
        long basvuru2Id = id(map(b2Sonuc.get("basvuru")).get("id"));
        assertThrows(BusinessException.class, () -> iseAlimService.iseAl(s1, admin.getId(), basvuru2Id,
                body()));
        // Reddedilen basvuru ise alinamaz
        iseAlimService.basvuruDurum(s1, admin.getId(), basvuru2Id, body("durum", "REDDEDILDI"));
        assertThrows(BusinessException.class, () -> iseAlimService.iseAl(s1, admin.getId(), basvuru2Id,
                body()));

        // Ilan detay/istatistik
        Map<String, Object> ilanDetay = iseAlimService.ilanDetay(s1, ilanId);
        assertEquals(2, liste(ilanDetay, "basvurular").size());
        Map<String, Object> ist = map(ilanDetay.get("istatistik"));
        assertEquals(2, ((Number) ist.get("basvuru")).intValue());
        assertEquals(1, ((Number) ist.get("mulakat")).intValue());
        assertEquals(1, ((Number) ist.get("teklif")).intValue());
        assertEquals(1, ((Number) ist.get("iseAlinan")).intValue());

        // Ozet: 2 basvuru, 1 ise alinan -> 50.00
        Map<String, Object> ozet = iseAlimService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("ilanSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("acikIlan")).longValue());
        assertEquals(2L, ((Number) ozet.get("basvuruSayisi")).longValue());
        assertEquals(0L, ((Number) ozet.get("yeniBasvuru")).longValue());
        assertEquals(1L, ((Number) ozet.get("mulakatSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("teklifSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("iseAlinan")).longValue());
        assertEquals(new BigDecimal("50.00"), new BigDecimal(String.valueOf(ozet.get("donusumOrani"))));
        assertNull(iseAlimService.ozet(s2).get("donusumOrani"));

        // Mulakat sil
        Map<String, Object> mSilSonuc = iseAlimService.mulakatSil(s1, mulakatId);
        assertTrue(liste(mSilSonuc, "mulakatlar").isEmpty());

        // Basvuru sil (bagli mulakat/teklif de silinir)
        Map<String, Object> bSil = iseAlimService.basvuruSil(s1, basvuruId);
        assertEquals("SILINDI", bSil.get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> iseAlimService.basvuruDetay(s1, basvuruId));

        // Ilan sil: basvuru varsa engel, yoksa silinir
        assertThrows(BusinessException.class, () -> iseAlimService.ilanSil(s1, ilanId));
        iseAlimService.basvuruSil(s1, basvuru2Id);
        Map<String, Object> ilanSil = iseAlimService.ilanSil(s1, ilanId);
        assertEquals("SILINDI", ilanSil.get("durum"));
        assertTrue(iseAlimService.ilanlar(s1, null, null, 0, 20).getContent().isEmpty());
        assertTrue(iseAlimService.ozet(s1).get("donusumOrani") == null);

        // Kullanicilar secim listesi
        List<Map<String, Object>> kullanicilar = iseAlimService.kullanicilar(s1);
        assertEquals(2, kullanicilar.size());
    }

    // ================================================================ PERFORMANS

    @Test
    void performansSablonDonemDegerlendirmeVeHedefYasamDongusu() {
        Long s1 = 99611L;
        Long s2 = 99612L;
        Kullanici admin = kullanici(s1, "Performans Admin", "ADMIN");
        Personel p1 = personel(s1, "Ayse", "Yilmaz", true);
        Personel pasif = personel(s1, "Pasif", "Kisi", false);
        Personel yabanci = personel(s2, "Baska", "Sirket", true);

        // Sablon dogrulamalari
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", "Bos", "kriterler", List.of())));
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", "Eksik agirlik", "kriterler", List.of(
                        body("ad", "K1", "agirlik", 60), body("ad", "K2", "agirlik", 30)))));
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", "Gecersiz agirlik", "kriterler", List.of(
                        body("ad", "K1", "agirlik", 101), body("ad", "K2", "agirlik", -1)))));
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", "Gecersiz tip", "donemTipi", "HAFTALIK", "kriterler", List.of(
                        body("ad", "K1", "agirlik", 100)))));
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", " ", "kriterler", List.of(body("ad", "K1", "agirlik", 100)))));

        Map<String, Object> sablonSonuc = performansService.sablonOlustur(s1, admin.getId(), body(
                "ad", "Genel Performans 2026",
                "aciklama", "Yillik sablon",
                "donemTipi", "YILLIK",
                "kriterler", List.of(
                        body("ad", "Hedef Gerceklestirme", "aciklama", "Hedefler", "agirlik", 60,
                                "hedefAciklama", "Hedeflerin tamamlanmasi"),
                        body("ad", "Yetkinlik", "agirlik", 40))));
        Map<String, Object> sablon = map(sablonSonuc.get("sablon"));
        long sablonId = id(sablon.get("id"));
        assertEquals("AKTIF", sablon.get("durum"));
        assertEquals("YILLIK", sablon.get("donemTipi"));
        List<Map<String, Object>> kriterler = liste(sablonSonuc, "kriterler");
        assertEquals(2, kriterler.size());
        assertEquals(0, ((Number) kriterler.get(0).get("sira")).intValue());
        assertEquals(1, ((Number) kriterler.get(1).get("sira")).intValue());
        long kriter1Id = id(kriterler.get(0).get("id"));
        long kriter2Id = id(kriterler.get(1).get("id"));
        assertThrows(BusinessException.class, () -> performansService.sablonOlustur(s1, admin.getId(),
                body("ad", "Genel Performans 2026", "kriterler", List.of(
                        body("ad", "K1", "agirlik", 100)))));

        // Sablon guncelle: mevcut id korunur, yeni eklenir, olmayan silinir
        Map<String, Object> sablonGuncel = performansService.sablonGuncelle(s1, admin.getId(), sablonId, body(
                "ad", "Genel Performans 2026",
                "donemTipi", "YILLIK",
                "kriterler", List.of(
                        body("id", kriter1Id, "ad", "Hedef Gerceklestirme v2", "agirlik", 50),
                        body("ad", "Yeni Kriter", "agirlik", 50))));
        List<Map<String, Object>> yeniKriterler = liste(sablonGuncel, "kriterler");
        assertEquals(2, yeniKriterler.size());
        assertEquals(kriter1Id, id(yeniKriterler.get(0).get("id")));
        assertEquals("Hedef Gerceklestirme v2", yeniKriterler.get(0).get("ad"));
        long kriter3Id = id(yeniKriterler.get(1).get("id"));
        assertNotEquals(kriter2Id, kriter3Id);

        Page<Map<String, Object>> sablonlar = performansService.sablonlar(s1, "AKTIF", "performans", 0, 20);
        assertEquals(1, sablonlar.getTotalElements());
        assertEquals(2, ((Number) sablonlar.getContent().get(0).get("kriterSayisi")).intValue());
        assertTrue(performansService.sablonlar(s2, null, null, 0, 20).getContent().isEmpty());

        // Donem
        assertThrows(BusinessException.class, () -> performansService.donemOlustur(s1, admin.getId(),
                body("ad", "Ters donem", "sablonId", sablonId,
                        "baslangicTarihi", "2026-12-31", "bitisTarihi", "2026-01-01")));
        assertThrows(ResourceNotFoundException.class, () -> performansService.donemOlustur(s2, admin.getId(),
                body("ad", "Yabanci donem", "sablonId", sablonId,
                        "baslangicTarihi", "2026-01-01", "bitisTarihi", "2026-12-31")));
        Map<String, Object> donemSonuc = performansService.donemOlustur(s1, admin.getId(), body(
                "ad", "2026 Yili", "sablonId", sablonId,
                "baslangicTarihi", "2026-01-01", "bitisTarihi", "2026-12-31"));
        Map<String, Object> donem = map(donemSonuc.get("donem"));
        long donemId = id(donem.get("id"));
        assertTrue(String.valueOf(donem.get("donemNo")).matches("PRF-\\d{4}-\\d{6}"));
        assertEquals("TASLAK", donem.get("durum"));
        assertEquals("Genel Performans 2026", donem.get("sablonAd"));
        assertTrue(liste(donemSonuc, "degerlendirmeler").isEmpty());

        // Sablon donemde kullaniliyor -> silinemez
        assertThrows(BusinessException.class, () -> performansService.sablonSil(s1, sablonId));

        // Donem TASLAK iken degerlendirme acilamaz
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeOlustur(s1, admin.getId(),
                donemId, body("personelId", p1.getId())));

        // Donem durum: TASLAK -> ACIK
        assertThrows(BusinessException.class, () -> performansService.donemDurum(s1, admin.getId(), donemId,
                body("durum", "KAPALI")));
        Map<String, Object> donemAcik = performansService.donemDurum(s1, admin.getId(), donemId,
                body("durum", "ACIK"));
        assertEquals("ACIK", map(donemAcik.get("donem")).get("durum"));

        // Degerlendirme olusturma dogrulamalari
        assertThrows(ResourceNotFoundException.class, () -> performansService.degerlendirmeOlustur(
                s1, admin.getId(), donemId, body("personelId", yabanci.getId())));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeOlustur(
                s1, admin.getId(), donemId, body("personelId", pasif.getId())));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeOlustur(
                s1, admin.getId(), donemId, body()));

        Map<String, Object> dSonuc = performansService.degerlendirmeOlustur(s1, admin.getId(), donemId,
                body("personelId", p1.getId()));
        Map<String, Object> degerlendirme = map(dSonuc.get("degerlendirme"));
        long degerlendirmeId = id(degerlendirme.get("id"));
        assertEquals("TASLAK", degerlendirme.get("durum"));
        assertEquals("Ayse Yilmaz", degerlendirme.get("personelAd"));
        assertEquals("Performans Admin", degerlendirme.get("degerlendirenAd"));
        assertEquals("2026 Yili", degerlendirme.get("donemAd"));
        assertNull(degerlendirme.get("genelPuan"));
        List<Map<String, Object>> dKriterler = liste(dSonuc, "kriterler");
        assertEquals(2, dKriterler.size());
        assertNull(dKriterler.get(0).get("puan"));
        assertEquals(50, ((Number) dKriterler.get(0).get("agirlik")).intValue());
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeOlustur(
                s1, admin.getId(), donemId, body("personelId", p1.getId())));

        // Kismi puanlama: genelPuan null
        Map<String, Object> kismi = performansService.degerlendirmeGuncelle(s1, admin.getId(), degerlendirmeId,
                body("genelYorum", "Ilk yorum",
                        "puanlar", List.of(body("kriterId", kriter1Id, "puan", 5, "yorum", "Cok iyi"))));
        assertNull(map(kismi.get("degerlendirme")).get("genelPuan"));
        // Tam puanlama: (5*50 + 4*50)/100 = 4.50
        Map<String, Object> tam = performansService.degerlendirmeGuncelle(s1, admin.getId(), degerlendirmeId,
                body("puanlar", List.of(body("kriterId", kriter3Id, "puan", 4))));
        Map<String, Object> tamDetay = map(tam.get("degerlendirme"));
        assertEquals(new BigDecimal("4.50"), new BigDecimal(String.valueOf(tamDetay.get("genelPuan"))));
        assertEquals("Ilk yorum", tamDetay.get("genelYorum"));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeGuncelle(
                s1, admin.getId(), degerlendirmeId,
                body("puanlar", List.of(body("kriterId", kriter3Id, "puan", 6)))));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeGuncelle(
                s1, admin.getId(), degerlendirmeId,
                body("puanlar", List.of(body("kriterId", 999999L, "puan", 3)))));

        // Puan girilmis kriter sablondan cikarilamaz
        assertThrows(BusinessException.class, () -> performansService.sablonGuncelle(s1, admin.getId(), sablonId,
                body("ad", "Genel Performans 2026",
                        "kriterler", List.of(body("id", kriter1Id, "ad", "Hedef", "agirlik", 100)))));

        // Tamamla -> duzenlenemez -> yeniden ac -> sil
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeDurum(
                s1, admin.getId(), degerlendirmeId, body("durum", "TASLAK")));
        Map<String, Object> tamamla = performansService.degerlendirmeDurum(s1, admin.getId(), degerlendirmeId,
                body("durum", "TAMAMLANDI"));
        assertEquals("TAMAMLANDI", map(tamamla.get("degerlendirme")).get("durum"));
        assertEquals(new BigDecimal("4.50"),
                new BigDecimal(String.valueOf(map(tamamla.get("degerlendirme")).get("genelPuan"))));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeGuncelle(
                s1, admin.getId(), degerlendirmeId, body("genelYorum", "Degisiklik")));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeSil(s1, degerlendirmeId));

        Map<String, Object> donemDetay = performansService.donemDetay(s1, donemId);
        List<Map<String, Object>> dListe = liste(donemDetay, "degerlendirmeler");
        assertEquals(1, dListe.size());
        assertEquals("Ayse Yilmaz", dListe.get(0).get("personelAd"));

        // Donem OZET: ortalama puan 4.50
        Map<String, Object> ozet = performansService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("sablonSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("donemSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("acikDonem")).longValue());
        assertEquals(1L, ((Number) ozet.get("degerlendirmeSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("tamamlananDegerlendirme")).longValue());
        assertEquals(new BigDecimal("4.50"), new BigDecimal(String.valueOf(ozet.get("ortalamaPuan"))));
        assertNull(performansService.ozet(s2).get("ortalamaPuan"));

        // Donemde degerlendirme var -> silinemez, sablon degistirilemez
        assertThrows(BusinessException.class, () -> performansService.donemSil(s1, donemId));
        Map<String, Object> donemGuncel = performansService.donemGuncelle(s1, admin.getId(), donemId,
                body("ad", "2026 Yili Guncel", "sablonId", sablonId,
                        "baslangicTarihi", "2026-01-01", "bitisTarihi", "2026-12-31"));
        assertEquals("2026 Yili Guncel", map(donemGuncel.get("donem")).get("ad"));

        // Yeniden acma
        performansService.degerlendirmeDurum(s1, admin.getId(), degerlendirmeId, body("durum", "TASLAK"));
        // Ikinci degerlendirme: kapatma kontrolu icin baska personel
        Personel p2 = personel(s1, "Mehmet", "Demir", true);
        Map<String, Object> d2Sonuc = performansService.degerlendirmeOlustur(s1, admin.getId(), donemId,
                body("personelId", p2.getId()));
        long d2Id = id(map(d2Sonuc.get("degerlendirme")).get("id"));
        assertThrows(BusinessException.class, () -> performansService.degerlendirmeDurum(
                s1, admin.getId(), d2Id, body("durum", "TAMAMLANDI")));
        performansService.degerlendirmeSil(s1, d2Id);
        performansService.donemDurum(s1, admin.getId(), donemId, body("durum", "KAPALI"));
        assertThrows(BusinessException.class, () -> performansService.donemGuncelle(s1, admin.getId(), donemId,
                body("ad", "X", "sablonId", sablonId,
                        "baslangicTarihi", "2026-01-01", "bitisTarihi", "2026-12-31")));
        assertThrows(BusinessException.class, () -> performansService.donemDurum(s1, admin.getId(), donemId,
                body("durum", "ACIK")));

        // Donem listeleme
        Page<Map<String, Object>> donemler = performansService.donemler(s1, "KAPALI", "2026", 0, 20);
        assertEquals(1, donemler.getTotalElements());
        assertEquals(1, ((Number) donemler.getContent().get(0).get("degerlendirmeSayisi")).intValue());
        assertEquals(0, ((Number) donemler.getContent().get(0).get("tamamlananSayisi")).intValue());

        // Hedef
        assertThrows(BusinessException.class, () -> performansService.hedefOlustur(s1, admin.getId(),
                body("personelId", p1.getId(), "baslik", "Sifir hedef", "hedefDeger", 0)));
        assertThrows(ResourceNotFoundException.class, () -> performansService.hedefOlustur(s1, admin.getId(),
                body("personelId", yabanci.getId(), "baslik", "Yabanci", "hedefDeger", 10)));
        assertThrows(BusinessException.class, () -> performansService.hedefOlustur(s1, admin.getId(),
                body("personelId", p1.getId(), "baslik", " ")));
        Map<String, Object> hedef = performansService.hedefOlustur(s1, admin.getId(), body(
                "personelId", p1.getId(), "donemId", donemId, "baslik", "Satis hedefi",
                "aciklama", "Yillik satis", "hedefDeger", 200, "gerceklesenDeger", 50,
                "birim", "adet", "baslangicTarihi", "2026-01-01", "bitisTarihi", "2026-12-31"));
        long hedefId = id(hedef.get("id"));
        assertEquals("ACIK", hedef.get("durum"));
        assertEquals("Ayse Yilmaz", hedef.get("personelAd"));
        assertEquals("2026 Yili Guncel", hedef.get("donemAd"));
        assertEquals(new BigDecimal("25.00"), new BigDecimal(String.valueOf(hedef.get("ilerlemeYuzde"))));

        Map<String, Object> hedefGuncel = performansService.hedefGuncelle(s1, admin.getId(), hedefId, body(
                "personelId", p1.getId(), "donemId", donemId, "baslik", "Satis hedefi",
                "hedefDeger", 200, "gerceklesenDeger", 150, "birim", "adet"));
        assertEquals(new BigDecimal("75.00"),
                new BigDecimal(String.valueOf(hedefGuncel.get("ilerlemeYuzde"))));
        Map<String, Object> hedefTamam = performansService.hedefDurum(s1, admin.getId(), hedefId,
                body("durum", "TAMAMLANDI"));
        assertEquals("TAMAMLANDI", hedefTamam.get("durum"));
        assertThrows(BusinessException.class, () -> performansService.hedefDurum(s1, admin.getId(), hedefId,
                body("durum", "IPTAL")));
        performansService.hedefDurum(s1, admin.getId(), hedefId, body("durum", "ACIK"));
        performansService.hedefDurum(s1, admin.getId(), hedefId, body("durum", "IPTAL"));
        assertThrows(BusinessException.class, () -> performansService.hedefGuncelle(s1, admin.getId(), hedefId,
                body("personelId", p1.getId(), "baslik", "X", "hedefDeger", 10)));
        performansService.hedefDurum(s1, admin.getId(), hedefId, body("durum", "ACIK"));

        Page<Map<String, Object>> hedefler = performansService.hedefler(s1, p1.getId(), donemId, "ACIK",
                "satis", 0, 20);
        assertEquals(1, hedefler.getTotalElements());
        assertEquals(new BigDecimal("75.00"),
                new BigDecimal(String.valueOf(hedefler.getContent().get(0).get("ilerlemeYuzde"))));
        assertEquals(1L, ((Number) performansService.ozet(s1).get("hedefSayisi")).longValue());
        assertEquals("SILINDI", performansService.hedefSil(s1, hedefId).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> performansService.hedefDetay(s1, hedefId));

        // Secim listeleri: sadece aktif personel
        List<Map<String, Object>> personeller = performansService.personeller(s1, null);
        assertTrue(personeller.stream().anyMatch(p -> id(p.get("id")) == p1.getId()));
        assertTrue(personeller.stream().noneMatch(p -> id(p.get("id")) == pasif.getId()));
        assertEquals(1, performansService.personeller(s1, "ayse").size());
        assertEquals(1, performansService.kullanicilar(s1).size());
    }

    // ================================================================ OZLUK

    @Test
    void ozlukDosyaBelgeGorevHatirlatmaVeAyrilik() {
        Long s1 = 99621L;
        Long s2 = 99622L;
        Kullanici admin = kullanici(s1, "Ozluk Admin", "ADMIN");
        Personel p1 = personel(s1, "Fatma", "Kaya", true);
        Personel p2 = personel(s1, "Hasan", "Can", true);
        Personel pasif = personel(s1, "Pasif", "Eleman", false);

        // Dosya olusturma
        assertThrows(BusinessException.class, () -> ozlukService.dosyaOlustur(s1, admin.getId(), body()));
        assertThrows(ResourceNotFoundException.class, () -> ozlukService.dosyaOlustur(s2, admin.getId(),
                body("personelId", p1.getId())));
        Map<String, Object> dosyaSonuc = ozlukService.dosyaOlustur(s1, admin.getId(),
                body("personelId", p1.getId(), "notlar", "Ilk dosya"));
        Map<String, Object> dosya = map(dosyaSonuc.get("dosya"));
        long dosyaId = id(dosya.get("id"));
        assertEquals("AKTIF", dosya.get("durum"));
        assertTrue(String.valueOf(dosya.get("dosyaNo")).matches("OZL-\\d{4}-\\d{6}"));
        assertEquals(LocalDate.of(2024, 1, 15), LocalDate.parse(String.valueOf(dosya.get("iseGirisTarihi"))));
        assertEquals("Fatma Kaya", dosya.get("personelAd"));
        assertEquals("Uretim", dosya.get("departman"));
        assertEquals("Ozluk Admin", dosya.get("olusturanAd"));
        assertThrows(BusinessException.class, () -> ozlukService.dosyaOlustur(s1, admin.getId(),
                body("personelId", p1.getId())));

        List<Map<String, Object>> gorevler = liste(dosyaSonuc, "gorevler");
        assertEquals(4, gorevler.size());
        for (int i = 0; i < 4; i++) {
            assertEquals("ONBOARDING", gorevler.get(i).get("tur"));
            assertEquals(Boolean.TRUE, gorevler.get(i).get("zorunlu"));
            assertEquals("BEKLIYOR", gorevler.get(i).get("durum"));
            assertEquals(i, ((Number) gorevler.get(i).get("sira")).intValue());
        }
        assertEquals("Is sozlesmesi imzalandi", gorevler.get(0).get("baslik"));
        List<Map<String, Object>> olaylar = liste(dosyaSonuc, "olaylar");
        assertEquals(1, olaylar.size());
        assertEquals("DOSYA_ACILDI", olaylar.get(0).get("tur"));
        assertEquals("Ozluk dosyasi olusturuldu", olaylar.get(0).get("aciklama"));

        // Dosya guncelleme
        Map<String, Object> dosyaGuncel = ozlukService.dosyaGuncelle(s1, admin.getId(), dosyaId,
                body("notlar", "Guncel not"));
        assertEquals("Guncel not", map(dosyaGuncel.get("dosya")).get("notlar"));
        assertEquals(LocalDate.of(2024, 1, 15),
                LocalDate.parse(String.valueOf(map(dosyaGuncel.get("dosya")).get("iseGirisTarihi"))));

        // Belge dogrulamalari ve otomatik durum
        assertThrows(BusinessException.class, () -> ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "BILINMEYEN", "ad", "X")));
        assertThrows(BusinessException.class, () -> ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "KIMLIK", "ad", " ")));
        assertThrows(BusinessException.class, () -> ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "KIMLIK", "ad", "X", "hatirlatmaGun", -1)));

        LocalDate bugun = LocalDate.now();
        // Gecerlilik yok -> GECERLI
        Map<String, Object> b1 = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "KIMLIK", "ad", "Kimlik fotokopisi"));
        long belge1Id = id(liste(b1, "belgeler").get(0).get("id"));
        assertEquals("GECERLI", liste(b1, "belgeler").get(0).get("durum"));
        assertEquals(30, ((Number) liste(b1, "belgeler").get(0).get("hatirlatmaGun")).intValue());

        // Gecmis tarih -> SURESI_DOLMUS
        Map<String, Object> b2 = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "SAGLIK_RAPORU", "ad", "Saglik raporu",
                        "gecerlilikTarihi", bugun.minusDays(1).toString()));
        Map<String, Object> belge2 = liste(b2, "belgeler").get(1);
        long belge2Id = id(belge2.get("id"));
        assertEquals("SURESI_DOLMUS", belge2.get("durum"));

        // Yaklasan -> YAKINDA_SURESI_DOLACAK
        Map<String, Object> b3 = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "SERTIFIKA", "ad", "Yaklasan sertifika",
                        "gecerlilikTarihi", bugun.plusDays(10).toString(), "hatirlatmaGun", 30));
        Map<String, Object> belge3 = liste(b3, "belgeler").get(2);
        long belge3Id = id(belge3.get("id"));
        assertEquals("YAKINDA_SURESI_DOLACAK", belge3.get("durum"));

        // Uzak tarih -> GECERLI
        Map<String, Object> b4 = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "ISG_BELGESI", "ad", "Uzak belge",
                        "gecerlilikTarihi", bugun.plusDays(200).toString()));
        Map<String, Object> belge4 = liste(b4, "belgeler").get(3);
        long belge4Id = id(belge4.get("id"));
        assertEquals("GECERLI", belge4.get("durum"));

        // Body durum EKSIK -> EKSIK
        Map<String, Object> b5 = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "DIPLOMA", "ad", "Eksik diploma", "durum", "EKSIK"));
        Map<String, Object> belge5 = liste(b5, "belgeler").get(4);
        long belge5Id = id(belge5.get("id"));
        assertEquals("EKSIK", belge5.get("durum"));
        assertTrue(liste(b5, "olaylar").stream().anyMatch(o -> "BELGE_EKLENDI".equals(o.get("tur"))
                && String.valueOf(o.get("aciklama")).contains("Kimlik")));

        // Belge guncelleme: GECERLI override ve diger durumlar yok sayilir
        Map<String, Object> b2Guncel = ozlukService.belgeGuncelle(s1, admin.getId(), belge2Id,
                body("tur", "SAGLIK_RAPORU", "ad", "Saglik raporu yeni",
                        "gecerlilikTarihi", bugun.plusDays(300).toString(), "durum", "GECERLI"));
        Map<String, Object> belge2Yeni = liste(b2Guncel, "belgeler").stream()
                .filter(x -> id(x.get("id")) == belge2Id).findFirst().orElseThrow();
        assertEquals("GECERLI", belge2Yeni.get("durum"));

        // body durum 'SURESI_DOLMUS' yok sayilir, otomatik hesaplanir (gelecek tarih -> GECERLI)
        Map<String, Object> b3Guncel = ozlukService.belgeGuncelle(s1, admin.getId(), belge3Id,
                body("tur", "SERTIFIKA", "ad", "Yaklasan sertifika",
                        "gecerlilikTarihi", bugun.plusDays(300).toString(), "durum", "SURESI_DOLMUS"));
        Map<String, Object> belge3Yeni = liste(b3Guncel, "belgeler").stream()
                .filter(x -> id(x.get("id")) == belge3Id).findFirst().orElseThrow();
        assertEquals("GECERLI", belge3Yeni.get("durum"));

        // Gecmis tarih otomatik SURESI_DOLMUS (durum verilmese bile)
        Map<String, Object> b4Guncel = ozlukService.belgeGuncelle(s1, admin.getId(), belge4Id,
                body("tur", "ISG_BELGESI", "ad", "Uzak belge",
                        "gecerlilikTarihi", bugun.minusDays(5).toString()));
        assertEquals("SURESI_DOLMUS", liste(b4Guncel, "belgeler").stream()
                .filter(x -> id(x.get("id")) == belge4Id).findFirst().orElseThrow().get("durum"));

        // Belge silme + olay
        Map<String, Object> bSil = ozlukService.belgeSil(s1, admin.getId(), belge1Id);
        assertTrue(liste(bSil, "belgeler").stream().noneMatch(x -> id(x.get("id")) == belge1Id));
        assertTrue(liste(bSil, "olaylar").stream().anyMatch(o -> "BELGE_SILINDI".equals(o.get("tur"))));

        // Gorev ekleme (diger 4 onboarding gorevi + 1 yeni)
        assertThrows(BusinessException.class, () -> ozlukService.gorevEkle(s1, admin.getId(), dosyaId,
                body("baslik", " ")));
        assertThrows(BusinessException.class, () -> ozlukService.gorevEkle(s1, admin.getId(), dosyaId,
                body("baslik", "X", "tur", "BILINMEYEN")));
        Map<String, Object> gorevSonuc = ozlukService.gorevEkle(s1, admin.getId(), dosyaId, body(
                "baslik", "Ozel gorev", "tur", "GENEL", "sira", 9, "zorunlu", false,
                "atananKullaniciId", admin.getId(), "sonTarih", "2026-12-31"));
        List<Map<String, Object>> gListe = liste(gorevSonuc, "gorevler");
        Map<String, Object> yeniGorev = gListe.stream()
                .filter(g -> "Ozel gorev".equals(g.get("baslik"))).findFirst().orElseThrow();
        long gorevId = id(yeniGorev.get("id"));
        assertEquals("BEKLIYOR", yeniGorev.get("durum"));
        assertEquals("Ozluk Admin", yeniGorev.get("atananAd"));

        // Gorev durum gecisi: BEKLIYOR -> TAMAMLANDI (olay + tamamlanmaTarihi) -> BEKLIYOR
        assertThrows(BusinessException.class, () -> ozlukService.gorevDurum(s1, admin.getId(), gorevId,
                body("durum", "BILINMEYEN")));
        Map<String, Object> gTamam = ozlukService.gorevDurum(s1, admin.getId(), gorevId,
                body("durum", "TAMAMLANDI"));
        Map<String, Object> gTamamMap = liste(gTamam, "gorevler").stream()
                .filter(g -> id(g.get("id")) == gorevId).findFirst().orElseThrow();
        assertEquals("TAMAMLANDI", gTamamMap.get("durum"));
        assertNotNull(gTamamMap.get("tamamlanmaTarihi"));
        assertTrue(liste(gTamam, "olaylar").stream().anyMatch(o -> "GOREV_TAMAMLANDI".equals(o.get("tur"))
                && String.valueOf(o.get("aciklama")).contains("Ozel gorev")));
        assertThrows(BusinessException.class, () -> ozlukService.gorevDurum(s1, admin.getId(), gorevId,
                body("durum", "IPTAL")));
        Map<String, Object> gBekliyor = ozlukService.gorevDurum(s1, admin.getId(), gorevId,
                body("durum", "BEKLIYOR"));
        assertNull(liste(gBekliyor, "gorevler").stream()
                .filter(g -> id(g.get("id")) == gorevId).findFirst().orElseThrow().get("tamamlanmaTarihi"));
        // BEKLIYOR -> IPTAL -> BEKLIYOR
        ozlukService.gorevDurum(s1, admin.getId(), gorevId, body("durum", "IPTAL"));
        ozlukService.gorevDurum(s1, admin.getId(), gorevId, body("durum", "BEKLIYOR"));

        // Hatirlatmalar
        Map<String, Object> hat = ozlukService.hatirlatmalar(s1);
        List<Map<String, Object>> yaklasan = liste(hat, "yaklasan");
        List<Map<String, Object>> dolan = liste(hat, "dolan");
        // belge3 uzak tarihe cevrildi (GECERLI), belge5 gecerlilik yok; belge2 GECERLI uzak; belge4 dolmus
        assertEquals(1, dolan.size());
        assertEquals(belge4Id, id(dolan.get(0).get("belgeId")));
        assertEquals(-5, ((Number) dolan.get(0).get("kalanGun")).intValue());
        // Yaklasan: yeni bir yakin belge ekleyelim
        Map<String, Object> bYakin = ozlukService.belgeEkle(s1, admin.getId(), dosyaId,
                body("tur", "REFERANS", "ad", "Yakin referans",
                        "gecerlilikTarihi", bugun.plusDays(5).toString(), "hatirlatmaGun", 10));
        assertEquals("YAKINDA_SURESI_DOLACAK",
                liste(bYakin, "belgeler").stream().filter(x -> "Yakin referans".equals(x.get("ad")))
                        .findFirst().orElseThrow().get("durum"));
        Map<String, Object> hat2 = ozlukService.hatirlatmalar(s1);
        assertEquals(1, liste(hat2, "yaklasan").size());
        assertEquals(5, ((Number) liste(hat2, "yaklasan").get(0).get("kalanGun")).intValue());
        assertEquals("Fatma Kaya", liste(hat2, "yaklasan").get(0).get("personelAd"));

        // Ozet
        Map<String, Object> ozet = ozlukService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("dosyaSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("aktifDosya")).longValue());
        assertEquals(5L, ((Number) ozet.get("belgeSayisi")).longValue());
        assertEquals(1L, ((Number) ozet.get("eksikBelge")).longValue());
        assertEquals(1L, ((Number) ozet.get("suresiYaklasan")).longValue());
        assertEquals(1L, ((Number) ozet.get("suresiDolan")).longValue());
        assertEquals(5L, ((Number) ozet.get("acikGorev")).longValue());
        assertEquals(0L, ((Number) ozet.get("ayrildi")).longValue());

        // Personel secim listesi
        List<Map<String, Object>> personeller = ozlukService.personeller(s1, null);
        assertTrue(personeller.stream().anyMatch(x -> id(x.get("id")) == p1.getId()));
        assertTrue(personeller.stream().anyMatch(x -> id(x.get("id")) == p2.getId()));
        assertTrue(personeller.stream().noneMatch(x -> id(x.get("id")) == pasif.getId()));
        assertEquals(1, ozlukService.personeller(s1, "fatma").size());

        // Ikinci dosya ve ayrilik
        Map<String, Object> d2Sonuc = ozlukService.dosyaOlustur(s1, admin.getId(), body("personelId", p2.getId()));
        long d2Id = id(map(d2Sonuc.get("dosya")).get("id"));
        Map<String, Object> ayrilik = ozlukService.ayrilik(s1, admin.getId(), d2Id,
                body("aciklama", "Istifa"));
        Map<String, Object> d2 = map(ayrilik.get("dosya"));
        assertEquals("AYRILDI", d2.get("durum"));
        assertEquals(bugun, LocalDate.parse(String.valueOf(d2.get("cikisTarihi"))));
        Personel p2Guncel = personelRepo.findById(p2.getId()).orElseThrow();
        assertEquals(Boolean.FALSE, p2Guncel.getAktif());
        assertEquals(bugun, p2Guncel.getCikisTarihi());
        List<Map<String, Object>> offboarding = liste(ayrilik, "gorevler").stream()
                .filter(g -> "OFFBOARDING".equals(g.get("tur"))).toList();
        assertEquals(4, offboarding.size());
        offboarding.forEach(g -> {
            assertEquals("BEKLIYOR", g.get("durum"));
            assertEquals(Boolean.FALSE, g.get("zorunlu"));
        });
        assertEquals("Ekipman ve zimmet teslimi", offboarding.get(0).get("baslik"));
        assertTrue(liste(ayrilik, "olaylar").stream().anyMatch(o -> "AYRILDI".equals(o.get("tur"))
                && String.valueOf(o.get("aciklama")).contains("Istifa")));
        assertThrows(BusinessException.class, () -> ozlukService.ayrilik(s1, admin.getId(), d2Id, body()));

        // Ayrilik sonrasi ozet
        Map<String, Object> ozet2 = ozlukService.ozet(s1);
        assertEquals(2L, ((Number) ozet2.get("dosyaSayisi")).longValue());
        assertEquals(1L, ((Number) ozet2.get("aktifDosya")).longValue());
        assertEquals(1L, ((Number) ozet2.get("ayrildi")).longValue());
        assertEquals(1L, ((Number) ozet2.get("buAyAyrilan")).longValue());

        // Dosya listeleme + arama (dosyaNo / personel ad-soyad)
        Page<Map<String, Object>> dosyalar = ozlukService.dosyalar(s1, "AYRILDI", "hasan", 0, 20);
        assertEquals(1, dosyalar.getTotalElements());
        assertEquals("Hasan Can", dosyalar.getContent().get(0).get("personelAd"));
        assertEquals(0, ozlukService.dosyalar(s1, null, "olmayan", 0, 20).getTotalElements());

        // Gorev silme
        ozlukService.gorevSil(s1, gorevId);
        // Dosya 1'de kalan gorev sayisi (4 onboarding + silinen haric)
        Map<String, Object> d1Detay = ozlukService.dosyaDetay(s1, dosyaId);
        assertTrue(liste(d1Detay, "gorevler").stream().noneMatch(g -> id(g.get("id")) == gorevId));
        assertEquals(1, ozlukService.kullanicilar(s1).size());
    }

    // ================================================================ FILO

    @Test
    void filoAracSurucuBakimYakitMasrafSigortaVeRaporlar() {
        Long s1 = 99631L;
        Long s2 = 99632L;
        Kullanici admin = kullanici(s1, "Filo Admin", "ADMIN");
        Personel p1 = personel(s1, "Kadir", "Soz", true);
        Personel yabanci = personel(s2, "Yabanci", "Sofor", true);

        // Arac dogrulamalari
        assertThrows(BusinessException.class, () -> filoService.aracOlustur(s1, admin.getId(), body()));
        assertThrows(BusinessException.class, () -> filoService.aracOlustur(s1, admin.getId(),
                body("plaka", "34 ABC 123", "tur", "UCAK")));
        assertThrows(BusinessException.class, () -> filoService.aracOlustur(s1, admin.getId(),
                body("plaka", "34 ABC 123", "yakitTipi", "BUHAR")));
        assertThrows(ResourceNotFoundException.class, () -> filoService.aracOlustur(s1, admin.getId(),
                body("plaka", "34 ABC 123", "surucuPersonelId", yabanci.getId())));

        Map<String, Object> aracSonuc = filoService.aracOlustur(s1, admin.getId(), body(
                "plaka", " 34 abc 123 ",
                "marka", "Ford", "model", "Transit", "yil", 2022,
                "tur", "KAMYONET", "yakitTipi", "DIZEL", "renk", "Beyaz",
                "sasiNo", "SASI123", "motorNo", "MOTOR123",
                "alisTarihi", "2024-01-10", "alisFiyati", 500000,
                "surucuPersonelId", p1.getId()));
        Map<String, Object> arac = map(aracSonuc.get("arac"));
        long aracId = id(arac.get("id"));
        assertEquals("34 ABC 123", arac.get("plaka"));
        assertEquals("AKTIF", arac.get("durum"));
        assertEquals(0, dec(arac.get("guncelKm")).intValue());
        assertEquals("Kadir Soz", arac.get("surucuAd"));
        assertEquals("KAMYONET", arac.get("tur"));
        assertEquals("DIZEL", arac.get("yakitTipi"));

        assertThrows(BusinessException.class, () -> filoService.aracOlustur(s1, admin.getId(),
                body("plaka", "34 abc 123")));

        // Durum
        assertThrows(BusinessException.class, () -> filoService.aracDurum(s1, admin.getId(), aracId,
                body("durum", "KAYIP")));
        Map<String, Object> bakimda = filoService.aracDurum(s1, admin.getId(), aracId, body("durum", "BAKIMDA"));
        assertEquals("BAKIMDA", map(bakimda.get("arac")).get("durum"));
        filoService.aracDurum(s1, admin.getId(), aracId, body("durum", "AKTIF"));

        // Ikinci arac (gideri 0 olan arac rapor testi icin)
        Map<String, Object> arac2Sonuc = filoService.aracOlustur(s1, admin.getId(), body(
                "plaka", "06 xyz 99", "marka", "Renault", "model", "Clio"));
        long arac2Id = id(map(arac2Sonuc.get("arac")).get("id"));
        assertEquals("06 XYZ 99", map(arac2Sonuc.get("arac")).get("plaka"));

        // Arac listeleme + arama
        Page<Map<String, Object>> araclar = filoService.araclar(s1, "AKTIF", "KAMYONET", "ford", 0, 20);
        assertEquals(1, araclar.getTotalElements());
        assertEquals("Kadir Soz", araclar.getContent().get(0).get("surucuAd"));
        assertTrue(filoService.araclar(s2, null, null, null, 0, 20).getContent().isEmpty());

        // Arac guncelleme (durum degismez, plaka degisebilir)
        Map<String, Object> aracGuncel = filoService.aracGuncelle(s1, admin.getId(), aracId, body(
                "plaka", "34 def 456", "marka", "Ford", "model", "Transit", "yil", 2023,
                "tur", "KAMYONET", "yakitTipi", "DIZEL", "surucuPersonelId", p1.getId(),
                "muayeneBitis", "2026-06-30"));
        assertEquals("34 DEF 456", map(aracGuncel.get("arac")).get("plaka"));
        assertEquals("AKTIF", map(aracGuncel.get("arac")).get("durum"));
        assertThrows(BusinessException.class, () -> filoService.aracGuncelle(s1, admin.getId(), arac2Id,
                body("plaka", "34 def 456")));

        // Surucu
        assertThrows(BusinessException.class, () -> filoService.surucuOlustur(s1, admin.getId(), body("ad", " ")));
        assertThrows(ResourceNotFoundException.class, () -> filoService.surucuOlustur(s1, admin.getId(),
                body("ad", "Ali", "aracId", 999999L)));
        assertThrows(ResourceNotFoundException.class, () -> filoService.surucuOlustur(s1, admin.getId(),
                body("ad", "Ali", "aracId", aracId, "personelId", yabanci.getId())));
        Map<String, Object> surucu = filoService.surucuOlustur(s1, admin.getId(), body(
                "ad", "Kemal", "soyad", "Usta", "personelId", p1.getId(), "tcKimlik", "22222222222",
                "telefon", "05321112233", "ehliyetSinifi", "C", "ehliyetNo", "EH123",
                "ehliyetBitis", "2027-01-01", "aracId", aracId));
        long surucuId = id(surucu.get("id"));
        assertEquals("Kemal Usta", surucu.get("adSoyad"));
        assertEquals("34 DEF 456", surucu.get("aracPlaka"));
        assertEquals(Boolean.TRUE, surucu.get("aktif"));

        List<Map<String, Object>> suruculer = filoService.suruculer(s1, "kemal", true);
        assertEquals(1, suruculer.size());
        assertEquals("34 DEF 456", suruculer.get(0).get("aracPlaka"));
        assertTrue(filoService.suruculer(s1, null, false).isEmpty());
        Map<String, Object> surucuGuncel = filoService.surucuGuncelle(s1, admin.getId(), surucuId, body(
                "ad", "Kemal", "soyad", "Usta", "aracId", aracId, "aktif", false));
        assertEquals(Boolean.FALSE, surucuGuncel.get("aktif"));
        filoService.surucuGuncelle(s1, admin.getId(), surucuId, body(
                "ad", "Kemal", "soyad", "Usta", "aracId", aracId, "aktif", true));
        assertEquals(1, filoService.suruculer(s1, null, true).size());

        // Yakit
        assertThrows(BusinessException.class, () -> filoService.yakitOlustur(s1, admin.getId(),
                body("aracId", aracId, "km", 1000, "litre", 40)));
        assertThrows(BusinessException.class, () -> filoService.yakitOlustur(s1, admin.getId(),
                body("aracId", aracId, "km", -1, "litre", 40, "birimFiyat", 45)));
        assertThrows(BusinessException.class, () -> filoService.yakitOlustur(s1, admin.getId(),
                body("aracId", aracId, "km", 1000, "litre", 0, "birimFiyat", 45)));
        assertThrows(ResourceNotFoundException.class, () -> filoService.yakitOlustur(s1, admin.getId(),
                body("aracId", 999999L, "km", 1000, "litre", 40, "birimFiyat", 45)));

        // Sadece birim fiyat -> tutar = litre * birimFiyat (2 hane)
        Map<String, Object> y1 = filoService.yakitOlustur(s1, admin.getId(), body(
                "aracId", aracId, "km", 1000, "litre", 40, "birimFiyat", 45.555,
                "istasyon", "Petrol A", "yakitTipi", "dizel", "fisNo", "F1"));
        long yakit1Id = id(y1.get("id"));
        assertEquals("34 DEF 456", y1.get("plaka"));
        assertEquals(0, new BigDecimal("1822.20").compareTo(dec(y1.get("tutar"))));
        assertEquals(0, new BigDecimal("45.555").compareTo(new BigDecimal(String.valueOf(y1.get("birimFiyat")))));
        assertEquals("DIZEL", y1.get("yakitTipi"));
        assertEquals(0, new BigDecimal("1000").compareTo(dec(map(filoService.aracDetay(s1, aracId).get("arac")).get("guncelKm"))));

        // Sadece tutar -> birimFiyat = tutar / litre (4 hane)
        Map<String, Object> y2 = filoService.yakitOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tarih", LocalDate.now().toString(),
                "km", 1500, "litre", 50, "tutar", 2250));
        long yakit2Id = id(y2.get("id"));
        assertEquals(0, new BigDecimal("45.0000").compareTo(new BigDecimal(String.valueOf(y2.get("birimFiyat")))));
        assertEquals(0, new BigDecimal("2250").compareTo(dec(y2.get("tutar"))));
        // guncelKm 1500'e cikar
        assertEquals(0, new BigDecimal("1500").compareTo(dec(map(filoService.aracDetay(s1, aracId).get("arac")).get("guncelKm"))));
        // Daha dusuk km guncelKm'i dusurmez
        filoService.yakitOlustur(s1, admin.getId(), body(
                "aracId", aracId, "km", 1200, "litre", 10, "tutar", 450));
        assertEquals(0, new BigDecimal("1500").compareTo(dec(map(filoService.aracDetay(s1, aracId).get("arac")).get("guncelKm"))));

        // Yakit listeleme
        Page<Map<String, Object>> yakitlar = filoService.yakitlar(s1, aracId, 0, 20);
        assertEquals(3, yakitlar.getTotalElements());
        assertTrue(yakitlar.getContent().stream()
                .anyMatch(x -> new BigDecimal("1500").compareTo(dec(x.get("km"))) == 0));

        // Yakit birim fiyat guncelleme (tutar verilmezse yeniden hesaplanir)
        Map<String, Object> y2Guncel = filoService.yakitGuncelle(s1, admin.getId(), yakit2Id, body(
                "aracId", aracId, "tarih", LocalDate.now().toString(),
                "km", 1500, "litre", 50, "birimFiyat", 46));
        assertEquals(0, new BigDecimal("2300.00").compareTo(dec(y2Guncel.get("tutar"))));
        // Geri 2250 yap
        filoService.yakitGuncelle(s1, admin.getId(), yakit2Id, body(
                "aracId", aracId, "tarih", LocalDate.now().toString(),
                "km", 1500, "litre", 50, "tutar", 2250));

        // Bakim
        assertThrows(BusinessException.class, () -> filoService.bakimOlustur(s1, admin.getId(),
                body("aracId", aracId, "tur", "BILINMEYEN")));
        Map<String, Object> bakim = filoService.bakimOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tur", "PERIYODIK", "tarih", LocalDate.now().toString(),
                "km", 2000, "aciklama", "Periyodik bakim", "tutar", 3500,
                "servis", "Yetkili Servis", "sonrakiBakimKm", 10000,
                "sonrakiBakimTarihi", "2026-12-31"));
        long bakimId = id(bakim.get("id"));
        assertEquals("34 DEF 456", bakim.get("plaka"));
        assertEquals("TAMAMLANDI", bakim.get("durum"));
        assertEquals(0, new BigDecimal("3500").compareTo(dec(bakim.get("tutar"))));
        // Bakim km'si arac guncelKm'ini yukseltir
        assertEquals(0, new BigDecimal("2000").compareTo(dec(map(filoService.aracDetay(s1, aracId).get("arac")).get("guncelKm"))));
        // Planlandi durumunda yukseltmez
        Map<String, Object> bakimPlan = filoService.bakimOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tur", "LASTIK", "km", 5000, "tutar", 1000, "durum", "PLANLANDI"));
        long bakimPlanId = id(bakimPlan.get("id"));
        assertEquals("PLANLANDI", bakimPlan.get("durum"));
        assertEquals(0, new BigDecimal("2000").compareTo(dec(map(filoService.aracDetay(s1, aracId).get("arac")).get("guncelKm"))));
        filoService.bakimSil(s1, bakimPlanId);

        Page<Map<String, Object>> bakimlar = filoService.bakimlar(s1, aracId, 0, 20);
        assertEquals(1, bakimlar.getTotalElements());
        assertEquals("34 DEF 456", bakimlar.getContent().get(0).get("aracPlaka"));

        // Masraf
        assertThrows(BusinessException.class, () -> filoService.masrafOlustur(s1, admin.getId(),
                body("aracId", aracId, "tutar", 0)));
        assertThrows(BusinessException.class, () -> filoService.masrafOlustur(s1, admin.getId(),
                body("aracId", aracId, "tutar", 100, "tur", "BILINMEYEN")));
        Map<String, Object> masraf = filoService.masrafOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tarih", LocalDate.now().toString(), "tur", "OTOPARK",
                "aciklama", "Otopark", "tutar", 250, "belgeNo", "B1"));
        long masrafId = id(masraf.get("id"));
        assertEquals("OTOPARK", masraf.get("tur"));
        assertEquals("34 DEF 456", masraf.get("plaka"));
        assertEquals(1, filoService.masraflar(s1, aracId, "OTOPARK", 0, 20).getTotalElements());
        assertEquals(0, filoService.masraflar(s1, aracId, "VERGI", 0, 20).getTotalElements());
        Map<String, Object> masrafGuncel = filoService.masrafGuncelle(s1, admin.getId(), masrafId, body(
                "aracId", aracId, "tarih", LocalDate.now().toString(), "tur", "OTOPARK",
                "aciklama", "Otopark 2", "tutar", 300));
        assertEquals(0, new BigDecimal("300").compareTo(dec(masrafGuncel.get("tutar"))));

        // Sigorta
        assertThrows(BusinessException.class, () -> filoService.sigortaOlustur(s1, admin.getId(),
                body("aracId", aracId, "tur", "BILINMEYEN")));
        Map<String, Object> sig1 = filoService.sigortaOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tur", "TRAFIK", "sirketAdi", "Sigorta A", "policeNo", "P1",
                "baslangicTarihi", "2025-06-01", "bitisTarihi", "2026-06-01", "tutar", 5000));
        assertEquals("TRAFIK", sig1.get("tur"));
        assertEquals(LocalDate.of(2026, 6, 1), LocalDate.parse(
                String.valueOf(map(filoService.aracDetay(s1, aracId).get("arac")).get("sigortaBitis"))));
        // Daha eski bitis tarihli trafik sigortasi mevcut tarihi ezmez
        filoService.sigortaOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tur", "TRAFIK", "bitisTarihi", "2025-12-31"));
        assertEquals(LocalDate.of(2026, 6, 1), LocalDate.parse(
                String.valueOf(map(filoService.aracDetay(s1, aracId).get("arac")).get("sigortaBitis"))));
        // Daha yeni bitis tarihli kasko
        Map<String, Object> sigKasko = filoService.sigortaOlustur(s1, admin.getId(), body(
                "aracId", aracId, "tur", "KASKO", "sirketAdi", "Sigorta B", "policeNo", "P2",
                "bitisTarihi", "2027-01-15", "tutar", 8000));
        assertEquals("KASKO", sigKasko.get("tur"));
        assertEquals(LocalDate.of(2027, 1, 15), LocalDate.parse(
                String.valueOf(map(filoService.aracDetay(s1, aracId).get("arac")).get("kaskoBitis"))));
        Page<Map<String, Object>> sigortalar = filoService.sigortalar(s1, aracId, 0, 20);
        assertEquals(3, sigortalar.getTotalElements());
        // Guncelleme: bitis tarihi yeni tarihe cekilir
        Map<String, Object> sig1Guncel = filoService.sigortaGuncelle(s1, admin.getId(), id(sig1.get("id")), body(
                "aracId", aracId, "tur", "TRAFIK", "sirketAdi", "Sigorta A", "policeNo", "P1",
                "baslangicTarihi", "2026-06-01", "bitisTarihi", "2027-06-01", "tutar", 6000));
        assertEquals(0, new BigDecimal("6000").compareTo(dec(sig1Guncel.get("tutar"))));
        assertEquals(LocalDate.of(2027, 6, 1), LocalDate.parse(
                String.valueOf(map(filoService.aracDetay(s1, aracId).get("arac")).get("sigortaBitis"))));

        // Arac detay + ozet + ortalamaTuketim
        Map<String, Object> detay = filoService.aracDetay(s1, aracId);
        assertEquals(1, liste(detay, "suruculer").size());
        assertEquals(1, liste(detay, "bakimlar").size());
        assertEquals(3, liste(detay, "yakitlar").size());
        assertEquals(1, liste(detay, "masraflar").size());
        assertEquals(3, liste(detay, "sigortalar").size());
        Map<String, Object> aracOzet = map(detay.get("ozet"));
        // Yakit tutarlari: 1822.20 + 2250 + 450 = 4522.20
        assertEquals(0, new BigDecimal("4522.20").compareTo(dec(aracOzet.get("yakitTutari"))));
        assertEquals(0, new BigDecimal("3500").compareTo(dec(aracOzet.get("bakimTutari"))));
        assertEquals(0, new BigDecimal("300").compareTo(dec(aracOzet.get("masrafTutari"))));
        assertEquals(0, new BigDecimal("8322.20").compareTo(dec(aracOzet.get("toplamGider"))));
        // Litre toplami: 40+50+10 = 100; km araligi: max 1500 - min 1000 = 500 -> 100/500*100 = 20.00
        assertEquals(0, new BigDecimal("20.00").compareTo(dec(aracOzet.get("ortalamaTuketim"))));

        // Araca bagli kayit varken silinemez
        assertThrows(BusinessException.class, () -> filoService.aracSil(s1, aracId));

        // Filo ozet
        Map<String, Object> ozet = filoService.ozet(s1);
        assertEquals(2L, ((Number) ozet.get("aracSayisi")).longValue());
        assertEquals(2L, ((Number) ozet.get("aktifArac")).longValue());
        assertEquals(0L, ((Number) ozet.get("bakimdaArac")).longValue());
        assertEquals(1L, ((Number) ozet.get("surucuSayisi")).longValue());
        assertEquals(0, new BigDecimal("4522.20").compareTo(dec(ozet.get("yakitTutari"))));
        assertEquals(0, new BigDecimal("3500").compareTo(dec(ozet.get("bakimTutari"))));
        assertEquals(0, new BigDecimal("300").compareTo(dec(ozet.get("masrafTutari"))));
        assertEquals(0, new BigDecimal("8322.20").compareTo(dec(ozet.get("toplamGider"))));
        // Bu ay gider: yakit y2 (2250, bugun) + dusuk km'li yakit (450, bugun) + bakim (3500, bugun) + masraf (300, bugun)
        // y1 tarih default bugun de olabilir; toplam = 4522.20 + 3500 + 300 = 8322.20 (tum yakitlar bugun)
        assertEquals(0, new BigDecimal("8322.20").compareTo(dec(ozet.get("buAyGider"))));

        // Raporlar: tum zamanlar
        Map<String, Object> rapor = filoService.raporlar(s1, null, null);
        Map<String, Object> rOzet = map(rapor.get("ozet"));
        assertEquals(2, ((Number) rOzet.get("aracSayisi")).intValue());
        assertEquals(0, new BigDecimal("4522.20").compareTo(dec(rOzet.get("yakitTutari"))));
        assertEquals(0, new BigDecimal("3500").compareTo(dec(rOzet.get("bakimTutari"))));
        assertEquals(0, new BigDecimal("300").compareTo(dec(rOzet.get("masrafTutari"))));
        assertEquals(0, new BigDecimal("8322.20").compareTo(dec(rOzet.get("toplamGider"))));
        // Arac1 km farki 500; arac2 0 -> toplam 500
        assertEquals(0, new BigDecimal("500").compareTo(dec(rOzet.get("toplamKm"))));
        assertEquals(0, new BigDecimal("20.00").compareTo(dec(rOzet.get("ortalamaTuketim"))));
        List<Map<String, Object>> aracBazli = liste(rapor, "aracBazli");
        assertEquals(2, aracBazli.size());
        // Plaka asc: 06XYZ99 once, 34 DEF 456 sonra
        assertEquals("06 XYZ 99", aracBazli.get(0).get("plaka"));
        assertEquals(0, BigDecimal.ZERO.compareTo(dec(aracBazli.get(0).get("toplamGider"))));
        assertEquals("34 DEF 456", aracBazli.get(1).get("plaka"));
        assertEquals(0, new BigDecimal("500").compareTo(dec(aracBazli.get(1).get("toplamKm"))));
        assertEquals(0, new BigDecimal("20.00").compareTo(dec(aracBazli.get(1).get("ortalamaTuketim"))));
        List<Map<String, Object>> aylik = liste(rapor, "aylik");
        assertEquals(1, aylik.size());
        assertEquals(YearMonth.now().toString(), aylik.get(0).get("ay"));
        assertEquals(0, new BigDecimal("8322.20").compareTo(dec(aylik.get(0).get("toplam"))));

        // Tarih filtreli rapor: gelecekteki bir ay -> veri yok
        Map<String, Object> bosRapor = filoService.raporlar(s1, LocalDate.now().plusMonths(1).toString(), null);
        assertEquals(0, BigDecimal.ZERO.compareTo(dec(map(bosRapor.get("ozet")).get("toplamGider"))));
        assertTrue(liste(bosRapor, "aylik").isEmpty());
        assertNull(map(bosRapor.get("ozet")).get("ortalamaTuketim"));
        // Gecmis bir aralik da bos
        Map<String, Object> gecmisRapor = filoService.raporlar(s1,
                LocalDate.now().minusMonths(2).toString(), LocalDate.now().minusMonths(1).toString());
        assertEquals(0, BigDecimal.ZERO.compareTo(dec(map(gecmisRapor.get("ozet")).get("toplamGider"))));

        // Secim listesi
        assertEquals(1, filoService.personeller(s1, "kadir").size());

        // Silme zinciri
        filoService.sigortaSil(s1, id(sigKasko.get("id")));
        assertThrows(BusinessException.class, () -> filoService.aracSil(s1, aracId));
        filoService.yakitSil(s1, yakit1Id);
        filoService.yakitSil(s1, yakit2Id);
        // Kalan 3. yakit (1200 km)
        filoService.yakitlar(s1, aracId, 0, 20).getContent().forEach(y -> filoService.yakitSil(s1, id(y.get("id"))));
        filoService.bakimSil(s1, bakimId);
        filoService.masrafSil(s1, masrafId);
        filoService.sigortalar(s1, aracId, 0, 20).getContent().forEach(s -> filoService.sigortaSil(s1, id(s.get("id"))));
        // Surucu bagli oldugu surece silinemez
        assertThrows(BusinessException.class, () -> filoService.aracSil(s1, aracId));
        filoService.surucuSil(s1, surucuId);
        Map<String, Object> aracSil = filoService.aracSil(s1, aracId);
        assertEquals("SILINDI", aracSil.get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> filoService.aracDetay(s1, aracId));
        Map<String, Object> arac2Sil = filoService.aracSil(s1, arac2Id);
        assertEquals("SILINDI", arac2Sil.get("durum"));
        // Bos raporlar
        assertEquals(0, filoService.raporlar(s1, null, null).get("aracBazli") instanceof List<?> l ? l.size() : -1);
    }
}

