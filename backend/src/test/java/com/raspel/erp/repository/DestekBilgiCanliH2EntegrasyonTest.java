package com.raspel.erp.repository;

import com.raspel.erp.entity.bilgi.Makale;
import com.raspel.erp.entity.destek.CanliOturum;
import com.raspel.erp.entity.destek.Talep;
import com.raspel.erp.entity.sistem.Bildirim;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.bilgi.MakaleRepository;
import com.raspel.erp.repository.destek.CanliOturumRepository;
import com.raspel.erp.repository.destek.TalepRepository;
import com.raspel.erp.repository.sistem.BildirimRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.bilgi.BilgiBankasiService;
import com.raspel.erp.service.destek.CanliDestekService;
import com.raspel.erp.service.destek.DestekSlaService;
import com.raspel.erp.service.destek.DestekTalepService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DestekBilgiCanliH2EntegrasyonTest {

    private static final Long T1 = 99201L;
    private static final Long T2 = 99202L;
    private static final Long T3 = 99203L;
    private static final Long T4 = 99204L;
    private static final Long T5 = 99205L;
    private static final Long T6 = 99206L;
    private static final Long T7 = 99207L;

    @Autowired private DestekTalepService talepService;
    @Autowired private DestekSlaService slaService;
    @Autowired private CanliDestekService canliService;
    @Autowired private BilgiBankasiService bilgiService;

    @Autowired private TalepRepository talepRepo;
    @Autowired private CanliOturumRepository oturumRepo;
    @Autowired private MakaleRepository makaleRepo;
    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private BildirimRepository bildirimRepo;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger sayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        sayac.set(0);
        when(seriNoServisi.destekTalepNoUret(anyLong())).thenAnswer(inv ->
                "DST-" + Year.now().getValue() + "-" + String.format("%06d", sayac.incrementAndGet()));
    }

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> talepMap(Map<String, Object> sonuc) {
        return (Map<String, Object>) sonuc.get("talep");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> mesajList(Map<String, Object> sonuc) {
        return (List<Map<String, Object>>) sonuc.get("mesajlar");
    }

    private Map<String, Object> talepBody(String konu) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("konu", konu);
        body.put("aciklama", "Detayli aciklama");
        body.put("oncelik", "NORMAL");
        return body;
    }

    private long bildirimSayisi(Long sirketId, String tur) {
        List<Bildirim> liste = bildirimRepo.findTop50BySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        return liste.stream().filter(b -> tur.equals(b.getTur())).count();
    }

    // ------------------------------------------------------------------ 1

    @Test
    void talepOlusturmaSlaVarsayilanlariTenantIzolasyonuVeHazirYanitlar() {
        Kullanici admin = kullanici(T1, "Destek Admin", "ADMIN");
        Kullanici ajan = kullanici(T1, "Destek Ajan", "USER");
        Kullanici digerSirket = kullanici(T2, "Diger Ajan", "ADMIN");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("konu", "Fatura yazdirma sorunu");
        body.put("aciklama", "Yazici faturayi basmiyor");
        body.put("oncelik", "YUKSEK");
        body.put("kategori", "Fatura");
        body.put("kanal", "WEB");
        body.put("kisiAd", "Ali Veli");
        body.put("kisiEposta", "ali@example.com");
        body.put("kisiTelefon", "05551112233");
        body.put("atananKullaniciId", ajan.getId());
        body.put("ekip", "Muhasebe");
        body.put("etiketler", List.of("fatura", "yazici"));
        body.put("cariId", 55L);

        Map<String, Object> sonuc = talepService.olustur(T1, admin.getId(), body);
        Map<String, Object> talep = talepMap(sonuc);
        assertTrue(mesajList(sonuc).isEmpty(), "Ilk sistem mesaji eklenmemeli");
        assertTrue(String.valueOf(talep.get("talepNo")).matches("DST-\\d{4}-\\d{6}"));
        assertEquals("YENI", talep.get("durum"));
        assertEquals("YUKSEK", talep.get("oncelik"));
        assertEquals("Fatura", talep.get("kategori"));
        assertEquals("WEB", talep.get("kanal"));
        assertEquals("Ali Veli", talep.get("kisiAd"));
        assertEquals("ali@example.com", talep.get("kisiEposta"));
        assertEquals("05551112233", talep.get("kisiTelefon"));
        assertEquals(ajan.getId(), ((Number) talep.get("atananKullaniciId")).longValue());
        assertEquals("Destek Ajan", talep.get("atananAd"));
        assertEquals("Muhasebe", talep.get("ekip"));
        assertEquals("fatura,yazici", talep.get("etiketler"));
        assertEquals("Yazici faturayi basmiyor", talep.get("aciklama"));
        assertEquals(admin.getId(), ((Number) talep.get("olusturanKullaniciId")).longValue());
        assertEquals(55L, ((Number) talep.get("cariId")).longValue());
        assertNotNull(talep.get("guncellemeTarihi"));
        assertNotNull(talep.get("portalToken"));
        assertNotNull(UUID.fromString(String.valueOf(talep.get("portalToken"))));
        assertEquals(Boolean.FALSE, talep.get("ilkYanitGecikti"));
        assertEquals(Boolean.FALSE, talep.get("cozumGecikti"));

        LocalDateTime olusturma = (LocalDateTime) talep.get("olusturmaTarihi");
        assertEquals(60, Duration.between(olusturma, (LocalDateTime) talep.get("ilkYanitHedef")).toMinutes());
        assertEquals(480, Duration.between(olusturma, (LocalDateTime) talep.get("cozumHedef")).toMinutes());
        assertTrue(bildirimSayisi(T1, "DESTEK") >= 1, "Atanan kullaniciya bildirim gitmeli");

        // Varsayilan SLA politikalari (4 oncelik)
        List<Map<String, Object>> sla = slaService.slaListe(T1);
        assertEquals(4, sla.size());
        assertEquals(List.of("DUSUK", "NORMAL", "YUKSEK", "ACIL"),
                sla.stream().map(m -> m.get("oncelik")).toList());
        assertEquals(480, sla.get(0).get("ilkYanitDakika"));
        assertEquals(4320, sla.get(0).get("cozumDakika"));
        assertEquals(240, sla.get(1).get("ilkYanitDakika"));
        assertEquals(2880, sla.get(1).get("cozumDakika"));
        assertEquals(15, sla.get(3).get("ilkYanitDakika"));
        assertEquals(240, sla.get(3).get("cozumDakika"));

        // Varsayilan NORMAL oncelikli ikinci talep
        Map<String, Object> ikinciSonuc = talepService.olustur(T1, admin.getId(), Map.of("konu", "Siparis gecikmesi"));
        Map<String, Object> ikinci = talepMap(ikinciSonuc);
        assertEquals("NORMAL", ikinci.get("oncelik"));
        assertTrue(String.valueOf(ikinci.get("talepNo")).matches("DST-\\d{4}-\\d{6}"));
        assertNotEquals(talep.get("talepNo"), ikinci.get("talepNo"));
        LocalDateTime ikinciOlusturma = (LocalDateTime) ikinci.get("olusturmaTarihi");
        assertEquals(240, Duration.between(ikinciOlusturma, (LocalDateTime) ikinci.get("ilkYanitHedef")).toMinutes());
        assertEquals(2880, Duration.between(ikinciOlusturma, (LocalDateTime) ikinci.get("cozumHedef")).toMinutes());

        Map<String, Object> ozet = talepService.ozet(T1, ajan.getId());
        assertEquals(2L, ((Number) ozet.get("acik")).longValue());
        assertEquals(2L, ((Number) ozet.get("yeni")).longValue());
        assertEquals(1L, ((Number) ozet.get("banaAtanan")).longValue());
        assertEquals(2L, ((Number) ozet.get("toplam")).longValue());

        Page<Map<String, Object>> hepsi = talepService.talepler(T1, null, null, null, null, null, 0, 20);
        assertEquals(2, hepsi.getTotalElements());
        assertEquals(1, talepService.talepler(T1, null, "YUKSEK", null, null, null, 0, 20).getTotalElements());
        assertEquals(1, talepService.talepler(T1, null, null, "SIPARIS", null, null, 0, 20).getTotalElements());
        assertEquals(1, talepService.talepler(T1, null, null, "ali@EXAMPLE.com", null, null, 0, 20).getTotalElements());
        assertEquals(1, talepService.talepler(T1, null, null, null, ajan.getId(), null, 0, 20).getTotalElements());
        assertEquals(0, talepService.talepler(T1, null, null, null, 99999L, null, 0, 20).getTotalElements());

        List<Map<String, Object>> kullanicilar = talepService.kullanicilar(T1);
        assertTrue(kullanicilar.stream().anyMatch(k -> ajan.getId().equals(((Number) k.get("id")).longValue())
                && "Destek Ajan".equals(k.get("ad"))));

        // Hazir yanitlar + tenant izolasyonu
        Map<String, Object> hazir = talepService.hazirYanitEkle(T1, Map.of("baslik", "Selam", "icerik", "Merhaba", "kategori", "Genel"));
        assertNotNull(hazir.get("id"));
        assertEquals(1, talepService.hazirYanitlar(T1).size());
        long hazirId = ((Number) hazir.get("id")).longValue();
        assertThrows(ResourceNotFoundException.class, () -> talepService.hazirYanitSil(T2, hazirId));
        assertEquals(1, talepService.hazirYanitlar(T1).size());
        talepService.hazirYanitSil(T1, hazirId);
        assertTrue(talepService.hazirYanitlar(T1).isEmpty());

        // Sirket izolasyonu: baska sirketin talebine erisim 404
        long talepId = ((Number) talep.get("id")).longValue();
        assertThrows(ResourceNotFoundException.class, () -> talepService.detay(T2, talepId));
        assertThrows(ResourceNotFoundException.class, () -> talepService.guncelle(T2, digerSirket.getId(), talepId,
                Map.of("durum", "ACIK")));
        assertThrows(ResourceNotFoundException.class, () -> talepService.mesajEkle(T2, digerSirket.getId(), talepId,
                Map.of("icerik", "x", "yon", "AJAN")));
        assertEquals(0, talepService.talepler(T2, null, null, null, null, null, 0, 20).getTotalElements());
        // Baska sirketin kullanicisini atama da engellenir
        assertThrows(ResourceNotFoundException.class, () -> talepService.olustur(T1, admin.getId(), Map.of(
                "konu", "Yetkisiz atama", "atananKullaniciId", digerSirket.getId())));
        // T2 icin ayri SLA politikalari olusur
        List<Map<String, Object>> slaT2 = slaService.slaListe(T2);
        assertEquals(4, slaT2.size());
        assertNotEquals(sla.get(0).get("id"), slaT2.get(0).get("id"));

        // SLA guncelleme ve dogrulama
        List<Map<String, Object>> guncelSla = slaService.slaGuncelle(T1, List.of(
                Map.of("oncelik", "YUKSEK", "ilkYanitDakika", 30, "cozumDakika", 300)));
        Map<String, Object> yuksek = guncelSla.stream().filter(m -> "YUKSEK".equals(m.get("oncelik")))
                .findFirst().orElseThrow();
        assertEquals(30, yuksek.get("ilkYanitDakika"));
        assertEquals(300, yuksek.get("cozumDakika"));
        assertThrows(BusinessException.class, () -> slaService.slaGuncelle(T1, List.of(
                Map.of("oncelik", "OLMAYAN", "ilkYanitDakika", 10, "cozumDakika", 20))));
        assertThrows(BusinessException.class, () -> slaService.slaGuncelle(T1, List.of(
                Map.of("oncelik", "NORMAL", "ilkYanitDakika", 0, "cozumDakika", 20))));
        assertThrows(BusinessException.class, () -> talepService.olustur(T1, admin.getId(),
                Map.of("konu", "Kotu oncelik", "oncelik", "COK_ACIL")));
        assertThrows(BusinessException.class, () -> talepService.olustur(T1, admin.getId(), Map.of("konu", " ")));
    }

    // ------------------------------------------------------------------ 2

    @Test
    void durumGecisiIlkYanitMesajVeOncelikGuncelleme() {
        Kullanici admin = kullanici(T3, "Durum Admin", "ADMIN");
        Kullanici ajan = kullanici(T3, "Durum Ajan", "USER");

        long talepId = ((Number) talepMap(talepService.olustur(T3, admin.getId(),
                talepBody("Durum testi"))).get("id")).longValue();

        // IC_NOT ilk yanit sayilmaz ve durumu degistirmez
        Map<String, Object> icNotSonuc = talepService.mesajEkle(T3, admin.getId(), talepId,
                Map.of("icerik", "Ic not", "yon", "IC_NOT"));
        assertNull(talepMap(icNotSonuc).get("ilkYanitTarihi"));
        assertEquals("YENI", talepMap(icNotSonuc).get("durum"));
        assertEquals(1, mesajList(icNotSonuc).size());
        assertEquals("IC_NOT", mesajList(icNotSonuc).get(0).get("yon"));

        // Gecersiz yon 400
        assertThrows(BusinessException.class, () -> talepService.mesajEkle(T3, admin.getId(), talepId,
                Map.of("icerik", "x", "yon", "MUSTERI")));
        assertThrows(BusinessException.class, () -> talepService.mesajEkle(T3, admin.getId(), talepId,
                Map.of("icerik", "x")));
        assertThrows(BusinessException.class, () -> talepService.mesajEkle(T3, admin.getId(), talepId,
                Map.of("icerik", " ", "yon", "AJAN")));

        // AJAN mesaji: ilk yanit + BEKLEMEDE
        Map<String, Object> ajanSonuc = talepService.mesajEkle(T3, ajan.getId(), talepId,
                Map.of("icerik", "Musteriye donduk", "yon", "AJAN"));
        Map<String, Object> ajanTalep = talepMap(ajanSonuc);
        assertNotNull(ajanTalep.get("ilkYanitTarihi"));
        assertEquals("BEKLEMEDE", ajanTalep.get("durum"));
        assertEquals(2, mesajList(ajanSonuc).size());
        Map<String, Object> ajanMesaj = mesajList(ajanSonuc).get(1);
        assertEquals("AJAN", ajanMesaj.get("yon"));
        assertEquals(ajan.getId(), ((Number) ajanMesaj.get("kullaniciId")).longValue());
        assertEquals("Durum Ajan", ajanMesaj.get("gonderenAd"));

        // COZULDU -> cozulme_tarihi; yeniden acilinca null
        Map<String, Object> cozuldu = talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("durum", "COZULDU", "kategori", "Teknik"));
        assertEquals("COZULDU", talepMap(cozuldu).get("durum"));
        assertNotNull(talepMap(cozuldu).get("cozulmeTarihi"));
        assertEquals("Teknik", talepMap(cozuldu).get("kategori"));
        Map<String, Object> yeniden = talepService.guncelle(T3, admin.getId(), talepId, Map.of("durum", "BEKLEMEDE"));
        assertEquals("BEKLEMEDE", talepMap(yeniden).get("durum"));
        assertNull(talepMap(yeniden).get("cozulmeTarihi"));
        Map<String, Object> kapali = talepService.guncelle(T3, admin.getId(), talepId, Map.of("durum", "KAPALI"));
        assertNotNull(talepMap(kapali).get("cozulmeTarihi"));
        assertThrows(BusinessException.class, () -> talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("durum", "BOZUK")));
        assertThrows(BusinessException.class, () -> talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("oncelik", "BOZUK")));

        // Oncelik degisimi SLA hedeflerini gunceller (ACIL 15/240)
        Map<String, Object> acil = talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("oncelik", "ACIL", "durum", "ACIK", "ekip", "Teknik", "etiketler", "acil,donus"));
        Map<String, Object> acilTalep = talepMap(acil);
        assertEquals("ACIL", acilTalep.get("oncelik"));
        assertEquals("ACIK", acilTalep.get("durum"));
        assertNull(acilTalep.get("cozulmeTarihi"));
        assertEquals("Teknik", acilTalep.get("ekip"));
        assertEquals("acil,donus", acilTalep.get("etiketler"));
        LocalDateTime ilkHedef = (LocalDateTime) acilTalep.get("ilkYanitHedef");
        LocalDateTime cozumHedef = (LocalDateTime) acilTalep.get("cozumHedef");
        assertEquals(225, Duration.between(ilkHedef, cozumHedef).toMinutes());

        // Atama + bildirim
        long oncekiBildirim = bildirimSayisi(T3, "DESTEK");
        Map<String, Object> atandi = talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("atananKullaniciId", ajan.getId()));
        assertEquals(ajan.getId(), ((Number) talepMap(atandi).get("atananKullaniciId")).longValue());
        assertEquals("Durum Ajan", talepMap(atandi).get("atananAd"));
        assertTrue(bildirimSayisi(T3, "DESTEK") > oncekiBildirim);
        Map<String, Object> atamaKaldir = talepService.guncelle(T3, admin.getId(), talepId,
                Map.of("atananKullaniciId", ""));
        assertNull(talepMap(atamaKaldir).get("atananKullaniciId"));

        // Gecikmis filtre + ozet
        Talep t = talepRepo.findById(talepId).orElseThrow();
        t.setIlkYanitTarihi(null);
        t.setIlkYanitHedef(LocalDateTime.now().minusMinutes(10));
        t.setCozumHedef(LocalDateTime.now().plusHours(5));
        talepRepo.save(t);
        Page<Map<String, Object>> gecikmisSonuc = talepService.talepler(T3, null, null, null, null, true, 0, 20);
        assertEquals(1, gecikmisSonuc.getTotalElements());
        Map<String, Object> gecikmisTalep = gecikmisSonuc.getContent().get(0);
        assertEquals(Boolean.TRUE, gecikmisTalep.get("ilkYanitGecikti"));
        assertEquals(Boolean.FALSE, gecikmisTalep.get("cozumGecikti"));
        assertTrue(((Number) talepService.ozet(T3, null).get("gecikmis")).longValue() >= 1);
    }

    // ------------------------------------------------------------------ 3

    @Test
    void publicPortalTokenIcNotGizlemeVeMusteriMesaji() {
        Kullanici admin = kullanici(T4, "Portal Admin", "ADMIN");
        Map<String, Object> olusan = talepService.olustur(T4, admin.getId(), Map.of("konu", "Portal testi"));
        Map<String, Object> talep = talepMap(olusan);
        long id = ((Number) talep.get("id")).longValue();
        String token = String.valueOf(talep.get("portalToken"));

        talepService.mesajEkle(T4, admin.getId(), id, Map.of("icerik", "Ajan cevabi", "yon", "AJAN"));
        talepService.mesajEkle(T4, admin.getId(), id, Map.of("icerik", "GIZLI IC NOT", "yon", "IC_NOT"));

        long oncekiBildirim = bildirimSayisi(T4, "DESTEK");
        Map<String, Object> publicSonuc = talepService.publicTalep(token);
        @SuppressWarnings("unchecked")
        Map<String, Object> publicTalep = (Map<String, Object>) publicSonuc.get("talep");
        assertEquals(talep.get("talepNo"), publicTalep.get("talepNo"));
        assertEquals("Portal testi", publicTalep.get("konu"));
        assertEquals("BEKLEMEDE", publicTalep.get("durum"));
        assertEquals("NORMAL", publicTalep.get("oncelik"));
        assertNull(publicTalep.get("portalToken"), "Public yanit portal tokenini tekrar sizdirmamali");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> mesajlar = (List<Map<String, Object>>) publicSonuc.get("mesajlar");
        assertEquals(1, mesajlar.size());
        assertEquals("AJAN", mesajlar.get(0).get("yon"));
        assertTrue(mesajlar.stream().noneMatch(m -> "IC_NOT".equals(m.get("yon"))));
        assertTrue(mesajlar.stream().noneMatch(m -> String.valueOf(m.get("icerik")).contains("GIZLI")));

        // Musteri mesaji ekler; durum ACIK; bildirim gider; IC_NOT hala gizli
        Map<String, Object> cevap = talepService.publicMesaj(token, Map.of("icerik", "Musteri cevabi"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cevapMesajlari = (List<Map<String, Object>>) cevap.get("mesajlar");
        assertEquals(2, cevapMesajlari.size());
        assertTrue(cevapMesajlari.stream().anyMatch(m -> "MUSTERI".equals(m.get("yon"))
                && "Musteri cevabi".equals(m.get("icerik"))));
        assertTrue(cevapMesajlari.stream().noneMatch(m -> "IC_NOT".equals(m.get("yon"))));
        @SuppressWarnings("unchecked")
        Map<String, Object> cevapTalep = (Map<String, Object>) cevap.get("talep");
        assertEquals("ACIK", cevapTalep.get("durum"));
        assertTrue(bildirimSayisi(T4, "DESTEK") > oncekiBildirim);

        // Kapanmis talebe musteri mesaji durumu ACIK yapar ve cozulme tarihini temizler
        talepService.guncelle(T4, admin.getId(), id, Map.of("durum", "KAPALI"));
        assertNotNull(talepMap(talepService.detay(T4, id)).get("cozulmeTarihi"));
        talepService.publicMesaj(token, Map.of("icerik", "Tekrar acin"));
        Map<String, Object> detay = talepMap(talepService.detay(T4, id));
        assertEquals("ACIK", detay.get("durum"));
        assertNull(detay.get("cozulmeTarihi"));

        // Bilinmeyen/bos token 404 (401 degil)
        assertThrows(ResourceNotFoundException.class, () -> talepService.publicTalep("olmayan-token"));
        assertThrows(ResourceNotFoundException.class, () -> talepService.publicTalep(" "));
        assertThrows(ResourceNotFoundException.class, () -> talepService.publicMesaj("olmayan-token",
                Map.of("icerik", "x")));
        assertThrows(BusinessException.class, () -> talepService.publicMesaj(token, Map.of("icerik", " ")));
    }

    // ------------------------------------------------------------------ 4

    @Test
    void wikiMakaleRevizyonAramaGoruntulenmeVeArsiv() {
        Kullanici admin = kullanici(T5, "Wiki Admin", "ADMIN");
        Map<String, Object> olusan = bilgiService.makaleOlustur(T5, admin.getId(), Map.of(
                "baslik", "Fatura Iade Rehberi",
                "ozet", "Iade adimlari",
                "icerik", "Fatura iade icin once form doldurun",
                "kategori", "Fatura",
                "etiketler", List.of("iade", "fatura"),
                "durum", "TASLAK",
                "gorunurluk", "SIRKET"));
        long id = ((Number) olusan.get("id")).longValue();
        assertEquals("Fatura Iade Rehberi", olusan.get("baslik"));
        assertEquals("TASLAK", olusan.get("durum"));
        assertEquals("SIRKET", olusan.get("gorunurluk"));
        assertEquals("iade,fatura", olusan.get("etiketler"));
        assertEquals("Wiki Admin", olusan.get("olusturanAd"));
        assertEquals("Wiki Admin", olusan.get("guncelleyenAd"));
        assertEquals(0, olusan.get("goruntulenme"));
        assertNull(olusan.get("yayinTarihi"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rev1 = (List<Map<String, Object>>) olusan.get("revizyonlar");
        assertEquals(1, rev1.size());
        assertEquals(1, rev1.get(0).get("surumNo"));
        assertEquals("Wiki Admin", rev1.get(0).get("olusturanAd"));

        // Guncelleme: yeni revizyon + yayin tarihi
        Map<String, Object> guncel = bilgiService.makaleGuncelle(T5, admin.getId(), id, Map.of(
                "baslik", "Fatura Iade Rehberi v2",
                "icerik", "Guncel icerik ozelkelime icerir",
                "durum", "YAYINDA",
                "gorunurluk", "HERKESE_ACIK",
                "degisiklikNotu", "Icerik guncellendi"));
        assertEquals("YAYINDA", guncel.get("durum"));
        assertEquals("HERKESE_ACIK", guncel.get("gorunurluk"));
        assertEquals("Icerik guncellendi", ((List<?>) guncel.get("revizyonlar")).get(0) instanceof Map<?, ?> m
                ? m.get("degisiklikNotu") : null);
        assertNotNull(guncel.get("yayinTarihi"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rev2 = (List<Map<String, Object>>) guncel.get("revizyonlar");
        assertEquals(2, rev2.size());
        assertEquals(2, rev2.get(0).get("surumNo"));
        assertEquals(1, rev2.get(1).get("surumNo"));

        assertEquals("Guncel icerik ozelkelime icerir", guncel.get("icerik"));

        // Arama (buyuk/kucuk harf duyarsiz, icerik/etiket/baslik/ozet)
        assertEquals(1, bilgiService.makaleler(T5, null, null, "v2", 0, 20).getTotalElements());
        assertEquals("Guncel icerik ozelkelime icerir", makaleRepo.findById(id).orElseThrow().getIcerik());
        assertEquals(1, bilgiService.makaleler(T5, null, null, "OZELKELIME", 0, 20).getTotalElements());
        assertEquals(1, bilgiService.makaleler(T5, null, null, "IADE", 0, 20).getTotalElements());
        assertEquals(1, bilgiService.makaleler(T5, "YAYINDA", "fatura", null, 0, 20).getTotalElements());
        assertEquals(0, bilgiService.makaleler(T5, null, null, "bulunmayan-kelime", 0, 20).getTotalElements());
        assertEquals(0, bilgiService.makaleler(T5, "TASLAK", null, null, 0, 20).getTotalElements());
        assertThrows(BusinessException.class, () -> bilgiService.makaleler(T5, "BOZUK", null, null, 0, 20));

        // Detay goruntulenme +1 (YAYINDA)
        assertEquals(1, bilgiService.makaleDetay(T5, id).get("goruntulenme"));
        assertEquals(2, bilgiService.makaleDetay(T5, id).get("goruntulenme"));
        Page<Map<String, Object>> liste = bilgiService.makaleler(T5, null, null, null, 0, 20);
        assertEquals(1, liste.getTotalElements());
        assertEquals(2, liste.getContent().get(0).get("goruntulenme"));

        // Tenant izolasyonu
        assertThrows(ResourceNotFoundException.class, () -> bilgiService.makaleDetay(T2, id));
        assertThrows(ResourceNotFoundException.class, () -> bilgiService.makaleGuncelle(T2, admin.getId(), id,
                Map.of("baslik", "Hack")));
        assertThrows(ResourceNotFoundException.class, () -> bilgiService.makaleSil(T2, id));
        assertEquals(0, bilgiService.makaleler(T2, null, null, null, 0, 20).getTotalElements());

        // Gecersiz degerler 400
        assertThrows(BusinessException.class, () -> bilgiService.makaleOlustur(T5, admin.getId(),
                Map.of("baslik", "X", "durum", "BOZUK")));
        assertThrows(BusinessException.class, () -> bilgiService.makaleOlustur(T5, admin.getId(),
                Map.of("baslik", "X", "gorunurluk", "BOZUK")));
        assertThrows(BusinessException.class, () -> bilgiService.makaleOlustur(T5, admin.getId(),
                Map.of("baslik", " ")));
        assertThrows(BusinessException.class, () -> bilgiService.makaleGuncelle(T5, admin.getId(), id,
                Map.of("durum", "BOZUK")));

        // Soft delete -> ARSIV, fiziksel silme yok, goruntulenme artmaz
        Map<String, Object> silindi = bilgiService.makaleSil(T5, id);
        assertEquals("ARSIV", silindi.get("durum"));
        Makale ham = makaleRepo.findById(id).orElseThrow();
        assertEquals("ARSIV", ham.getDurum());
        assertEquals(2, bilgiService.makaleDetay(T5, id).get("goruntulenme"));
        assertEquals("ARSIV", bilgiService.makaleDetay(T5, id).get("durum"));
    }

    // ------------------------------------------------------------------ 5

    @Test
    void canliDestekAyarPublicOturumAjanYanitiVeKapatma() {
        Kullanici ajan = kullanici(T6, "Canli Ajan", "USER");
        Map<String, Object> ayar = canliService.ayar(T6);
        assertNotNull(ayar.get("widgetAnahtari"));
        assertNotNull(UUID.fromString(String.valueOf(ayar.get("widgetAnahtari"))));
        assertEquals(Boolean.TRUE, ayar.get("aktif"));
        assertEquals(CanliDestekService.VARSAYILAN_KARSILAMA, ayar.get("karsilamaMesaji"));
        long ayarId = ((Number) ayar.get("id")).longValue();
        assertEquals(ayarId, ((Number) canliService.ayar(T6).get("id")).longValue());

        Map<String, Object> guncelAyar = canliService.ayarGuncelle(T6,
                Map.of("aktif", true, "karsilamaMesaji", "Merhaba test"));
        assertEquals("Merhaba test", guncelAyar.get("karsilamaMesaji"));
        String eskiKey = String.valueOf(guncelAyar.get("widgetAnahtari"));
        Map<String, Object> yenilenen = canliService.ayarAnahtarYenile(T6);
        assertNotEquals(eskiKey, yenilenen.get("widgetAnahtari"));
        assertEquals("Merhaba test", yenilenen.get("karsilamaMesaji"));
        String widgetKey = String.valueOf(yenilenen.get("widgetAnahtari"));

        // Public: bilinmeyen widget 404, KVKK onayi yoksa 400
        assertThrows(ResourceNotFoundException.class, () -> canliService.publicOturumOlustur(
                Map.of("widgetKey", "olmayan", "ad", "Ziyaretci", "eposta", "z@example.com", "kvkkOnay", true)));
        assertThrows(BusinessException.class, () -> canliService.publicOturumOlustur(
                Map.of("widgetKey", widgetKey, "ad", "Ziyaretci", "eposta", "z@example.com", "kvkkOnay", false)));
        assertThrows(ResourceNotFoundException.class, () -> canliService.publicOturumOlustur(Map.of()));

        Map<String, Object> oturumSonuc = canliService.publicOturumOlustur(Map.of(
                "widgetKey", widgetKey, "ad", "Ziyaretci Bir", "eposta", "z@example.com", "kvkkOnay", true));
        String token = String.valueOf(oturumSonuc.get("token"));
        assertNotNull(UUID.fromString(token));
        assertEquals("BEKLIYOR", oturumSonuc.get("durum"));

        Map<String, Object> publicDurum = canliService.publicOturum(token);
        assertEquals("BEKLIYOR", publicDurum.get("durum"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ilkMesajlar = (List<Map<String, Object>>) publicDurum.get("mesajlar");
        assertEquals(1, ilkMesajlar.size());
        assertEquals("SISTEM", ilkMesajlar.get(0).get("gonderen"));
        assertEquals("Merhaba test", ilkMesajlar.get(0).get("icerik"));

        Map<String, Object> ziyaretciSonuc = canliService.publicMesaj(token, Map.of("icerik", "Merhaba yardim"));
        assertEquals("AKTIF", ziyaretciSonuc.get("durum"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ziyaretciMesajlari = (List<Map<String, Object>>) ziyaretciSonuc.get("mesajlar");
        assertEquals(2, ziyaretciMesajlari.size());
        assertEquals("ZIYARETCI", ziyaretciMesajlari.get(1).get("gonderen"));
        assertEquals("Ziyaretci Bir", ziyaretciMesajlari.get(1).get("gonderenAd"));

        // Ajan listesi + son mesaj
        Page<Map<String, Object>> oturumlar = canliService.oturumlar(T6, null, 0, 20);
        assertEquals(1, oturumlar.getTotalElements());
        Map<String, Object> listeSatiri = oturumlar.getContent().get(0);
        assertEquals("Merhaba yardim", listeSatiri.get("sonMesaj"));
        assertEquals("AKTIF", listeSatiri.get("durum"));
        long oturumId = ((Number) listeSatiri.get("id")).longValue();

        // Ajan detay acinca ziyaretci mesajlari okundu=true
        Map<String, Object> detay = canliService.oturumDetay(T6, oturumId);
        @SuppressWarnings("unchecked")
        Map<String, Object> oturumMap = (Map<String, Object>) detay.get("oturum");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> detayMesajlar = (List<Map<String, Object>>) detay.get("mesajlar");
        assertEquals("Ziyaretci Bir", oturumMap.get("ziyaretciAd"));
        assertEquals("z@example.com", oturumMap.get("ziyaretciEposta"));
        Map<String, Object> visitorMesaj = detayMesajlar.stream()
                .filter(m -> "ZIYARETCI".equals(m.get("gonderen"))).findFirst().orElseThrow();
        assertEquals(Boolean.TRUE, visitorMesaj.get("okundu"));

        // Ajan mesaji: atanan atanir, durum AKTIF
        Map<String, Object> ajanSonuc = canliService.mesajGonder(T6, ajan.getId(), oturumId,
                Map.of("icerik", "Buyurun, yardimci olayim"));
        @SuppressWarnings("unchecked")
        Map<String, Object> ajanOturum = (Map<String, Object>) ajanSonuc.get("oturum");
        assertEquals(ajan.getId(), ((Number) ajanOturum.get("atananKullaniciId")).longValue());
        assertEquals("Canli Ajan", ajanOturum.get("atananAd"));
        assertEquals("AKTIF", ajanOturum.get("durum"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ajanMesajlari = (List<Map<String, Object>>) ajanSonuc.get("mesajlar");
        Map<String, Object> sonMesaj = ajanMesajlari.get(ajanMesajlari.size() - 1);
        assertEquals("AJAN", sonMesaj.get("gonderen"));
        assertEquals("Canli Ajan", sonMesaj.get("gonderenAd"));
        assertEquals("Buyurun, yardimci olayim", sonMesaj.get("icerik"));

        // Tenant izolasyonu
        assertThrows(ResourceNotFoundException.class, () -> canliService.oturumDetay(T2, oturumId));
        assertThrows(ResourceNotFoundException.class, () -> canliService.mesajGonder(T2, ajan.getId(), oturumId,
                Map.of("icerik", "Yetkisiz")));
        assertThrows(ResourceNotFoundException.class, () -> canliService.kapat(T2, oturumId));
        assertEquals(0, canliService.oturumlar(T2, null, 0, 20).getTotalElements());

        // Kapatma
        Map<String, Object> kapali = canliService.kapat(T6, oturumId);
        @SuppressWarnings("unchecked")
        Map<String, Object> kapaliOturum = (Map<String, Object>) kapali.get("oturum");
        assertEquals("KAPALI", kapaliOturum.get("durum"));
        CanliOturum ham = oturumRepo.findById(oturumId).orElseThrow();
        assertNotNull(ham.getKapanmaTarihi());

        // Bilinmeyen token 404
        assertThrows(ResourceNotFoundException.class, () -> canliService.publicOturum("olmayan-token"));
        assertThrows(ResourceNotFoundException.class, () -> canliService.publicMesaj("olmayan-token",
                Map.of("icerik", "x")));
        assertThrows(BusinessException.class, () -> canliService.publicMesaj(token, Map.of("icerik", " ")));
        assertThrows(BusinessException.class, () -> canliService.mesajGonder(T6, ajan.getId(), oturumId,
                Map.of("icerik", " ")));
    }

    // ------------------------------------------------------------------ 6

    @Test
    void slaGecikmeBildirimiHerHedefIcinYalnizcaBirKezaGonderilir() {
        Kullanici admin = kullanici(T7, "SLA Admin", "ADMIN");
        long talepId = ((Number) talepMap(talepService.olustur(T7, admin.getId(),
                talepBody("SLA gecikme testi"))).get("id")).longValue();

        Talep t = talepRepo.findById(talepId).orElseThrow();
        t.setIlkYanitTarihi(null);
        t.setCozulmeTarihi(null);
        t.setIlkYanitHedef(LocalDateTime.now().minusMinutes(10));
        t.setCozumHedef(LocalDateTime.now().plusHours(10));
        t.setIlkYanitGecikmeBildirildi(false);
        t.setCozumGecikmeBildirildi(false);
        talepRepo.save(t);
        assertEquals(0, bildirimSayisi(T7, "DESTEK_SLA"));

        assertEquals(1, slaService.slaKontrolEt(T7));
        assertEquals(1, bildirimSayisi(T7, "DESTEK_SLA"));
        Talep sonra = talepRepo.findById(talepId).orElseThrow();
        assertEquals(Boolean.TRUE, sonra.getIlkYanitGecikmeBildirildi());
        assertEquals(Boolean.FALSE, sonra.getCozumGecikmeBildirildi());
        Bildirim b = bildirimRepo.findTop50BySirketIdOrderByOlusturmaTarihiDesc(T7).stream()
                .filter(x -> "DESTEK_SLA".equals(x.getTur())).findFirst().orElseThrow();
        assertTrue(b.getBaslik().contains(sonra.getTalepNo()));

        // Ayni hedef icin tekrar bildirim gitmez
        assertEquals(0, slaService.slaKontrolEt(T7));
        assertEquals(1, bildirimSayisi(T7, "DESTEK_SLA"));

        // Cozum hedefi de gecince bir kez daha gider
        Talep t2 = talepRepo.findById(talepId).orElseThrow();
        t2.setCozumHedef(LocalDateTime.now().minusMinutes(1));
        talepRepo.save(t2);
        assertEquals(1, slaService.slaKontrolEt(T7));
        assertEquals(2, bildirimSayisi(T7, "DESTEK_SLA"));
        Talep son = talepRepo.findById(talepId).orElseThrow();
        assertEquals(Boolean.TRUE, son.getIlkYanitGecikmeBildirildi());
        assertEquals(Boolean.TRUE, son.getCozumGecikmeBildirildi());
        assertEquals(0, slaService.slaKontrolEt(T7));
        assertEquals(2, bildirimSayisi(T7, "DESTEK_SLA"));

        // Kapanmis talepler taranmaz
        Talep t3 = talepRepo.findById(talepId).orElseThrow();
        t3.setDurum("COZULDU");
        t3.setIlkYanitGecikmeBildirildi(false);
        t3.setCozumGecikmeBildirildi(false);
        talepRepo.save(t3);
        assertEquals(0, slaService.slaKontrolEt(T7));
        assertEquals(2, bildirimSayisi(T7, "DESTEK_SLA"));
    }
}
