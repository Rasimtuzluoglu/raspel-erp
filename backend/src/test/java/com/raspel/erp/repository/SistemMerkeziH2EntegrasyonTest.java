package com.raspel.erp.repository;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.sistem.*;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sistem.*;
import com.raspel.erp.service.sistem.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SistemMerkeziH2EntegrasyonTest {

    private static final Long S = 88231L;

    @Autowired private PlatformTransactionManager txManager;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private VeriDegisikligiRepository veriDegisikligiRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private AuditLogService auditLogService;
    @Autowired private AuditExplorerService auditExplorerService;
    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private YetkiRepository yetkiRepository;
    @Autowired private KullaniciOturumuRepository oturumRepository;
    @Autowired private CihazRepository cihazRepository;
    @Autowired private OturumCihazService oturumCihazService;
    @Autowired private SistemGuvenlikService guvenlikService;
    @Autowired private ErisimKayitService erisimKayitService;
    @Autowired private HataMerkeziService hataMerkeziService;
    @Autowired private HataGrubuRepository hataGrubuRepository;
    @Autowired private HataLogRepository hataLogRepository;
    @Autowired private IslemOnayService islemOnayService;
    @Autowired private RiskService riskService;
    @Autowired private RiskUyarisiRepository riskUyarisiRepository;
    @Autowired private SistemSaglikService saglikService;
    @Autowired private SurumGecmisiService surumGecmisiService;
    @Autowired private SistemYedekService yedekService;
    @Autowired private IslemOnayPolitikasiRepository politikaRepository;
    @Autowired private IslemOnayTalebiRepository talepRepository;

    private Kullanici kullanici(String ad, String role) {
        return kullaniciRepository.save(Kullanici.builder()
                .username(ad.toLowerCase().replace(' ', '_') + "_" + System.nanoTime())
                .displayName(ad).password("{noop}x").role(role).sirketId(S).active(true).build());
    }

    @Test
    void veriDegisikligiYakalamaVeKayitGecmisi() {
        CariHesap cari = new CariHesap();
        cari.setAd("Zeta Müşteri");
        cari.setBakiye(new BigDecimal("1000"));
        cari.setAktif(true);
        cari.setSirketId(S);
        cari.setOlusturmaTarihi(java.time.LocalDateTime.now());
        cari.setGuncellemeTarihi(java.time.LocalDateTime.now());
        cari = cariHesapRepository.save(cari);

        final Long cariId = cari.getId();
        org.slf4j.MDC.put("sirketId", String.valueOf(S));
        org.slf4j.MDC.put("correlationId", "corr-test-bakiye-1");
        try {
            TransactionTemplate tt = new TransactionTemplate(txManager);
            tt.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            tt.executeWithoutResult(status -> {
                CariHesap c = cariHesapRepository.findById(cariId).orElseThrow();
                c.setBakiye(new BigDecimal("1500"));
                cariHesapRepository.saveAndFlush(c);
            });
        } finally {
            org.slf4j.MDC.clear();
        }
        List<VeriDegisikligi> degisiklikler = veriDegisikligiRepository
                .findBySirketIdAndVarlikTuruAndVarlikIdOrderByOlusturmaTarihiDescIdDesc(S, "CariHesap", String.valueOf(cariId));
        VeriDegisikligi son = degisiklikler.stream().filter(d -> "UPDATE".equals(d.getIslem())).findFirst().orElse(null);
        assertNotNull(son, "CariHesap güncellemesi değişiklik izine yazılmalı");
        assertTrue(son.getDegisenAlanlar().contains("bakiye"));
        assertTrue(son.getEskiDeger().contains("1000"));
        assertTrue(son.getYeniDeger().contains("1500"));
        assertTrue(son.getCorrelationId() != null && son.getCorrelationId().contains("corr-test-bakiye-1"));
        Map<String, Object> gecmis = auditExplorerService.kayitGecmisi(S, "CariHesap", String.valueOf(cariId));
        assertFalse(((List<?>) gecmis.get("degisiklikler")).isEmpty());

        // Kaynaksız bakiye değişimi risk taramasında uyarı üretmeli
        riskService.tara(S, null);
        assertTrue(riskUyarisiRepository.findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(S).stream()
                .anyMatch(u -> "KAYNAKSIZ_BAKIYE_DEGISIMI".equals(u.getKuralKodu())));
    }

    @Test
    void auditExplorerAramaHashZinciriVeTamperTespiti() {
        auditLogService.logBasit(1L, S, "OLUSTUR", "Fatura", 101L, "Test fatura işlemi", "{}", "127.0.0.1",
                "jti-a", "cihaz-a", "Fatura", 10);
        auditLogService.logBasit(1L, S, "SIL", "Fatura", 101L, "Test silme işlemi", null, "127.0.0.1",
                "jti-a", "cihaz-a", "Fatura", 60);
        var sayfa = auditExplorerService.ara(S, new AuditExplorerService.Filtre(1L, null, "Fatura", 101L, null,
                null, null, null, null, "fatura", null, null, null), org.springframework.data.domain.PageRequest.of(0, 50));
        assertTrue(sayfa.getTotalElements() >= 2);
        Map<String, Object> zincir = auditExplorerService.zincirDogrula(S);
        assertEquals(Boolean.TRUE, zincir.get("gecerli"), "Hash zinciri geçerli olmalı: " + zincir.get("neden"));
        List<AuditLog> kayitlar = auditLogRepository.findBySirketIdAndKayitHashIsNotNullOrderByZincirSiraAscIdAsc(S);
        assertFalse(kayitlar.isEmpty());
        AuditLog ilk = kayitlar.get(0);
        String eskiAciklama = ilk.getAciklama();
        ilk.setAciklama("kurcalanmis");
        auditLogRepository.saveAndFlush(ilk);
        Map<String, Object> bozuk = auditExplorerService.zincirDogrula(S);
        assertEquals(Boolean.FALSE, bozuk.get("gecerli"), "Kurcalanan zincir tespit edilmeli");
        // Geri al ki diğer testleri etkilemesin
        ilk.setAciklama(eskiAciklama);
        auditLogRepository.saveAndFlush(ilk);
    }

    @Test
    void auditZinciri_bastanSilinenKayitlardanSonraDaDogrulanir() {
        long s = 99771L;
        auditLogService.logBasit(1L, s, "OLUSTUR", "Fatura", 1L, "kayit 1", null, null, null, null, "Test", 10);
        auditLogService.logBasit(1L, s, "OLUSTUR", "Fatura", 2L, "kayit 2", null, null, null, null, "Test", 10);
        auditLogService.logBasit(1L, s, "OLUSTUR", "Fatura", 3L, "kayit 3", null, null, null, null, "Test", 10);
        List<AuditLog> liste = auditLogRepository
                .findBySirketIdAndKayitHashIsNotNullOrderByZincirSiraAscIdAsc(s);
        assertEquals(3, liste.size());

        // Saklama suresi dolan eski kayitlar zincirin basindan silinir.
        auditLogRepository.delete(liste.get(0));
        auditLogRepository.flush();
        Map<String, Object> kirpik = auditExplorerService.zincirDogrula(s);
        assertEquals(Boolean.TRUE, kirpik.get("gecerli"), "Basdan silinen kayitlar sonrasi zincir gecerli olmali: " + kirpik.get("neden"));
        assertEquals(2L, kirpik.get("baslangicSira"));

        // Aradaki bir kaydin silinmesi hala tespit edilir (ilk kayit yerinde kalir).
        long s2 = 99772L;
        auditLogService.logBasit(1L, s2, "OLUSTUR", "Fatura", 1L, "kayit 1", null, null, null, null, "Test", 10);
        auditLogService.logBasit(1L, s2, "OLUSTUR", "Fatura", 2L, "kayit 2", null, null, null, null, "Test", 10);
        auditLogService.logBasit(1L, s2, "OLUSTUR", "Fatura", 3L, "kayit 3", null, null, null, null, "Test", 10);
        List<AuditLog> liste2 = auditLogRepository
                .findBySirketIdAndKayitHashIsNotNullOrderByZincirSiraAscIdAsc(s2);
        auditLogRepository.delete(liste2.get(1));
        auditLogRepository.flush();
        Map<String, Object> kopuk = auditExplorerService.zincirDogrula(s2);
        assertEquals(Boolean.FALSE, kopuk.get("gecerli"));
    }

    @Test
    void oturumCihazEngellemeVeYetkiSimulasyonu() {
        Kullanici u = kullanici("Cihaz Kullanici", "USER");
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("X-Device-Id", "device-test-1");
        req.addHeader("X-Device-Name", "Test PC");
        req.addHeader("User-Agent", "Mozilla/5.0 Chrome/120 Windows NT 10.0");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        try {
            oturumCihazService.oturumBaslat("jti-cihaz-1", u.getId(), u.getUsername(), S, "10.0.0.5", java.time.Duration.ofHours(1));
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
        KullaniciOturumu oturum = oturumRepository.findByJti("jti-cihaz-1").orElseThrow();
        assertNotNull(oturum.getCihazId());
        Cihaz cihaz = cihazRepository.findByIdAndSirketId(oturum.getCihazId(), S).orElseThrow();
        assertEquals("Test PC", cihaz.getAd());
        assertEquals("Chrome", cihaz.getTarayici());
        // Cihazı engelle -> oturum kapanmalı
        guvenlikService.cihazGuncelle(S, 1L, cihaz.getId(), Map.of("durum", "ENGELLENDI", "neden", "kayıp"));
        Cihaz engelli = cihazRepository.findByIdAndSirketId(cihaz.getId(), S).orElseThrow();
        assertEquals("ENGELLENDI", engelli.getDurum());
        assertFalse(oturumRepository.findByJti("jti-cihaz-1").orElseThrow().getAktif());
        // Yetki simülasyonu: ADMIN tüm yetkiler
        Map<String, Object> adminSim = guvenlikService.yetkiSimulasyonu(S, null, "ADMIN");
        assertEquals(Boolean.TRUE, adminSim.get("admin"));
        assertTrue(((List<?>) adminSim.get("kodlar")).contains("*"));
    }

    @Test
    void hataMerkeziGruplamaVeCozumAkisi() {
        HataLog h1 = hataMerkeziService.kaydet("BACKEND", S, 1L, "ERROR", "NullPointerException", "Test hata mesajı",
                "GET /api/test", "stack-1", "corr-hata-1", "2.10.0", "UA", "GET", "/api/test", 500);
        HataLog h2 = hataMerkeziService.kaydet("BACKEND", S, 2L, "ERROR", "NullPointerException", "Test hata mesajı",
                "GET /api/test", "stack-2", "corr-hata-2", "2.10.0", "UA", "GET", "/api/test", 500);
        assertNotNull(h1.getGrupId());
        assertEquals(h1.getGrupId(), h2.getGrupId(), "Aynı hata gruplanmalı");
        HataGrubu grup = hataGrubuRepository.findByIdAndSirketId(h1.getGrupId(), S).orElseThrow();
        assertTrue(grup.getTekrarSayisi() >= 2);
        Map<String, Object> guncel = hataMerkeziService.guncelle(S, grup.getId(), Map.of("durum", "COZULDU", "cozumNotu", "düzeltildi"));
        assertEquals("COZULDU", guncel.get("durum"));
        Map<String, Object> detay = hataMerkeziService.grupDetay(S, grup.getId());
        assertTrue(((List<?>) detay.get("olaylar")).size() >= 2);
        assertTrue(((Number) hataMerkeziService.ozet(S).get("toplamGrup")).longValue() >= 1);
    }

    @Test
    void islemOnayPolitikasiKademeliOnayVeMakerChecker() {
        Kullanici talepEden = kullanici("Talep Eden", "ADMIN");
        Kullanici onay1 = kullanici("Onay Bir", "USER");
        Kullanici onay2 = kullanici("Onay Iki", "USER");
        islemOnayService.politikalar(S);
        islemOnayService.politikaKaydet(S, 1L, Map.of("islemKodu", "BELGE_KALICI_SIL", "ad", "Belge silme", "aktif", true, "gerekenOnay", 2));
        // Kendini onaylayıcı seçemez
        assertThrows(com.raspel.erp.exception.BusinessException.class, () -> islemOnayService.talepOlustur(S, talepEden.getId(),
                Map.of("islemKodu", "BELGE_KALICI_SIL", "baslik", "Silme", "onaylayicilar", List.of(talepEden.getId(), onay1.getId()))));
        Map<String, Object> talep = islemOnayService.talepOlustur(S, talepEden.getId(),
                Map.of("islemKodu", "BELGE_KALICI_SIL", "baslik", "Belge #5 kalıcı silme", "payload", "{\"belgeId\":5}",
                        "onaylayicilar", List.of(onay1.getId(), onay2.getId())));
        Long talepId = (Long) talep.get("id");
        assertEquals("BEKLIYOR", talep.get("durum"));
        // İlk onay sonrası hâlâ bekliyor
        Map<String, Object> sonra = islemOnayService.onayla(S, onay1.getId(), talepId, "uygun");
        assertEquals("BEKLIYOR", sonra.get("durum"));
        assertFalse(islemOnayService.talepOnayliMi(S, talepId, "BELGE_KALICI_SIL", "{\"belgeId\":5}"));
        // İkinci onay
        Map<String, Object> son = islemOnayService.onayla(S, onay2.getId(), talepId, "uygun");
        assertEquals("ONAYLANDI", son.get("durum"));
        assertTrue(islemOnayService.talepOnayliMi(S, talepId, "BELGE_KALICI_SIL", "{\"belgeId\":5}"));
        assertFalse(islemOnayService.talepOnayliMi(S, talepId, "BELGE_KALICI_SIL", "{\"belgeId\":6}"), "Payload hash uyuşmazlığı reddedilmeli");
        // Reddetme
        Map<String, Object> t2 = islemOnayService.talepOlustur(S, talepEden.getId(),
                Map.of("islemKodu", "BELGE_KALICI_SIL", "baslik", "Red testi", "onaylayicilar", List.of(onay1.getId(), onay2.getId())));
        Long t2Id = (Long) t2.get("id");
        assertThrows(com.raspel.erp.exception.BusinessException.class, () -> islemOnayService.reddet(S, onay1.getId(), t2Id, ""));
        Map<String, Object> red = islemOnayService.reddet(S, onay1.getId(), t2Id, "uygun değil");
        assertEquals("REDDEDILDI", red.get("durum"));
        assertTrue(islemOnayService.benimBekleyenler(S, onay2.getId()).stream().noneMatch(x -> t2Id.equals(x.get("id"))));
    }

    @Test
    void saglikSnapshotSurumGecmisiVeYedekOzeti() {
        Map<String, Object> anlik = saglikService.anlik(S);
        assertNotNull(anlik.get("durum"));
        assertNotNull(anlik.get("cpu"));
        assertNotNull(anlik.get("db"));
        assertNotNull(anlik.get("redis"));
        saglikService.snapshotAl();
        assertFalse(saglikService.gecmis(24).isEmpty());
        surumGecmisiService.kaydetBaslangic();
        assertFalse(surumGecmisiService.liste().isEmpty());
        Map<String, Object> yedek = yedekService.ozet();
        assertTrue(yedek.containsKey("gecmis"));
        assertTrue(yedek.containsKey("yedekler"));
    }
}
