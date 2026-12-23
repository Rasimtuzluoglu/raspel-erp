package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.*;
import com.raspel.erp.dto.sistem.ChurnRiskDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.AjandaGorev;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.ticaret.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.AjandaGorevRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CRM Musteri Zekasi H2 entegrasyon testleri:
 * kisisel ritim risk modeli (15 gunluk ritimde 45 gun = 3,0x -> YUKSEK),
 * ORTA riskte gorev olusturmama, ADMIN fallback, mükerrer sinyal/gorev engeli,
 * yeniden alisveriste otomatik kapanis, LTV/kar marji, teklif donusumu,
 * public anket tokeni, profil/ozel gun gorevi ve fiyat gecmisi.
 */
@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@ActiveProfiles("test")
@Transactional
class CrmZekaH2EntegrasyonTest {

    private static final Long SIRKET = 9801L;
    private static final Long BASKA_SIRKET = 9802L;

    @Autowired private CrmAnalitikService analitikService;
    @Autowired private CrmMusteriOperasyonService operasyonService;
    @Autowired private CrmAnketService anketService;
    @Autowired private CrmFiyatGecmisService fiyatGecmisService;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private FaturaKalemRepository faturaKalemRepository;
    @Autowired private TeklifRepository teklifRepository;
    @Autowired private CrmMusteriMetrikRepository metrikRepository;
    @Autowired private CrmRiskSinyaliRepository riskSinyaliRepository;
    @Autowired private CrmAnketCevapRepository anketCevapRepository;
    @Autowired private AjandaGorevRepository ajandaGorevRepository;
    @Autowired private KullaniciRepository kullaniciRepository;

    private Kullanici admin;

    @BeforeEach
    void kurulum() {
        admin = kullaniciRepository.save(Kullanici.builder()
                .username("crm-h2-admin-" + System.nanoTime())
                .password("x")
                .displayName("CRM Admin")
                .sirketId(SIRKET)
                .role("ADMIN")
                .active(true)
                .build());
    }

    private CariHesap cari(String ad, Long temsilciId, Long sirketId) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad)
                .sirketId(sirketId)
                .temsilciId(temsilciId)
                .aktif(true)
                .bakiye(BigDecimal.ZERO)
                .krediLimiti(new BigDecimal("50000"))
                .build());
    }

    private Fatura fatura(CariHesap cari, LocalDate tarih, String tutar, String maliyet) {
        Fatura fatura = Fatura.builder()
                .faturaNumarasi("H2-" + System.nanoTime())
                .tarih(tarih)
                .tur(Fatura.FaturaTur.SATIS)
                .durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(cari)
                .sirketId(cari.getSirketId())
                .araToplam(new BigDecimal(tutar))
                .kdv(BigDecimal.ZERO)
                .genelToplam(new BigDecimal(tutar))
                .build();
        fatura = faturaRepository.save(fatura);
        if (maliyet != null) {
            faturaKalemRepository.save(FaturaKalem.builder()
                    .fatura(fatura)
                    .aciklama("Test kalem")
                    .adet(BigDecimal.ONE)
                    .birimFiyat(new BigDecimal(tutar))
                    .kdvOrani(BigDecimal.ZERO)
                    .tutar(new BigDecimal(tutar))
                    .birimMaliyet(new BigDecimal(maliyet))
                    .maliyetTutar(new BigDecimal(maliyet))
                    .build());
        }
        return fatura;
    }

    private void ritimFaturalari(CariHesap cari, int sonGunOnce, int adet, int aralikGun) {
        LocalDate bugun = LocalDate.now();
        for (int i = 0; i < adet; i++) {
            fatura(cari, bugun.minusDays(sonGunOnce + (long) i * aralikGun), "1000.00", "400.00");
        }
    }

    @Test
    void yuksekRisk_ritim3x_adminFallback_gorevVeTekrarEngeli() {
        CariHesap c = cari("Ritim Musteri", null, SIRKET);
        // Son alisveris 45 gun once; araliklar 15 gun -> beklenen 15, gecikme 3,0x
        ritimFaturalari(c, 45, 4, 15);

        analitikService.yenile(SIRKET);

        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertEquals("YUKSEK", m.getRiskSeviyesi());
        assertEquals(45, m.getGecenGun());
        assertEquals(0, new BigDecimal("15.00").compareTo(m.getBeklenenAralikGun()));
        assertEquals(0, new BigDecimal("3.00").compareTo(m.getGecikmeOrani()));
        assertTrue(m.getRiskSkoru() >= 85);
        assertEquals("SESSIZ_RISKLI", m.getSegment());
        assertTrue(m.getRiskGuveni() != null && !m.getRiskGuveni().isBlank());
        assertEquals(0, new BigDecimal("4000.00").compareTo(m.getToplamCiro()));
        assertEquals(0, new BigDecimal("1600.00").compareTo(m.getToplamMaliyet()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(m.getBrutKar()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(m.getLtvGerceklesen()));
        assertTrue(m.getLtvTahmini12Ay().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(m.getMaliyetVerisiTam());
        assertTrue(m.getAcikRiskGoreviVar());

        List<CrmRiskSinyali> sinyaller = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId());
        assertEquals(1, sinyaller.size());
        CrmRiskSinyali sinyal = sinyaller.get(0);
        assertEquals("GOREVLENDIRILDI", sinyal.getDurum());
        assertEquals("YUKSEK", sinyal.getSeviye());
        assertNotNull(sinyal.getGorevId());
        assertTrue(sinyal.getGerekceler().contains("risk sinyalidir"));

        AjandaGorev gorev = ajandaGorevRepository.findById(sinyal.getGorevId()).orElseThrow();
        assertEquals("CRM_RISK", gorev.getKaynakTur());
        assertEquals(sinyal.getId(), gorev.getKaynakId());
        assertEquals("YUKSEK", gorev.getOncelik());
        assertEquals("BEKLIYOR", gorev.getDurum());
        assertEquals(admin.getId(), gorev.getKullaniciId());
        assertEquals(SIRKET, gorev.getSirketId());

        // Ikinci analiz mükerrer sinyal/gorev uretmemeli
        analitikService.analizEt(SIRKET);
        assertEquals(1, riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId()).size());
        assertEquals(1, ajandaGorevRepository
                .findBySirketIdAndKaynakTur(SIRKET, "CRM_RISK").size());
    }

    @Test
    void yoksayilanSinyal_cooldownIcindeYenidenUretilmez() {
        CariHesap c = cari("Yoksayilan", null, SIRKET);
        ritimFaturalari(c, 45, 4, 15);
        analitikService.analizEt(SIRKET);

        CrmRiskSinyali sinyal = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId()).get(0);
        assertNotNull(sinyal.getGorevId());

        CrmRiskSinyaliDTO kapatilan = analitikService.riskYoksay(SIRKET, sinyal.getId(), "Musteri zaten baska firmayla calisiyor", admin.getId());
        assertEquals("YOKSAYILDI", kapatilan.getDurum());
        assertEquals("IPTAL", ajandaGorevRepository.findById(sinyal.getGorevId()).orElseThrow().getDurum());

        analitikService.analizEt(SIRKET);
        List<CrmRiskSinyali> sinyaller = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId());
        assertEquals(1, sinyaller.size(), "Cooldown icinde yeni sinyal uretmemeli");
        assertEquals("YOKSAYILDI", sinyaller.get(0).getDurum());
        assertTrue(ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_RISK").stream()
                .noneMatch(g -> "BEKLIYOR".equals(g.getDurum())));
    }

    @Test
    void kisaRitimdeErken3x_yuksekRiskIcin21GunBekler() {
        CariHesap c = cari("Hizli Ritim", null, SIRKET);
        // 5 gunluk ritim, son alisveris 15 gun once -> 3,0x ama gecen sure 21 gunun altinda
        ritimFaturalari(c, 15, 4, 5);

        analitikService.analizEt(SIRKET);

        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("3.00").compareTo(m.getGecikmeOrani()));
        assertEquals("ORTA", m.getRiskSeviyesi());
        assertTrue(ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_RISK").stream()
                .noneMatch(g -> "BEKLIYOR".equals(g.getDurum())));
    }

    @Test
    void ortaRisk_gorevOlusturmaz_sinyalAcikKalir() {
        CariHesap c = cari("Orta Risk", null, SIRKET);
        // Son alisveris 30 gun once, 15 gun ritim -> 2,0x ORTA
        ritimFaturalari(c, 30, 4, 15);

        analitikService.yenile(SIRKET);

        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertEquals("ORTA", m.getRiskSeviyesi());
        assertEquals(0, new BigDecimal("2.00").compareTo(m.getGecikmeOrani()));
        assertFalse(Boolean.TRUE.equals(m.getAcikRiskGoreviVar()));
        assertTrue(ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_RISK").isEmpty());
        List<CrmRiskSinyali> sinyaller = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId());
        assertEquals(1, sinyaller.size());
        assertEquals("ACIK", sinyaller.get(0).getDurum());
        assertNull(sinyaller.get(0).getGorevId());
    }

    @Test
    void yenidenAlisveris_riskiKapatirVeGoreviTamamlar() {
        CariHesap c = cari("Geri Donen", null, SIRKET);
        ritimFaturalari(c, 45, 4, 15);
        analitikService.yenile(SIRKET);
        CrmRiskSinyali sinyal = riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId()).get(0);
        Long gorevId = sinyal.getGorevId();
        assertNotNull(gorevId);

        fatura(c, LocalDate.now(), "1500.00", "600.00");
        analitikService.analizEt(SIRKET);

        CrmRiskSinyali kapali = riskSinyaliRepository.findById(sinyal.getId()).orElseThrow();
        assertEquals("KAPANDI_ALISVERIS", kapali.getDurum());
        assertNotNull(kapali.getKapanisTarihi());
        AjandaGorev gorev = ajandaGorevRepository.findById(gorevId).orElseThrow();
        assertEquals("TAMAMLANDI", gorev.getDurum());
        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertEquals("DUSUK", m.getRiskSeviyesi());
        assertEquals(0, m.getGecenGun());
        assertFalse(Boolean.TRUE.equals(m.getAcikRiskGoreviVar()));
    }

    @Test
    void dusukRisk_sinyalUretmez_yetersizGecmis() {
        CariHesap c = cari("Yeni Musteri", null, SIRKET);
        fatura(c, LocalDate.now().minusDays(90), "500.00", "200.00");
        fatura(c, LocalDate.now().minusDays(60), "500.00", "200.00");

        analitikService.yenile(SIRKET);

        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertEquals("DUSUK", m.getRiskSeviyesi());
        assertTrue(riskSinyaliRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId()).isEmpty());
        assertTrue(ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_RISK").isEmpty());
        assertTrue(m.getRiskGerekceleri().contains("en az 3"));
    }

    @Test
    void ltvMaliyetEksikseVeriKalitesiUyarisi() {
        CariHesap c = cari("Maliyetsiz", null, SIRKET);
        fatura(c, LocalDate.now().minusDays(5), "1000.00", null);

        analitikService.yenile(SIRKET);

        CrmMusteriMetrik m = metrikRepository.findBySirketIdAndCariHesapId(SIRKET, c.getId()).orElseThrow();
        assertFalse(Boolean.TRUE.equals(m.getMaliyetVerisiTam()));
        assertEquals(0, BigDecimal.ZERO.compareTo(m.getToplamCiro().subtract(m.getBrutKar())));
        assertEquals(0, new BigDecimal("1000.00").compareTo(m.getLtvGerceklesen()));
    }

    @Test
    void teklifDonusumu_tutarVeSureHesaplanir() {
        CariHesap c = cari("Teklif Musteri", admin.getId(), SIRKET);
        LocalDate bugun = LocalDate.now();
        teklifRepository.save(Teklif.builder()
                .teklifNo("H2-TKL-1-" + System.nanoTime()).revizyonNo(0)
                .tarih(bugun.minusDays(10)).cariHesapId(c.getId())
                .tur("SATIS").durum("SIPARISE_DONUSTU")
                .genelToplam(new BigDecimal("10000.00")).paraBirimi("TRY")
                .donusumTarihi(bugun.minusDays(5).atTime(10, 0))
                .sirketId(SIRKET).build());
        teklifRepository.save(Teklif.builder()
                .teklifNo("H2-TKL-2-" + System.nanoTime()).revizyonNo(0)
                .tarih(bugun.minusDays(8)).cariHesapId(c.getId())
                .tur("SATIS").durum("GONDERILDI")
                .genelToplam(new BigDecimal("30000.00")).paraBirimi("TRY")
                .sirketId(SIRKET).build());
        teklifRepository.save(Teklif.builder()
                .teklifNo("H2-TKL-3-" + System.nanoTime()).revizyonNo(0)
                .tarih(bugun.minusDays(8)).cariHesapId(c.getId())
                .tur("SATIS").durum("TASLAK")
                .genelToplam(new BigDecimal("99999.00")).paraBirimi("TRY")
                .sirketId(SIRKET).build());

        CrmTeklifDonusumDTO dto = analitikService.teklifDonusum(
                SIRKET, bugun.minusDays(30), bugun, null);

        assertEquals(3, dto.getToplamTeklifSayisi());
        assertEquals(2, dto.getGonderilenTeklifSayisi());
        assertEquals(1, dto.getDonusanTeklifSayisi());
        assertEquals(0, new BigDecimal("50.00").compareTo(dto.getDonusumOrani()));
        // Tutar bazli: donusen 10.000 / gonderilen 40.000 = %25
        assertEquals(0, new BigDecimal("25.00").compareTo(dto.getTutarBazliDonusumOrani()));
        assertEquals(0, new BigDecimal("5.00").compareTo(dto.getOrtalamaDonusumGun()));
        assertEquals(1, dto.getTemsilciler().size());
        assertEquals(admin.getId(), dto.getTemsilciler().get(0).getTemsilciId());
    }

    @Test
    void anketPublicToken_tekKullanim_npsVeCsatSinirlari() {
        CariHesap c = cari("Anket Musteri", null, SIRKET);
        CrmAnketDTO anket = anketService.anketOlustur(SIRKET, CrmAnketDTO.builder()
                .baslik("Memnuniyet").tur("NPS").build(), admin.getId());
        CrmAnketDavetiDTO davet = anketService.davetOlustur(SIRKET, anket.getId(), c.getId(), admin.getId());

        assertNotNull(davet.getToken());
        assertTrue(davet.getUrl().startsWith("/anket/"));
        assertEquals("AKTIF", anketService.publicAnket(davet.getToken()).getDurum());
        assertFalse(anketService.publicAnket(davet.getToken()).getZatenCevaplandi());

        anketService.publicCevapla(davet.getToken(), 9, "  Cok memnunum  ");
        CrmAnketPublicDTO sonra = anketService.publicAnket(davet.getToken());
        assertEquals("TAMAMLANDI", sonra.getDurum());
        assertTrue(sonra.getZatenCevaplandi());
        assertThrows(BusinessException.class,
                () -> anketService.publicCevapla(davet.getToken(), 10, "ikinci"));

        List<CrmAnketCevap> cevaplar = anketCevapRepository
                .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(SIRKET, c.getId());
        assertEquals(1, cevaplar.size());
        assertEquals(9, cevaplar.get(0).getPuan());
        assertEquals("Cok memnunum", cevaplar.get(0).getYorum());

        CrmMemnuniyetOzetDTO ozet = analitikService.memnuniyet(SIRKET, null, null, null, null, 5);
        assertEquals(0, new BigDecimal("100.00").compareTo(ozet.getNps()));
        assertEquals(1, ozet.getNpsCevapSayisi());

        // CSAT: 1-5 disi reddedilir, gecerli cevap ortalamayi olusturur
        CrmAnketDTO csat = anketService.anketOlustur(SIRKET, CrmAnketDTO.builder()
                .baslik("Destek").tur("CSAT").build(), admin.getId());
        CrmAnketDavetiDTO cd = anketService.davetOlustur(SIRKET, csat.getId(), c.getId(), admin.getId());
        assertThrows(BusinessException.class, () -> anketService.publicCevapla(cd.getToken(), 6, "x"));
        anketService.publicCevapla(cd.getToken(), 4, "iyi");
        CrmMemnuniyetOzetDTO ozet2 = analitikService.memnuniyet(SIRKET, null, null, null, null, 5);
        assertEquals(0, new BigDecimal("4.00").compareTo(ozet2.getCsat()));
    }

    @Test
    void profil_ozelGunVeDogumGunuGorevi_mükerrerUretmez() {
        CariHesap c = cari("Ozel Gun Musteri", null, SIRKET);
        LocalDate yaklasan = LocalDate.now().plusDays(2);

        CrmMusteriProfilDTO eksik = CrmMusteriProfilDTO.builder().dogumGunu(5).build();
        assertThrows(BusinessException.class, () -> operasyonService.profilKaydet(SIRKET, c.getId(), eksik));

        CrmMusteriProfilDTO profil = operasyonService.profilKaydet(SIRKET, c.getId(),
                CrmMusteriProfilDTO.builder()
                        .dogumGunu(yaklasan.getDayOfMonth())
                        .dogumAyi(yaklasan.getMonthValue())
                        .iletisimIzni(true).build());
        assertNotNull(profil.getId());
        assertEquals(yaklasan.getDayOfMonth(), profil.getDogumGunu());
        assertEquals(yaklasan.getMonthValue(), profil.getDogumAyi());

        CrmOzelGunDTO ozel = operasyonService.ozelGunEkle(SIRKET, c.getId(), CrmOzelGunDTO.builder()
                .ad("Sozlesme yenileme").ay(yaklasan.getMonthValue()).gun(yaklasan.getDayOfMonth())
                .hatirlatmaGunOnce(2).build());
        assertNotNull(ozel.getId());

        analitikService.ozelGunGorevleriniOlustur(SIRKET);
        assertEquals(1, ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_DOGUM_GUNU").size());
        assertEquals(1, ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_OZEL_GUN").size());
        analitikService.ozelGunGorevleriniOlustur(SIRKET);
        assertEquals(1, ajandaGorevRepository.findBySirketIdAndKaynakTur(SIRKET, "CRM_DOGUM_GUNU").size());

        CrmMusteriZekasiDTO zeka = analitikService.musteriZekasi(SIRKET, c.getId(), operasyonService);
        assertNotNull(zeka.getProfil());
        assertEquals(1, zeka.getProfil().getOzelGunler().size());
        assertEquals(c.getId(), zeka.getCariHesapId());
        assertNotNull(zeka.getMetrik());

        // Baska sirketin carisine erisim reddedilir
        CariHesap diger = cari("Baska Sirket", null, BASKA_SIRKET);
        assertThrows(BusinessException.class, () -> analitikService.musteriZekasi(SIRKET, diger.getId(), operasyonService));
    }

    @Test
    void fiyatGecmisi_degisiklikleriIzler_veAyniFiyatiYazmaz() {
        CariHesap c = cari("Fiyat Musteri", null, SIRKET);
        fiyatGecmisService.kaydet(SIRKET, c.getId(), 1L, 10L, null, new BigDecimal("100.00"), admin.getId(), "OLUSTURMA", "ilk");
        fiyatGecmisService.kaydet(SIRKET, c.getId(), 1L, 10L, new BigDecimal("100.00"), new BigDecimal("125.50"), admin.getId(), "MANUEL", "zam");
        fiyatGecmisService.kaydet(SIRKET, c.getId(), 1L, 10L, new BigDecimal("125.50"), new BigDecimal("125.50"), admin.getId(), "MANUEL", "ayni");

        List<CrmFiyatGecmisDTO> gecmis = operasyonService.fiyatGecmisi(SIRKET, c.getId(), null, 50);
        assertEquals(2, gecmis.size());
        assertEquals("MANUEL", gecmis.get(0).getKaynak());
        assertEquals(0, new BigDecimal("125.50").compareTo(gecmis.get(0).getYeniFiyat()));
        assertEquals(0, new BigDecimal("100.00").compareTo(gecmis.get(0).getEskiFiyat()));
        assertEquals("OLUSTURMA", gecmis.get(1).getKaynak());
    }

    @Test
    void urunOnersileri_birlikteAlinanUrunuTersYondeDeOnerir() {
        CariHesap ortak = cari("Birlikte Alan", null, SIRKET);
        fatura(ortak, LocalDate.now().minusDays(10), "1000.00", "400.00");
        // Ayni faturaya 101 ve 102 birlikte eklensin (iliski tablosu icin)
        Fatura f = faturaRepository.findBySirketIdAndTarihBetween(SIRKET, LocalDate.now().minusDays(11), LocalDate.now().minusDays(9)).get(0);
        faturaKalemRepository.save(FaturaKalem.builder().fatura(f).aciklama("Urun 101")
                .adet(BigDecimal.ONE).birimFiyat(new BigDecimal("100.00")).kdvOrani(BigDecimal.ZERO)
                .tutar(new BigDecimal("100.00")).stokId(101L).build());
        faturaKalemRepository.save(FaturaKalem.builder().fatura(f).aciklama("Urun 102")
                .adet(BigDecimal.ONE).birimFiyat(new BigDecimal("150.00")).kdvOrani(BigDecimal.ZERO)
                .tutar(new BigDecimal("150.00")).stokId(102L).build());

        CariHesap tek = cari("Tek Alan", null, SIRKET);
        Fatura f2 = fatura(tek, LocalDate.now().minusDays(5), "200.00", "80.00");
        faturaKalemRepository.save(FaturaKalem.builder().fatura(f2).aciklama("Urun 102")
                .adet(BigDecimal.ONE).birimFiyat(new BigDecimal("150.00")).kdvOrani(BigDecimal.ZERO)
                .tutar(new BigDecimal("150.00")).stokId(102L).build());

        analitikService.yenile(SIRKET);
        List<CrmUrunOneriDTO> oneriler = analitikService.oneriler(SIRKET, tek.getId());

        CrmUrunOneriDTO oneri = oneriler.stream().filter(o -> Long.valueOf(101L).equals(o.getStokId()))
                .findFirst().orElse(null);
        assertNotNull(oneri, "102 alan musterinin ters yonde 101 onerisi gormeli");
        assertEquals("BIRLIKTE", oneri.getKaynak());
    }

    @Test
    void churnUyumluAnaliz_ekRiskAlanlariniDondurur() {
        CariHesap c = cari("Churn Musteri", null, SIRKET);
        ritimFaturalari(c, 45, 4, 15);

        List<ChurnRiskDTO> liste = analitikService.churnUyumluAnaliz(SIRKET);

        ChurnRiskDTO dto = liste.stream().filter(x -> c.getId().equals(x.getCariId())).findFirst().orElseThrow();
        assertEquals("YUKSEK", dto.getSeviye());
        assertEquals(45, dto.getSonIslemGunOnce());
        assertEquals(4L, dto.getToplamIslemSayisi());
        assertNotNull(dto.getRiskGuveni());
        assertEquals(0, new BigDecimal("3.00").compareTo(dto.getGecikmeOrani()));
        assertFalse(dto.getRiskGerekceleri().isEmpty());
    }
}
