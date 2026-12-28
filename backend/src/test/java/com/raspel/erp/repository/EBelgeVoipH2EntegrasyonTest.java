package com.raspel.erp.repository;

import com.raspel.erp.entity.ebelge.EBelgeGonderim;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.voip.VoipCagri;
import com.raspel.erp.entity.voip.VoipOlay;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ebelge.EBelgeGonderimRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.voip.VoipCagriRepository;
import com.raspel.erp.repository.voip.VoipOlayRepository;
import com.raspel.erp.service.ebelge.EBelgeService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.voip.VoipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EBelgeVoipH2EntegrasyonTest {

    @Autowired private EBelgeService eBelgeService;
    @Autowired private VoipService voipService;
    @Autowired private CariHesapRepository cariRepo;
    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private EBelgeGonderimRepository gonderimRepo;
    @Autowired private VoipCagriRepository cagriRepo;
    @Autowired private VoipOlayRepository olayRepo;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private RestTemplate restTemplate;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger edefterSayac = new AtomicInteger();
    private final AtomicInteger esmmSayac = new AtomicInteger();
    private final AtomicInteger cagriSayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        edefterSayac.set(0);
        esmmSayac.set(0);
        cagriSayac.set(0);
        int yil = Year.now().getValue();
        when(seriNoServisi.edefterNoUret(anyLong())).thenAnswer(inv ->
                "EDF-" + yil + "-" + String.format("%06d", edefterSayac.incrementAndGet()));
        when(seriNoServisi.esmmNoUret(anyLong())).thenAnswer(inv ->
                "ESM-" + yil + "-" + String.format("%06d", esmmSayac.incrementAndGet()));
        when(seriNoServisi.cagriNoUret(anyLong())).thenAnswer(inv ->
                "CGR-" + yil + "-" + String.format("%06d", cagriSayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    private CariHesap cari(Long sirketId, String ad, String vergiNo, String telefon, String email) {
        return cariRepo.save(CariHesap.builder()
                .sirketId(sirketId).ad(ad).vergiNumarasi(vergiNo).telefon(telefon).email(email)
                .aktif(true).bakiye(BigDecimal.ZERO).build());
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

    private Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }

    private void tutar(String beklenen, Object gercek) {
        assertNotNull(gercek);
        assertEquals(0, new BigDecimal(beklenen).compareTo(new BigDecimal(String.valueOf(gercek))),
                "beklenen=" + beklenen + " gercek=" + gercek);
    }

    private Map<String, Object> kalem(String aciklama, Object miktar, Object birimFiyat) {
        return body("aciklama", aciklama, "miktar", miktar, "birimFiyat", birimFiyat);
    }

    private long fisEkle(Long sirketId, String fisNo, String tarih, String durum, String borc, String alacak) {
        jdbcTemplate.update("INSERT INTO muhasebe.muhasebe_fisi "
                        + "(fis_no, tarih, aciklama, durum, sirket_id, olusturma_tarihi, version) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                fisNo, java.sql.Date.valueOf(tarih), "entegrasyon testi", durum, sirketId,
                java.sql.Timestamp.valueOf(LocalDateTime.now()), 0L);
        Long fisId = jdbcTemplate.queryForObject(
                "SELECT id FROM muhasebe.muhasebe_fisi WHERE fis_no = ? AND sirket_id = ?",
                Long.class, fisNo, sirketId);
        jdbcTemplate.update("INSERT INTO muhasebe.muhasebe_fis_kalem "
                        + "(fis_id, hesap_kodu, hesap_adi, borc, alacak) VALUES (?, ?, ?, ?, ?)",
                fisId, "100", "Kasa", new BigDecimal(borc), new BigDecimal(alacak));
        return fisId;
    }

    private List<VoipOlay> cagriOlaylari(Long cagriId) {
        return olayRepo.findAll().stream().filter(o -> cagriId.equals(o.getCagriId())).toList();
    }

    // ================================================================ e-Belge ayar + cari

    @Test
    void eBelgeAyarVeCariAramaYasamDongusu() {
        Long s = 99801L;
        Long s2 = 99802L;
        CariHesap c1 = cari(s, "Akin Ticaret", "1234567890", "0555 111 22 33", "akin@example.com");
        cari(s2, "Akin Yabanci", "9999999999", "0555 999 88 77", "yabanci@example.com");

        Map<String, Object> bos = eBelgeService.ayarGet(s);
        assertNull(bos.get("entegratorAdi"));
        assertNull(bos.get("apiUrl"));
        assertEquals(Boolean.FALSE, bos.get("apiAnahtarTanimli"));
        assertNull(bos.get("apiAnahtarMaskeli"));
        assertEquals("TEST", bos.get("ortam"));
        assertEquals(Boolean.TRUE, bos.get("aktif"));
        assertEquals(Boolean.FALSE, bos.get("saglayiciTanimli"));
        assertEquals(Boolean.FALSE, bos.get("uygulamaUrlTanimli"));
        assertNull(bos.get("guncellemeTarihi"));

        BusinessException urlHata = assertThrows(BusinessException.class, () -> eBelgeService.ayarKaydet(s, 1L,
                body("apiUrl", "ftp://entegrator.test")));
        assertEquals("API URL http:// veya https:// ile baslamalidir", urlHata.getMessage());
        assertThrows(BusinessException.class, () -> eBelgeService.ayarKaydet(s, 1L, body("ortam", "XYZ")));

        Map<String, Object> kayitli = eBelgeService.ayarKaydet(s, 1L, body(
                "entegratorAdi", " Entegrator A ", "apiUrl", " https://api.example.com ",
                "apiAnahtar", "secret-key-1234", "ortam", "canli", "aktif", true));
        assertEquals("Entegrator A", kayitli.get("entegratorAdi"));
        assertEquals("https://api.example.com", kayitli.get("apiUrl"));
        assertEquals(Boolean.TRUE, kayitli.get("apiAnahtarTanimli"));
        assertEquals("****1234", kayitli.get("apiAnahtarMaskeli"));
        assertEquals("CANLI", kayitli.get("ortam"));
        assertEquals(Boolean.TRUE, kayitli.get("aktif"));
        assertEquals(Boolean.TRUE, kayitli.get("saglayiciTanimli"));
        assertEquals(Boolean.FALSE, kayitli.get("uygulamaUrlTanimli"));

        // Anahtar bos gelince mevcut korunur
        Map<String, Object> korundu = eBelgeService.ayarKaydet(s, 1L, body(
                "entegratorAdi", "Entegrator B", "apiAnahtar", ""));
        assertNotNull(korundu.get("guncellemeTarihi"));
        assertEquals("Entegrator B", korundu.get("entegratorAdi"));
        assertEquals("https://api.example.com", korundu.get("apiUrl"));
        assertEquals(Boolean.TRUE, korundu.get("apiAnahtarTanimli"));
        assertEquals("****1234", korundu.get("apiAnahtarMaskeli"));

        // Temizleme
        Map<String, Object> temiz = eBelgeService.ayarKaydet(s, 1L, body("apiAnahtarTemizle", true));
        assertEquals(Boolean.FALSE, temiz.get("apiAnahtarTanimli"));
        assertNull(temiz.get("apiAnahtarMaskeli"));

        // apiUrl + entegrator dolu ama aktif false -> saglayiciTanimli false
        Map<String, Object> pasif = eBelgeService.ayarKaydet(s, 1L, body("aktif", false));
        assertEquals(Boolean.FALSE, pasif.get("aktif"));
        assertEquals(Boolean.FALSE, pasif.get("saglayiciTanimli"));

        Map<String, Object> aktif = eBelgeService.ayarKaydet(s, 1L, body("aktif", true));
        assertEquals(Boolean.TRUE, aktif.get("saglayiciTanimli"));

        // Cari arama: tenant izolasyonu + alanlar
        List<Map<String, Object>> cariler = eBelgeService.cariler(s, "akin");
        assertEquals(1, cariler.size());
        Map<String, Object> cm = cariler.get(0);
        assertEquals(c1.getId(), id(cm.get("id")));
        assertEquals("Akin Ticaret", cm.get("ad"));
        assertEquals("1234567890", cm.get("vergiNo"));
        assertEquals("akin@example.com", cm.get("email"));
        assertEquals("0555 111 22 33", cm.get("telefon"));
        assertEquals(1, eBelgeService.cariler(s, "0555 111").size());
        assertEquals(1, eBelgeService.cariler(s, "example.com").size());
        assertTrue(eBelgeService.cariler(s2, "akin").stream()
                .allMatch(c -> !c1.getId().equals(id(c.get("id")))));
    }

    // ================================================================ e-Defter

    @Test
    void eDefterYasamDongusuGonderimHataVeBasariliAkis() {
        Long s = 99811L;
        Long s2 = 99812L;
        Long kullanici = 11L;

        fisEkle(s, "FIS-1", "2026-03-05", "KAYITLI", "1000.00", "1000.00");
        fisEkle(s, "FIS-2", "2026-03-20", "KAYITLI", "500.00", "500.00");
        fisEkle(s, "FIS-IPTAL", "2026-03-10", "IPTAL", "9999.00", "9999.00");
        fisEkle(s, "FIS-NISAN", "2026-04-01", "KAYITLI", "7777.00", "0");
        fisEkle(s2, "FIS-S2", "2026-03-15", "KAYITLI", "3333.00", "0");

        assertThrows(BusinessException.class, () -> eBelgeService.edefterOlustur(s, kullanici,
                body("donemYil", 2019, "donemAy", 3)));
        assertThrows(BusinessException.class, () -> eBelgeService.edefterOlustur(s, kullanici,
                body("donemYil", 2026, "donemAy", 13)));
        assertThrows(BusinessException.class, () -> eBelgeService.edefterOlustur(s, kullanici,
                body("donemYil", 2026, "donemAy", 3, "defterTuru", "YOK")));

        Map<String, Object> olusan = eBelgeService.edefterOlustur(s, kullanici, body(
                "donemYil", 2026, "donemAy", 3, "aciklama", "Mart 2026"));
        Map<String, Object> edefter = map(olusan.get("edefter"));
        long edefterId = id(edefter.get("id"));
        assertTrue(String.valueOf(edefter.get("defterNo")).startsWith("EDF-"));
        assertEquals(2026, ((Number) edefter.get("donemYil")).intValue());
        assertEquals(3, ((Number) edefter.get("donemAy")).intValue());
        assertEquals("YEVMIYE", edefter.get("defterTuru"));
        assertEquals("TASLAK", edefter.get("durum"));
        assertEquals(2, ((Number) edefter.get("kayitSayisi")).intValue());
        tutar("1500.00", edefter.get("toplamBorc"));
        tutar("1500.00", edefter.get("toplamAlacak"));
        assertEquals("Mart 2026", edefter.get("aciklama"));
        assertTrue(liste(olusan, "gonderimler").isEmpty());
        assertNotNull(edefter.get("olusturmaTarihi"));

        BusinessException mevcut = assertThrows(BusinessException.class, () -> eBelgeService.edefterOlustur(
                s, kullanici, body("donemYil", 2026, "donemAy", 3)));
        assertEquals("Bu donem ve defter turu icin e-Defter zaten mevcut", mevcut.getMessage());

        Map<String, Object> kebir = eBelgeService.edefterOlustur(s, kullanici, body(
                "donemYil", 2026, "donemAy", 3, "defterTuru", "KEBIR", "aciklama", "Kebir Mart"));
        assertEquals("KEBIR", map(kebir.get("edefter")).get("defterTuru"));

        // Listeleme / filtre / siralama
        Page<Map<String, Object>> sayfa = eBelgeService.edefterler(s, null, 2026, null, 0, 20);
        assertEquals(2, sayfa.getTotalElements());
        assertEquals(2, eBelgeService.edefterler(s, null, 2026, "Mart", 0, 20).getTotalElements());
        assertEquals(1, eBelgeService.edefterler(s, "TASLAK", 2026, "Kebir", 0, 20).getTotalElements());
        assertTrue(eBelgeService.edefterler(s, "GONDERILDI", null, null, 0, 20).getContent().isEmpty());
        assertThrows(BusinessException.class, () -> eBelgeService.edefterler(s, "XYZ", null, null, 0, 20));
        assertTrue(eBelgeService.edefterler(s2, null, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> eBelgeService.edefterDetay(s2, edefterId));

        // Guncelleme
        Map<String, Object> guncel = eBelgeService.edefterGuncelle(s, edefterId, body("aciklama", "Guncel aciklama"));
        assertEquals("Guncel aciklama", map(guncel.get("edefter")).get("aciklama"));
        assertNotNull(map(guncel.get("edefter")).get("guncellemeTarihi"));

        // Provider yok -> HATA gonderim kaydi kalici, belge TASLAK + hataMesaji
        BusinessException gonderHata = assertThrows(BusinessException.class,
                () -> eBelgeService.edefterGonder(s, kullanici, edefterId));
        assertEquals("e-Belge entegratoru yapilandirilmamis (entegrator adi ve API URL gerekli)",
                gonderHata.getMessage());
        Map<String, Object> detay = eBelgeService.edefterDetay(s, edefterId);
        Map<String, Object> edAfter = map(detay.get("edefter"));
        assertEquals("TASLAK", edAfter.get("durum"));
        assertEquals(gonderHata.getMessage(), edAfter.get("hataMesaji"));
        List<Map<String, Object>> gonderimler = liste(detay, "gonderimler");
        assertEquals(1, gonderimler.size());
        assertEquals("HATA", gonderimler.get(0).get("durum"));
        assertEquals(gonderHata.getMessage(), gonderimler.get(0).get("mesaj"));
        assertTrue(String.valueOf(gonderimler.get(0).get("istekNo")).startsWith("EB-"));
        List<EBelgeGonderim> dbGonderim = gonderimRepo
                .findBySirketIdAndBelgeTuruAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(s, "EDEFTER", edefterId);
        assertEquals(1, dbGonderim.size());
        assertEquals("HATA", dbGonderim.get(0).getDurum());

        // e-Defter bagimli gonderimlerle birlikte silinebilir (TASLAK)
        assertEquals("SILINDI", eBelgeService.edefterSil(s, edefterId).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> eBelgeService.edefterDetay(s, edefterId));
        assertTrue(gonderimRepo.findBySirketIdAndBelgeTuruAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(
                s, "EDEFTER", edefterId).isEmpty());

        // Entegrator yapilandir -> basarili gonderim
        eBelgeService.ayarKaydet(s, kullanici, body(
                "entegratorAdi", "Test Entegrator", "apiUrl", "https://entegrator.test",
                "apiAnahtar", "tok-1234", "ortam", "TEST", "aktif", true));
        Map<String, Object> basariliDok = eBelgeService.edefterOlustur(s, kullanici,
                body("donemYil", 2026, "donemAy", 6));
        long basariliId = id(map(basariliDok.get("edefter")).get("id"));
        String defterNo = String.valueOf(map(basariliDok.get("edefter")).get("defterNo"));

        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://entegrator.test/edefter"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer tok-1234"))
                .andExpect(jsonPath("$.defterNo").value(defterNo))
                .andRespond(withSuccess("OK-" + "x".repeat(9000), MediaType.TEXT_PLAIN));
        Map<String, Object> gonderSonuc = eBelgeService.edefterGonder(s, kullanici, basariliId);
        server.verify();
        Map<String, Object> edBasarili = map(gonderSonuc.get("edefter"));
        assertEquals("GONDERILDI", edBasarili.get("durum"));
        assertNotNull(edBasarili.get("gonderimTarihi"));
        assertNull(edBasarili.get("hataMesaji"));
        assertEquals(8000, String.valueOf(edBasarili.get("entegratorYanit")).length());
        Map<String, Object> gMap = map(gonderSonuc.get("gonderim"));
        assertEquals("BASARILI", gMap.get("durum"));
        assertEquals("EDEFTER", gMap.get("belgeTuru"));
        assertEquals(basariliId, id(gMap.get("belgeId")));

        // Gonderilmis defter duzenlenemez / silinemez / tekrar gonderilemez
        BusinessException duzHata = assertThrows(BusinessException.class,
                () -> eBelgeService.edefterGuncelle(s, basariliId, body("aciklama", "x")));
        assertEquals("Sadece taslak e-Defter duzenlenebilir", duzHata.getMessage());
        assertThrows(BusinessException.class, () -> eBelgeService.edefterSil(s, basariliId));
        assertThrows(BusinessException.class, () -> eBelgeService.edefterGonder(s, kullanici, basariliId));

        // HTTP hatasi -> HATA kaydi kalici, TASLAK kalir
        Map<String, Object> hataliDok = eBelgeService.edefterOlustur(s, kullanici,
                body("donemYil", 2026, "donemAy", 7));
        long hataliId = id(map(hataliDok.get("edefter")).get("id"));
        MockRestServiceServer server2 = MockRestServiceServer.bindTo(restTemplate).build();
        server2.expect(requestTo("https://entegrator.test/edefter"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        BusinessException httpHata = assertThrows(BusinessException.class,
                () -> eBelgeService.edefterGonder(s, kullanici, hataliId));
        server2.verify();
        assertTrue(httpHata.getMessage().startsWith("e-Defter gonderilemedi:"));
        Map<String, Object> hataliDetay = eBelgeService.edefterDetay(s, hataliId);
        assertEquals("TASLAK", map(hataliDetay.get("edefter")).get("durum"));
        assertTrue(String.valueOf(map(hataliDetay.get("edefter")).get("hataMesaji"))
                .startsWith("e-Defter gonderilemedi:"));
        assertEquals("HATA", liste(hataliDetay, "gonderimler").get(0).get("durum"));

        // Gonderim listesi + ozet
        Page<Map<String, Object>> gonderimListe = eBelgeService.gonderimler(s, "EDEFTER", 0, 20);
        assertEquals(2, gonderimListe.getTotalElements());
        assertEquals(0, eBelgeService.gonderimler(s, "ESMM", 0, 20).getTotalElements());
        Map<String, Object> ozet = eBelgeService.ozet(s);
        assertEquals(3, ((Number) ozet.get("edefterSayisi")).intValue()); // KEBIR + basarili + hatali
        assertEquals(2, ((Number) ozet.get("taslakEdefter")).intValue());
        assertEquals(1, ((Number) ozet.get("gonderilenEdefter")).intValue());
        assertEquals(1, ((Number) ozet.get("basariliGonderim")).intValue());
        assertEquals(1, ((Number) ozet.get("hataliGonderim")).intValue());
        assertEquals(Boolean.TRUE, ozet.get("saglayiciTanimli"));
    }

    // ================================================================ e-SMM

    @Test
    void esmmYasamDongusuHesaplamaGonderimVeIptal() {
        Long s = 99821L;
        Long s2 = 99822L;
        Long kullanici = 21L;
        CariHesap cari = cari(s, "Musteri A", "1234567890", "0555 222 33 44", "musteri@example.com");
        CariHesap yabanciCari = cari(s2, "Yabanci", "9999999999", "0555 000 00 00", "y@example.com");

        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", yabanciCari.getId(), "kalemler", List.of(kalem("X", 1, 100)))));
        BusinessException cariHata = assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(
                s, kullanici, body("musteriCariId", 99999999L,
                        "kalemler", List.of(kalem("X", 1, 100)))));
        assertEquals("Cari hesap bulunamadi", cariHata.getMessage());
        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", cari.getId(), "kalemler", List.of())));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", cari.getId(), "kalemler", List.of(kalem(" ", 1, 100)))));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", cari.getId(), "kalemler", List.of(kalem("X", 0, 100)))));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", cari.getId(), "kalemler", List.of(kalem("X", 1, -1)))));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmOlustur(s, kullanici,
                body("musteriCariId", cari.getId(), "kalemler", List.of(kalem("X", 1, 100)),
                        "kdvOrani", 101)));

        Map<String, Object> olusan = eBelgeService.esmmOlustur(s, kullanici, body(
                "musteriCariId", cari.getId(),
                "tarih", "2026-04-15",
                "kalemler", List.of(kalem("Danismanlik", 2, 1000), kalem("Masraf", 1, 500)),
                "kdvOrani", 20, "stopajOrani", 10, "aciklama", "Nisan SMM"));
        Map<String, Object> esmm = map(olusan.get("esmm"));
        long esmmId = id(esmm.get("id"));
        assertTrue(String.valueOf(esmm.get("smmNo")).startsWith("ESM-"));
        assertEquals("Musteri A", esmm.get("musteriAd"));
        assertEquals("1234567890", esmm.get("musteriVergiNo"));
        assertEquals("2026-04-15", String.valueOf(esmm.get("tarih")));
        assertEquals("TASLAK", esmm.get("durum"));
        tutar("2500.00", esmm.get("brutTutar"));
        tutar("20", esmm.get("kdvOrani"));
        tutar("500.00", esmm.get("kdvTutar"));
        tutar("3000.00", esmm.get("netTutar"));
        tutar("10", esmm.get("stopajOrani"));
        tutar("250.00", esmm.get("stopajTutar"));
        tutar("2750.00", esmm.get("tahsilEdilecek"));
        List<Map<String, Object>> kalemler = (List<Map<String, Object>>) esmm.get("kalemler");
        assertEquals(2, kalemler.size());
        assertEquals("Danismanlik", kalemler.get(0).get("aciklama"));
        tutar("2000.00", kalemler.get(0).get("tutar"));
        assertTrue(liste(olusan, "gonderimler").isEmpty());

        // Listeleme
        Page<Map<String, Object>> sayfa = eBelgeService.esmmler(s, "TASLAK", "Musteri", 0, 20);
        assertEquals(1, sayfa.getTotalElements());
        assertEquals("Musteri A", sayfa.getContent().get(0).get("musteriAd"));
        assertEquals(1, eBelgeService.esmmler(s, null, "ESM-", 0, 20).getTotalElements());
        assertTrue(eBelgeService.esmmler(s2, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> eBelgeService.esmmDetay(s2, esmmId));

        // Guncelleme: yeniden hesapla, musteriAd bos -> mevcut korunur
        Map<String, Object> guncel = eBelgeService.esmmGuncelle(s, esmmId, body(
                "musteriCariId", cari.getId(),
                "kalemler", List.of(kalem("Yeni Kalem", 1, 1000)),
                "kdvOrani", 10, "stopajOrani", 5));
        Map<String, Object> esmmG = map(guncel.get("esmm"));
        assertEquals("Musteri A", esmmG.get("musteriAd"));
        assertEquals("2026-04-15", String.valueOf(esmmG.get("tarih")));
        assertEquals("Nisan SMM", esmmG.get("aciklama"));
        tutar("1000.00", esmmG.get("brutTutar"));
        tutar("100.00", esmmG.get("kdvTutar"));
        tutar("1100.00", esmmG.get("netTutar"));
        tutar("50.00", esmmG.get("stopajTutar"));
        tutar("1050.00", esmmG.get("tahsilEdilecek"));

        // IPTAL
        Map<String, Object> iptalDok = eBelgeService.esmmOlustur(s, kullanici, body(
                "musteriCariId", cari.getId(), "kalemler", List.of(kalem("Iptal Kalem", 1, 200)),
                "kdvOrani", 20, "stopajOrani", 0));
        long iptalId = id(map(iptalDok.get("esmm")).get("id"));
        Map<String, Object> iptal = eBelgeService.esmmDurum(s, iptalId, body("durum", "iptal"));
        assertEquals("IPTAL", map(iptal.get("esmm")).get("durum"));
        BusinessException tekrarIptal = assertThrows(BusinessException.class,
                () -> eBelgeService.esmmDurum(s, iptalId, body("durum", "IPTAL")));
        assertEquals("Sadece taslak e-SMM iptal edilebilir", tekrarIptal.getMessage());
        assertThrows(BusinessException.class, () -> eBelgeService.esmmDurum(s, iptalId, body("durum", "TASLAK")));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmGuncelle(s, iptalId,
                body("musteriCariId", cari.getId(), "kalemler", List.of(kalem("X", 1, 100)))));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmSil(s, iptalId));

        // Silme
        Map<String, Object> silDok = eBelgeService.esmmOlustur(s, kullanici, body(
                "musteriCariId", cari.getId(), "kalemler", List.of(kalem("Sil Kalem", 1, 50))));
        long silId = id(map(silDok.get("esmm")).get("id"));
        assertEquals("SILINDI", eBelgeService.esmmSil(s, silId).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> eBelgeService.esmmDetay(s, silId));

        // Provider yok -> HATA kaydi kalici
        BusinessException gonderHata = assertThrows(BusinessException.class,
                () -> eBelgeService.esmmGonder(s, kullanici, esmmId));
        assertEquals("e-Belge entegratoru yapilandirilmamis (entegrator adi ve API URL gerekli)",
                gonderHata.getMessage());
        Map<String, Object> hataDetay = eBelgeService.esmmDetay(s, esmmId);
        assertEquals("TASLAK", map(hataDetay.get("esmm")).get("durum"));
        assertEquals(gonderHata.getMessage(), map(hataDetay.get("esmm")).get("hataMesaji"));
        assertEquals("HATA", liste(hataDetay, "gonderimler").get(0).get("durum"));

        // Entegrator yapilandir -> basarili gonderim
        eBelgeService.ayarKaydet(s, kullanici, body(
                "entegratorAdi", "Test Entegrator", "apiUrl", "https://entegrator.test",
                "apiAnahtar", "tok-1234", "ortam", "TEST", "aktif", true));
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://entegrator.test/esmm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer tok-1234"))
                .andExpect(jsonPath("$.smmNo").value(esmmG.get("smmNo")))
                .andExpect(jsonPath("$.tahsilEdilecek").value(1050.0))
                .andRespond(withSuccess("{\"durum\":\"GONDERILDI\"}", MediaType.APPLICATION_JSON));
        Map<String, Object> gonderSonuc = eBelgeService.esmmGonder(s, kullanici, esmmId);
        server.verify();
        Map<String, Object> esmmBasarili = map(gonderSonuc.get("esmm"));
        assertEquals("GONDERILDI", esmmBasarili.get("durum"));
        assertNotNull(esmmBasarili.get("gonderimTarihi"));
        assertNull(esmmBasarili.get("hataMesaji"));
        assertEquals("{\"durum\":\"GONDERILDI\"}", esmmBasarili.get("entegratorYanit"));
        assertEquals("BASARILI", map(gonderSonuc.get("gonderim")).get("durum"));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmGonder(s, kullanici, esmmId));
        assertThrows(BusinessException.class, () -> eBelgeService.esmmSil(s, esmmId));

        // HTTP hatasi -> HATA kaydi kalici
        Map<String, Object> hataliDok = eBelgeService.esmmOlustur(s, kullanici, body(
                "musteriCariId", cari.getId(), "kalemler", List.of(kalem("Hata Kalem", 1, 100))));
        long hataliId = id(map(hataliDok.get("esmm")).get("id"));
        MockRestServiceServer server2 = MockRestServiceServer.bindTo(restTemplate).build();
        server2.expect(requestTo("https://entegrator.test/esmm"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        BusinessException httpHata = assertThrows(BusinessException.class,
                () -> eBelgeService.esmmGonder(s, kullanici, hataliId));
        server2.verify();
        assertTrue(httpHata.getMessage().startsWith("e-SMM gonderilemedi:"));
        Map<String, Object> hataDetay2 = eBelgeService.esmmDetay(s, hataliId);
        assertEquals("TASLAK", map(hataDetay2.get("esmm")).get("durum"));
        assertEquals("HATA", liste(hataDetay2, "gonderimler").get(0).get("durum"));

        // Ozet: IPTAL tahsil toplamina dahil degil; silinen belge sayilmaz
        Map<String, Object> ozet = eBelgeService.ozet(s);
        assertEquals(3, ((Number) ozet.get("esmmSayisi")).intValue()); // gonderilen + iptal + hatali
        assertEquals(1, ((Number) ozet.get("taslakEsmm")).intValue());
        assertEquals(1, ((Number) ozet.get("gonderilenEsmm")).intValue());
        tutar("1170.00", ozet.get("toplamTahsilEdilecek")); // 1050 + 120 (iptal 240 haric)
        assertEquals(1, ((Number) ozet.get("basariliGonderim")).intValue());
        assertEquals(2, ((Number) ozet.get("hataliGonderim")).intValue());
        assertEquals(Boolean.TRUE, ozet.get("saglayiciTanimli"));
    }

    // ================================================================ VoIP akis

    @Test
    void voipAyarTiklaAraWebhookVeCagriKayitlari() {
        Long s = 99841L;
        Long s2 = 99842L;
        Long s3 = 99843L;
        Kullanici admin = kullanici(s, "Voip Admin", "ADMIN");
        Kullanici operator = kullanici(s, "Cagri Operatori", "USER");
        kullanici(s2, "Yabanci Operator", "USER");
        CariHesap cari = cari(s, "Arayan Musteri", "1112223334", "0555 111 22 33", "arayan@example.com");
        CariHesap cari2 = cari(s2, "Arayan Yabanci", "5556667778", "0555 111 22 33", "yabanci2@example.com");

        Map<String, Object> bos = voipService.ayarGet(s3);
        assertEquals("OZEL", bos.get("saglayici"));
        assertEquals(Boolean.TRUE, bos.get("aramaYetkisi"));
        assertEquals(Boolean.TRUE, bos.get("aktif"));
        assertEquals(Boolean.FALSE, bos.get("apiAnahtarTanimli"));
        assertNull(bos.get("apiAnahtarMaskeli"));
        assertNull(bos.get("gelenWebhookAnahtari"));
        assertNull(bos.get("webhookYolu"));
        assertEquals(Boolean.FALSE, bos.get("saglayiciTanimli"));
        assertEquals(Boolean.FALSE, bos.get("uygulamaUrlTanimli"));

        assertThrows(BusinessException.class, () -> voipService.ayarKaydet(s, admin.getId(),
                body("saglayici", "BILINMEYEN")));
        BusinessException urlHata = assertThrows(BusinessException.class, () -> voipService.ayarKaydet(s, admin.getId(),
                body("apiUrl", "ftp://voip.test")));
        assertEquals("API URL http:// veya https:// ile baslamalidir", urlHata.getMessage());

        Map<String, Object> kayitli = voipService.ayarKaydet(s, admin.getId(), body(
                "saglayici", "twilio", "apiUrl", " https://voice.example.com ",
                "apiAnahtar", "voip-secret-9876", "dahiliNo", "101",
                "aramaYetkisi", true, "aktif", true));
        assertEquals("TWILIO", kayitli.get("saglayici"));
        assertEquals("https://voice.example.com", kayitli.get("apiUrl"));
        assertEquals("****9876", kayitli.get("apiAnahtarMaskeli"));
        assertEquals("101", kayitli.get("dahiliNo"));
        String webhookKey = String.valueOf(kayitli.get("gelenWebhookAnahtari"));
        assertNotNull(kayitli.get("gelenWebhookAnahtari"));
        assertEquals("/api/voip/webhook/" + webhookKey, kayitli.get("webhookYolu"));
        assertEquals(Boolean.TRUE, kayitli.get("saglayiciTanimli"));
        assertEquals(Boolean.FALSE, kayitli.get("uygulamaUrlTanimli"));

        // Guncelleme: webhook anahtari ve anahtar korunur
        Map<String, Object> guncel = voipService.ayarKaydet(s, admin.getId(), body(
                "dahiliNo", "102", "apiAnahtar", ""));
        assertNotNull(guncel.get("guncellemeTarihi"));
        assertEquals(webhookKey, guncel.get("gelenWebhookAnahtari"));
        assertEquals("****9876", guncel.get("apiAnahtarMaskeli"));
        assertEquals("102", guncel.get("dahiliNo"));

        Map<String, Object> temiz = voipService.ayarKaydet(s, admin.getId(), body("apiAnahtarTemizle", true));
        assertEquals(Boolean.FALSE, temiz.get("apiAnahtarTanimli"));
        assertNull(temiz.get("apiAnahtarMaskeli"));
        Map<String, Object> pasif = voipService.ayarKaydet(s, admin.getId(), body("aktif", false));
        assertEquals(Boolean.FALSE, pasif.get("saglayiciTanimli"));
        assertEquals(Boolean.FALSE, pasif.get("aktif"));
        // Anahtar ve yetki geri ac
        voipService.ayarKaydet(s, admin.getId(), body("aktif", true, "apiAnahtar", "voip-key-1111",
                "aramaYetkisi", false));

        // Tikla-ara: yetki kapali
        BusinessException yetkiHata = assertThrows(BusinessException.class, () -> voipService.aramaBaslat(
                s, admin.getId(), body("telefon", "0555 111 22 33")));
        assertEquals("Arama yetkisi kapali", yetkiHata.getMessage());
        assertEquals(0, cagriRepo.countBySirketId(s));

        // Telefon dogrulama
        assertThrows(BusinessException.class, () -> voipService.aramaBaslat(s3, admin.getId(), null));
        assertThrows(BusinessException.class, () -> voipService.aramaBaslat(s3, admin.getId(),
                body("telefon", "123")));

        // Provider yok -> BusinessException + cagri kaydi YOK
        BusinessException providerHata = assertThrows(BusinessException.class, () -> voipService.aramaBaslat(
                s3, admin.getId(), body("telefon", "0555 111 22 33", "karsiAd", "Deneme")));
        assertEquals("VoIP saglayicisi yapilandirilmamis (saglayici ve API URL gerekli)", providerHata.getMessage());
        assertEquals(0, cagriRepo.countBySirketId(s3));
        assertTrue(olayRepo.findAll().stream().noneMatch(o -> s3.equals(o.getSirketId())));

        // Tikla-ara basarili (MockRestServiceServer)
        voipService.ayarKaydet(s, admin.getId(), body("aramaYetkisi", true));
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("https://voice.example.com/aramalar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer voip-key-1111"))
                .andExpect(jsonPath("$.telefon").value("0555 111 22 33"))
                .andExpect(jsonPath("$.dahiliNo").value("102"))
                .andExpect(jsonPath("$.istekId").exists())
                .andRespond(withSuccess("{\"saglayiciCagriId\":\"prov-call-1\"}", MediaType.APPLICATION_JSON));
        Map<String, Object> arama = voipService.aramaBaslat(s, admin.getId(), body(
                "telefon", " 0555 111 22 33 ", "karsiAd", "Arayan",
                "musteriCariId", cari.getId(), "kullaniciId", operator.getId()));
        server.verify();
        long gidenId = id(arama.get("cagriId"));
        assertTrue(String.valueOf(arama.get("cagriNo")).startsWith("CGR-"));
        assertEquals("CALIYOR", arama.get("durum"));
        assertEquals("prov-call-1", arama.get("saglayiciCagriId"));
        assertNotNull(arama.get("mesaj"));
        VoipCagri gidenDb = cagriRepo.findById(gidenId).orElseThrow();
        assertEquals("GIDEN", gidenDb.getYon());
        assertEquals("CALIYOR", gidenDb.getDurum());
        assertEquals("0555 111 22 33", gidenDb.getKarsiTaraf());
        assertEquals("TWILIO", gidenDb.getSaglayici());
        assertEquals("102", gidenDb.getDahiliNo());
        assertEquals(cari.getId(), gidenDb.getMusteriCariId());
        assertEquals(operator.getId(), gidenDb.getKullaniciId());
        assertTrue(gidenDb.getDisaridanGelenVeri().contains("prov-call-1"));
        assertEquals(1, cagriOlaylari(gidenId).size());
        assertEquals("BASLATILDI", cagriOlaylari(gidenId).get(0).getOlay());
        assertEquals("Tikla-ara ile arama baslatildi", cagriOlaylari(gidenId).get(0).getAciklama());

        // Tikla-ara HTTP hatasi -> kayit olusmaz
        long cagriOnce = cagriRepo.countBySirketId(s);
        MockRestServiceServer serverHata = MockRestServiceServer.bindTo(restTemplate).build();
        serverHata.expect(requestTo("https://voice.example.com/aramalar"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        BusinessException aramaHata = assertThrows(BusinessException.class, () -> voipService.aramaBaslat(
                s, admin.getId(), body("telefon", "0555 111 22 33")));
        serverHata.verify();
        assertTrue(aramaHata.getMessage().startsWith("Arama baslatilamadi:"));
        assertEquals(cagriOnce, cagriRepo.countBySirketId(s));

        // Webhook: GELEN_ARAMA + idempotent tekrar
        Map<String, Object> wh = voipService.webhook(webhookKey, body(
                "olay", "GELEN_ARAMA", "saglayiciCagriId", "gelen-1",
                "karsiTaraf", "0555 111 22 33", "karsiAd", "Arayan Kisi"));
        assertEquals("GELEN_ARAMA", wh.get("olay"));
        assertEquals(Boolean.FALSE, wh.get("mevcutMu"));
        Map<String, Object> whCagri = map(wh.get("cagri"));
        long gelenId = id(whCagri.get("id"));
        assertEquals("GELEN", whCagri.get("yon"));
        assertEquals("CALIYOR", whCagri.get("durum"));
        assertEquals("0555 111 22 33", whCagri.get("karsiTaraf"));
        assertEquals("Arayan Kisi", whCagri.get("karsiAd"));
        assertEquals(cari.getId(), id(whCagri.get("musteriCariId")));
        assertEquals("102", whCagri.get("dahiliNo"));
        assertEquals("gelen-1", whCagri.get("saglayiciCagriId"));
        assertEquals(1, cagriOlaylari(gelenId).size());
        assertEquals("GELEN_ARAMA", cagriOlaylari(gelenId).get(0).getOlay());

        Map<String, Object> whTekrar = voipService.webhook(webhookKey, body(
                "olay", "GELEN_ARAMA", "saglayiciCagriId", "gelen-1", "karsiTaraf", "0555 111 22 33"));
        assertEquals(Boolean.TRUE, whTekrar.get("mevcutMu"));
        assertEquals(gelenId, id(map(whTekrar.get("cagri")).get("id")));
        assertEquals(1, cagriOlaylari(gelenId).size());

        // Eski gelen arama (30 dk disi)
        LocalDateTime eskiZaman = LocalDateTime.now().minusDays(1).withHour(23).withMinute(0)
                .withSecond(0).withNano(0);
        Map<String, Object> whEski = voipService.webhook(webhookKey, body(
                "olay", "GELEN_ARAMA", "saglayiciCagriId", "gelen-eski",
                "karsiTaraf", "0555 999 88 77", "baslangicTarihi", eskiZaman.toString()));
        long eskiId = id(map(whEski.get("cagri")).get("id"));
        List<Map<String, Object>> bekleyen = voipService.gelenBekleyen(s);
        assertTrue(bekleyen.stream().anyMatch(b -> id(b.get("id")) == gelenId));
        assertTrue(bekleyen.stream().noneMatch(b -> id(b.get("id")) == eskiId));
        assertTrue(bekleyen.stream().noneMatch(b -> id(b.get("id")) == gidenId));
        Map<String, Object> bekleyenGelen = bekleyen.stream().filter(b -> id(b.get("id")) == gelenId).findFirst().orElseThrow();
        assertEquals("gelen-1", bekleyenGelen.get("saglayiciCagriId"));
        assertEquals("CALIYOR", bekleyenGelen.get("durum"));
        assertTrue(voipService.gelenBekleyen(s2).isEmpty());

        // Webhook: CEVAPLANDI + idempotent tekrar
        Map<String, Object> cevap = voipService.webhook(webhookKey, body(
                "olay", "CEVAPLANDI", "saglayiciCagriId", "gelen-1"));
        assertEquals("CEVAPLANDI", cevap.get("olay"));
        assertEquals(Boolean.FALSE, cevap.get("mevcutMu"));
        Map<String, Object> cevapCagri = map(cevap.get("cagri"));
        assertEquals("CEVAPLANDI", cevapCagri.get("durum"));
        assertNotNull(cevapCagri.get("cevaplanmaTarihi"));
        assertEquals(2, cagriOlaylari(gelenId).size());
        Map<String, Object> cevapTekrar = voipService.webhook(webhookKey, body(
                "olay", "CEVAPLANDI", "saglayiciCagriId", "gelen-1"));
        assertEquals(Boolean.TRUE, cevapTekrar.get("mevcutMu"));
        assertEquals(2, cagriOlaylari(gelenId).size());
        assertTrue(voipService.gelenBekleyen(s).stream().anyMatch(b -> id(b.get("id")) == gelenId));

        // Webhook: TAMAMLANDI sureSn=42 + kayitUrl/notlar
        Map<String, Object> tamam = voipService.webhook(webhookKey, body(
                "olay", "TAMAMLANDI", "saglayiciCagriId", "gelen-1", "sureSn", 42,
                "kayitUrl", "https://rec/1", "notlar", "Gorusuldu"));
        assertEquals("TAMAMLANDI", tamam.get("olay"));
        assertEquals(Boolean.FALSE, tamam.get("mevcutMu"));
        Map<String, Object> tamamCagri = map(tamam.get("cagri"));
        assertEquals("TAMAMLANDI", tamamCagri.get("durum"));
        assertEquals(42, ((Number) tamamCagri.get("sureSn")).intValue());
        assertNotNull(tamamCagri.get("bitisTarihi"));
        assertEquals("https://rec/1", tamamCagri.get("kayitUrl"));
        assertEquals("Gorusuldu", tamamCagri.get("notlar"));
        assertEquals(3, cagriOlaylari(gelenId).size());
        VoipOlay sonOlay = cagriOlaylari(gelenId).stream()
                .filter(o -> "TAMAMLANDI".equals(o.getOlay())).findFirst().orElseThrow();
        assertEquals("Webhook: TAMAMLANDI", sonOlay.getAciklama());
        Map<String, Object> tamamTekrar = voipService.webhook(webhookKey, body(
                "olay", "TAMAMLANDI", "saglayiciCagriId", "gelen-1", "sureSn", 99));
        assertEquals(Boolean.TRUE, tamamTekrar.get("mevcutMu"));
        assertEquals(3, cagriOlaylari(gelenId).size());
        assertEquals(42, ((Number) map(tamamTekrar.get("cagri")).get("sureSn")).intValue());
        assertTrue(voipService.gelenBekleyen(s).stream().noneMatch(b -> id(b.get("id")) == gelenId));

        // Diger olaylar: CEVAPSIZ / MESGUL / BASARISIZ
        String[][] digerleri = {
                {"gelen-2", "CEVAPSIZ", "0555 200 00 02"},
                {"gelen-3", "MESGUL", "0555 200 00 03"},
                {"gelen-4", "BASARISIZ", "0555 200 00 04"}
        };
        for (String[] d : digerleri) {
            voipService.webhook(webhookKey, body("olay", "GELEN_ARAMA", "saglayiciCagriId", d[0],
                    "karsiTaraf", d[2]));
            Map<String, Object> sonuc = voipService.webhook(webhookKey, body("olay", d[1],
                    "saglayiciCagriId", d[0], "sureSn", 7));
            Map<String, Object> c = map(sonuc.get("cagri"));
            assertEquals(d[1], c.get("durum"));
            assertEquals(7, ((Number) c.get("sureSn")).intValue());
            assertNotNull(c.get("bitisTarihi"));
        }

        // Webhook hatalari
        BusinessException gecerliOlay = assertThrows(BusinessException.class, () -> voipService.webhook(
                webhookKey, body("olay", "YOK", "saglayiciCagriId", "gelen-1")));
        assertEquals("Gecersiz cagri olayi: YOK", gecerliOlay.getMessage());
        BusinessException eksikId = assertThrows(BusinessException.class, () -> voipService.webhook(
                webhookKey, body("olay", "CEVAPLANDI")));
        assertEquals("saglayiciCagriId zorunludur", eksikId.getMessage());
        BusinessException eksikKarsi = assertThrows(BusinessException.class, () -> voipService.webhook(
                webhookKey, body("olay", "GELEN_ARAMA", "saglayiciCagriId", "gelen-yeni")));
        assertEquals("karsiTaraf zorunludur", eksikKarsi.getMessage());
        ResourceNotFoundException cagriYok = assertThrows(ResourceNotFoundException.class, () -> voipService.webhook(
                webhookKey, body("olay", "TAMAMLANDI", "saglayiciCagriId", "olmayan-cagri")));
        assertEquals("Cagri bulunamadi", cagriYok.getMessage());
        ResourceNotFoundException anahtarYok = assertThrows(ResourceNotFoundException.class, () -> voipService.webhook(
                "yanlis-anahtar", body("olay", "CEVAPLANDI", "saglayiciCagriId", "gelen-1")));
        assertEquals("Gecersiz webhook anahtari", anahtarYok.getMessage());
        voipService.ayarKaydet(s, admin.getId(), body("aktif", false));
        assertThrows(ResourceNotFoundException.class, () -> voipService.webhook(
                webhookKey, body("olay", "CEVAPLANDI", "saglayiciCagriId", "gelen-1")));
        voipService.ayarKaydet(s, admin.getId(), body("aktif", true));

        // Manuel PATCH durum gecisleri
        Map<String, Object> manuel = map(voipService.aramaDurum(s, admin.getId(), gidenId, body("durum", "CEVAPLANDI"))
                .get("cagri"));
        assertEquals("CEVAPLANDI", manuel.get("durum"));
        assertNotNull(manuel.get("cevaplanmaTarihi"));
        Map<String, Object> tamamla = voipService.aramaDurum(s, admin.getId(), gidenId,
                body("durum", "TAMAMLANDI", "sureSn", 15, "notlar", "Manuel tamam"));
        assertEquals("TAMAMLANDI", map(tamamla.get("cagri")).get("durum"));
        assertEquals(15, ((Number) map(tamamla.get("cagri")).get("sureSn")).intValue());
        assertEquals("Manuel tamam", map(tamamla.get("cagri")).get("notlar"));
        assertFalse(liste(tamamla, "olaylar").isEmpty());
        assertEquals("Durum guncellendi: TAMAMLANDI", liste(tamamla, "olaylar").get(0).get("aciklama"));
        BusinessException terminalHata = assertThrows(BusinessException.class, () -> voipService.aramaDurum(
                s, admin.getId(), gidenId, body("durum", "CEVAPLANDI")));
        assertTrue(terminalHata.getMessage().startsWith("Gecersiz durum gecisi:"));
        assertThrows(BusinessException.class, () -> voipService.aramaDurum(s, admin.getId(), gidenId,
                body("durum", "BILINMEYEN")));

        // BASLATILDI -> CALIYOR -> CEVAPSIZ (manuel kayit uzerinden)
        VoipCagri manuelCagri = cagriRepo.save(VoipCagri.builder()
                .sirketId(s).cagriNo("CGR-MANUEL-1").yon("GIDEN").durum("BASLATILDI")
                .karsiTaraf("0555 300 00 00").baslangicTarihi(LocalDateTime.now().minusSeconds(5))
                .sureSn(0).build());
        BusinessException baslatildiHata = assertThrows(BusinessException.class, () -> voipService.aramaDurum(
                s, admin.getId(), manuelCagri.getId(), body("durum", "TAMAMLANDI")));
        assertEquals("Gecersiz durum gecisi: BASLATILDI -> TAMAMLANDI", baslatildiHata.getMessage());
        assertEquals("CALIYOR", map(voipService.aramaDurum(s, admin.getId(), manuelCagri.getId(),
                body("durum", "CALIYOR")).get("cagri")).get("durum"));
        assertThrows(BusinessException.class, () -> voipService.aramaDurum(s, admin.getId(), manuelCagri.getId(),
                body("durum", "CEVAPSIZ", "sureSn", -1)));
        Map<String, Object> cevapsizManuel = voipService.aramaDurum(s, admin.getId(), manuelCagri.getId(),
                body("durum", "CEVAPSIZ"));
        Map<String, Object> cm = map(cevapsizManuel.get("cagri"));
        assertEquals("CEVAPSIZ", cm.get("durum"));
        assertNotNull(cm.get("bitisTarihi"));
        assertTrue(((Number) cm.get("sureSn")).intValue() >= 4);

        // Not guncelleme
        Map<String, Object> notGuncel = voipService.aramaNot(s, gidenId,
                body("notlar", "Yeni not", "kayitUrl", "https://rec/2"));
        assertEquals("Yeni not", map(notGuncel.get("cagri")).get("notlar"));
        assertEquals("https://rec/2", map(notGuncel.get("cagri")).get("kayitUrl"));
        Map<String, Object> notSil = voipService.aramaNot(s, gidenId, body("notlar", ""));
        assertNull(map(notSil.get("cagri")).get("notlar"));
        assertEquals("https://rec/2", map(notSil.get("cagri")).get("kayitUrl"));
        assertThrows(BusinessException.class, () -> voipService.aramaNot(s, gidenId, body()));

        // Cagri listesi filtreleri + musteriAd/kullaniciAd
        Page<Map<String, Object>> gelenler = voipService.aramalar(s, "GELEN", null, null, null, null, 0, 20);
        assertTrue(gelenler.getContent().stream().allMatch(c -> "GELEN".equals(c.get("yon"))));
        assertEquals(5, gelenler.getTotalElements());
        Page<Map<String, Object>> tamamlananlar = voipService.aramalar(s, null, "TAMAMLANDI", null, null, null, 0, 20);
        assertEquals(2, tamamlananlar.getTotalElements()); // webhook gelen-1 + manuel giden
        assertEquals(1, voipService.aramalar(s, null, null, "Arayan Kisi", null, null, 0, 20).getTotalElements());
        assertEquals(1, voipService.aramalar(s, null, null, "0555 200 00 03", null, null, 0, 20).getTotalElements());
        String bugun = LocalDate.now().toString();
        assertEquals(6, voipService.aramalar(s, null, null, null, bugun, bugun, 0, 20).getTotalElements());
        assertTrue(voipService.aramalar(s, null, null, null, LocalDate.now().plusDays(3).toString(),
                LocalDate.now().plusDays(4).toString(), 0, 20).getContent().isEmpty());
        assertThrows(BusinessException.class, () -> voipService.aramalar(s, null, null, null, "xx", null, 0, 20));
        assertThrows(BusinessException.class, () -> voipService.aramalar(s, "YON", null, null, null, null, 0, 20));
        Page<Map<String, Object>> gidenler = voipService.aramalar(s, "GIDEN", null, null, null, null, 0, 20);
        Map<String, Object> gidenListe = gidenler.getContent().stream()
                .filter(c -> id(c.get("id")) == gidenId).findFirst().orElseThrow();
        assertEquals("Arayan Musteri", gidenListe.get("musteriAd"));
        assertEquals("Cagri Operatori", gidenListe.get("kullaniciAd"));
        Map<String, Object> gelenListe = tamamlananlar.getContent().stream()
                .filter(c -> id(c.get("id")) == gelenId).findFirst().orElseThrow();
        assertEquals("Arayan Musteri", gelenListe.get("musteriAd"));

        // Tenant izolasyonu
        assertTrue(voipService.aramalar(s2, null, null, null, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> voipService.aramaDetay(s2, gelenId));
        assertThrows(ResourceNotFoundException.class, () -> voipService.aramaNot(s2, gelenId, body("notlar", "x")));
        assertThrows(ResourceNotFoundException.class, () -> voipService.aramaDurum(s2, admin.getId(), gelenId,
                body("durum", "CEVAPLANDI")));

        // Kullanicilar / cariler
        List<Map<String, Object>> kullanicilar = voipService.kullanicilar(s);
        assertTrue(kullanicilar.stream().anyMatch(k -> id(k.get("id")) == operator.getId()
                && "Cagri Operatori".equals(k.get("ad"))));
        assertTrue(voipService.kullanicilar(s2).stream().noneMatch(k -> id(k.get("id")) == operator.getId()));
        List<Map<String, Object>> cariler = voipService.cariler(s, "Arayan");
        assertEquals(1, cariler.size());
        assertEquals(cari.getId(), id(cariler.get(0).get("id")));
        assertEquals("0555 111 22 33", cariler.get(0).get("telefon"));
        assertEquals("arayan@example.com", cariler.get(0).get("email"));
        assertTrue(cariler.stream().noneMatch(c -> cari2.getId().equals(id(c.get("id")))));
    }

    // ================================================================ VoIP ozet

    @Test
    @SuppressWarnings("unchecked")
    void voipOzetHesaplamalari() {
        Long s = 99845L;
        voipService.ayarKaydet(s, 1L, body("saglayici", "OZEL", "apiUrl", "https://ozet.example.com",
                "apiAnahtar", "ozet-key-1234", "dahiliNo", "200", "aramaYetkisi", true, "aktif", true));
        String key = String.valueOf(voipService.ayarGet(s).get("gelenWebhookAnahtari"));

        voipService.webhook(key, body("olay", "GELEN_ARAMA", "saglayiciCagriId", "o1", "karsiTaraf", "05551110001"));
        voipService.webhook(key, body("olay", "CEVAPLANDI", "saglayiciCagriId", "o1"));
        voipService.webhook(key, body("olay", "TAMAMLANDI", "saglayiciCagriId", "o1", "sureSn", 10));

        voipService.webhook(key, body("olay", "GELEN_ARAMA", "saglayiciCagriId", "o2", "karsiTaraf", "05551110002"));
        voipService.webhook(key, body("olay", "CEVAPSIZ", "saglayiciCagriId", "o2", "sureSn", 20));

        voipService.webhook(key, body("olay", "GELEN_ARAMA", "saglayiciCagriId", "o3", "karsiTaraf", "05551110003"));
        voipService.webhook(key, body("olay", "MESGUL", "saglayiciCagriId", "o3", "sureSn", 30));

        voipService.webhook(key, body("olay", "GELEN_ARAMA", "saglayiciCagriId", "o4", "karsiTaraf", "05551110004"));
        voipService.webhook(key, body("olay", "BASARISIZ", "saglayiciCagriId", "o4", "sureSn", 0));

        cagriRepo.save(VoipCagri.builder()
                .sirketId(s).cagriNo("CGR-OZET-DUN").yon("GIDEN").durum("BASLATILDI")
                .karsiTaraf("05551110005").baslangicTarihi(LocalDateTime.now().minusDays(1))
                .sureSn(0).build());

        Map<String, Object> ozet = voipService.ozet(s);
        assertEquals(5, ((Number) ozet.get("toplamCagri")).intValue());
        assertEquals(4, ((Number) ozet.get("gelenCagri")).intValue());
        assertEquals(1, ((Number) ozet.get("gidenCagri")).intValue());
        assertEquals(1, ((Number) ozet.get("cevaplanan")).intValue());
        assertEquals(1, ((Number) ozet.get("cevapsiz")).intValue());
        assertEquals(1, ((Number) ozet.get("mesgul")).intValue());
        assertEquals(1, ((Number) ozet.get("basarisiz")).intValue());
        assertEquals(60, ((Number) ozet.get("toplamSureSn")).intValue());
        assertEquals(20, ((Number) ozet.get("ortalamaSureSn")).intValue());
        assertEquals(4, ((Number) ozet.get("bugunCagri")).intValue());
        assertEquals(Boolean.TRUE, ozet.get("saglayiciTanimli"));

        // Bos sirkette ortalama null
        Map<String, Object> bosOzet = voipService.ozet(99846L);
        assertEquals(0, ((Number) bosOzet.get("toplamCagri")).intValue());
        assertNull(bosOzet.get("ortalamaSureSn"));
        assertEquals(0, ((Number) bosOzet.get("toplamSureSn")).intValue());
        assertEquals(Boolean.FALSE, bosOzet.get("saglayiciTanimli"));
    }
}
