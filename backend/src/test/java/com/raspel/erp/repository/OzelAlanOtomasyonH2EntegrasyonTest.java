package com.raspel.erp.repository;

import com.raspel.erp.entity.otomasyon.OtomasyonKuralCalisma;
import com.raspel.erp.entity.otomasyon.OtomasyonOlay;
import com.raspel.erp.entity.ozelalan.OzelAlanDeger;
import com.raspel.erp.entity.sistem.Bildirim;
import com.raspel.erp.entity.sistem.Gorev;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.otomasyon.OtomasyonKuralCalismaRepository;
import com.raspel.erp.repository.otomasyon.OtomasyonOlayRepository;
import com.raspel.erp.repository.ozelalan.OzelAlanDegerRepository;
import com.raspel.erp.repository.sistem.BildirimRepository;
import com.raspel.erp.repository.sistem.GorevRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.ozelalan.OzelAlanService;
import com.raspel.erp.service.otomasyon.OtomasyonService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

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
class OzelAlanOtomasyonH2EntegrasyonTest {

    @Autowired private OzelAlanService ozelAlanService;
    @Autowired private OtomasyonService otomasyonService;
    @Autowired private KullaniciRepository kullaniciRepo;
    @Autowired private BildirimRepository bildirimRepo;
    @Autowired private GorevRepository gorevRepo;
    @Autowired private OzelAlanDegerRepository degerRepo;
    @Autowired private OtomasyonOlayRepository olayRepo;
    @Autowired private OtomasyonKuralCalismaRepository calismaRepo;

    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger sayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        sayac.set(0);
        int yil = Year.now().getValue();
        when(seriNoServisi.otomasyonKuralNoUret(anyLong())).thenAnswer(inv ->
                "KRL-" + yil + "-" + String.format("%06d", sayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private Kullanici kullanici(Long sirketId, String ad, String rol) {
        return kullaniciRepo.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + sirketId + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(rol).sirketId(sirketId).active(true).build());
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

    private Map<String, Object> alanBody(String varlikTuru, String kod, String etiket, String tip) {
        return body("varlikTuru", varlikTuru, "alanKodu", kod, "etiket", etiket, "alanTipi", tip);
    }

    private Map<String, Object> kuralBody(String ad, String varlikTuru, String olay,
                                          List<Map<String, Object>> kosullar,
                                          List<Map<String, Object>> aksiyonlar) {
        return body("ad", ad, "varlikTuru", varlikTuru, "olay", olay,
                "kosullar", kosullar, "aksiyonlar", aksiyonlar);
    }

    private Map<String, Object> aksiyon(String tip, Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tip", tip);
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }

    private Map<String, Object> kosul(String alan, String operator, Object deger) {
        return body("alan", alan, "operator", operator, "deger", deger);
    }

    // ================================================================ ozel alan

    @Test
    void ozelAlanTanimDegerVeFormDuzeniYasamDongusu() {
        Long s1 = 99701L;
        Long s2 = 99702L;
        Kullanici admin = kullanici(s1, "Ozel Alan Admin", "ADMIN");

        // Varlik turleri
        List<Map<String, Object>> turler = ozelAlanService.varlikTurleri();
        assertEquals(7, turler.size());
        assertEquals("CARI", turler.get(0).get("kod"));
        assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(s1, admin.getId(),
                alanBody("BILINMEYEN", "kod1", "Etiket", "METIN")));
        // Alan kodu regex
        BusinessException kodHata = assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(
                s1, admin.getId(), alanBody("CARI", "1abc", "Etiket", "METIN")));
        assertEquals("Alan kodu kucuk harf ile baslamali, harf/rakam/alt cizgi icermelidir", kodHata.getMessage());
        assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(
                s1, admin.getId(), alanBody("CARI", "ab", "Etiket", "GECERSIZ")));
        // SECIM secenek zorunlu
        assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(
                s1, admin.getId(), alanBody("CARI", "secim1", "Secim", "SECIM")));
        // Gecersiz regex
        BusinessException regexHata = assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(
                s1, admin.getId(), body("varlikTuru", "CARI", "alanKodu", "kod2", "etiket", "Regexli",
                        "alanTipi", "METIN", "dogrulama", body("regex", "["))));
        assertEquals("Gecersiz regex", regexHata.getMessage());

        // Alan tanimlari
        Map<String, Object> email = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "email", "etiket", "E-posta", "alanTipi", "EPOSTA",
                "zorunlu", true, "sira", 1));
        Map<String, Object> puan = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "puan", "etiket", "Puan", "alanTipi", "SAYI",
                "zorunlu", true, "sira", 2, "dogrulama", body("min", 0, "max", 100)));
        Map<String, Object> durum = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "durum", "etiket", "Durum", "alanTipi", "SECIM",
                "secenekler", List.of("A", "B"), "varsayilanDeger", "A", "sira", 3));
        Map<String, Object> etiketler = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "etiketler", "etiket", "Etiketler", "alanTipi", "COKLU_SECIM",
                "secenekler", List.of("X", "Y", "Z"), "varsayilanDeger", "Z,X", "sira", 4));
        Map<String, Object> tarih = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "tarih", "etiket", "Tarih", "alanTipi", "TARIH", "sira", 5));
        Map<String, Object> aktifMi = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "aktif_mi", "etiket", "Aktif Mi", "alanTipi", "BOOLEAN", "sira", 6));
        Map<String, Object> notAlani = ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "not_alani", "etiket", "Not", "alanTipi", "METIN", "sira", 7));
        long emailId = id(email.get("id"));
        long puanId = id(puan.get("id"));
        assertEquals("CARI", email.get("varlikTuru"));
        assertEquals("email", email.get("alanKodu"));
        assertEquals(Boolean.TRUE, email.get("zorunlu"));
        assertEquals(List.of("A", "B"), durum.get("secenekler"));
        assertEquals("A", durum.get("varsayilanDeger"));
        assertEquals("[\"X\",\"Z\"]", etiketler.get("varsayilanDeger"));
        assertNull(email.get("secenekler"));
        assertNull(notAlani.get("secenekler"));

        // Unique alan kodu
        BusinessException unique = assertThrows(BusinessException.class, () -> ozelAlanService.alanOlustur(
                s1, admin.getId(), alanBody("CARI", "email", "Tekrar", "METIN")));
        assertEquals("Bu varlik turunde alan kodu zaten mevcut", unique.getMessage());

        // Listeleme / filtre
        assertEquals(7, ozelAlanService.alanlar(s1, "CARI", null, null).size());
        assertEquals(1, ozelAlanService.alanlar(s1, "CARI", "puan", null).size());
        assertEquals(0, ozelAlanService.alanlar(s1, "STOK", null, null).size());
        assertTrue(ozelAlanService.alanlar(s2, null, null, null).isEmpty());

        // Guncelleme kurallari
        BusinessException kodDegis = assertThrows(BusinessException.class, () -> ozelAlanService.alanGuncelle(
                s1, admin.getId(), emailId, body("varlikTuru", "CARI", "alanKodu", "email2",
                        "etiket", "E-posta", "alanTipi", "EPOSTA")));
        assertEquals("Varlik turu ve alan kodu degistirilemez", kodDegis.getMessage());
        assertThrows(BusinessException.class, () -> ozelAlanService.alanGuncelle(
                s1, admin.getId(), emailId, body("varlikTuru", "STOK", "alanKodu", "email",
                        "etiket", "E-posta", "alanTipi", "EPOSTA")));
        Map<String, Object> guncel = ozelAlanService.alanGuncelle(s1, admin.getId(), emailId, body(
                "varlikTuru", "CARI", "alanKodu", "email", "etiket", "E-posta Adresi",
                "alanTipi", "EPOSTA", "zorunlu", true, "sira", 1));
        assertEquals("E-posta Adresi", guncel.get("etiket"));
        assertNotNull(guncel.get("guncellemeTarihi"));
        assertThrows(ResourceNotFoundException.class, () -> ozelAlanService.alanDetay(s2, emailId));

        // Degerler: bos kayit
        Map<String, Object> bosDeger = ozelAlanService.degerlerGet(s1, "CARI", "K1");
        assertEquals("CARI", bosDeger.get("varlikTuru"));
        assertEquals("K1", bosDeger.get("kayitId"));
        assertEquals(7, liste(bosDeger, "alanlar").size());
        assertNull(liste(bosDeger, "alanlar").get(0).get("deger"));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerGet(s1, " ", "K1"));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerGet(s1, "CARI", " "));

        // Bilinmeyen alan kodu
        BusinessException bilinmeyen = assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("yok_boyle", "x"))));
        assertTrue(bilinmeyen.getMessage().startsWith("Bilinmeyen alan kodu"));

        // Zorunlu alan eksik
        BusinessException eksik = assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("durum", "A"))));
        assertTrue(eksik.getMessage().startsWith("Zorunlu alan eksik"));
        // Zorunlu alan bos
        BusinessException bosZorunlu = assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", " ", "puan", 10))));
        assertTrue(bosZorunlu.getMessage().startsWith("Zorunlu alan bos birakilamaz"));

        // Tip dogrulamalari
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "gecersiz", "puan", 10))));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "a@b.com", "puan", "abc"))));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "a@b.com", "puan", 150))));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "a@b.com", "puan", -1))));
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "a@b.com", "puan", 10, "durum", "C"))));

        // Gecerli kayit
        Map<String, Object> kayitli = ozelAlanService.degerlerKaydet(s1, admin.getId(), body(
                "varlikTuru", "CARI", "kayitId", "K1",
                "degerler", body(
                        "email", "  ali@example.com ",
                        "puan", "42.50",
                        "durum", "B",
                        "etiketler", "Z, X, Z",
                        "tarih", "2026-02-28",
                        "aktif_mi", "TRUE",
                        "not_alani", "ilk not")));
        Map<String, Object> degerMap = new LinkedHashMap<>();
        for (Map<String, Object> a : liste(kayitli, "alanlar")) {
            degerMap.put(String.valueOf(a.get("alanKodu")), a.get("deger"));
        }
        assertEquals("ali@example.com", degerMap.get("email"));
        assertEquals("42.50", degerMap.get("puan"));
        assertEquals("B", degerMap.get("durum"));
        assertEquals("[\"X\",\"Z\"]", degerMap.get("etiketler"));
        assertEquals("2026-02-28", degerMap.get("tarih"));
        assertEquals("true", degerMap.get("aktif_mi"));
        assertEquals("ilk not", degerMap.get("not_alani"));

        // Gecersiz tarih / tarih-saat
        assertThrows(BusinessException.class, () -> ozelAlanService.degerlerKaydet(s1, admin.getId(),
                body("varlikTuru", "CARI", "kayitId", "K1",
                        "degerler", body("email", "a@b.com", "puan", 10, "tarih", "2026-02-30"))));

        // Map'te olmayan zorunlu alan mevcut degerle gecerli
        Map<String, Object> durumGuncel = ozelAlanService.degerlerKaydet(s1, admin.getId(), body(
                "varlikTuru", "CARI", "kayitId", "K1", "degerler", body("durum", "A")));
        assertEquals("A", degerValue(durumGuncel, "durum"));
        assertEquals("ali@example.com", degerValue(durumGuncel, "email"));

        // Opsiyonel bos -> deger silinir
        ozelAlanService.degerlerKaydet(s1, admin.getId(), body(
                "varlikTuru", "CARI", "kayitId", "K1", "degerler", body("email", "a@b.com", "puan", 10,
                        "not_alani", " ")));
        assertNull(degerValue(ozelAlanService.degerlerGet(s1, "CARI", "K1"), "not_alani"));

        // Deger varken tip degistirme ve silme engeli
        BusinessException tipDegis = assertThrows(BusinessException.class, () -> ozelAlanService.alanGuncelle(
                s1, admin.getId(), emailId, body("varlikTuru", "CARI", "alanKodu", "email",
                        "etiket", "E-posta", "alanTipi", "METIN")));
        assertEquals("Deger girilmis alan tipi degistirilemez", tipDegis.getMessage());
        BusinessException silEngel = assertThrows(BusinessException.class,
                () -> ozelAlanService.alanSil(s1, emailId));
        assertEquals("Deger girilmis alan silinemez, pasiflestirin", silEngel.getMessage());
        assertTrue(degerRepo.existsByAlanId(emailId));

        // Degeri olmayan alan silinebilir
        Map<String, Object> gecici = ozelAlanService.alanOlustur(s1, admin.getId(),
                alanBody("CARI", "gecici", "Gecici", "METIN"));
        Map<String, Object> silindi = ozelAlanService.alanSil(s1, id(gecici.get("id")));
        assertEquals("SILINDI", silindi.get("durum"));

        // Form duzeni
        Map<String, Object> varsayilanForm = ozelAlanService.formDuzeniGet(s1, "CARI");
        assertEquals(Boolean.TRUE, varsayilanForm.get("varsayilan"));
        List<Map<String, Object>> varsayilanBolumler = liste(varsayilanForm, "bolumler");
        assertEquals(1, varsayilanBolumler.size());
        assertEquals("Genel", varsayilanBolumler.get(0).get("baslik"));
        assertEquals(7, ((List<?>) varsayilanBolumler.get(0).get("alanKodlari")).size());
        assertThrows(BusinessException.class, () -> ozelAlanService.formDuzeniGet(s1, " "));

        BusinessException cift = assertThrows(BusinessException.class, () -> ozelAlanService.formDuzeniKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "bolumler", List.of(
                        body("baslik", "Bolum 1", "alanKodlari", List.of("email", "puan")),
                        body("baslik", "Bolum 2", "alanKodlari", List.of("Email"))))));
        assertEquals("Alan kodu birden fazla bolumde yer alamaz", cift.getMessage());
        assertThrows(BusinessException.class, () -> ozelAlanService.formDuzeniKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "bolumler", List.of())));
        assertThrows(BusinessException.class, () -> ozelAlanService.formDuzeniKaydet(
                s1, admin.getId(), body("varlikTuru", "CARI", "bolumler", List.of(
                        body("baslik", "Bolum 1", "alanKodlari", List.of())))));

        Map<String, Object> form = ozelAlanService.formDuzeniKaydet(s1, admin.getId(), body(
                "varlikTuru", "CARI", "bolumler", List.of(
                        body("baslik", "Temel", "alanKodlari", List.of("email", "puan")),
                        body("baslik", "Detay", "alanKodlari", List.of("durum", "BUILTIN_ALAN")))));
        assertEquals(Boolean.FALSE, form.get("varsayilan"));
        assertEquals(2, liste(form, "bolumler").size());
        assertEquals("BUILTIN_ALAN", ((List<?>) liste(form, "bolumler").get(1).get("alanKodlari")).get(1));
        Map<String, Object> formKayitli = ozelAlanService.formDuzeniGet(s1, "CARI");
        assertEquals(Boolean.FALSE, formKayitli.get("varsayilan"));
        assertEquals(2, liste(formKayitli, "bolumler").size());
        // Tenant izolasyonu: s2 kendi varsayilan formunu gorur
        assertEquals(Boolean.TRUE, ozelAlanService.formDuzeniGet(s2, "CARI").get("varsayilan"));
        Map<String, Object> formSil = ozelAlanService.formDuzeniSil(s1, "CARI");
        assertEquals(Boolean.TRUE, formSil.get("varsayilan"));

        // Ozet
        Map<String, Object> ozet = ozelAlanService.ozet(s1);
        assertEquals(7, ((Number) ozet.get("alanSayisi")).intValue());
        assertEquals(7, ((Number) ozet.get("aktifAlan")).intValue());
        assertEquals(6, ((Number) ozet.get("degerSayisi")).intValue());
        assertEquals(0, ((Number) ozet.get("formDuzeniSayisi")).intValue());
        Map<String, Object> ozet2 = ozelAlanService.ozet(s2);
        assertEquals(0, ((Number) ozet2.get("alanSayisi")).intValue());
    }

    private Object degerValue(Map<String, Object> degerSonuc, String kod) {
        for (Map<String, Object> a : liste(degerSonuc, "alanlar")) {
            if (kod.equals(a.get("alanKodu"))) return a.get("deger");
        }
        return null;
    }

    // ================================================================ otomasyon

    @Test
    void otomasyonKuralDryRunOlayKuyrukAksiyonlari() {
        Long s1 = 99711L;
        Long s2 = 99712L;
        Kullanici admin = kullanici(s1, "Otomasyon Admin", "ADMIN");
        Kullanici hedef = kullanici(s1, "Hedef Kullanici", "USER");
        Kullanici yabanci = kullanici(s2, "Yabanci Kullanici", "USER");

        // Ozel alan (aksiyon icin)
        ozelAlanService.alanOlustur(s1, admin.getId(), body(
                "varlikTuru", "CARI", "alanKodu", "oncelik_notu", "etiket", "Oncelik Notu",
                "alanTipi", "METIN"));

        // Kural dogrulamalari
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                body("varlikTuru", "CARI", "olay", "OLUSTURULDU",
                        "aksiyonlar", List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                                "baslik", "B", "mesaj", "M")))));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                kuralBody("Gecersiz olay", "CARI", "YOK", List.of(), List.of(
                        aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                                "baslik", "B", "mesaj", "M")))));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                kuralBody("Aksiyonsuz", "CARI", "OLUSTURULDU", List.of(), List.of())));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                kuralBody("Gecersiz operator", "CARI", "OLUSTURULDU",
                        List.of(kosul("tutar", "YOK_OP", 1)), List.of(
                                aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                                        "baslik", "B", "mesaj", "M")))));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                body("ad", "Gecersiz oncelik", "varlikTuru", "CARI", "olay", "OLUSTURULDU", "oncelik", 0,
                        "aksiyonlar", List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                                "baslik", "B", "mesaj", "M")))));
        BusinessException yabanciHata = assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(
                s1, admin.getId(), kuralBody("Yabanci kullanici", "CARI", "OLUSTURULDU", List.of(),
                        List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", yabanci.getId(),
                                "baslik", "B", "mesaj", "M")))));
        assertEquals("Kullanici bulunamadi", yabanciHata.getMessage());
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s1, admin.getId(),
                kuralBody("Gecersiz eposta", "CARI", "OLUSTURULDU", List.of(),
                        List.of(aksiyon("EPOSTA_GONDER", "alici", "gecersiz", "konu", "K", "icerik", "I")))));

        // Kural 1: kosul tutan aksiyonlar
        Map<String, Object> kural1 = otomasyonService.kuralOlustur(s1, admin.getId(), kuralBody(
                "Yuksek tutar cari bildirimi", "CARI", "OLUSTURULDU",
                List.of(kosul("tutar", "BUYUK", 1000), kosul("durum", "ESITTIR", "ACIK")),
                List.of(
                        aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                                "baslik", "Yuksek tutar", "mesaj", "Tutar 1000 uzerinde"),
                        aksiyon("GOREV_OLUSTUR", "baslik", "Cari kontrol", "aciklama", "Kontrol edilsin",
                                "atananKullaniciId", hedef.getId(), "bitis", "2026-12-31"),
                        aksiyon("OZEL_ALAN_GUNCELLE", "alanKodu", "oncelik_notu", "deger", "yuksek"))));
        long kural1Id = id(kural1.get("id"));
        assertTrue(String.valueOf(kural1.get("kuralNo")).startsWith("KRL-"));
        assertEquals("AKTIF", kural1.get("durum"));
        assertEquals(100, ((Number) kural1.get("oncelik")).intValue());
        assertEquals(2, ((List<?>) kural1.get("kosullar")).size());
        assertEquals(3, ((List<?>) kural1.get("aksiyonlar")).size());

        // Kural 2: kosul tutmayan
        Map<String, Object> kural2 = otomasyonService.kuralOlustur(s1, admin.getId(), kuralBody(
                "Kucuk tutar", "CARI", "OLUSTURULDU",
                List.of(kosul("tutar", "KUCUK", 100)),
                List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                        "baslik", "Kucuk", "mesaj", "Kucuk tutar"))));
        long kural2Id = id(kural2.get("id"));

        // Kural 3: pasif kural
        Map<String, Object> kural3 = otomasyonService.kuralOlustur(s1, admin.getId(), body(
                "ad", "Pasif kural", "varlikTuru", "CARI", "olay", "OLUSTURULDU",
                "aksiyonlar", List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                        "baslik", "Pasif", "mesaj", "Calismamali")),
                "durum", "PASIF"));
        long kural3Id = id(kural3.get("id"));

        // Kural listeleme / detay
        Page<Map<String, Object>> liste1 = otomasyonService.kurallar(s1, null, "CARI", null, 0, 20);
        assertEquals(3, liste1.getTotalElements());
        assertEquals("Yuksek tutar cari bildirimi", liste1.getContent().get(0).get("ad"));
        assertEquals(2, ((Number) liste1.getContent().get(0).get("kosulSayisi")).intValue());
        assertEquals(3, ((Number) liste1.getContent().get(0).get("aksiyonSayisi")).intValue());
        assertEquals(1, otomasyonService.kurallar(s1, "PASIF", "CARI", null, 0, 20).getTotalElements());
        assertEquals(1, otomasyonService.kurallar(s1, null, "CARI", "kucuk", 0, 20).getTotalElements());
        assertTrue(otomasyonService.kurallar(s2, null, null, null, 0, 20).getContent().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> otomasyonService.kuralDetay(s2, kural1Id));

        // Dry-run: yan etki yok
        long bildirimOnce = bildirimRepo.count();
        long gorevOnce = gorevRepo.count();
        long degerOnce = degerRepo.count();
        Map<String, Object> deneme = otomasyonService.dene(s1, admin.getId(), kural1Id, body(
                "kayitId", "C1", "veri", body("tutar", 5000, "durum", "ACIK")));
        assertEquals(Boolean.TRUE, deneme.get("kosulSonucu"));
        List<Map<String, Object>> detaylar = liste(deneme, "kosulDetaylari");
        assertEquals(2, detaylar.size());
        assertEquals(Boolean.TRUE, detaylar.get(0).get("sonuc"));
        assertEquals(5000, ((Number) detaylar.get(0).get("gercek")).intValue());
        List<Map<String, Object>> simule = liste(deneme, "simuleAksiyonlar");
        assertEquals(3, simule.size());
        assertEquals(Boolean.TRUE, simule.get(0).get("simule"));
        assertEquals("kullanici:" + hedef.getId(), simule.get(0).get("hedef"));
        assertEquals("Bildirim olusturulacak (simulasyon)", simule.get(0).get("mesaj"));
        assertNotNull(deneme.get("calismaId"));
        assertEquals(bildirimOnce, bildirimRepo.count());
        assertEquals(gorevOnce, gorevRepo.count());
        assertEquals(degerOnce, degerRepo.count());
        // Dry-run kosul tutmadi
        Map<String, Object> denemeFalse = otomasyonService.dene(s1, admin.getId(), kural1Id, body(
                "kayitId", "C1", "veri", body("tutar", 10, "durum", "ACIK")));
        assertEquals(Boolean.FALSE, denemeFalse.get("kosulSonucu"));
        Map<String, Object> dryDetay = otomasyonService.calismaDetay(s1, id(deneme.get("calismaId")));
        Map<String, Object> dryCalisma = map(dryDetay.get("calisma"));
        assertEquals("DRY_RUN", dryCalisma.get("mod"));
        assertEquals("TAMAMLANDI", dryCalisma.get("durum"));
        assertEquals(3, liste(dryDetay, "loglar").size());
        assertTrue(otomasyonService.calismalar(s1, kural1Id, null, "DRY_RUN", 0, 20).getTotalElements() >= 2);

        // Olay yayinla (idempotent)
        Map<String, Object> olayYayin = otomasyonService.olayYayinla(s1, body(
                "varlikTuru", "CARI", "kayitId", "C1", "olay", "OLUSTURULDU",
                "veri", body("tutar", 5000, "durum", "ACIK"), "idempotencyKey", "olay-key-1"));
        long olayId = id(olayYayin.get("olayId"));
        assertEquals(Boolean.FALSE, olayYayin.get("mevcutMu"));
        assertEquals("BEKLIYOR", olayYayin.get("durum"));
        Map<String, Object> tekrarYayin = otomasyonService.olayYayinla(s1, body(
                "varlikTuru", "CARI", "kayitId", "C1", "olay", "OLUSTURULDU",
                "veri", body("tutar", 5000), "idempotencyKey", "olay-key-1"));
        assertEquals(Boolean.TRUE, tekrarYayin.get("mevcutMu"));
        assertEquals(olayId, id(tekrarYayin.get("olayId")));
        assertEquals("Mevcut olay (idempotent)", tekrarYayin.get("mesaj"));
        assertThrows(BusinessException.class, () -> otomasyonService.olayYayinla(s1, body(
                "varlikTuru", "CARI", "kayitId", "C1", "olay", "OLUSTURULDU", "derinlik", -1)));

        // Kuyruk isleme
        Map<String, Object> islem = otomasyonService.olaylariIsle(s1, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) islem.get("islenen")).intValue());
        assertEquals(1, ((Number) islem.get("basarili")).intValue());
        assertEquals(0, ((Number) islem.get("hatali")).intValue());
        assertEquals(0, ((Number) islem.get("atlanan")).intValue());
        List<Map<String, Object>> olaySonuc = liste(islem, "olaylar");
        assertEquals(1, olaySonuc.size());
        assertEquals("ISLENDI", olaySonuc.get(0).get("durum"));
        assertEquals(1, ((Number) olaySonuc.get(0).get("tetiklenenKuralSayisi")).intValue());

        // Gercek kayitlar olustu
        List<Bildirim> bildirimler = bildirimRepo.findAll().stream()
                .filter(b -> s1.equals(b.getSirketId()) && "OTOMASYON".equals(b.getTur())).toList();
        assertEquals(1, bildirimler.size());
        assertEquals(hedef.getId(), bildirimler.get(0).getKullaniciId());
        assertEquals(hedef.getUsername(), bildirimler.get(0).getKullaniciAdi());
        assertEquals("Yuksek tutar", bildirimler.get(0).getBaslik());
        assertEquals(Boolean.FALSE, bildirimler.get(0).getOkundu());
        List<Gorev> gorevler = gorevRepo.findAll().stream()
                .filter(g -> "Cari kontrol".equals(g.getAd())).toList();
        assertEquals(1, gorevler.size());
        assertEquals("YAPILACAK", gorevler.get(0).getDurum());
        assertEquals("Hedef Kullanici", gorevler.get(0).getAtanan());
        assertNotNull(gorevler.get(0).getBitis());
        OzelAlanDeger alanDeger = degerRepo.findBySirketIdAndVarlikTuruAndKayitId(s1, "CARI", "C1").stream()
                .filter(d -> "yuksek".equals(d.getDeger())).findFirst().orElse(null);
        assertNotNull(alanDeger);
        assertNotNull(alanDeger.getOlusturanKullaniciId());

        // Calisma ve olay detaylari
        Map<String, Object> olayDetay = otomasyonService.olayDetay(s1, olayId);
        Map<String, Object> olayObj = map(olayDetay.get("olay"));
        assertEquals("ISLENDI", olayObj.get("durum"));
        assertEquals(1, ((Number) olayObj.get("denemeSayisi")).intValue());
        Map<String, Object> veriObj = map(olayObj.get("veri"));
        assertEquals(5000, ((Number) veriObj.get("tutar")).intValue());
        List<Map<String, Object>> calismalar = liste(olayDetay, "calismalar");
        assertEquals(2, calismalar.size());
        assertEquals("TAMAMLANDI", calismalar.get(0).get("durum"));
        assertEquals("ATLANDI", calismalar.get(1).get("durum"));
        long calisma1Id = id(calismalar.get(0).get("id"));
        Map<String, Object> calismaDetay = otomasyonService.calismaDetay(s1, calisma1Id);
        Map<String, Object> calismaObj = map(calismaDetay.get("calisma"));
        assertEquals("CANLI", calismaObj.get("mod"));
        assertEquals("TAMAMLANDI", calismaObj.get("durum"));
        assertEquals(3, ((List<?>) map(calismaObj.get("sonuc")).get("aksiyonSonuclari")).size());
        assertEquals(3, liste(calismaDetay, "loglar").size());
        assertTrue(otomasyonService.calismaDetay(s1, calisma1Id).get("loglar") instanceof List);
        assertThrows(ResourceNotFoundException.class, () -> otomasyonService.calismaDetay(s2, calisma1Id));
        assertThrows(ResourceNotFoundException.class, () -> otomasyonService.olayDetay(s2, olayId));
        assertTrue(otomasyonService.olaylar(s2, null, null, null, 0, 20).getContent().isEmpty());
        assertTrue(otomasyonService.calismalar(s2, null, null, null, 0, 20).getContent().isEmpty());

        // Tekrar isleme: olay artik BEKLIYOR degil
        Map<String, Object> tekrarIslem = otomasyonService.olaylariIsle(s1, admin.getId(), body("limit", 50));
        assertEquals(0, ((Number) tekrarIslem.get("islenen")).intValue());

        // Idempotent calisma: olayi yeniden BEKLIYOR yap, aksiyonlar tekrar calismaz
        OtomasyonOlay olayKaydi = olayRepo.findById(olayId).orElseThrow();
        olayKaydi.setDurum("BEKLIYOR");
        olayRepo.save(olayKaydi);
        Map<String, Object> yeniden = otomasyonService.olaylariIsle(s1, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) yeniden.get("islenen")).intValue());
        assertEquals(1, ((Number) liste(yeniden, "olaylar").get(0).get("tetiklenenKuralSayisi")).intValue());
        long bildirimSayisi = bildirimRepo.findAll().stream()
                .filter(b -> s1.equals(b.getSirketId()) && "OTOMASYON".equals(b.getTur())).count();
        assertEquals(1, bildirimSayisi);

        // Kullanicilar
        List<Map<String, Object>> kullanicilar = otomasyonService.kullanicilar(s1);
        assertTrue(kullanicilar.stream().anyMatch(k -> id(k.get("id")) == hedef.getId()
                && "Hedef Kullanici".equals(k.get("ad"))));
        assertTrue(otomasyonService.kullanicilar(s2).stream().noneMatch(k -> id(k.get("id")) == hedef.getId()));

        // Ozet
        Map<String, Object> ozet = otomasyonService.ozet(s1);
        assertEquals(3, ((Number) ozet.get("toplamKural")).intValue());
        assertEquals(2, ((Number) ozet.get("aktifKural")).intValue());
        assertEquals(1, ((Number) ozet.get("pasifKural")).intValue());
        assertEquals(1, ((Number) ozet.get("islenenOlay")).intValue());
        assertEquals(3, ((Number) ozet.get("basariliCalisma")).intValue());
        assertEquals(0, ((Number) ozet.get("hataliCalisma")).intValue());

        // Silme: gecmisi olan kural silinemez
        BusinessException silHata = assertThrows(BusinessException.class,
                () -> otomasyonService.kuralSil(s1, kural1Id));
        assertEquals("Calisma gecmisi bulunan kural silinemez, pasiflestirin", silHata.getMessage());
        // Gecmisi olmayan pasif kural silinebilir
        assertEquals("SILINDI", otomasyonService.kuralSil(s1, kural3Id).get("durum"));
        assertThrows(ResourceNotFoundException.class, () -> otomasyonService.kuralDetay(s1, kural3Id));

        // Kural guncelleme ve durum
        Map<String, Object> guncel = otomasyonService.kuralGuncelle(s1, admin.getId(), kural2Id, body(
                "ad", "Kucuk tutar guncel", "varlikTuru", "CARI", "olay", "OLUSTURULDU",
                "kosullar", List.of(kosul("durum", "BOS", null)),
                "aksiyonlar", List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", hedef.getId(),
                        "baslik", "Kucuk", "mesaj", "Kucuk tutar")),
                "oncelik", 50));
        assertEquals("Kucuk tutar guncel", guncel.get("ad"));
        assertEquals(50, ((Number) guncel.get("oncelik")).intValue());
        assertEquals(kural2.get("kuralNo"), guncel.get("kuralNo"));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralDurum(s1, kural2Id, body("durum", "X")));
        assertEquals("PASIF", otomasyonService.kuralDurum(s1, kural2Id, body("durum", "PASIF")).get("durum"));
        assertEquals("AKTIF", otomasyonService.kuralDurum(s1, kural2Id, body("durum", "AKTIF")).get("durum"));
    }

    @Test
    void otomasyonEpostaHatasiVeDonguKorumasiVeKosulOperatorleri() {
        Long s1 = 99721L;
        Long s2 = 99722L;
        Kullanici admin = kullanici(s1, "Mail Admin", "ADMIN");

        // EPOSTA_GONDER SMTP yokken HATA
        Map<String, Object> mailKural = otomasyonService.kuralOlustur(s1, admin.getId(), kuralBody(
                "Mail kurali", "STOK", "OLUSTURULDU", List.of(),
                List.of(aksiyon("EPOSTA_GONDER", "alici", "test@example.com",
                        "konu", "Konu", "icerik", "<b>Merhaba</b>"))));
        long mailKuralId = id(mailKural.get("id"));
        Map<String, Object> olay = otomasyonService.olayYayinla(s1, body(
                "varlikTuru", "STOK", "kayitId", "S1", "olay", "OLUSTURULDU"));
        long olayId = id(olay.get("olayId"));
        Map<String, Object> islem = otomasyonService.olaylariIsle(s1, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) islem.get("islenen")).intValue());
        assertEquals(0, ((Number) islem.get("basarili")).intValue());
        assertEquals(1, ((Number) islem.get("hatali")).intValue());
        Map<String, Object> sonuc = liste(islem, "olaylar").get(0);
        assertEquals("HATA", sonuc.get("durum"));
        assertEquals("E-posta saglayicisi yapilandirilmamis (SMTP)", sonuc.get("hataMesaji"));
        Map<String, Object> olayDetay = otomasyonService.olayDetay(s1, olayId);
        assertEquals("HATA", map(olayDetay.get("olay")).get("durum"));
        Map<String, Object> calisma = liste(olayDetay, "calismalar").get(0);
        assertEquals("HATA", calisma.get("durum"));
        assertEquals("E-posta saglayicisi yapilandirilmamis (SMTP)", calisma.get("hataMesaji"));
        List<Map<String, Object>> loglar = liste(otomasyonService.calismaDetay(s1, id(calisma.get("id"))), "loglar");
        assertEquals(1, loglar.size());
        assertEquals(Boolean.FALSE, loglar.get(0).get("basarili"));
        assertThrows(BusinessException.class, () -> otomasyonService.kuralSil(s1, mailKuralId));

        // Dongu korumasi: zincir derinligi 3'e ulasinca isleme atlanir
        otomasyonService.kuralOlustur(s2, admin.getId(), kuralBody("R1", "STOK", "OLUSTURULDU", List.of(),
                List.of(aksiyon("OLAY_YAYINLA", "varlikTuru", "STOK", "olay", "GUNCELLENDI", "kayitId", "K1"))));
        otomasyonService.kuralOlustur(s2, admin.getId(), kuralBody("R2", "STOK", "GUNCELLENDI", List.of(),
                List.of(aksiyon("OLAY_YAYINLA", "varlikTuru", "STOK", "olay", "DURUM_DEGISTI", "kayitId", "K1"))));
        otomasyonService.kuralOlustur(s2, admin.getId(), kuralBody("R3", "STOK", "DURUM_DEGISTI",
                List.of(kosul("kayitId", "ESITTIR", "K1")),
                List.of(aksiyon("OLAY_YAYINLA", "varlikTuru", "STOK", "olay", "OLUSTURULDU", "kayitId", "K1"))));
        Map<String, Object> e0 = otomasyonService.olayYayinla(s2, body(
                "varlikTuru", "STOK", "kayitId", "K1", "olay", "OLUSTURULDU",
                "veri", body("kayitId", "K1"), "idempotencyKey", "zincir-0"));
        long e0Id = id(e0.get("olayId"));
        Map<String, Object> e0Tekrar = otomasyonService.olayYayinla(s2, body(
                "varlikTuru", "STOK", "kayitId", "K1", "olay", "OLUSTURULDU",
                "idempotencyKey", "zincir-0"));
        assertEquals(Boolean.TRUE, e0Tekrar.get("mevcutMu"));
        assertEquals(e0Id, id(e0Tekrar.get("olayId")));
        // 1. isleme: E0 (derinlik 0) -> E1 (derinlik 1) olusturur
        Map<String, Object> i1 = otomasyonService.olaylariIsle(s2, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) i1.get("islenen")).intValue());
        assertEquals(1, ((Number) liste(i1, "olaylar").get(0).get("tetiklenenKuralSayisi")).intValue());
        assertEquals(2, otomasyonService.olaylar(s2, null, "STOK", null, 0, 20).getTotalElements());
        // 2. isleme: E1 (derinlik 1) -> E2 (derinlik 2)
        Map<String, Object> i2 = otomasyonService.olaylariIsle(s2, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) i2.get("islenen")).intValue());
        // 3. isleme: E2 (derinlik 2) -> E3 (derinlik 3)
        Map<String, Object> i3 = otomasyonService.olaylariIsle(s2, admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) i3.get("islenen")).intValue());
        assertEquals(4, otomasyonService.olaylar(s2, null, "STOK", null, 0, 20).getTotalElements());
        // 4. isleme: E3 (derinlik 3) dongu korumasi nedeniyle atlanir
        Map<String, Object> e3Islem = otomasyonService.olaylariIsle(s2, admin.getId(), body("limit", 50));
        assertEquals(0, ((Number) e3Islem.get("islenen")).intValue());
        assertEquals(0, ((Number) e3Islem.get("basarili")).intValue());
        assertEquals(1, ((Number) e3Islem.get("atlanan")).intValue());
        Map<String, Object> atlananSonuc = liste(e3Islem, "olaylar").get(0);
        assertEquals("ATLANDI", atlananSonuc.get("durum"));
        assertEquals("Dongu korumasi: maksimum derinlik asildi", atlananSonuc.get("hataMesaji"));
        Map<String, Object> atlananDetay = otomasyonService.olayDetay(s2, id(atlananSonuc.get("olayId")));
        Map<String, Object> atlananOlay = map(atlananDetay.get("olay"));
        assertEquals(3, ((Number) atlananOlay.get("derinlik")).intValue());
        assertEquals("ATLANDI", atlananOlay.get("durum"));
        assertTrue(liste(atlananDetay, "calismalar").isEmpty());
        // OLAY_YAYINLA kayitId zorunlu
        assertThrows(BusinessException.class, () -> otomasyonService.kuralOlustur(s2, admin.getId(),
                kuralBody("Gecersiz yayin", "STOK", "SILINDI", List.of(),
                        List.of(aksiyon("OLAY_YAYINLA", "varlikTuru", "STOK", "olay", "GUNCELLENDI")))));

        // Operator cesitliligi ve dry-run
        Long s3 = 99723L;
        Kullanici s3Admin = kullanici(s3, "S3 Admin", "ADMIN");
        Map<String, Object> operatorKural = otomasyonService.kuralOlustur(s3, s3Admin.getId(), kuralBody(
                "Operatorler", "CARI", "GUNCELLENDI", List.of(
                        kosul("tutar", "BUYUK_ESIT", 100),
                        kosul("tutar", "KUCUK_ESIT", 100),
                        kosul("ad", "ICERIR", "ali"),
                        kosul("ad", "ICERMEZ", "veli"),
                        kosul("etiketler", "ICINDE", "vip, altin"),
                        kosul("bosAlan", "BOS", null),
                        kosul("doluAlan", "DOLU", null),
                        kosul("tutar", "ESIT_DEGIL", 99)),
                List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", s3Admin.getId(),
                        "baslik", "Operator", "mesaj", "Tamam"))));
        Map<String, Object> operatorDeneme = otomasyonService.dene(s3, s3Admin.getId(),
                id(operatorKural.get("id")), body("kayitId", "C9", "veri", body(
                        "tutar", "100", "ad", "Ali Can", "etiketler", List.of("VIP"), "doluAlan", "x")));
        assertEquals(Boolean.TRUE, operatorDeneme.get("kosulSonucu"));
        Map<String, Object> operatorFalse = otomasyonService.dene(s3, s3Admin.getId(),
                id(operatorKural.get("id")), body("kayitId", "C9", "veri", body(
                        "tutar", 100, "ad", "Ali Can", "etiketler", List.of("NORMAL"), "doluAlan", "x")));
        assertEquals(Boolean.FALSE, operatorFalse.get("kosulSonucu"));
        List<Map<String, Object>> detay = liste(operatorFalse, "kosulDetaylari");
        assertEquals(Boolean.FALSE, detay.get(4).get("sonuc"));

        // Pasif kural calismaz
        Long s4 = 99724L;
        Kullanici s4Admin = kullanici(s4, "S4 Admin", "ADMIN");
        Map<String, Object> pasif = otomasyonService.kuralOlustur(s4, s4Admin.getId(), kuralBody(
                "Pasif", "CARI", "SILINDI", List.of(),
                List.of(aksiyon("BILDIRIM_OLUSTUR", "kullaniciId", s4Admin.getId(),
                        "baslik", "Pasif", "mesaj", "Calismamali"))));
        otomasyonService.kuralDurum(s4, id(pasif.get("id")), body("durum", "PASIF"));
        otomasyonService.olayYayinla(s4, body("varlikTuru", "CARI", "kayitId", "P1", "olay", "SILINDI"));
        Map<String, Object> pasifIslem = otomasyonService.olaylariIsle(s4, s4Admin.getId(), body("limit", 50));
        assertEquals(1, ((Number) pasifIslem.get("islenen")).intValue());
        assertEquals(1, ((Number) pasifIslem.get("basarili")).intValue());
        assertEquals(0, ((Number) liste(pasifIslem, "olaylar").get(0).get("tetiklenenKuralSayisi")).intValue());
        assertTrue(calismaRepo.findAll().stream().noneMatch(c -> s4.equals(c.getSirketId())));
        assertTrue(bildirimRepo.findAll().stream().noneMatch(b -> s4.equals(b.getSirketId())));
    }
}

