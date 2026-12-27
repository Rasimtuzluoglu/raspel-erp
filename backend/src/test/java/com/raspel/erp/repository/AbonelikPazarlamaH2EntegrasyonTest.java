package com.raspel.erp.repository;

import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.pazarlama.IletisimIzni;
import com.raspel.erp.entity.pazarlama.Kampanya;
import com.raspel.erp.entity.pazarlama.KampanyaAlici;
import com.raspel.erp.entity.pazarlama.OtomasyonCalisma;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.abonelik.AbonelikFaturaRepository;
import com.raspel.erp.repository.abonelik.AbonelikRepository;
import com.raspel.erp.repository.abonelik.OlayRepository;
import com.raspel.erp.repository.abonelik.PlanRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.pazarlama.IletisimIzniRepository;
import com.raspel.erp.repository.pazarlama.KampanyaAliciRepository;
import com.raspel.erp.repository.pazarlama.KampanyaRepository;
import com.raspel.erp.repository.pazarlama.OtomasyonCalismaRepository;
import com.raspel.erp.repository.pazarlama.OtomasyonRepository;
import com.raspel.erp.repository.pazarlama.SablonRepository;
import com.raspel.erp.repository.pazarlama.SegmentRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.abonelik.AbonelikService;
import com.raspel.erp.service.pazarlama.PazarlamaService;
import com.raspel.erp.service.sistem.EmailService;
import com.raspel.erp.service.sistem.SeriNoServisi;
import com.raspel.erp.service.sistem.SmsService;
import com.raspel.erp.service.ticaret.FaturaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AbonelikPazarlamaH2EntegrasyonTest {

    private static final Long T0 = 99400L;
    private static final Long T9 = 99499L;
    private static final Long T1 = 99401L;
    private static final Long T2 = 99402L;
    private static final Long T3 = 99403L;
    private static final Long T4 = 99404L;
    private static final Long T5 = 99405L;
    private static final Long T6 = 99406L;
    private static final Long T7 = 99407L;

    @Autowired private AbonelikService abonelikService;
    @Autowired private PazarlamaService pazarlamaService;

    @Autowired private PlanRepository planRepo;
    @Autowired private AbonelikRepository abonelikRepo;
    @Autowired private AbonelikFaturaRepository abonelikFaturaRepo;
    @Autowired private OlayRepository olayRepo;
    @Autowired private SablonRepository sablonRepo;
    @Autowired private SegmentRepository segmentRepo;
    @Autowired private IletisimIzniRepository izinRepo;
    @Autowired private KampanyaRepository kampanyaRepo;
    @Autowired private KampanyaAliciRepository aliciRepo;
    @Autowired private OtomasyonRepository otomasyonRepo;
    @Autowired private OtomasyonCalismaRepository calismaRepo;
    @Autowired private CariHesapRepository cariRepo;
    @Autowired private FaturaRepository faturaRepo;

    @MockitoBean private FaturaService faturaService;
    @MockitoBean private EmailService emailService;
    @MockitoBean private SmsService smsService;
    @MockitoBean private SeriNoServisi seriNoServisi;

    private final AtomicInteger faturaSayac = new AtomicInteger();
    private final AtomicInteger aboneSayac = new AtomicInteger();

    @BeforeEach
    void seriStub() {
        aboneSayac.set(0);
        when(seriNoServisi.abonelikNoUret(anyLong())).thenAnswer(inv ->
                "ABN-" + LocalDate.now().getYear() + "-" + String.format("%06d", aboneSayac.incrementAndGet()));
    }

    // ---------------------------------------------------------------- yardimcilar

    private CariHesap cari(Long sirketId, String ad, BigDecimal bakiye, String il, String etiket,
                           String email, String telefon, boolean aktif) {
        return cariRepo.save(CariHesap.builder()
                .sirketId(sirketId).ad(ad).bakiye(bakiye).il(il).etiketler(etiket)
                .email(email).telefon(telefon).aktif(aktif).build());
    }

    private Map<String, Object> planBody(String ad, String periyot, Object tutar, Object kdv) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("ad", ad);
        b.put("aciklama", ad + " aciklama");
        b.put("tutar", tutar);
        b.put("paraBirimi", "TRY");
        b.put("periyot", periyot);
        b.put("kdvOrani", kdv);
        b.put("aktif", true);
        return b;
    }

    private Map<String, Object> abonelikBody(Long cariId, Long planId, LocalDate baslangic,
                                             LocalDate bitis, Object fiyat, Object otomatik) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("cariId", cariId);
        b.put("planId", planId);
        b.put("baslangicTarihi", baslangic.toString());
        if (bitis != null) b.put("bitisTarihi", bitis.toString());
        if (fiyat != null) b.put("fiyat", fiyat);
        if (otomatik != null) b.put("otomatikYenile", otomatik);
        b.put("notlar", "test notu");
        return b;
    }

    private void faturaMockuHazirla() {
        faturaSayac.set(0);
        when(faturaService.faturaOlustur(any(FaturaDTO.class), anyLong(), any(), anyString()))
                .thenAnswer(inv -> {
                    int n = faturaSayac.incrementAndGet();
                    return FaturaDTO.builder()
                            .id(5000L + n)
                            .faturaNumarasi("FTR-TEST-" + n)
                            .genelToplam(new BigDecimal("100.00"))
                            .build();
                });
    }

    private Map<String, Object> sablonBody(String ad, String tur, String konu, String icerik) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("ad", ad);
        b.put("tur", tur);
        b.put("konu", konu);
        b.put("icerik", icerik);
        b.put("aktif", true);
        return b;
    }

    private Map<String, Object> segmentBody(String ad, Object min, Object max, String il, String etiket) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("ad", ad);
        b.put("aciklama", "segment aciklama");
        b.put("minBakiye", min);
        b.put("maxBakiye", max);
        b.put("il", il);
        b.put("etiket", etiket);
        return b;
    }

    private Map<String, Object> kampanyaBody(String ad, String tur, Long sablonId, Long segmentId,
                                             String konu, String icerik, Object planlanan) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("ad", ad);
        b.put("tur", tur);
        b.put("sablonId", sablonId);
        b.put("segmentId", segmentId);
        b.put("konu", konu);
        b.put("icerik", icerik);
        b.put("planlananTarih", planlanan);
        return b;
    }

    private Map<String, Object> otomasyonBody(String ad, String tetikleyici, String kanal,
                                             Long sablonId, Object gecikme, Object aktif) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("ad", ad);
        b.put("aktif", aktif);
        b.put("tetikleyici", tetikleyici);
        b.put("kanal", kanal);
        b.put("sablonId", sablonId);
        b.put("gecikmeSaat", gecikme);
        return b;
    }

    private long id(Object o) {
        return ((Number) o).longValue();
    }

    private Fatura faturaOlustur(Long sirketId, CariHesap cari, String no, LocalDate vade,
                                 BigDecimal kalan, Fatura.FaturaDurum durum) {
        return faturaRepo.save(Fatura.builder()
                .faturaNumarasi(no)
                .tarih(LocalDate.now().minusDays(20))
                .vadeTarihi(vade)
                .tur(Fatura.FaturaTur.SATIS)
                .durum(durum)
                .cariHesap(cari)
                .sirketId(sirketId)
                .araToplam(kalan)
                .kdv(BigDecimal.ZERO)
                .genelToplam(kalan)
                .kalanTutar(kalan)
                .build());
    }

    // ---------------------------------------------------------------- 1

    @Test
    void abonelikPlanAbonelikFaturaUretimiDurumVeTenantIzolasyonu() {
        faturaMockuHazirla();
        long planId = id(abonelikService.planOlustur(T1, planBody("Aylik Paket", "AYLIK", 100, 20)).get("id"));
        assertThrows(BusinessException.class, () -> abonelikService.planOlustur(T1,
                planBody("Bozuk", "GUNLUK", 10, 20)));
        assertThrows(BusinessException.class, () -> abonelikService.planOlustur(T1,
                planBody("", "AYLIK", 10, 20)));
        assertThrows(BusinessException.class, () -> abonelikService.planOlustur(T1,
                planBody("Negatif", "AYLIK", -5, 20)));

        CariHesap ali = cari(T1, "Ali Ticaret", new BigDecimal("50"), "Istanbul", "vip", "ali@example.com", "05551112233", true);
        CariHesap pasif = cari(T1, "Pasif Cari", new BigDecimal("10"), "Ankara", null, "pasif@example.com", null, false);

        Map<String, Object> olusan = abonelikService.abonelikOlustur(T1, 77L,
                abonelikBody(ali.getId(), planId, LocalDate.of(2026, 1, 15), LocalDate.of(2027, 1, 15), null, null));
        long abId = id(olusan.get("id"));
        assertTrue(String.valueOf(olusan.get("aboneNo")).matches("ABN-\\d{4}-\\d{6}"));
        assertEquals("AKTIF", olusan.get("durum"));
        assertEquals(Boolean.TRUE, olusan.get("otomatikYenile"));
        assertEquals(0, new BigDecimal("100").compareTo((BigDecimal) olusan.get("fiyat")));
        assertEquals("AYLIK", olusan.get("periyot"));
        assertEquals(LocalDate.of(2026, 1, 15), olusan.get("sonrakiFaturaTarihi"));
        assertEquals("Ali Ticaret", olusan.get("cariAd"));
        assertEquals("Aylik Paket", olusan.get("planAd"));

        // Varsayilan planlar ve abone sayisi
        Map<String, Object> plan = abonelikService.planlar(T1).get(0);
        assertEquals(1L, plan.get("aboneSayisi"));
        assertThrows(BusinessException.class, () -> abonelikService.planSil(T1, planId));

        // Plan guncelleme
        Map<String, Object> planGuncel = new LinkedHashMap<>();
        planGuncel.put("ad", "Aylik Paket Pro");
        planGuncel.put("aciklama", "yeni");
        planGuncel.put("tutar", 120);
        planGuncel.put("paraBirimi", "TRY");
        planGuncel.put("periyot", "AYLIK");
        planGuncel.put("kdvOrani", 18);
        planGuncel.put("aktif", true);
        Map<String, Object> guncellenenPlan = abonelikService.planGuncelle(T1, planId, planGuncel);
        assertEquals("Aylik Paket Pro", guncellenenPlan.get("ad"));
        assertEquals(0, new BigDecimal("18").compareTo((BigDecimal) guncellenenPlan.get("kdvOrani")));
        // Detaydaki plan adi guncel plan kaydindan gelir
        assertEquals("Aylik Paket Pro", abonelikService.abonelikDetay(T1, abId)
                instanceof Map<?, ?> m ? ((Map<?, ?>) m.get("abonelik")).get("planAd") : null);

        // Detay ve olay
        Map<String, Object> detay = abonelikService.abonelikDetay(T1, abId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> olaylar = (List<Map<String, Object>>) detay.get("olaylar");
        assertTrue(olaylar.stream().anyMatch(o -> "OLUSTURULDU".equals(o.get("tur"))));
        assertTrue(((List<?>) detay.get("faturalar")).isEmpty());

        // Listeleme ve filtreler
        Page<Map<String, Object>> liste = abonelikService.abonelikler(T1, "AKTIF", "ALI", planId, 0, 20);
        assertEquals(1, liste.getTotalElements());
        assertEquals("Ali Ticaret", liste.getContent().get(0).get("cariAd"));
        assertEquals(0, abonelikService.abonelikler(T1, "IPTAL", null, null, 0, 20).getTotalElements());

        // Cari arama (aktif + q)
        List<Map<String, Object>> cariler = abonelikService.cariler(T1, "ali@");
        assertEquals(1, cariler.size());
        assertEquals(ali.getId(), id(cariler.get(0).get("id")));
        assertEquals(0, abonelikService.cariler(T1, "pasif").size());

        // Ozet
        Map<String, Object> ozet = abonelikService.ozet(T1);
        assertEquals(1L, ozet.get("aktif"));
        assertEquals(1L, ozet.get("planSayisi"));
        assertEquals(0, new BigDecimal("100.00").compareTo((BigDecimal) ozet.get("mrr")));
        assertEquals(0, new BigDecimal("1200.00").compareTo((BigDecimal) ozet.get("yillikGelir")));
        assertTrue(ozet.get("yaklasan30") instanceof Number);

        // PATCH: plan degisimi periyot/kdv gunceller, fiyat verilmezse korunur
        long plan2Id = id(abonelikService.planOlustur(T1,
                planBody("Uc Aylik", "CEYREKLIK", 300, 10)).get("id"));
        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("planId", plan2Id);
        patch.put("notlar", "plan degisti");
        Map<String, Object> patched = abonelikService.abonelikGuncelle(T1, 77L, abId, patch);
        assertEquals("CEYREKLIK", patched.get("periyot"));
        assertEquals(0, new BigDecimal("10").compareTo((BigDecimal) patched.get("kdvOrani")));
        assertEquals(0, new BigDecimal("100").compareTo((BigDecimal) patched.get("fiyat")));
        assertEquals("plan degisti", patched.get("notlar"));
        Map<String, Object> patchFiyat = new LinkedHashMap<>();
        patchFiyat.put("fiyat", 150);
        Map<String, Object> fiyatli = abonelikService.abonelikGuncelle(T1, 77L, abId, patchFiyat);
        assertEquals(0, new BigDecimal("150").compareTo((BigDecimal) fiyatli.get("fiyat")));

        // Fatura uretimi (CEYREKLIK: 15.01 -> 14.04, sonraki 15.04)
        Map<String, Object> fatura = abonelikService.faturaUret(T1, 77L, abId);
        assertEquals(0, new BigDecimal("150").compareTo((BigDecimal) fatura.get("tutar")));
        assertEquals(LocalDate.of(2026, 1, 15), fatura.get("donemBaslangic"));
        assertEquals(LocalDate.of(2026, 4, 14), fatura.get("donemBitis"));
        assertEquals(LocalDate.of(2026, 4, 15), fatura.get("sonrakiFaturaTarihi"));
        assertNotNull(fatura.get("faturaId"));
        assertNotNull(fatura.get("faturaNumarasi"));

        ArgumentCaptor<FaturaDTO> dtoCap = ArgumentCaptor.forClass(FaturaDTO.class);
        verify(faturaService).faturaOlustur(dtoCap.capture(), eq(T1), eq(77L), eq("Abonelik"));
        FaturaDTO gonderilen = dtoCap.getValue();
        assertEquals("SATIS", gonderilen.getTur());
        assertEquals("KESILDI", gonderilen.getDurum());
        assertEquals(ali.getId(), gonderilen.getCariHesapId());
        assertEquals(LocalDate.now(), gonderilen.getTarih());
        assertEquals(1, gonderilen.getKalemler().size());
        var kalem = gonderilen.getKalemler().get(0);
        assertTrue(kalem.getAciklama().contains("Abonelik: Uc Aylik"));
        assertTrue(kalem.getAciklama().contains("2026-01-15"));
        assertTrue(kalem.getAciklama().contains("2026-04-14"));
        assertEquals(0, BigDecimal.ONE.compareTo(kalem.getAdet()));
        assertEquals(0, new BigDecimal("150").compareTo(kalem.getBirimFiyat()));
        assertEquals(0, new BigDecimal("10").compareTo(kalem.getKdvOrani()));
        assertEquals(0, BigDecimal.ZERO.compareTo(kalem.getIskontoOrani()));
        assertNull(kalem.getStokId());

        Map<String, Object> detay2 = abonelikService.abonelikDetay(T1, abId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> faturalar = (List<Map<String, Object>>) detay2.get("faturalar");
        assertEquals(1, faturalar.size());
        assertEquals("OLUSTURULDU", faturalar.get(0).get("durum"));
        assertEquals(5001L, id(faturalar.get(0).get("faturaId")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> olaylar2 = (List<Map<String, Object>>) detay2.get("olaylar");
        assertTrue(olaylar2.stream().anyMatch(o -> "FATURA_OLUSTURULDU".equals(o.get("tur"))));

        Map<String, Object> ozet2 = abonelikService.ozet(T1);
        assertEquals(1L, ozet2.get("buAyFatura"));
        assertEquals(0, new BigDecimal("150").compareTo((BigDecimal) ozet2.get("buAyTutar")));

        // Fatura uretimi hata -> HATA kaydi + olay, sonraki tarih ilerlemez
        reset(faturaService);
        when(faturaService.faturaOlustur(any(FaturaDTO.class), anyLong(), any(), anyString()))
                .thenThrow(new RuntimeException("fatura motoru hatasi"));
        BusinessException hata = assertThrows(BusinessException.class,
                () -> abonelikService.faturaUret(T1, 77L, abId));
        assertTrue(hata.getMessage().contains("fatura motoru hatasi"));
        Map<String, Object> detay3 = abonelikService.abonelikDetay(T1, abId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> faturalar3 = (List<Map<String, Object>>) detay3.get("faturalar");
        assertEquals(2, faturalar3.size());
        assertTrue(faturalar3.stream().anyMatch(f -> "HATA".equals(f.get("durum"))
                && String.valueOf(f.get("hataMesaji")).contains("fatura motoru hatasi")));
        @SuppressWarnings("unchecked")
        Map<String, Object> ab3 = (Map<String, Object>) detay3.get("abonelik");
        assertEquals(LocalDate.of(2026, 4, 15), ab3.get("sonrakiFaturaTarihi"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> olaylar3 = (List<Map<String, Object>>) detay3.get("olaylar");
        assertTrue(olaylar3.stream().anyMatch(o -> "HATA".equals(o.get("tur"))));

        // Durum gecisleri
        Map<String, Object> duraklat = abonelikService.duraklat(T1, 77L, abId);
        assertEquals("DURAKLATILDI", duraklat.get("durum"));
        assertThrows(BusinessException.class, () -> abonelikService.duraklat(T1, 77L, abId));
        Map<String, Object> devam = abonelikService.devam(T1, 77L, abId);
        assertEquals("AKTIF", devam.get("durum"));
        assertThrows(BusinessException.class, () -> abonelikService.devam(T1, 77L, abId));
        Map<String, Object> iptal = abonelikService.iptal(T1, 77L, abId);
        assertEquals("IPTAL", iptal.get("durum"));
        assertThrows(BusinessException.class, () -> abonelikService.devam(T1, 77L, abId));
        assertThrows(BusinessException.class, () -> abonelikService.duraklat(T1, 77L, abId));
        assertThrows(BusinessException.class, () -> abonelikService.iptal(T1, 77L, abId));
        assertThrows(BusinessException.class, () -> abonelikService.faturaUret(T1, 77L, abId));

        // Kullanilmayan plan silinebilir
        long bosPlanId = id(abonelikService.planOlustur(T1,
                planBody("Bos Plan", "YILLIK", 10, 20)).get("id"));
        abonelikService.planSil(T1, bosPlanId);
        assertTrue(abonelikService.planlar(T1).stream().noneMatch(p -> id(p.get("id")) == bosPlanId));

        // Tenant izolasyonu: T0 diger sirketin kayitlarina erisemez
        assertEquals(0, abonelikService.planlar(T0).size());
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.planGuncelle(T0, planId, planGuncel));
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.planSil(T0, planId));
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.abonelikDetay(T0, abId));
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.abonelikGuncelle(T0, 1L, abId, patch));
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.faturaUret(T0, 1L, abId));
        assertEquals(0, abonelikService.abonelikler(T0, null, null, null, 0, 20).getTotalElements());
        assertEquals(0, abonelikService.ozet(T0).get("planSayisi") instanceof Long l ? l.intValue() : -1);
        // Baska sirketin carisi ile abonelik olusturulamaz
        CariHesap yabanci = cari(T9, "Yabanci", BigDecimal.ZERO, null, null, null, null, true);
        assertThrows(ResourceNotFoundException.class, () -> abonelikService.abonelikOlustur(T1, 1L,
                abonelikBody(yabanci.getId(), planId, LocalDate.now(), null, null, null)));
        // Pasif cari listelenmez
        assertTrue(abonelikService.cariler(T1, null).stream().noneMatch(c -> id(c.get("id")) == pasif.getId()));
    }

    // ---------------------------------------------------------------- 2

    @Test
    void periyotIlerletmeVeZamanlanmisAbonelikTaramasi() {
        faturaMockuHazirla();
        CariHesap c = cari(T2, "Periyot Musteri", new BigDecimal("10"), "Izmir", null, "p@example.com", "05550001122", true);
        String[] periyotlar = {"HAFTALIK", "AYLIK", "CEYREKLIK", "YILLIK"};
        LocalDate[] beklenenBitis = {
                LocalDate.of(2026, 1, 7), LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 3, 31), LocalDate.of(2026, 12, 31)
        };
        LocalDate[] beklenenSonraki = {
                LocalDate.of(2026, 1, 8), LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 4, 1), LocalDate.of(2027, 1, 1)
        };
        for (int i = 0; i < periyotlar.length; i++) {
            long planId = id(abonelikService.planOlustur(T2,
                    planBody(periyotlar[i], periyotlar[i], 50, 20)).get("id"));
            long abId = id(abonelikService.abonelikOlustur(T2, 1L,
                    abonelikBody(c.getId(), planId, LocalDate.of(2026, 1, 1), null, null, null)).get("id"));
            Map<String, Object> sonuc = abonelikService.faturaUret(T2, 1L, abId);
            assertEquals(LocalDate.of(2026, 1, 1), sonuc.get("donemBaslangic"));
            assertEquals(beklenenBitis[i], sonuc.get("donemBitis"), periyotlar[i]);
            assertEquals(beklenenSonraki[i], sonuc.get("sonrakiFaturaTarihi"), periyotlar[i]);
        }

        // Zamanlanmis tarama: vadesi gelen otomatik abonelik fatura uretir
        long aylikPlanId = id(abonelikService.planOlustur(T2,
                planBody("Tarama Aylik", "AYLIK", 75, 20)).get("id"));
        long vadesiGelenId = id(abonelikService.abonelikOlustur(T2, 1L,
                abonelikBody(c.getId(), aylikPlanId, LocalDate.now().minusDays(2), null, null, true)).get("id"));
        // Otomatik yenilemeyen ve bitis tarihi gecmis abonelik -> BITTI (fatura uretilmez)
        long bitenId = id(abonelikService.abonelikOlustur(T2, 1L,
                abonelikBody(c.getId(), aylikPlanId, LocalDate.now().minusMonths(2),
                        LocalDate.now().minusDays(1), null, false)).get("id"));
        // Otomatik ama henuz vadesi gelmemis (gelecek tarih) -> fatura uretilmez
        long gelecekId = id(abonelikService.abonelikOlustur(T2, 1L,
                abonelikBody(c.getId(), aylikPlanId, LocalDate.now().plusDays(5), null, null, true)).get("id"));

        long faturaOnce = abonelikFaturaRepo.count();
        abonelikService.vadesiGelenleriIsle(T2);
        long faturaSonra = abonelikFaturaRepo.count();
        assertTrue(faturaSonra > faturaOnce, "Vadesi gelen abonelik icin fatura uretilmeli");

        Map<String, Object> vadesiGelenDetay = abonelikService.abonelikDetay(T2, vadesiGelenId);
        @SuppressWarnings("unchecked")
        Map<String, Object> abMap = (Map<String, Object>) vadesiGelenDetay.get("abonelik");
        assertEquals(LocalDate.now().minusDays(2).plusMonths(1), abMap.get("sonrakiFaturaTarihi"));
        assertFalse(((List<?>) vadesiGelenDetay.get("faturalar")).isEmpty());

        Map<String, Object> bitenDetay = abonelikService.abonelikDetay(T2, bitenId);
        @SuppressWarnings("unchecked")
        Map<String, Object> bitenAb = (Map<String, Object>) bitenDetay.get("abonelik");
        assertEquals("BITTI", bitenAb.get("durum"));
        assertTrue(((List<?>) bitenDetay.get("faturalar")).isEmpty());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> bitenOlaylar = (List<Map<String, Object>>) bitenDetay.get("olaylar");
        assertTrue(bitenOlaylar.stream().anyMatch(o -> "BITTI".equals(o.get("tur"))));

        Map<String, Object> gelecekDetay = abonelikService.abonelikDetay(T2, gelecekId);
        assertTrue(((List<?>) gelecekDetay.get("faturalar")).isEmpty());

        // Ikinci tarama ayni abonelik icin tekrar fatura uretmez (sonraki tarih ilerledi)
        long onceki = abonelikFaturaRepo.findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(
                T2, vadesiGelenId).size();
        abonelikService.vadesiGelenleriIsle(T2);
        long sonraki = abonelikFaturaRepo.findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(
                T2, vadesiGelenId).size();
        assertEquals(onceki, sonraki);
    }

    // ---------------------------------------------------------------- 3

    @Test
    void pazarlamaSablonSegmentIzinVeTenantIzolasyonu() {
        CariHesap a = cari(T3, "A Musteri", new BigDecimal("500"), "Istanbul", "vip,altin",
                "a@example.com", "05551110001", true);
        CariHesap b = cari(T3, "B Musteri", new BigDecimal("100"), "Ankara", "standart",
                "b@example.com", "05551110002", true);
        CariHesap c = cari(T3, "C Musteri", new BigDecimal("300"), "Istanbul", "vip",
                "c@example.com", null, true);
        cari(T3, "D Pasif", new BigDecimal("500"), "Istanbul", "vip", "d@example.com", "05551110004", false);

        // Izinler: kaydi olmayan cari icin false/null
        Page<Map<String, Object>> ilkIzinler = pazarlamaService.izinler(T3, null, 0, 20);
        assertEquals(3, ilkIzinler.getTotalElements());
        assertTrue(ilkIzinler.getContent().stream().allMatch(m -> Boolean.FALSE.equals(m.get("onay"))
                && m.get("guncellemeTarihi") == null));
        assertEquals("A Musteri", ilkIzinler.getContent().get(0).get("ad"));
        assertEquals(1, pazarlamaService.izinler(T3, "05551110002", 0, 20).getTotalElements());
        assertEquals(1, pazarlamaService.izinler(T3, "a@EXAMPLE", 0, 20).getTotalElements());

        Map<String, Object> izinA = pazarlamaService.izinGuncelle(T3, a.getId(),
                Map.of("onay", true, "iysOnayi", true));
        assertEquals(Boolean.TRUE, izinA.get("onay"));
        assertEquals(Boolean.TRUE, izinA.get("iysOnayi"));
        assertEquals(Boolean.FALSE, izinA.get("aboneliktenCikti"));
        pazarlamaService.izinGuncelle(T3, b.getId(), Map.of("onay", true, "iysOnayi", false));
        // C icin izin yok (onay false)
        // aboneliktenCikti=true olan izin onay=true ile sifirlanir
        IletisimIzni aIzin = izinRepo.findBySirketIdAndCariId(T3, a.getId()).orElseThrow();
        aIzin.setAboneliktenCikti(true);
        izinRepo.save(aIzin);
        Map<String, Object> tekrar = pazarlamaService.izinGuncelle(T3, a.getId(),
                Map.of("onay", true, "iysOnayi", true));
        assertEquals(Boolean.FALSE, tekrar.get("aboneliktenCikti"));
        // Baska sirketin carisi icin izin guncellenemez
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.izinGuncelle(T0, a.getId(),
                Map.of("onay", true)));

        // Segment: bakiye/il/etiket filtresi + kanal izinli sayilari
        Map<String, Object> segVip = pazarlamaService.segmentOlustur(T3,
                segmentBody("Istanbul VIP", 200, 600, "istanbul", "vip"));
        assertEquals(1L, segVip.get("epostaAlici")); // yalnizca A (C onaysiz)
        assertEquals(1L, segVip.get("smsAlici"));   // A onay+iys+telefon
        long segVipId = id(segVip.get("id"));

        Map<String, Object> segTum = pazarlamaService.segmentOlustur(T3,
                segmentBody("Tumu", null, null, null, null));
        assertEquals(2L, segTum.get("epostaAlici")); // A ve B
        assertEquals(1L, segTum.get("smsAlici"));   // yalnizca A (B iys false, C onaysiz)
        long segTumId = id(segTum.get("id"));

        Page<Map<String, Object>> epostaAlicilar = pazarlamaService.segmentAlicilar(T3, segVipId, "EPOSTA", 0, 20);
        assertEquals(1, epostaAlicilar.getTotalElements());
        assertEquals(a.getId(), id(epostaAlicilar.getContent().get(0).get("cariId")));
        assertEquals("a@example.com", epostaAlicilar.getContent().get(0).get("email"));
        Page<Map<String, Object>> smsAlicilar = pazarlamaService.segmentAlicilar(T3, segVipId, "SMS", 0, 20);
        assertEquals(1, smsAlicilar.getTotalElements());
        assertThrows(BusinessException.class, () -> pazarlamaService.segmentAlicilar(T3, segVipId, "FAX", 0, 20));
        Page<Map<String, Object>> tumEposta = pazarlamaService.segmentAlicilar(T3, segTumId, "EPOSTA", 0, 1);
        assertEquals(2, tumEposta.getTotalElements());
        assertEquals(1, tumEposta.getContent().size());
        assertEquals(2, tumEposta.getTotalPages());

        // Segment guncelleme (tutar siniri) ve listeleme
        Map<String, Object> segGuncel = new LinkedHashMap<>();
        segGuncel.put("ad", "Istanbul VIP Dar");
        segGuncel.put("aciklama", "dar");
        segGuncel.put("minBakiye", 400);
        segGuncel.put("maxBakiye", 600);
        segGuncel.put("il", "Istanbul");
        segGuncel.put("etiket", "vip");
        Map<String, Object> guncellenen = pazarlamaService.segmentGuncelle(T3, segVipId, segGuncel);
        assertEquals("Istanbul VIP Dar", guncellenen.get("ad"));
        assertTrue(pazarlamaService.segmentler(T3).stream().anyMatch(s -> id(s.get("id")) == segVipId));

        // Sablon: olustur/guncelle/sil (kullaniliyorsa soft, degilse hard)
        Map<String, Object> sablon = pazarlamaService.sablonOlustur(T3,
                sablonBody("Hos Geldin", "EPOSTA", "Merhaba {{ad}}", "Icerik {{ad}}"));
        long sablonId = id(sablon.get("id"));
        assertEquals("Hos Geldin", sablon.get("ad"));
        Map<String, Object> sablonGuncel = new LinkedHashMap<>();
        sablonGuncel.put("ad", "Hos Geldin v2");
        sablonGuncel.put("tur", "EPOSTA");
        sablonGuncel.put("konu", "Merhaba {{ad}}");
        sablonGuncel.put("icerik", "Yeni icerik");
        sablonGuncel.put("aktif", true);
        Map<String, Object> guncelSablon = pazarlamaService.sablonGuncelle(T3, sablonId, sablonGuncel);
        assertEquals("Hos Geldin v2", guncelSablon.get("ad"));
        assertEquals("Yeni icerik", guncelSablon.get("icerik"));
        assertEquals(1, pazarlamaService.sablonlar(T3, "EPOSTA").size());
        assertEquals(0, pazarlamaService.sablonlar(T3, "SMS").size());
        assertThrows(BusinessException.class, () -> pazarlamaService.sablonOlustur(T3,
                sablonBody("Bozuk", "FAX", null, null)));
        assertThrows(BusinessException.class, () -> pazarlamaService.sablonOlustur(T3,
                sablonBody(" ", "EPOSTA", null, null)));

        // Kampanya sablona bagliyken sablon sil -> pasiflesir
        Map<String, Object> kampanya = pazarlamaService.kampanyaOlustur(T3, 1L,
                kampanyaBody("Kampanya 1", "EPOSTA", sablonId, segVipId, null, null, null));
        assertEquals("TASLAK", kampanya.get("durum"));
        assertEquals("Merhaba {{ad}}", kampanya.get("konu"));
        assertEquals("Yeni icerik", kampanya.get("icerik"));
        assertEquals("Hos Geldin v2", kampanya.get("sablonAd"));
        assertEquals("Istanbul VIP Dar", kampanya.get("segmentAd"));
        Map<String, Object> silSonuc = pazarlamaService.sablonSil(T3, sablonId);
        assertEquals("OK", silSonuc.get("durum"));
        assertTrue(sablonRepo.findById(sablonId).isPresent());
        assertEquals(Boolean.FALSE, sablonRepo.findById(sablonId).orElseThrow().getAktif());
        // Kullanilmayan sablon hard delete
        long bosSablonId = id(pazarlamaService.sablonOlustur(T3,
                sablonBody("Bos Sablon", "SMS", null, "x")).get("id"));
        pazarlamaService.sablonSil(T3, bosSablonId);
        assertTrue(sablonRepo.findById(bosSablonId).isEmpty());

        // Segment silme
        pazarlamaService.segmentSil(T3, segTumId);
        assertTrue(segmentRepo.findById(segTumId).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.segmentSil(T3, segTumId));

        // Tenant izolasyonu
        assertTrue(pazarlamaService.sablonlar(T0, null).isEmpty());
        assertTrue(pazarlamaService.segmentler(T0).isEmpty());
        assertEquals(0, pazarlamaService.izinler(T0, null, 0, 20).getTotalElements());
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.sablonGuncelle(T0, sablonId, sablonGuncel));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.segmentAlicilar(T0, segVipId, "EPOSTA", 0, 20));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.segmentGuncelle(T0, segVipId, segGuncel));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.sablonSil(T0, sablonId));
    }

    // ---------------------------------------------------------------- 4

    @Test
    void kampanyaGonderimiTakipTokenlariVeSms() {
        CariHesap a = cari(T4, "Ali Kampanya", new BigDecimal("200"), "Istanbul", "vip",
                "a@example.com", "05552220001", true);
        CariHesap b = cari(T4, "Burak Kampanya", new BigDecimal("150"), "Istanbul", "vip",
                "b@example.com", "05552220002", true);
        cari(T4, "Cansu Onaysiz", new BigDecimal("300"), "Istanbul", "vip",
                "c@example.com", "05552220003", true);
        IletisimIzni izinA = IletisimIzni.builder().sirketId(T4).cariId(a.getId())
                .onay(true).iysOnayi(true).aboneliktenCikti(false).build();
        IletisimIzni izinB = IletisimIzni.builder().sirketId(T4).cariId(b.getId())
                .onay(true).iysOnayi(false).aboneliktenCikti(false).build();
        izinRepo.saveAll(List.of(izinA, izinB));
        long segId = id(pazarlamaService.segmentOlustur(T4,
                segmentBody("Tum Istanbul", 100, 400, "Istanbul", "vip")).get("id"));
        long sablonId = id(pazarlamaService.sablonOlustur(T4,
                sablonBody("Mail Sablonu", "EPOSTA", "Merhaba {{ad}}",
                        "Sayin {{ad}}, detay: https://example.com/a?x=1 <script>alert(1)</script>\nTesekkurler {{eposta}}"))
                .get("id"));

        // 1) Saglayici yok -> HATA, istisna yok, alici olusturulmaz, gonderim cagrilmaz
        when(emailService.smtpYapilandirilmis()).thenReturn(false);
        long kampanyaId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("Iptal Kampanya", "EPOSTA", sablonId, segId, null, null, null)).get("id"));
        Map<String, Object> saglayiciYok = pazarlamaService.kampanyaGonder(T4, 9L, kampanyaId);
        assertEquals("HATA", saglayiciYok.get("durum"));
        assertEquals("E-posta sağlayıcısı yapılandırılmadı", saglayiciYok.get("hataMesaji"));
        assertEquals(0, saglayiciYok.get("toplamAlici"));
        assertTrue(aliciRepo.findByKampanyaIdAndSirketIdOrderByIdAsc(kampanyaId, T4).isEmpty());
        verify(emailService, never()).epostaHtmlGonder(anyString(), anyString(), anyString());

        // SMS saglayici yok -> HATA
        when(smsService.saglayiciTanimliMi()).thenReturn(false);
        long smsKampanyaId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("SMS Iptal", "SMS", sablonId, segId, "Konu", "Metin", null)).get("id"));
        Map<String, Object> smsYok = pazarlamaService.kampanyaGonder(T4, 9L, smsKampanyaId);
        assertEquals("HATA", smsYok.get("durum"));
        assertEquals("SMS sağlayıcısı yapılandırılmadı", smsYok.get("hataMesaji"));
        verify(smsService, never()).gonder(anyString(), anyString());

        // Segment yok / uygun alici yok -> HATA
        when(emailService.smtpYapilandirilmis()).thenReturn(true);
        long bosSegmentId = id(pazarlamaService.segmentOlustur(T4,
                segmentBody("Bos Segment", 9999, null, null, null)).get("id"));
        long aliciYokId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("Alici Yok", "EPOSTA", sablonId, bosSegmentId, "K", "I", null)).get("id"));
        Map<String, Object> aliciYok = pazarlamaService.kampanyaGonder(T4, 9L, aliciYokId);
        assertEquals("HATA", aliciYok.get("durum"));
        assertEquals("Uygun izinli alıcı bulunamadı", aliciYok.get("hataMesaji"));
        assertEquals(0, aliciYok.get("toplamAlici"));
        long segmentsizId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("Segmentsiz", "EPOSTA", null, null, "K", "I", null)).get("id"));
        assertEquals("Uygun izinli alıcı bulunamadı",
                pazarlamaService.kampanyaGonder(T4, 9L, segmentsizId).get("hataMesaji"));

        // 2) Basarili EPOSTA gonderimi + takip
        when(emailService.epostaHtmlGonder(anyString(), anyString(), anyString())).thenReturn(true);
        long basariliId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("Yaz Kampanyasi", "EPOSTA", sablonId, segId, null, null, null)).get("id"));
        Map<String, Object> sonuc = pazarlamaService.kampanyaGonder(T4, 9L, basariliId);
        assertEquals("TAMAMLANDI", sonuc.get("durum"));
        assertEquals(2, sonuc.get("toplamAlici"));
        assertEquals(2, sonuc.get("gonderilen"));
        assertEquals(0, sonuc.get("hataSayisi"));
        assertNull(sonuc.get("hataMesaji"));

        List<KampanyaAlici> alicilar = aliciRepo.findByKampanyaIdAndSirketIdOrderByIdAsc(basariliId, T4);
        assertEquals(2, alicilar.size());
        assertTrue(alicilar.stream().allMatch(x -> "GONDERILDI".equals(x.getDurum())
                && x.getGonderimTarihi() != null && x.getToken() != null && x.getToken().length() >= 32));
        KampanyaAlici aliAlici = alicilar.stream().filter(x -> a.getId().equals(x.getCariId())).findFirst().orElseThrow();
        String token = aliAlici.getToken();

        ArgumentCaptor<String> htmlCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> konuCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> toCap = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(2)).epostaHtmlGonder(toCap.capture(), konuCap.capture(), htmlCap.capture());
        int aliIndex = toCap.getAllValues().indexOf("a@example.com");
        assertTrue(aliIndex >= 0);
        String html = htmlCap.getAllValues().get(aliIndex);
        assertEquals("Merhaba Ali Kampanya", konuCap.getAllValues().get(aliIndex));
        assertTrue(html.contains("Sayin Ali Kampanya"));
        assertEquals(-1, html.indexOf("<script>"), "HTML escape edilmeli");
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("<br>"));
        assertTrue(html.contains("/api/pazarlama/takip/tiklama/" + token + "?url="));
        assertTrue(html.contains("https%3A%2F%2Fexample.com%2Fa%3Fx%3D1"));
        assertTrue(html.contains("/api/pazarlama/takip/acilma/" + token));
        assertTrue(html.contains("width=\"1\" height=\"1\""));
        assertTrue(html.contains("/api/pazarlama/takip/abonelikten-cik/" + token));
        assertTrue(html.contains("Tesekkurler a@example.com"));

        // Acilma izleme
        byte[] gif = pazarlamaService.takipAcilma(token);
        assertTrue(gif.length > 0);
        KampanyaAlici acilan = aliciRepo.findByToken(token).orElseThrow();
        assertNotNull(acilan.getAcilmaTarihi());
        LocalDateTime ilkAcilma = acilan.getAcilmaTarihi();
        byte[] bilinmeyenGif = pazarlamaService.takipAcilma("olmayan-token");
        assertTrue(bilinmeyenGif.length > 0);
        assertEquals(ilkAcilma, aliciRepo.findByToken(token).orElseThrow().getAcilmaTarihi());

        // Tiklama izleme ve dogrulama
        String hedef = pazarlamaService.takipTiklama(token, "https://example.com/hedef?a=1");
        assertEquals("https://example.com/hedef?a=1", hedef);
        assertNotNull(aliciRepo.findByToken(token).orElseThrow().getTiklamaTarihi());
        assertThrows(BusinessException.class, () -> pazarlamaService.takipTiklama(token, "javascript:alert(1)"));
        assertThrows(BusinessException.class, () -> pazarlamaService.takipTiklama(token, "ftp://example.com"));
        assertThrows(BusinessException.class, () -> pazarlamaService.takipTiklama(token, " "));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.takipTiklama("yok", "https://example.com"));

        // Abonelikten cikma -> alici + iletisim izni guncellenir
        pazarlamaService.takipAboneliktenCik(token);
        assertEquals(Boolean.TRUE, aliciRepo.findByToken(token).orElseThrow().getAboneliktenCikti());
        IletisimIzni guncelIzin = izinRepo.findBySirketIdAndCariId(T4, a.getId()).orElseThrow();
        assertEquals(Boolean.FALSE, guncelIzin.getOnay());
        assertEquals(Boolean.TRUE, guncelIzin.getAboneliktenCikti());
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.takipAboneliktenCik("yok"));

        // Cikis yapan alici yeni kampanyada artik alici degil
        long yeniId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("Yeni Kampanya", "EPOSTA", sablonId, segId, "Konu {{ad}}", "Icerik", null)).get("id"));
        Map<String, Object> yeniSonuc = pazarlamaService.kampanyaGonder(T4, 9L, yeniId);
        assertEquals(1, yeniSonuc.get("toplamAlici")); // sadece B
        assertEquals(1, yeniSonuc.get("gonderilen"));

        // 3) SMS kampanyasi
        when(smsService.saglayiciTanimliMi()).thenReturn(true);
        long smsSablonId = id(pazarlamaService.sablonOlustur(T4,
                sablonBody("SMS Sablonu", "SMS", null, "Sayin {{ad}}, kampanyamiz basladi")).get("id"));
        long smsSegmentId = id(pazarlamaService.segmentOlustur(T4,
                segmentBody("Iysli Ali", 200, 200, "Istanbul", "vip")).get("id"));
        // Ali'nin izni abonelikten cikti=true oldugu icin yeniden onay verelim
        pazarlamaService.izinGuncelle(T4, a.getId(), Map.of("onay", true, "iysOnayi", true));
        long smsId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("SMS Kampanya", "SMS", smsSablonId, smsSegmentId, null, null, null)).get("id"));
        Map<String, Object> smsSonuc = pazarlamaService.kampanyaGonder(T4, 9L, smsId);
        assertEquals("TAMAMLANDI", smsSonuc.get("durum"));
        assertEquals(1, smsSonuc.get("toplamAlici"));
        assertEquals(1, smsSonuc.get("gonderilen"));
        verify(smsService).gonder(eq("05552220001"), contains("Sayin Ali Kampanya"));
        KampanyaAlici smsAlici = aliciRepo.findByKampanyaIdAndSirketIdOrderByIdAsc(smsId, T4).get(0);
        assertEquals("GONDERILDI", smsAlici.getDurum());
        assertNotNull(smsAlici.getGonderimTarihi());

        // 4) Tum alicilarda hata -> HATA + ilk hata mesaji, diger alicilar islenmeye devam eder
        when(smsService.saglayiciTanimliMi()).thenReturn(true);
        doThrow(new BusinessException("sms hata 1")).doThrow(new BusinessException("sms hata 2"))
                .when(smsService).gonder(anyString(), anyString());
        // izinB'yi de SMS'e uygun yap
        izinRepo.save(IletisimIzni.builder().id(izinB.getId()).sirketId(T4).cariId(b.getId())
                .onay(true).iysOnayi(true).aboneliktenCikti(false).build());
        long smsSegment2 = id(pazarlamaService.segmentOlustur(T4,
                segmentBody("SMS Iki Alici", 100, 400, "Istanbul", "vip")).get("id"));
        long smsHataId = id(pazarlamaService.kampanyaOlustur(T4, 9L,
                kampanyaBody("SMS Hep Hata", "SMS", smsSablonId, smsSegment2, null, null, null)).get("id"));
        Map<String, Object> hataSonuc = pazarlamaService.kampanyaGonder(T4, 9L, smsHataId);
        assertEquals("HATA", hataSonuc.get("durum"));
        assertEquals(2, hataSonuc.get("toplamAlici"));
        assertEquals(0, hataSonuc.get("gonderilen"));
        assertEquals(2, hataSonuc.get("hataSayisi"));
        assertTrue(String.valueOf(hataSonuc.get("hataMesaji")).contains("sms hata"));
        List<KampanyaAlici> hataliAlicilar = aliciRepo.findByKampanyaIdAndSirketIdOrderByIdAsc(smsHataId, T4);
        assertEquals(2, hataliAlicilar.size());
        assertTrue(hataliAlicilar.stream().allMatch(x -> "HATA".equals(x.getDurum()) && x.getHataMesaji() != null));
    }

    // ---------------------------------------------------------------- 5

    @Test
    void kampanyaYasamDongusuZamanlananGonderimVeTenantIzolasyonu() {
        CariHesap a = cari(T5, "Zamanli Musteri", new BigDecimal("10"), "Bursa", null,
                "z@example.com", "05553330001", true);
        izinRepo.save(IletisimIzni.builder().sirketId(T5).cariId(a.getId())
                .onay(true).iysOnayi(true).aboneliktenCikti(false).build());
        long segId = id(pazarlamaService.segmentOlustur(T5,
                segmentBody("Tum", null, null, null, null)).get("id"));
        long sablonId = id(pazarlamaService.sablonOlustur(T5,
                sablonBody("Zamanli Sablon", "EPOSTA", "Konu", "Icerik {{ad}}")).get("id"));
        when(emailService.smtpYapilandirilmis()).thenReturn(true);
        when(emailService.epostaHtmlGonder(anyString(), anyString(), anyString())).thenReturn(true);

        // Planlanan tarih varsa PLANLANDI
        LocalDateTime gecmis = LocalDateTime.now().minusMinutes(5);
        Map<String, Object> planli = pazarlamaService.kampanyaOlustur(T5, 5L,
                kampanyaBody("Planli Kampanya", "EPOSTA", sablonId, segId, null, null, gecmis.toString()));
        assertEquals("PLANLANDI", planli.get("durum"));
        assertNotNull(planli.get("planlananTarih"));
        long planliId = id(planli.get("id"));

        // Zamanlanan gonderim calisir
        pazarlamaService.zamanlananlariGonder(T5);
        Map<String, Object> planliDetay = pazarlamaService.kampanyaDetay(T5, planliId);
        @SuppressWarnings("unchecked")
        Map<String, Object> planliKampanya = (Map<String, Object>) planliDetay.get("kampanya");
        assertEquals("TAMAMLANDI", planliKampanya.get("durum"));
        assertEquals(1, planliKampanya.get("gonderilen"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> aliciList = (List<Map<String, Object>>) planliDetay.get("alicilar");
        assertEquals(1, aliciList.size());
        assertEquals("GONDERILDI", aliciList.get(0).get("durum"));

        // TASLAK/PLANLANDI guncelleme, IPTAL ve silme kurallari
        Map<String, Object> taslak = pazarlamaService.kampanyaOlustur(T5, 5L,
                kampanyaBody("Taslak", "EPOSTA", null, segId, "K", "I", null));
        long taslakId = id(taslak.get("id"));
        assertEquals("TASLAK", taslak.get("durum"));
        Map<String, Object> guncelle = new LinkedHashMap<>();
        guncelle.put("ad", "Taslak Guncel");
        guncelle.put("tur", "EPOSTA");
        guncelle.put("sablonId", null);
        guncelle.put("segmentId", segId);
        guncelle.put("konu", "Yeni Konu");
        guncelle.put("icerik", "Yeni Icerik");
        guncelle.put("planlananTarih", LocalDateTime.now().plusDays(1).toString());
        Map<String, Object> guncel = pazarlamaService.kampanyaGuncelle(T5, 5L, taslakId, guncelle);
        assertEquals("Taslak Guncel", guncel.get("ad"));
        assertEquals("PLANLANDI", guncel.get("durum"));
        assertEquals("Yeni Konu", guncel.get("konu"));

        Map<String, Object> iptal = pazarlamaService.kampanyaIptal(T5, 5L, taslakId);
        assertEquals("IPTAL", iptal.get("durum"));
        assertThrows(BusinessException.class, () -> pazarlamaService.kampanyaIptal(T5, 5L, taslakId));
        assertThrows(BusinessException.class, () -> pazarlamaService.kampanyaGonder(T5, 5L, taslakId));
        assertThrows(BusinessException.class, () -> pazarlamaService.kampanyaGuncelle(T5, 5L, taslakId, guncelle));
        // IPTAL silinebilir
        pazarlamaService.kampanyaSil(T5, taslakId);
        assertTrue(kampanyaRepo.findById(taslakId).isEmpty());

        // TAMAMLANDI kampanya silinemez / iptal edilemez
        assertThrows(BusinessException.class, () -> pazarlamaService.kampanyaSil(T5, planliId));
        assertThrows(BusinessException.class, () -> pazarlamaService.kampanyaIptal(T5, 5L, planliId));

        // Listeleme filtreleri
        Page<Map<String, Object>> tamamlanan = pazarlamaService.kampanyalar(T5, "TAMAMLANDI", "EPOSTA", 0, 20);
        assertEquals(1, tamamlanan.getTotalElements());
        assertEquals("Zamanli Sablon", tamamlanan.getContent().get(0).get("sablonAd"));
        assertEquals("Tum", tamamlanan.getContent().get(0).get("segmentAd"));
        assertEquals(0, pazarlamaService.kampanyalar(T5, "TASLAK", null, 0, 20).getTotalElements());

        // Tenant izolasyonu
        assertTrue(pazarlamaService.kampanyalar(T0, null, null, 0, 20).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.kampanyaDetay(T0, planliId));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.kampanyaGonder(T0, 1L, planliId));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.kampanyaGuncelle(T0, 1L, planliId, guncelle));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.kampanyaSil(T0, planliId));
    }

    // ---------------------------------------------------------------- 6

    @Test
    void otomasyonYeniCariDedupeIzinsizAtlamaVeSaglayiciKontrolu() {
        CariHesap izinli = cari(T6, "Yeni Izinli", new BigDecimal("0"), null, null, "y@example.com", "05554440001", true);
        CariHesap izinsiz = cari(T6, "Yeni Izinsiz", new BigDecimal("0"), null, null, "n@example.com", "05554440002", true);
        izinRepo.save(IletisimIzni.builder().sirketId(T6).cariId(izinli.getId())
                .onay(true).iysOnayi(true).aboneliktenCikti(false).build());
        long sablonId = id(pazarlamaService.sablonOlustur(T6,
                sablonBody("Yeni Cari Sablonu", "EPOSTA", "Hos geldin {{ad}}",
                        "Merhaba {{ad}},\neposta: {{eposta}}, tel: {{telefon}}")).get("id"));
        long otoId = id(pazarlamaService.otomasyonOlustur(T6,
                otomasyonBody("Yeni Cari Akisi", "YENI_CARI", "EPOSTA", sablonId, 0, true)).get("id"));
        assertEquals(0L, pazarlamaService.otomasyonlar(T6).get(0).get("calismaSayisi"));
        assertThrows(BusinessException.class, () -> pazarlamaService.otomasyonOlustur(T6,
                otomasyonBody("Bozuk Tetikleyici", "BASKA", "EPOSTA", sablonId, 0, true)));
        assertThrows(BusinessException.class, () -> pazarlamaService.otomasyonOlustur(T6,
                otomasyonBody("Bozuk Kanal", "YENI_CARI", "FAX", sablonId, 0, true)));
        assertThrows(BusinessException.class, () -> pazarlamaService.otomasyonOlustur(T6,
                otomasyonBody("Negatif Gecikme", "YENI_CARI", "EPOSTA", sablonId, -1, true)));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.otomasyonOlustur(T6,
                otomasyonBody("Yabanci Sablon", "YENI_CARI", "EPOSTA", sablonId + 99999, 0, true)));

        // Saglayici yokken hicbir calisma kaydi yazilmaz, adaylar tukenmez
        when(emailService.smtpYapilandirilmis()).thenReturn(false);
        Map<String, Object> saglayiciYok = pazarlamaService.otomasyonCalistir(T6, 33L, otoId);
        assertEquals(0, saglayiciYok.get("tetiklendi"));
        assertEquals(0, saglayiciYok.get("gonderildi"));
        assertEquals(0, saglayiciYok.get("atlandi"));
        assertEquals(1, saglayiciYok.get("hata"));
        assertTrue(String.valueOf(saglayiciYok.get("mesaj")).contains("yapılandırılmadı"));
        assertEquals(0L, calismaRepo.countByAkisIdAndSirketId(otoId, T6));

        // Saglayici var: izinli gonderilir, izinsiz atlanir
        when(emailService.smtpYapilandirilmis()).thenReturn(true);
        when(emailService.epostaHtmlGonder(anyString(), anyString(), anyString())).thenReturn(true);
        Map<String, Object> ilk = pazarlamaService.otomasyonCalistir(T6, 33L, otoId);
        assertEquals(2, ilk.get("tetiklendi"));
        assertEquals(1, ilk.get("gonderildi"));
        assertEquals(1, ilk.get("atlandi"));
        assertEquals(0, ilk.get("hata"));
        assertNotNull(ilk.get("mesaj"));

        ArgumentCaptor<String> htmlCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> toCap = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> konuCap = ArgumentCaptor.forClass(String.class);
        verify(emailService).epostaHtmlGonder(toCap.capture(), konuCap.capture(), htmlCap.capture());
        assertEquals("y@example.com", toCap.getValue());
        assertEquals("Hos geldin Yeni Izinli", konuCap.getValue());
        assertTrue(htmlCap.getValue().contains("Merhaba Yeni Izinli"));
        assertTrue(htmlCap.getValue().contains("eposta: y@example.com"));
        assertTrue(htmlCap.getValue().contains("tel: 05554440001"));
        assertTrue(htmlCap.getValue().contains("<br>"));

        List<OtomasyonCalisma> calismalar = calismaRepo
                .findByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(otoId, T6, PageRequest.of(0, 20)).getContent();
        assertEquals(2, calismalar.size());
        assertEquals(1, calismalar.stream().filter(c -> "CARI".equals(c.getKayitTuru())
                && "GONDERILDI".equals(c.getDurum()) && izinli.getId().equals(c.getCariId())).count());
        assertEquals(1, calismalar.stream().filter(c -> "CARI".equals(c.getKayitTuru())
                && "ATLANDI".equals(c.getDurum()) && izinsiz.getId().equals(c.getCariId())).count());

        // Ikinci calistirma dedupe nedeniyle yeni kayit islemez
        Map<String, Object> ikinci = pazarlamaService.otomasyonCalistir(T6, 33L, otoId);
        assertEquals(0, ikinci.get("tetiklendi"));
        assertEquals(2, calismaRepo.countByAkisIdAndSirketId(otoId, T6));

        // Gecmis sayfasi + otomasyon listesi
        Page<Map<String, Object>> gecmis = pazarlamaService.otomasyonGecmis(T6, otoId, 0, 1);
        assertEquals(2, gecmis.getTotalElements());
        assertEquals(1, gecmis.getContent().size());
        assertNotNull(gecmis.getContent().get(0).get("cariAd"));
        Map<String, Object> listeSatiri = pazarlamaService.otomasyonlar(T6).get(0);
        assertEquals(2L, listeSatiri.get("calismaSayisi"));
        assertNotNull(listeSatiri.get("sonCalisma"));
        assertEquals("Yeni Cari Sablonu", listeSatiri.get("sablonAd"));
        assertEquals("YENI_CARI", listeSatiri.get("tetikleyici"));

        // Guncelleme / pasif durumda calistirma 400 / silme
        Map<String, Object> guncel = new LinkedHashMap<>();
        guncel.put("ad", "Yeni Cari Akisi v2");
        guncel.put("aktif", false);
        guncel.put("tetikleyici", "YENI_CARI");
        guncel.put("kanal", "EPOSTA");
        guncel.put("sablonId", sablonId);
        guncel.put("gecikmeSaat", 2);
        Map<String, Object> guncellenen = pazarlamaService.otomasyonGuncelle(T6, otoId, guncel);
        assertEquals("Yeni Cari Akisi v2", guncellenen.get("ad"));
        assertEquals(Boolean.FALSE, guncellenen.get("aktif"));
        assertEquals(2, guncellenen.get("gecikmeSaat"));
        assertThrows(BusinessException.class, () -> pazarlamaService.otomasyonCalistir(T6, 33L, otoId));

        // Tenant izolasyonu
        assertTrue(pazarlamaService.otomasyonlar(T0).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.otomasyonGecmis(T0, otoId, 0, 20));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.otomasyonCalistir(T0, 1L, otoId));
        assertThrows(ResourceNotFoundException.class, () -> pazarlamaService.otomasyonGuncelle(T0, otoId, guncel));

        pazarlamaService.otomasyonSil(T6, otoId);
        assertTrue(otomasyonRepo.findById(otoId).isEmpty());
        assertEquals(0L, calismaRepo.countByAkisIdAndSirketId(otoId, T6));
    }

    // ---------------------------------------------------------------- 7

    @Test
    void otomasyonVadesiGecenFaturaDedupeVeDegiskenDegistirme() {
        CariHesap izinli = cari(T7, "Borclu Ali", new BigDecimal("0"), null, null, "b@example.com", "05555550001", true);
        CariHesap izinsiz = cari(T7, "Borclu Veli", new BigDecimal("0"), null, null, "v@example.com", "05555550002", true);
        izinRepo.save(IletisimIzni.builder().sirketId(T7).cariId(izinli.getId())
                .onay(true).iysOnayi(true).aboneliktenCikti(false).build());
        long sablonId = id(pazarlamaService.sablonOlustur(T7,
                sablonBody("Vade SMS", "SMS", null,
                        "Sayin {{ad}}, {{faturaNo}} nolu faturanizin kalan tutari {{tutar}} TL")).get("id"));
        long otoId = id(pazarlamaService.otomasyonOlustur(T7,
                otomasyonBody("Vade Hatirlatma", "VADESI_GECEN_FATURA", "SMS", sablonId, 0, true)).get("id"));

        Fatura gecmisIzinsiz = faturaOlustur(T7, izinsiz, "FTR-T7-1", LocalDate.now().minusDays(2),
                new BigDecimal("50.00"), Fatura.FaturaDurum.KESILDI);
        Fatura gecmisIzinli = faturaOlustur(T7, izinli, "FTR-T7-2", LocalDate.now().minusDays(1),
                new BigDecimal("120.50"), Fatura.FaturaDurum.KESILDI);
        faturaOlustur(T7, izinli, "FTR-T7-3", LocalDate.now().plusDays(5),
                new BigDecimal("10.00"), Fatura.FaturaDurum.KESILDI);
        faturaOlustur(T7, izinli, "FTR-T7-4", LocalDate.now().minusDays(3),
                new BigDecimal("99.00"), Fatura.FaturaDurum.IPTAL);

        when(smsService.saglayiciTanimliMi()).thenReturn(false);
        Map<String, Object> saglayiciYok = pazarlamaService.otomasyonCalistir(T7, 1L, otoId);
        assertEquals(1, saglayiciYok.get("hata"));
        assertEquals(0L, calismaRepo.countByAkisIdAndSirketId(otoId, T7));

        when(smsService.saglayiciTanimliMi()).thenReturn(true);
        Map<String, Object> sonuc = pazarlamaService.otomasyonCalistir(T7, 1L, otoId);
        assertEquals(2, sonuc.get("tetiklendi"));
        assertEquals(1, sonuc.get("gonderildi"));
        assertEquals(1, sonuc.get("atlandi"));
        assertEquals(0, sonuc.get("hata"));

        verify(smsService).gonder(eq("05555550001"),
                eq("Sayin Borclu Ali, FTR-T7-2 nolu faturanizin kalan tutari 120.50 TL"));
        verify(smsService, never()).gonder(eq("05555550002"), anyString());

        List<OtomasyonCalisma> calismalar = calismaRepo
                .findByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(otoId, T7, PageRequest.of(0, 20)).getContent();
        assertEquals(2, calismalar.size());
        assertTrue(calismalar.stream().anyMatch(c -> "FATURA".equals(c.getKayitTuru())
                && gecmisIzinli.getId().equals(c.getKayitId()) && "GONDERILDI".equals(c.getDurum())
                && izinli.getId().equals(c.getCariId())));
        assertTrue(calismalar.stream().anyMatch(c -> "FATURA".equals(c.getKayitTuru())
                && gecmisIzinsiz.getId().equals(c.getKayitId()) && "ATLANDI".equals(c.getDurum())));

        // Dedupe: ikinci kez ayni faturalar islenmez
        Map<String, Object> tekrar = pazarlamaService.otomasyonCalistir(T7, 1L, otoId);
        assertEquals(0, tekrar.get("tetiklendi"));
        assertEquals(2, calismaRepo.countByAkisIdAndSirketId(otoId, T7));

        // Gecmis kaydinda cariAd dolu gelir
        Page<Map<String, Object>> gecmis = pazarlamaService.otomasyonGecmis(T7, otoId, 0, 20);
        assertEquals(2, gecmis.getTotalElements());
        assertTrue(gecmis.getContent().stream().anyMatch(m -> "Borclu Ali".equals(m.get("cariAd"))
                && "FATURA".equals(m.get("kayitTuru"))));
    }
}
