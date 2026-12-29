package com.raspel.erp.repository;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.tedarik.RfqTedarikci;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.tedarik.RfqTedarikciRepository;
import com.raspel.erp.repository.tedarik.RfqTeklifRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import com.raspel.erp.service.servis.ServisService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.tedarik.CerceveAnlasmaService;
import com.raspel.erp.service.tedarik.EslesmeService;
import com.raspel.erp.service.tedarik.TedarikService;
import com.raspel.erp.service.tedarik.TedarikciPuanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
class ServisTedarikH2EntegrasyonTest {

    @Autowired private ServisService servisService;
    @Autowired private TedarikService tedarikService;
    @Autowired private CerceveAnlasmaService cerceveService;
    @Autowired private EslesmeService eslesmeService;
    @Autowired private TedarikciPuanService puanService;

    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private CariHesapRepository cariRepo;
    @Autowired private SatinalmaSiparisRepository siparisRepo;
    @Autowired private SatinalmaSiparisKalemRepository siparisKalemRepo;
    @Autowired private FaturaRepository faturaRepo;
    @Autowired private RfqTedarikciRepository rfqTedarikciRepo;
    @Autowired private RfqTeklifRepository rfqTeklifRepo;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger sayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        sayac.set(0);
        int yil = Year.now().getValue();
        when(seriNoServisi.servisNoUret(anyLong())).thenAnswer(inv ->
                "SRV-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.rfqNoUret(anyLong())).thenAnswer(inv ->
                "RFQ-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.cerceveAnlasmaNoUret(anyLong())).thenAnswer(inv ->
                "CSA-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
        when(seriNoServisi.satinalmaSiparisNoUret(anyLong())).thenAnswer(inv ->
                "SAS-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    private CariHesap cari(Long sirketId, String ad, String email, boolean aktif) {
        return cariRepo.save(CariHesap.builder()
                .sirketId(sirketId).ad(ad).email(email).telefon("05551234567")
                .aktif(aktif).bakiye(BigDecimal.ZERO).build());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> isEmri(Map<String, Object> sonuc) {
        return (Map<String, Object>) sonuc.get("isEmri");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> rfq(Map<String, Object> sonuc) {
        return (Map<String, Object>) sonuc.get("rfq");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> liste(Map<String, Object> sonuc, String key) {
        return (List<Map<String, Object>>) sonuc.get(key);
    }

    private long id(Object o) {
        return ((Number) o).longValue();
    }

    private BigDecimal dec(Object o) {
        return new BigDecimal(String.valueOf(o)).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private Map<String, Object> kalemBody(String aciklama, Object miktar, Object birim, Object hedefFiyat) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aciklama", aciklama);
        m.put("miktar", miktar);
        m.put("birim", birim);
        if (hedefFiyat != null) m.put("hedefFiyat", hedefFiyat);
        return m;
    }

    private Map<String, Object> rfqBody(String baslik, List<Map<String, Object>> kalemler, List<Long> cariler) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("baslik", baslik);
        b.put("aciklama", "RFQ aciklama");
        b.put("sonTeklifTarihi", LocalDate.now().plusDays(5).toString());
        b.put("kalemler", kalemler);
        b.put("tedarikciler", cariler);
        return b;
    }

    private Map<String, Object> teklifBody(List<Map<String, Object>> kalemler) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("paraBirimi", "TRY");
        b.put("gecerlilikTarihi", LocalDate.now().plusDays(10).toString());
        b.put("teslimSuresiGun", 3);
        b.put("notlar", "Teklif notu");
        b.put("kalemler", kalemler);
        return b;
    }

    private Map<String, Object> teklifKalem(long rfqKalemId, Object birimFiyat, Object kdv) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rfqKalemId", rfqKalemId);
        m.put("birimFiyat", birimFiyat);
        m.put("kdvOrani", kdv);
        m.put("markaModel", "Marka X");
        m.put("teslimSuresiGun", 2);
        return m;
    }

    private SatinalmaSiparis siparisOlustur(Long sirketId, CariHesap cari, String no,
                                            BigDecimal miktar, BigDecimal birimFiyat,
                                            BigDecimal teslimAlinan) {
        SatinalmaSiparis s = siparisRepo.save(SatinalmaSiparis.builder()
                .siparisNo(no).tarih(LocalDate.now()).cariHesapId(cari.getId())
                .durum("SIPARIS_VERILDI").araToplam(miktar.multiply(birimFiyat))
                .kdv(BigDecimal.ZERO).genelToplam(miktar.multiply(birimFiyat))
                .aciklama("test").sirketId(sirketId).paraBirimi("TRY").stokIslendi(false).build());
        siparisKalemRepo.save(SatinalmaSiparisKalem.builder()
                .siparisId(s.getId()).aciklama("Kalem").miktar(miktar).birim("ADET")
                .birimFiyat(birimFiyat).kdvOrani(new BigDecimal("20"))
                .tutar(miktar.multiply(birimFiyat))
                .teslimAlinanMiktar(teslimAlinan).build());
        return s;
    }

    private Fatura alisFatura(Long sirketId, Long siparisId, String no, BigDecimal genelToplam) {
        return faturaRepo.save(Fatura.builder()
                .faturaNumarasi(no).tarih(LocalDate.now())
                .tur(Fatura.FaturaTur.ALIS).durum(Fatura.FaturaDurum.KESILDI)
                .araToplam(genelToplam).kdv(BigDecimal.ZERO).genelToplam(genelToplam)
                .sirketId(sirketId).satinalmaSiparisId(siparisId).paraBirimi("TRY").build());
    }

    // ---------------------------------------------------------------- 1. Servis

    @Test
    void servisYasamDongusuSlaKalemToplamVeTenant() {
        Long s1 = 99601L;
        Long s2 = 99602L;
        Kullanici admin = kullanici(s1, "Servis Admin", "ADMIN");
        Kullanici teknisyen = kullanici(s1, "Teknisyen Ali", "USER");

        // Varsayilanlar: NORMAL -> sla 1440, durum YENI, olay OLUSTURULDU
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("baslik", "Laptop acilmiyor");
        body.put("aciklama", "Guc yok");
        body.put("musteriAd", "Musteri A");
        body.put("cihazAdi", "Laptop");
        Map<String, Object> sonuc = servisService.olustur(s1, admin.getId(), body);
        Map<String, Object> emri = isEmri(sonuc);
        long id1 = id(emri.get("id"));
        assertTrue(String.valueOf(emri.get("isEmriNo")).matches("SRV-\\d{4}-\\d{6}"));
        assertEquals("YENI", emri.get("durum"));
        assertEquals("NORMAL", emri.get("oncelik"));
        assertEquals(1440, ((Number) emri.get("slaDakika")).intValue());
        assertNotNull(emri.get("slaHedef"));
        assertFalse((Boolean) emri.get("gecikmis"));
        List<Map<String, Object>> olaylar = liste(sonuc, "olaylar");
        assertEquals(1, olaylar.size());
        assertEquals("OLUSTURULDU", olaylar.get(0).get("tur"));
        assertEquals("Servis Admin", olaylar.get(0).get("kullaniciAd"));

        // Atanan + randevu varsa PLANLANDI; ACIL -> 60 dk
        Map<String, Object> body2 = new LinkedHashMap<>();
        body2.put("baslik", "Sunucu arizasi");
        body2.put("oncelik", "ACIL");
        body2.put("atananKullaniciId", teknisyen.getId());
        // Gece yarısına yakın koşularda +1 saat ertesi güne taşıp "bugün"
        // sayımını bozmasın diye randevu her zaman bugün 23:59'a sabitlenir.
        body2.put("randevuBaslangic", LocalDate.now().atTime(23, 59).toString());
        Map<String, Object> sonuc2 = servisService.olustur(s1, admin.getId(), body2);
        Map<String, Object> emri2 = isEmri(sonuc2);
        long id2 = id(emri2.get("id"));
        assertEquals("PLANLANDI", emri2.get("durum"));
        assertEquals(60, ((Number) emri2.get("slaDakika")).intValue());
        assertEquals("Teknisyen Ali", emri2.get("atananAd"));

        // Ozret
        Map<String, Object> ozet = servisService.ozet(s1);
        assertEquals(2L, ((Number) ozet.get("acik")).longValue());
        assertEquals(1L, ((Number) ozet.get("planlanan")).longValue());
        assertEquals(2L, ((Number) ozet.get("toplam")).longValue());
        assertEquals(1L, ((Number) ozet.get("bugun")).longValue());

        // Kalemler
        Map<String, Object> k1 = new LinkedHashMap<>();
        k1.put("tur", "HIZMET");
        k1.put("aciklama", "Tamir isciligi");
        k1.put("adet", 2);
        k1.put("birimFiyat", 100);
        k1.put("kdvOrani", 20);
        sonuc = servisService.kalemEkle(s1, id1, k1);
        Map<String, Object> k2 = new LinkedHashMap<>();
        k2.put("tur", "PARCA");
        k2.put("stokId", 999L);
        k2.put("aciklama", "Ekran karti");
        k2.put("adet", 1);
        k2.put("birimFiyat", 50);
        k2.put("kdvOrani", 10);
        sonuc = servisService.kalemEkle(s1, id1, k2);
        List<Map<String, Object>> kalemler = liste(sonuc, "kalemler");
        assertEquals(2, kalemler.size());
        assertEquals(new BigDecimal("240.00"), dec(kalemler.get(0).get("toplam")));
        assertEquals(new BigDecimal("55.00"), dec(kalemler.get(1).get("toplam")));
        assertEquals(false, kalemler.get(0).get("stokDusuldu"));

        // Gecersiz durum gecisi YENI -> SAHADA
        Map<String, Object> durumBody = new LinkedHashMap<>();
        durumBody.put("durum", "SAHADA");
        Map<String, Object> gecersizDurum = durumBody;
        assertThrows(BusinessException.class, () -> servisService.durumDegistir(s1, admin.getId(), id1, gecersizDurum));

        // Gecerli akis: YENI -> PLANLANDI -> YOLDA -> SAHADA -> TAMAMLANDI
        Map<String, Object> guncelle = new LinkedHashMap<>();
        guncelle.put("baslik", "Laptop acilmiyor");
        guncelle.put("oncelik", "NORMAL");
        guncelle.put("slaDakika", 30);
        Map<String, Object> guncel = servisService.guncelle(s1, admin.getId(), id1, guncelle);
        LocalDateTime yeniHedef = (LocalDateTime) isEmri(guncel).get("slaHedef");
        assertNotNull(yeniHedef);
        assertEquals(30, ((Number) isEmri(guncel).get("slaDakika")).intValue());
        assertTrue(yeniHedef.isBefore(LocalDateTime.now().plusMinutes(31)));

        durumBody = new LinkedHashMap<>();
        durumBody.put("durum", "PLANLANDI");
        sonuc = servisService.durumDegistir(s1, admin.getId(), id1, durumBody);
        assertEquals("PLANLANDI", isEmri(sonuc).get("durum"));
        durumBody = new LinkedHashMap<>();
        durumBody.put("durum", "YOLDA");
        servisService.durumDegistir(s1, admin.getId(), id1, durumBody);
        durumBody = new LinkedHashMap<>();
        durumBody.put("durum", "SAHADA");
        servisService.durumDegistir(s1, admin.getId(), id1, durumBody);
        durumBody = new LinkedHashMap<>();
        durumBody.put("durum", "TAMAMLANDI");
        durumBody.put("aciklama", "Onarim tamamlandi");
        sonuc = servisService.durumDegistir(s1, admin.getId(), id1, durumBody);
        Map<String, Object> tamam = isEmri(sonuc);
        assertEquals("TAMAMLANDI", tamam.get("durum"));
        assertNotNull(tamam.get("tamamlanmaTarihi"));
        assertEquals(new BigDecimal("295.00"), dec(tamam.get("ucret")));
        List<Map<String, Object>> sonOlaylar = liste(sonuc, "olaylar");
        Map<String, Object> sonOlay = sonOlaylar.get(sonOlaylar.size() - 1);
        assertEquals("TAMAMLANDI", sonOlay.get("tur"));
        assertEquals("Onarim tamamlandi", sonOlay.get("aciklama"));

        // Tamamlanmis is emrine kalem eklenemez / guncellenemez
        assertThrows(BusinessException.class, () -> servisService.kalemEkle(s1, id1, k1));
        assertThrows(BusinessException.class, () -> servisService.guncelle(s1, admin.getId(), id1, guncelle));

        // Kalem silme (aktif olan id2 uzerinde)
        servisService.kalemEkle(s1, id2, k1);
        Map<String, Object> detay2 = servisService.detay(s1, id2);
        long kalemId = id(liste(detay2, "kalemler").get(0).get("id"));
        Map<String, Object> silSonuc = servisService.kalemSil(s1, id2, kalemId);
        assertTrue(liste(silSonuc, "kalemler").isEmpty());

        // Tenant izolasyonu
        assertThrows(ResourceNotFoundException.class, () -> servisService.detay(s2, id1));
        assertThrows(ResourceNotFoundException.class, () -> servisService.kalemSil(s2, id1, kalemId));
        Page<Map<String, Object>> s2Liste = servisService.isEmirleri(s2, null, null, null, null, 0, 20);
        assertTrue(s2Liste.getContent().isEmpty());

        // Filtre / arama
        Page<Map<String, Object>> arama = servisService.isEmirleri(s1, "PLANLANDI", "ACIL", "Sunucu", null, 0, 20);
        assertEquals(1, arama.getTotalElements());

        List<Map<String, Object>> kullanicilar = servisService.kullanicilar(s1);
        assertEquals(2, kullanicilar.size());
    }

    // ---------------------------------------------------------------- 2. RFQ + public teklif + siparise donusum

    @Test
    void rfqGonderPublicTeklifSecimSipariseDonusumVeHataDurumlari() {
        Long s1 = 99603L;
        Long s2 = 99604L;
        Kullanici admin = kullanici(s1, "Tedarik Admin", "ADMIN");
        CariHesap c1 = cari(s1, "Tedarikci Bir", "bir@example.com", true);
        CariHesap c2 = cari(s1, "Tedarikci Iki", "iki@example.com", true);
        CariHesap c3 = cari(s1, "Tedarikci Uc", "uc@example.com", true);
        CariHesap digerCari = cari(s2, "Baska Sirket Cari", "x@example.com", true);

        // En az 1 kalem + 1 tedarikci zorunlu
        assertThrows(BusinessException.class, () -> tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("Bos", List.of(), List.of(c1.getId()))));
        assertThrows(BusinessException.class, () -> tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("Bos", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of())));
        // Baska sirket carisi reddedilir
        assertThrows(BusinessException.class, () -> tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("Yabanci", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of(digerCari.getId()))));

        List<Map<String, Object>> kalemler = List.of(
                kalemBody("Kalem A", 2, "ADET", 90),
                kalemBody("Kalem B", 1, "ADET", 40));
        Map<String, Object> rfqSonuc = tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("RFQ Test", kalemler, List.of(c1.getId(), c2.getId())));
        Map<String, Object> r = rfq(rfqSonuc);
        long rfqId = id(r.get("id"));
        assertTrue(String.valueOf(r.get("rfqNo")).matches("RFQ-\\d{4}-\\d{6}"));
        assertEquals("TASLAK", r.get("durum"));
        assertEquals("Tedarik Admin", r.get("olusturanAd"));
        List<Map<String, Object>> rk = liste(rfqSonuc, "kalemler");
        assertEquals(2, rk.size());
        long rk1 = id(rk.get(0).get("id"));
        long rk2 = id(rk.get(1).get("id"));
        List<Map<String, Object>> tedarikciler = liste(rfqSonuc, "tedarikciler");
        assertEquals(2, tedarikciler.size());
        String token1 = String.valueOf(tedarikciler.get(0).get("teklifLinki"));
        assertTrue(token1.startsWith("/tedarik/teklif/"));
        String tok1 = token1.substring("/tedarik/teklif/".length());
        String tok2 = String.valueOf(tedarikciler.get(1).get("teklifLinki")).substring("/tedarik/teklif/".length());
        assertTrue(liste(rfqSonuc, "teklifler").isEmpty());

        // Public GET: TASLAK iken teklif verilemez
        Map<String, Object> pubTaslak = tedarikService.publicTeklif(tok1);
        assertEquals(false, pubTaslak.get("teklifVerilebilir"));
        assertNull(pubTaslak.get("teklif"));
        assertEquals("Tedarikci Bir", ((Map<?, ?>) pubTaslak.get("tedarikci")).get("cariAd"));
        assertEquals(2, ((List<?>) pubTaslak.get("kalemler")).size());

        // Token yoksa 404
        assertThrows(ResourceNotFoundException.class, () -> tedarikService.publicTeklif("yok-token"));

        // TASLAK iken public POST 400
        assertThrows(BusinessException.class, () -> tedarikService.publicTeklifVer(tok1,
                teklifBody(List.of(teklifKalem(id(rk.get(0).get("id")), 100, 20),
                        teklifKalem(id(rk.get(1).get("id")), 50, 20)))));

        // Guncelle: mevcut tedarikci token korunur, yeni c3 eklenir
        Map<String, Object> guncelleBody = rfqBody("RFQ Test Guncel", List.of(
                kalemBody("Kalem A", 2, "ADET", 85),
                kalemBody("Kalem B", 1, "ADET", 40)), List.of(c1.getId(), c3.getId()));
        Map<String, Object> guncelSonuc = tedarikService.rfqGuncelle(s1, rfqId, guncelleBody);
        List<Map<String, Object>> yeniTedarikciler = liste(guncelSonuc, "tedarikciler");
        assertEquals(2, yeniTedarikciler.size());
        Map<String, Object> c1Row = yeniTedarikciler.stream()
                .filter(m -> id(m.get("cariId")) == c1.getId()).findFirst().orElseThrow();
        assertEquals(token1, c1Row.get("teklifLinki"));
        List<Map<String, Object>> yeniKalemler = liste(guncelSonuc, "kalemler");
        rk1 = id(yeniKalemler.get(0).get("id"));
        rk2 = id(yeniKalemler.get(1).get("id"));

        // Gonder
        Map<String, Object> gonderilen = tedarikService.rfqGonder(s1, admin.getId(), rfqId);
        assertEquals("TEKLIF_TOPLANIYOR", rfq(gonderilen).get("durum"));
        List<Map<String, Object>> gTedarikciler = liste(gonderilen, "tedarikciler");
        for (Map<String, Object> t : gTedarikciler) assertNotNull(t.get("gonderimTarihi"));
        String c1Token = String.valueOf(gTedarikciler.get(0).get("teklifLinki")).substring("/tedarik/teklif/".length());
        String c3Token = String.valueOf(gTedarikciler.get(1).get("teklifLinki")).substring("/tedarik/teklif/".length());

        // Public GET uygun
        Map<String, Object> pub = tedarikService.publicTeklif(c1Token);
        assertEquals(true, pub.get("teklifVerilebilir"));

        // Eksik kalem reddedilir
        long guncelRk1 = rk1;
        assertThrows(BusinessException.class, () -> tedarikService.publicTeklifVer(c1Token,
                teklifBody(List.of(teklifKalem(guncelRk1, 100, 20)))));

        // Gecerli teklif: 2*100*1.2=240 + 1*50*1.1=55 => 295.00
        Map<String, Object> teklifSonuc = tedarikService.publicTeklifVer(c1Token,
                teklifBody(List.of(teklifKalem(rk1, 100, 20), teklifKalem(rk2, 50, 10))));
        assertEquals(new BigDecimal("295.00"), dec(teklifSonuc.get("genelToplam")));
        assertEquals("VERILDI", teklifSonuc.get("durum"));
        long teklif1Id = id(teklifSonuc.get("teklifId"));

        // Upsert: ikinci teklif gonderimi ayni kaydi gunceller
        Map<String, Object> teklifSonuc2 = tedarikService.publicTeklifVer(c1Token,
                teklifBody(List.of(teklifKalem(rk1, 90, 20), teklifKalem(rk2, 40, 10))));
        assertEquals(teklif1Id, id(teklifSonuc2.get("teklifId")));
        // 2*90*1.2=216 + 1*40*1.1=44 => 260.00
        assertEquals(new BigDecimal("260.00"), dec(teklifSonuc2.get("genelToplam")));
        RfqTedarikci davet1 = rfqTedarikciRepo.findByToken(tok1).orElseThrow();
        // Not: guncelleme sonrasi c1 token korundu; davet1 token == c1Token
        assertEquals("TEKLIF_VERILDI", davet1.getDurum());
        assertNotNull(davet1.getTeklifVermeTarihi());

        // Ikinci tedarikci teklifi
        Map<String, Object> teklifC3 = tedarikService.publicTeklifVer(c3Token,
                teklifBody(List.of(teklifKalem(rk1, 120, 20), teklifKalem(rk2, 60, 10))));
        long teklif2Id = id(teklifC3.get("teklifId"));
        // 2*120*1.2=288 + 1*60*1.1=66 => 354
        assertEquals(new BigDecimal("354.00"), dec(teklifC3.get("genelToplam")));

        // Public GET mevcut teklifi dondurur
        Map<String, Object> pubAfter = tedarikService.publicTeklif(c1Token);
        assertNotNull(pubAfter.get("teklif"));
        assertEquals(new BigDecimal("260.00"), dec(((Map<?, ?>) pubAfter.get("teklif")).get("genelToplam")));

        // Detay: 2 teklif
        Map<String, Object> detay = tedarikService.rfqDetay(s1, rfqId);
        List<Map<String, Object>> teklifler = liste(detay, "teklifler");
        assertEquals(2, teklifler.size());
        Map<String, Object> teklif1 = teklifler.stream().filter(t -> id(t.get("id")) == teklif1Id).findFirst().orElseThrow();
        assertEquals(2, ((List<?>) teklif1.get("kalemler")).size());
        assertEquals("Tedarikci Bir", teklif1.get("cariAd"));

        // Listede en iyi toplam = 260
        Page<Map<String, Object>> rfqListe = tedarikService.rfqListe(s1, "TEKLIF_TOPLANIYOR", "RFQ Test", 0, 20);
        assertEquals(1, rfqListe.getTotalElements());
        assertEquals(new BigDecimal("260.00"), dec(rfqListe.getContent().get(0).get("enIyiToplam")));
        assertEquals(2, ((Number) rfqListe.getContent().get(0).get("tedarikciSayisi")).intValue());
        assertEquals(2, ((Number) rfqListe.getContent().get(0).get("teklifSayisi")).intValue());

        // Teklif sec: birinci kazansin
        Map<String, Object> secBody = new LinkedHashMap<>();
        secBody.put("teklifId", teklif1Id);
        Map<String, Object> secilen = tedarikService.rfqTeklifSec(s1, rfqId, secBody);
        assertEquals("DEGERLENDIRME", rfq(secilen).get("durum"));
        for (Map<String, Object> t : liste(secilen, "teklifler")) {
            if (id(t.get("id")) == teklif1Id) assertEquals("KAZANDI", t.get("durum"));
            else assertEquals("KAYBETTI", t.get("durum"));
        }
        // Ayni teklifi tekrar secmek 400 (artik VERILDI degil)
        assertThrows(BusinessException.class, () -> tedarikService.rfqTeklifSec(s1, rfqId, secBody));

        // Siparise donustur
        Map<String, Object> donusum = tedarikService.rfqSipariseDonustur(s1, admin.getId(), rfqId, null);
        long siparisId = id(donusum.get("siparisId"));
        assertTrue(String.valueOf(donusum.get("siparisNo")).matches("SAS-\\d{4}-\\d{6}"));
        SatinalmaSiparis siparis = siparisRepo.findById(siparisId).orElseThrow();
        assertEquals("SIPARIS_VERILDI", siparis.getDurum());
        assertEquals(c1.getId(), siparis.getCariHesapId());
        assertEquals(s1, siparis.getSirketId());
        // 260 toplam: net 216+40=256, kdv 24 => 280? teklif toplami 216+44=260; net=180+40=220, kdv=36+4=40
        assertEquals(new BigDecimal("220.00"), siparis.getAraToplam());
        assertEquals(new BigDecimal("40.00"), siparis.getKdv());
        assertEquals(new BigDecimal("260.00"), siparis.getGenelToplam());
        assertEquals("RFQ: " + rfq(secilen).get("rfqNo") + " - RFQ Test Guncel", siparis.getAciklama());
        assertEquals("TRY", siparis.getParaBirimi());
        assertEquals(false, siparis.getStokIslendi());
        List<SatinalmaSiparisKalem> spKalemler = siparisKalemRepo.findBySiparisId(siparisId);
        assertEquals(2, spKalemler.size());
        assertEquals(new BigDecimal("180.00"), spKalemler.get(0).getTutar());
        assertEquals(0, spKalemler.get(0).getTeslimAlinanMiktar().signum());
        assertEquals("ADET", spKalemler.get(0).getBirim());

        // Siparise donusturulmus RFQ tekrar donusturulemez
        assertThrows(BusinessException.class, () -> tedarikService.rfqSipariseDonustur(s1, admin.getId(), rfqId, null));

        // Detayda teklifLinki null olur (SIPARISE_DONUSTU)
        Map<String, Object> detaySon = tedarikService.rfqDetay(s1, rfqId);
        for (Map<String, Object> t : liste(detaySon, "tedarikciler")) assertNull(t.get("teklifLinki"));
        assertEquals("SIPARISE_DONUSTU", rfq(detaySon).get("durum"));

        // Teklif secilmeden siparise donusturme 400
        Map<String, Object> rfq2 = tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("RFQ Ikinci", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of(c1.getId())));
        long rfq2Id = id(rfq(rfq2).get("id"));
        tedarikService.rfqGonder(s1, admin.getId(), rfq2Id);
        assertThrows(BusinessException.class, () -> tedarikService.rfqSipariseDonustur(s1, admin.getId(), rfq2Id, null));

        // Iptal
        Map<String, Object> iptal = tedarikService.rfqIptal(s1, rfq2Id);
        assertEquals("IPTAL", rfq(iptal).get("durum"));
        for (Map<String, Object> t : liste(iptal, "tedarikciler")) assertNull(t.get("teklifLinki"));
        assertThrows(BusinessException.class, () -> tedarikService.rfqGonder(s1, admin.getId(), rfq2Id));
        assertThrows(BusinessException.class, () -> tedarikService.rfqIptal(s1, rfq2Id));

        // Silme: sadece TASLAK
        Map<String, Object> rfq3 = tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("RFQ Silinecek", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of(c1.getId())));
        long rfq3Id = id(rfq(rfq3).get("id"));
        Map<String, Object> sil = tedarikService.rfqSil(s1, rfq3Id);
        assertEquals("SILINDI", sil.get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> tedarikService.rfqDetay(s1, rfq3Id));
        assertThrows(BusinessException.class, () -> tedarikService.rfqSil(s1, rfqId));

        // Ozet ve tenant
        Map<String, Object> ozet = tedarikService.rfqOzet(s1);
        assertEquals(1L, ((Number) ozet.get("sipariseDonustu")).longValue());
        assertEquals(1L, ((Number) ozet.get("iptal")).longValue());
        assertThrows(ResourceNotFoundException.class, () -> tedarikService.rfqDetay(s2, rfqId));

        // cariler arama
        List<Map<String, Object>> cariler = tedarikService.cariler(s1, "Tedarikci");
        assertEquals(3, cariler.size());
        List<Map<String, Object>> cariler2 = tedarikService.cariler(s1, "Bir");
        assertEquals(1, cariler2.size());
        assertEquals("bir@example.com", cariler2.get(0).get("email"));
    }

    @Test
    void publicTeklifSureDolanRfqReddedilir() {
        Long s1 = 99605L;
        Kullanici admin = kullanici(s1, "Sure Admin", "ADMIN");
        CariHesap c1 = cari(s1, "Sure Tedarikci", "sure@example.com", true);
        Map<String, Object> body = rfqBody("Suresi Dolan", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of(c1.getId()));
        body.put("sonTeklifTarihi", LocalDate.now().minusDays(1).toString());
        Map<String, Object> rfqSonuc = tedarikService.rfqOlustur(s1, admin.getId(), body);
        long rfqId = id(rfq(rfqSonuc).get("id"));
        Map<String, Object> gonderilen = tedarikService.rfqGonder(s1, admin.getId(), rfqId);
        String token = String.valueOf(liste(gonderilen, "tedarikciler").get(0).get("teklifLinki"))
                .substring("/tedarik/teklif/".length());
        Map<String, Object> pub = tedarikService.publicTeklif(token);
        assertEquals(false, pub.get("teklifVerilebilir"));
        assertTrue(String.valueOf(pub.get("durumMesaji")).contains("suresi"));
        long rkId = id(liste(gonderilen, "kalemler").get(0).get("id"));
        assertThrows(BusinessException.class, () -> tedarikService.publicTeklifVer(token,
                teklifBody(List.of(teklifKalem(rkId, 10, 20)))));
    }

    // ---------------------------------------------------------------- 3. Cerceve anlasma

    @Test
    void cerceveAnlasmaCrudKullanimLimitiVeKullanimKoruma() {
        Long s1 = 99606L;
        Long s2 = 99607L;
        Kullanici admin = kullanici(s1, "Cerceve Admin", "ADMIN");
        CariHesap c1 = cari(s1, "Cerceve Tedarikci", "cerceve@example.com", true);
        CariHesap diger = cari(s2, "Diger Cerceve", "d@example.com", true);

        Map<String, Object> kalem = new LinkedHashMap<>();
        kalem.put("stokId", 5L);
        kalem.put("aciklama", "Cimento 50kg");
        kalem.put("birim", "TORBA");
        kalem.put("birimFiyat", 100);
        kalem.put("kdvOrani", 20);
        kalem.put("miktarLimiti", 10);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("cariId", c1.getId());
        body.put("baslik", "Yillik Cimento Anlasmasi");
        body.put("aciklama", "Cerceve aciklama");
        body.put("baslangicTarihi", LocalDate.now().toString());
        body.put("bitisTarihi", LocalDate.now().plusYears(1).toString());
        body.put("paraBirimi", "TRY");
        body.put("limitTutar", 5000);
        body.put("kalemler", List.of(kalem));

        // Yabanci cari reddi
        Map<String, Object> yabanci = new LinkedHashMap<>(body);
        yabanci.put("cariId", diger.getId());
        assertThrows(BusinessException.class, () -> cerceveService.olustur(s1, admin.getId(), yabanci));

        Map<String, Object> sonuc = cerceveService.olustur(s1, admin.getId(), body);
        Map<String, Object> anlasma = (Map<String, Object>) sonuc.get("anlasma");
        long anlasmaId = id(anlasma.get("id"));
        assertTrue(String.valueOf(anlasma.get("anlasmaNo")).matches("CSA-\\d{4}-\\d{6}"));
        assertEquals("AKTIF", anlasma.get("durum"));
        assertEquals("Cerceve Tedarikci", anlasma.get("cariAd"));
        assertEquals(1, ((Number) anlasma.get("kalemSayisi")).intValue());
        assertEquals(new BigDecimal("0.00"), dec(anlasma.get("kullanilanTutar")));
        List<Map<String, Object>> kalemler = liste(sonuc, "kalemler");
        long kalemId = id(kalemler.get(0).get("id"));
        assertEquals(0, dec(kalemler.get(0).get("kullanilanMiktar")).signum());
        assertEquals(true, kalemler.get(0).get("aktif"));

        // Kullanim 0/negatif reddi
        Map<String, Object> kBody = new LinkedHashMap<>();
        kBody.put("miktar", 0);
        assertThrows(BusinessException.class,
                () -> cerceveService.kullanimEkle(s1, anlasmaId, kalemId, kBody));

        // Kullanim 3
        kBody.put("miktar", 3);
        Map<String, Object> kullanilan = cerceveService.kullanimEkle(s1, anlasmaId, kalemId, kBody);
        assertEquals(new BigDecimal("3.00"), dec(liste(kullanilan, "kalemler").get(0).get("kullanilanMiktar")));
        assertEquals(new BigDecimal("300.00"),
                dec(((Map<String, Object>) kullanilan.get("anlasma")).get("kullanilanTutar")));

        // Limit asimi 8 -> 3+8=11 > 10
        kBody.put("miktar", 8);
        assertThrows(BusinessException.class, () -> cerceveService.kullanimEkle(s1, anlasmaId, kalemId, kBody));

        // Guncelle: aciklama eslesmesiyle kullanim korunur, fiyat degisir
        Map<String, Object> guncelKalem = new LinkedHashMap<>();
        guncelKalem.put("aciklama", "Cimento 50kg");
        guncelKalem.put("birim", "TORBA");
        guncelKalem.put("birimFiyat", 120);
        guncelKalem.put("kdvOrani", 20);
        guncelKalem.put("miktarLimiti", 10);
        Map<String, Object> guncelBody = new LinkedHashMap<>();
        guncelBody.put("cariId", c1.getId());
        guncelBody.put("baslik", "Yillik Cimento Anlasmasi Guncel");
        guncelBody.put("baslangicTarihi", LocalDate.now().toString());
        guncelBody.put("bitisTarihi", LocalDate.now().plusYears(1).toString());
        guncelBody.put("paraBirimi", "TRY");
        guncelBody.put("limitTutar", 6000);
        guncelBody.put("kalemler", List.of(guncelKalem));
        // ikinci kalem ekle
        Map<String, Object> yeniKalem = new LinkedHashMap<>();
        yeniKalem.put("aciklama", "Kum");
        yeniKalem.put("birim", "TON");
        yeniKalem.put("birimFiyat", 50);
        yeniKalem.put("kdvOrani", 20);
        guncelBody.put("kalemler", List.of(guncelKalem, yeniKalem));
        Map<String, Object> guncelSonuc = cerceveService.guncelle(s1, anlasmaId, guncelBody);
        Map<String, Object> guncelAnlasma = (Map<String, Object>) guncelSonuc.get("anlasma");
        assertEquals("AKTIF", guncelAnlasma.get("durum"));
        assertEquals("Yillik Cimento Anlasmasi Guncel", guncelAnlasma.get("baslik"));
        List<Map<String, Object>> guncelKalemler = liste(guncelSonuc, "kalemler");
        assertEquals(2, guncelKalemler.size());
        Map<String, Object> korunan = guncelKalemler.stream()
                .filter(k -> "Cimento 50kg".equals(k.get("aciklama"))).findFirst().orElseThrow();
        assertEquals(new BigDecimal("3.00"), dec(korunan.get("kullanilanMiktar")));
        assertEquals(new BigDecimal("120.00"), dec(korunan.get("birimFiyat")));
        // 3*120=360
        assertEquals(new BigDecimal("360.00"), dec(((Map<String, Object>) guncelSonuc.get("anlasma")).get("kullanilanTutar")));

        // Listeleme ve arama (cari adi ile)
        Page<Map<String, Object>> lCariAd = cerceveService.liste(s1, "AKTIF", "Cerceve Tedarikci", 0, 20);
        assertEquals(1, lCariAd.getTotalElements());
        Page<Map<String, Object>> lDig = cerceveService.liste(s1, null, null, 0, 20);
        assertEquals(1, lDig.getTotalElements());
        assertTrue(cerceveService.liste(s2, null, null, 0, 20).getContent().isEmpty());

        // Tenant
        assertThrows(ResourceNotFoundException.class, () -> cerceveService.detay(s2, anlasmaId));

        // Iptal -> kullanim engellenir
        Map<String, Object> silSonuc = cerceveService.sil(s1, anlasmaId);
        assertEquals("IPTAL", ((Map<String, Object>) silSonuc.get("anlasma")).get("durum"));
        kBody.put("miktar", 1);
        assertThrows(BusinessException.class, () -> cerceveService.kullanimEkle(s1, anlasmaId, kalemId, kBody));
    }

    // ---------------------------------------------------------------- 4. 3'lu eslesme

    @Test
    void eslesmeDurumlariBekliyorKismiEslestiFarkliVeOzet() {
        Long s1 = 99608L;
        Long s2 = 99609L;
        CariHesap c1 = cari(s1, "Eslesme Tedarikci", "e@example.com", true);

        // 1) BEKLIYOR: teslim yok, fatura yok
        SatinalmaSiparis sp1 = siparisOlustur(s1, c1, "SAS-ES-0001",
                new BigDecimal("10"), new BigDecimal("100"), BigDecimal.ZERO);
        // 2) KISMI: kismi teslim, fatura yok
        SatinalmaSiparis sp2 = siparisOlustur(s1, c1, "SAS-ES-0002",
                new BigDecimal("10"), new BigDecimal("100"), new BigDecimal("4"));
        // 3) ESLESTI: tam teslim + fatura esit (tolerans icinde)
        SatinalmaSiparis sp3 = siparisOlustur(s1, c1, "SAS-ES-0003",
                new BigDecimal("10"), new BigDecimal("100"), new BigDecimal("10"));
        alisFatura(s1, sp3.getId(), "FTR-ES-0003", new BigDecimal("1000.50"));
        // 4) FARKLI: tam teslim + fatura cok farkli
        SatinalmaSiparis sp4 = siparisOlustur(s1, c1, "SAS-ES-0004",
                new BigDecimal("10"), new BigDecimal("100"), new BigDecimal("10"));
        alisFatura(s1, sp4.getId(), "FTR-ES-0004", new BigDecimal("1500.00"));

        // Diger sirket siparisi (tenant) ve IPTAL siparis
        SatinalmaSiparis diger = siparisOlustur(s2, cari(s2, "Diger", "d@example.com", true),
                "SAS-ES-0005", new BigDecimal("1"), new BigDecimal("10"), BigDecimal.ZERO);
        SatinalmaSiparis iptal = siparisRepo.save(SatinalmaSiparis.builder()
                .siparisNo("SAS-ES-IPTAL").tarih(LocalDate.now()).cariHesapId(c1.getId())
                .durum("IPTAL").araToplam(BigDecimal.TEN).kdv(BigDecimal.ZERO).genelToplam(BigDecimal.TEN)
                .sirketId(s1).paraBirimi("TRY").stokIslendi(false).build());

        Page<Map<String, Object>> tumu = eslesmeService.eslesme(s1, null, null, 0, 20);
        assertEquals(4, tumu.getTotalElements());
        Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> m : tumu.getContent()) byId.put(id(m.get("siparisId")), m);

        Map<String, Object> r1 = byId.get(sp1.getId());
        assertEquals("BEKLIYOR", r1.get("durum"));
        assertEquals("YOK", r1.get("teslimDurumu"));
        assertEquals(0, dec(r1.get("teslimTutar")).signum());
        assertEquals(0, dec(r1.get("faturaTutar")).signum());
        assertEquals(0, ((Number) r1.get("faturaSayisi")).intValue());
        assertEquals(new BigDecimal("-1000.00"), dec(r1.get("fark")));
        assertEquals("Eslesme Tedarikci", r1.get("cariAd"));

        Map<String, Object> r2 = byId.get(sp2.getId());
        assertEquals("KISMI", r2.get("durum"));
        assertEquals("KISMI", r2.get("teslimDurumu"));
        assertEquals(new BigDecimal("400.00"), dec(r2.get("teslimTutar")));

        Map<String, Object> r3 = byId.get(sp3.getId());
        assertEquals("ESLESTI", r3.get("durum"));
        assertEquals("TAM", r3.get("teslimDurumu"));
        assertEquals(new BigDecimal("1000.00"), dec(r3.get("teslimTutar")));
        assertEquals(new BigDecimal("1000.50"), dec(r3.get("faturaTutar")));
        assertEquals(new BigDecimal("0.50"), dec(r3.get("fark")));
        assertEquals(1, ((Number) r3.get("faturaSayisi")).intValue());
        assertEquals(1, ((List<?>) r3.get("faturalar")).size());

        Map<String, Object> r4 = byId.get(sp4.getId());
        assertEquals("FARKLI", r4.get("durum"));
        assertEquals(new BigDecimal("500.00"), dec(r4.get("fark")));

        // Ozet
        Map<String, Object> ozet = eslesmeService.ozet(s1);
        assertEquals(1L, ((Number) ozet.get("bekliyor")).longValue());
        assertEquals(1L, ((Number) ozet.get("kismi")).longValue());
        assertEquals(1L, ((Number) ozet.get("eslesti")).longValue());
        assertEquals(1L, ((Number) ozet.get("farkli")).longValue());
        assertEquals(4L, ((Number) ozet.get("toplam")).longValue());

        // Durum filtresi
        Page<Map<String, Object>> sadeceFarkli = eslesmeService.eslesme(s1, "FARKLI", null, 0, 20);
        assertEquals(1, sadeceFarkli.getTotalElements());
        assertEquals(sp4.getId(), id(sadeceFarkli.getContent().get(0).get("siparisId")));

        // q aramasi (cari adi ve siparis no)
        Page<Map<String, Object>> qCari = eslesmeService.eslesme(s1, null, "eslesme tedarikci", 0, 20);
        assertEquals(4, qCari.getTotalElements());
        Page<Map<String, Object>> qNo = eslesmeService.eslesme(s1, null, "0003", 0, 20);
        assertEquals(1, qNo.getTotalElements());

        // Sayfalama
        Page<Map<String, Object>> sayfa = eslesmeService.eslesme(s1, null, null, 1, 2);
        assertEquals(4, sayfa.getTotalElements());
        assertEquals(2, sayfa.getContent().size());

        // Tenant izolasyonu
        Page<Map<String, Object>> s2Liste = eslesmeService.eslesme(s2, null, null, 0, 20);
        assertEquals(1, s2Liste.getTotalElements());
        assertEquals(diger.getId(), id(s2Liste.getContent().get(0).get("siparisId")));
    }

    // ---------------------------------------------------------------- 5. Tedarikci puanlari

    @Test
    void tedarikciPuanlariVeTedarikciOzeti() {
        Long s1 = 99610L;
        Long s2 = 99611L;
        Kullanici admin = kullanici(s1, "Puan Admin", "ADMIN");
        CariHesap c1 = cari(s1, "Puanli Tedarikci", "p@example.com", true);
        CariHesap c2 = cari(s1, "Ikincil Tedarikci", "i@example.com", true);
        CariHesap diger = cari(s2, "Yabanci Puan", "y@example.com", true);
        cari(s1, "Pasif Cari", "pasif@example.com", false);

        // c1 icin siparis + rfq daveti (kazandi) + puanlar
        siparisOlustur(s1, c1, "SAS-PUAN-1", new BigDecimal("1"), new BigDecimal("100"), BigDecimal.ZERO);
        Map<String, Object> rfqSonuc = tedarikService.rfqOlustur(s1, admin.getId(),
                rfqBody("Puan RFQ", List.of(kalemBody("Kalem", 1, "ADET", null)), List.of(c1.getId(), c2.getId())));
        long rfqId = id(rfq(rfqSonuc).get("id"));
        tedarikService.rfqGonder(s1, admin.getId(), rfqId);
        Map<String, Object> gonderilen = tedarikService.rfqDetay(s1, rfqId);
        List<Map<String, Object>> tedarikciler = liste(gonderilen, "tedarikciler");
        String tokC1 = String.valueOf(tedarikciler.get(0).get("teklifLinki")).substring("/tedarik/teklif/".length());
        long rkId = id(liste(gonderilen, "kalemler").get(0).get("id"));
        Map<String, Object> teklif = tedarikService.publicTeklifVer(tokC1,
                teklifBody(List.of(teklifKalem(rkId, 100, 20))));
        Map<String, Object> secBody = new LinkedHashMap<>();
        secBody.put("teklifId", id(teklif.get("teklifId")));
        tedarikService.rfqTeklifSec(s1, rfqId, secBody);

        // Puan ekleme
        Map<String, Object> pBody = new LinkedHashMap<>();
        pBody.put("cariId", c1.getId());
        pBody.put("rfqId", rfqId);
        pBody.put("puan", 4);
        pBody.put("not", "Zamaninda teslim");
        Map<String, Object> p1 = puanService.puanOlustur(s1, admin.getId(), pBody);
        assertEquals(4, ((Number) p1.get("puan")).intValue());
        assertEquals("Puanli Tedarikci", p1.get("cariAd"));
        assertEquals(rfq(rfqSonuc).get("rfqNo"), p1.get("rfqNo"));
        assertEquals("Puan Admin", p1.get("olusturanAd"));
        pBody.put("puan", 5);
        pBody.put("not", "Mukemmel");
        puanService.puanOlustur(s1, admin.getId(), pBody);

        // Gecersiz puan
        pBody.put("puan", 0);
        assertThrows(BusinessException.class, () -> puanService.puanOlustur(s1, admin.getId(), pBody));
        pBody.put("puan", 6);
        assertThrows(BusinessException.class, () -> puanService.puanOlustur(s1, admin.getId(), pBody));

        // Baska sirket carisi/ RFQ
        pBody.put("puan", 3);
        pBody.put("cariId", diger.getId());
        pBody.put("rfqId", null);
        assertThrows(BusinessException.class, () -> puanService.puanOlustur(s1, admin.getId(), pBody));
        pBody.put("cariId", c1.getId());
        pBody.put("rfqId", 999999L);
        assertThrows(ResourceNotFoundException.class, () -> puanService.puanOlustur(s1, admin.getId(), pBody));

        // Tedarikci ozeti: c1 rfqSayisi 1, kazanilanRfq 1, siparisSayisi 1, ortalama 4.50, puanSayisi 2
        List<Map<String, Object>> tedarikcilerOzet = puanService.tedarikciler(s1, null);
        assertEquals(2, tedarikcilerOzet.size());
        Map<String, Object> c1Ozet = tedarikcilerOzet.stream()
                .filter(m -> id(m.get("cariId")) == c1.getId()).findFirst().orElseThrow();
        assertEquals(1, ((Number) c1Ozet.get("rfqSayisi")).intValue());
        assertEquals(1L, ((Number) c1Ozet.get("kazanilanRfq")).longValue());
        assertEquals(1L, ((Number) c1Ozet.get("siparisSayisi")).longValue());
        assertEquals(new BigDecimal("4.50"), dec(c1Ozet.get("ortalamaPuan")));
        assertEquals(2L, ((Number) c1Ozet.get("puanSayisi")).longValue());

        Map<String, Object> c2Ozet = tedarikcilerOzet.stream()
                .filter(m -> id(m.get("cariId")) == c2.getId()).findFirst().orElseThrow();
        assertEquals(0, ((Number) c2Ozet.get("siparisSayisi")).intValue());
        assertNull(c2Ozet.get("ortalamaPuan"));
        assertEquals(0L, ((Number) c2Ozet.get("puanSayisi")).longValue());

        // q filtresi
        List<Map<String, Object>> qSonuc = puanService.tedarikciler(s1, "Ikincil");
        assertEquals(1, qSonuc.size());
        assertEquals(c2.getId(), id(qSonuc.get(0).get("cariId")));
        assertTrue(puanService.tedarikciler(s2, null).isEmpty());

        // Puan listesi
        Page<Map<String, Object>> puanlar = puanService.puanlar(s1, c1.getId(), 0, 20);
        assertEquals(2, puanlar.getTotalElements());
        Map<String, Object> ilk = puanlar.getContent().get(0);
        assertEquals("Puanli Tedarikci", ilk.get("cariAd"));
        assertNotNull(ilk.get("not"));
        assertNotNull(ilk.get("olusturanAd"));
        assertEquals(0, puanService.puanlar(s2, null, 0, 20).getTotalElements());
    }
}
