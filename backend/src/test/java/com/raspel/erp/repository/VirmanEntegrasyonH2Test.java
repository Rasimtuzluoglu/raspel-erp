package com.raspel.erp.repository;

import com.raspel.erp.dto.finans.VirmanDTO;
import com.raspel.erp.dto.finans.VirmanOlusturIstek;
import com.raspel.erp.entity.finans.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.*;
import com.raspel.erp.service.finans.FinansZekasiService;
import com.raspel.erp.service.finans.VirmanService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class VirmanEntegrasyonH2Test {

    private static final Long S = 9901L;
    private static final Long OTHER = 9902L;

    @Autowired private VirmanService service;
    @Autowired private FinansZekasiService finansZekasiService;
    @Autowired private VirmanRepository virmanRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private BankaRepository bankaRepository;
    @Autowired private KasaRepository kasaRepository;
    @Autowired private HareketRepository hareketRepository;
    @Autowired private BankaHareketiRepository bankaHareketiRepository;
    @Autowired private KasaHareketRepository kasaHareketRepository;
    @Autowired private BankaTransferiRepository bankaTransferiRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void requestContext() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("sirketId", S);
        req.setAttribute("kullaniciId", 1L);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
    }

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ------------------------------------------------------------------ yardimcilar

    private CariHesap cari(String ad, String bakiye) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur("Musteri").bakiye(new BigDecimal(bakiye)).sirketId(S).build());
    }

    private Banka banka(String ad, String bakiye) {
        return bankaRepository.save(Banka.builder()
                .ad(ad).bakiye(new BigDecimal(bakiye)).sirketId(S).build());
    }

    private Kasa kasa(String ad, String bakiye) {
        return kasaRepository.save(Kasa.builder()
                .ad(ad).bakiye(new BigDecimal(bakiye)).sirketId(S).build());
    }

    private VirmanOlusturIstek istek(String kaynakTur, Long kaynakId, String hedefTur, Long hedefId, String tutar) {
        return VirmanOlusturIstek.builder()
                .kaynakTur(kaynakTur).kaynakId(kaynakId)
                .hedefTur(hedefTur).hedefId(hedefId)
                .tutar(new BigDecimal(tutar))
                .tarih(LocalDate.now())
                .aciklama("test virman")
                .build();
    }

    private BigDecimal cariBakiye(Long id) {
        return cariHesapRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal bankaBakiye(Long id) {
        return bankaRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal kasaBakiye(Long id) {
        return kasaRepository.findById(id).orElseThrow().getBakiye();
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected=" + expected + " actual=" + actual);
    }

    // ------------------------------------------------------------------ 1) CARI_CARI

    @Test
    void cariCariMahsupVeIptal() {
        CariHesap a = cari("Cari A", "1000");
        CariHesap b = cari("Cari B", "-300");

        VirmanDTO v = service.olustur(istek("CARI", a.getId(), "CARI", b.getId(), "400.00"), S, 1L);
        assertNotNull(v.getId());
        assertEquals("CARI_CARI", v.getTur());
        assertTrue(v.getVirmanNo().matches("VRM-" + LocalDate.now().getYear() + "-\\d{6}"),
                "virmanNo=" + v.getVirmanNo());
        assertEquals("TAMAMLANDI", v.getDurum());
        assertEquals("Cari A", v.getKaynakAd());
        assertEquals("Cari B", v.getHedefAd());
        assertNotNull(v.getKaynakHareketId());
        assertNotNull(v.getHedefHareketId());

        assertMoney("600", cariBakiye(a.getId()));
        assertMoney("100", cariBakiye(b.getId()));

        List<Hareket> hareketler = hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(2, hareketler.size());
        Hareket kaynakH = hareketler.stream().filter(h -> h.getCariHesap().getId().equals(a.getId())).findFirst().orElseThrow();
        Hareket hedefH = hareketler.stream().filter(h -> h.getCariHesap().getId().equals(b.getId())).findFirst().orElseThrow();
        assertEquals(Hareket.HareketTuru.BORC, kaynakH.getTur());
        assertEquals(Hareket.HareketTuru.ALACAK, hedefH.getTur());
        assertMoney("400", kaynakH.getTutar());
        assertEquals(S, kaynakH.getSirketId());
        assertEquals(S, hedefH.getSirketId());
        assertEquals(v.getKaynakHareketId(), kaynakH.getId());
        assertEquals(v.getHedefHareketId(), hedefH.getId());
        assertTrue(kaynakH.getAciklama().startsWith("Virman " + v.getVirmanNo()));
        assertTrue(kaynakH.getAciklama().contains("Cari A \u2192 Cari B"));
        assertTrue(kaynakH.getAciklama().endsWith(" - test virman"));
        assertNull(kaynakH.getFaturaId());
        assertNull(kaynakH.getTahsilatIslemId());
        assertFalse(Boolean.TRUE.equals(kaynakH.getIptal()));

        VirmanDTO iptal = service.iptal(v.getId(), "hatalı kayıt", 2L, S);
        assertEquals("IPTAL", iptal.getDurum());
        assertEquals(2L, iptal.getIptalEdenId());
        assertEquals("hatalı kayıt", iptal.getIptalNedeni());
        assertNotNull(iptal.getIptalTarihi());

        assertMoney("1000", cariBakiye(a.getId()));
        assertMoney("-300", cariBakiye(b.getId()));
        assertTrue(hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
        Integer iptalSayisi = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cari.hareket WHERE kaynak_tip = 'VIRMAN' AND kaynak_id = ? AND iptal = true",
                Integer.class, v.getId());
        assertEquals(2, iptalSayisi);

        BusinessException tekrar = assertThrows(BusinessException.class,
                () -> service.iptal(v.getId(), "tekrar", 2L, S));
        assertTrue(tekrar.getMessage().contains("zaten iptal"));
    }

    // ------------------------------------------------------------------ 2) CARI_BANKA

    @Test
    void cariBankaVeIptal() {
        CariHesap c = cari("Cari", "0");
        Banka b = banka("Banka", "500");

        VirmanDTO v = service.olustur(istek("CARI", c.getId(), "BANKA", b.getId(), "500.00"), S, 1L);
        assertEquals("CARI_BANKA", v.getTur());
        assertMoney("500", cariBakiye(c.getId()));
        assertMoney("1000", bankaBakiye(b.getId()));

        List<Hareket> hs = hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, hs.size());
        assertEquals(Hareket.HareketTuru.TAHSILAT, hs.get(0).getTur());
        assertEquals("HAVALE", hs.get(0).getOdemeYontemi());
        assertMoney("500", hs.get(0).getTutar());

        List<BankaHareketi> bhs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, bhs.size());
        BankaHareketi bh = bhs.get(0);
        assertMoney("0", bh.getBorc());
        assertMoney("500", bh.getAlacak());
        assertMoney("1000", bh.getBakiye());
        assertEquals("DEFTER", bh.getKaynak());
        assertEquals("TRY", bh.getParaBirimi());
        assertFalse(bh.getEslestirildi());
        assertEquals(b.getId(), bh.getBankaId());
        assertEquals(S, bh.getSirketId());
        assertEquals(v.getKaynakHareketId(), hs.get(0).getId());
        assertEquals(v.getHedefHareketId(), bh.getId());

        service.iptal(v.getId(), "iptal gerekcesi", 2L, S);
        assertMoney("0", cariBakiye(c.getId()));
        assertMoney("500", bankaBakiye(b.getId()));
        assertTrue(bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
        assertTrue(hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
    }

    // ------------------------------------------------------------------ 3) BANKA_CARI

    @Test
    void bankaCariOdemeVeIptal() {
        Banka b = banka("Banka", "1000");
        CariHesap c = cari("Cari", "0");

        VirmanDTO v = service.olustur(istek("BANKA", b.getId(), "CARI", c.getId(), "300.00"), S, 1L);
        assertEquals("BANKA_CARI", v.getTur());
        assertMoney("700", bankaBakiye(b.getId()));
        assertMoney("-300", cariBakiye(c.getId()));

        List<Hareket> hs = hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, hs.size());
        assertEquals(Hareket.HareketTuru.ODEME, hs.get(0).getTur());
        assertEquals("HAVALE", hs.get(0).getOdemeYontemi());
        assertMoney("300", hs.get(0).getTutar());

        List<BankaHareketi> bhs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, bhs.size());
        assertMoney("300", bhs.get(0).getBorc());
        assertMoney("0", bhs.get(0).getAlacak());
        assertMoney("700", bhs.get(0).getBakiye());

        service.iptal(v.getId(), "iade", 2L, S);
        assertMoney("1000", bankaBakiye(b.getId()));
        assertMoney("0", cariBakiye(c.getId()));
    }

    @Test
    void bankaCariYetersizBakiyedeHicbirDegisiklikOlmaz() {
        Banka b = banka("Banka", "100");
        CariHesap c = cari("Cari", "0");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.olustur(istek("BANKA", b.getId(), "CARI", c.getId(), "300.00"), S, 1L));
        assertTrue(ex.getMessage().contains("Kaynak banka bakiyesi yetersiz"), ex.getMessage());

        assertMoney("100", bankaBakiye(b.getId()));
        assertMoney("0", cariBakiye(c.getId()));
        assertTrue(bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", 0L).isEmpty());
        assertTrue(virmanRepository.findBySirketId(S).isEmpty());
        assertTrue(hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", 0L).isEmpty());
    }

    // ------------------------------------------------------------------ 4) Diger turlar

    @Test
    void kasaBankaVeIptal() {
        Kasa k = kasa("Kasa", "1000");
        Banka b = banka("Banka", "200");

        VirmanDTO v = service.olustur(istek("KASA", k.getId(), "BANKA", b.getId(), "400.00"), S, 1L);
        assertEquals("KASA_BANKA", v.getTur());
        assertMoney("600", kasaBakiye(k.getId()));
        assertMoney("600", bankaBakiye(b.getId()));

        List<KasaHareket> khs = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, khs.size());
        assertEquals("GIDER", khs.get(0).getTur());
        assertMoney("400", khs.get(0).getTutar());
        List<BankaHareketi> bhs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, bhs.size());
        assertMoney("0", bhs.get(0).getBorc());
        assertMoney("400", bhs.get(0).getAlacak());
        assertMoney("600", bhs.get(0).getBakiye());
        assertEquals(khs.get(0).getId(), v.getKaynakHareketId());
        assertEquals(bhs.get(0).getId(), v.getHedefHareketId());

        service.iptal(v.getId(), "iptal", 2L, S);
        assertMoney("1000", kasaBakiye(k.getId()));
        assertMoney("200", bankaBakiye(b.getId()));
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
        assertTrue(bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
    }

    @Test
    void bankaKasaVeIptal() {
        Banka b = banka("Banka", "1000");
        Kasa k = kasa("Kasa", "200");

        VirmanDTO v = service.olustur(istek("BANKA", b.getId(), "KASA", k.getId(), "300.00"), S, 1L);
        assertEquals("BANKA_KASA", v.getTur());
        assertMoney("700", bankaBakiye(b.getId()));
        assertMoney("500", kasaBakiye(k.getId()));

        BankaHareketi bh = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertMoney("300", bh.getBorc());
        assertMoney("0", bh.getAlacak());
        KasaHareket kh = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertEquals("GELIR", kh.getTur());
        assertMoney("300", kh.getTutar());
        assertEquals(bh.getId(), v.getKaynakHareketId());
        assertEquals(kh.getId(), v.getHedefHareketId());

        service.iptal(v.getId(), "iptal", 2L, S);
        assertMoney("1000", bankaBakiye(b.getId()));
        assertMoney("200", kasaBakiye(k.getId()));
        assertTrue(bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
    }

    @Test
    void kasaKasaVeIptal() {
        Kasa a = kasa("Kasa A", "1000");
        Kasa b = kasa("Kasa B", "100");

        VirmanDTO v = service.olustur(istek("KASA", a.getId(), "KASA", b.getId(), "250.00"), S, 1L);
        assertEquals("KASA_KASA", v.getTur());
        assertMoney("750", kasaBakiye(a.getId()));
        assertMoney("350", kasaBakiye(b.getId()));

        List<KasaHareket> khs = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(2, khs.size());
        KasaHareket kaynakH = khs.stream().filter(h -> h.getKasa().getId().equals(a.getId())).findFirst().orElseThrow();
        KasaHareket hedefH = khs.stream().filter(h -> h.getKasa().getId().equals(b.getId())).findFirst().orElseThrow();
        assertEquals("GIDER", kaynakH.getTur());
        assertEquals("GELIR", hedefH.getTur());
        assertEquals(kaynakH.getId(), v.getKaynakHareketId());
        assertEquals(hedefH.getId(), v.getHedefHareketId());

        service.iptal(v.getId(), "iptal", 2L, S);
        assertMoney("1000", kasaBakiye(a.getId()));
        assertMoney("100", kasaBakiye(b.getId()));
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).isEmpty());
    }

    @Test
    void cariKasaVeIptal() {
        CariHesap c = cari("Cari", "0");
        Kasa k = kasa("Kasa", "100");

        VirmanDTO v = service.olustur(istek("CARI", c.getId(), "KASA", k.getId(), "200.00"), S, 1L);
        assertEquals("CARI_KASA", v.getTur());
        assertMoney("200", cariBakiye(c.getId()));
        assertMoney("300", kasaBakiye(k.getId()));

        Hareket h = hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertEquals(Hareket.HareketTuru.TAHSILAT, h.getTur());
        assertEquals("NAKIT", h.getOdemeYontemi());
        KasaHareket kh = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertEquals("GELIR", kh.getTur());
        assertMoney("200", kh.getTutar());

        service.iptal(v.getId(), "iptal", 2L, S);
        assertMoney("0", cariBakiye(c.getId()));
        assertMoney("100", kasaBakiye(k.getId()));
    }

    @Test
    void kasaCariVeIptal() {
        Kasa k = kasa("Kasa", "1000");
        CariHesap c = cari("Cari", "0");

        VirmanDTO v = service.olustur(istek("KASA", k.getId(), "CARI", c.getId(), "400.00"), S, 1L);
        assertEquals("KASA_CARI", v.getTur());
        assertMoney("600", kasaBakiye(k.getId()));
        assertMoney("-400", cariBakiye(c.getId()));

        KasaHareket kh = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertEquals("GIDER", kh.getTur());
        Hareket h = hareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId()).get(0);
        assertEquals(Hareket.HareketTuru.ODEME, h.getTur());
        assertEquals("NAKIT", h.getOdemeYontemi());

        service.iptal(v.getId(), "iptal", 2L, S);
        assertMoney("1000", kasaBakiye(k.getId()));
        assertMoney("0", cariBakiye(c.getId()));
    }

    @Test
    void kasaYetersizBakiyedeReddedilir() {
        Kasa k = kasa("Kasa", "100");
        Banka b = banka("Banka", "0");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.olustur(istek("KASA", k.getId(), "BANKA", b.getId(), "200.00"), S, 1L));
        assertTrue(ex.getMessage().contains("Kaynak kasa bakiyesi yetersiz"), ex.getMessage());
        assertMoney("100", kasaBakiye(k.getId()));
        assertMoney("0", bankaBakiye(b.getId()));
        assertTrue(virmanRepository.findBySirketId(S).isEmpty());
    }

    // ------------------------------------------------------------------ 5) BANKA_BANKA

    @Test
    void bankaBankaOnayAkisiVeIptalEngeli() {
        Banka a = banka("Banka A", "1000");
        Banka b = banka("Banka B", "500");

        VirmanDTO v = service.olustur(istek("BANKA", a.getId(), "BANKA", b.getId(), "300.00"), S, 1L);
        assertEquals("BANKA_BANKA", v.getTur());
        assertEquals("ONAY_BEKLIYOR", v.getDurum());
        assertEquals("BANKA_TRANSFERI", v.getReferansTip());
        assertNotNull(v.getReferansId());
        assertNull(v.getKaynakHareketId());
        assertNull(v.getHedefHareketId());
        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("500", bankaBakiye(b.getId()));

        BankaTransferi transfer = bankaTransferiRepository.findById(v.getReferansId()).orElseThrow();
        assertEquals("ONAY_BEKLIYOR", transfer.getDurum());

        finansZekasiService.transferKarar(S, transfer.getId(), true, "uygun", 2L);

        Virman tamam = virmanRepository.findById(v.getId()).orElseThrow();
        assertEquals("TAMAMLANDI", tamam.getDurum());
        assertNotNull(tamam.getKaynakHareketId());
        assertNotNull(tamam.getHedefHareketId());
        BankaTransferi onayli = bankaTransferiRepository.findById(transfer.getId()).orElseThrow();
        assertEquals("ONAYLANDI", onayli.getDurum());
        assertEquals(onayli.getKaynakHareketId(), tamam.getKaynakHareketId());
        assertEquals(onayli.getHedefHareketId(), tamam.getHedefHareketId());
        assertMoney("700", bankaBakiye(a.getId()));
        assertMoney("800", bankaBakiye(b.getId()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.iptal(v.getId(), "iptal denemesi", 2L, S));
        assertTrue(ex.getMessage().contains("Onaylanmış banka transferi bu ekrandan iptal edilemez"), ex.getMessage());
        assertEquals("TAMAMLANDI", virmanRepository.findById(v.getId()).orElseThrow().getDurum());
    }

    @Test
    void bankaBankaReddedilirseIptalEdilebilir() {
        Banka a = banka("Banka A", "1000");
        Banka b = banka("Banka B", "500");

        VirmanDTO v = service.olustur(istek("BANKA", a.getId(), "BANKA", b.getId(), "300.00"), S, 1L);
        finansZekasiService.transferKarar(S, v.getReferansId(), false, "uygun değil", 2L);

        Virman red = virmanRepository.findById(v.getId()).orElseThrow();
        assertEquals("REDDEDILDI", red.getDurum());
        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("500", bankaBakiye(b.getId()));

        VirmanDTO iptal = service.iptal(v.getId(), "reddi kapat", 2L, S);
        assertEquals("IPTAL", iptal.getDurum());
        BankaTransferi transfer = bankaTransferiRepository.findById(v.getReferansId()).orElseThrow();
        assertEquals("IPTAL", transfer.getDurum());
    }

    // ------------------------------------------------------------------ 6) Validasyon

    @Test
    void validasyonHatalari() {
        CariHesap a = cari("Cari A", "1000");
        CariHesap other = cariHesapRepository.save(CariHesap.builder()
                .ad("Başka Şirket").tur("Musteri").bakiye(new BigDecimal("100")).sirketId(OTHER).build());
        Kasa k = kasa("Kasa", "1000");

        BusinessException ayniCari = assertThrows(BusinessException.class,
                () -> service.olustur(istek("CARI", a.getId(), "CARI", a.getId(), "100.00"), S, 1L));
        assertTrue(ayniCari.getMessage().contains("Kaynak ve hedef aynı olamaz"));

        BusinessException ayniKasa = assertThrows(BusinessException.class,
                () -> service.olustur(istek("KASA", k.getId(), "KASA", k.getId(), "100.00"), S, 1L));
        assertTrue(ayniKasa.getMessage().contains("Kaynak ve hedef aynı olamaz"));

        assertThrows(BusinessException.class,
                () -> service.olustur(istek("CARI", a.getId(), "CARI", cari("C", "0").getId(), "0"), S, 1L));
        assertThrows(BusinessException.class,
                () -> service.olustur(istek("CARI", a.getId(), "CARI", cari("D", "0").getId(), "-5"), S, 1L));
        assertThrows(BusinessException.class,
                () -> service.olustur(istek("CARI", a.getId(), "CARI", cari("E", "0").getId(), "10.123"), S, 1L));
        assertThrows(BusinessException.class,
                () -> service.olustur(istek("XYZ", a.getId(), "CARI", cari("F", "0").getId(), "10.00"), S, 1L));
        assertThrows(BusinessException.class,
                () -> service.olustur(istek("CARI", a.getId(), "XYZ", cari("G", "0").getId(), "10.00"), S, 1L));

        assertThrows(ResourceNotFoundException.class,
                () -> service.olustur(istek("CARI", other.getId(), "CARI", a.getId(), "10.00"), S, 1L));
        assertThrows(ResourceNotFoundException.class,
                () -> service.olustur(istek("CARI", a.getId(), "CARI", 999999L, "10.00"), S, 1L));

        assertTrue(virmanRepository.findBySirketId(S).isEmpty());
        assertMoney("1000", cariBakiye(a.getId()));
    }

    // ------------------------------------------------------------------ 7) Liste + ozet

    @Test
    void listelemeFiltrelemeVeOzet() {
        LocalDate bugun = LocalDate.now();
        CariHesap a = cari("Alpha Cari", "1000");
        CariHesap b = cari("Beta Cari", "1000");
        CariHesap c = cari("Gamma Cari", "1000");
        CariHesap d = cari("Delta Cari", "1000");

        VirmanDTO v1 = service.olustur(VirmanOlusturIstek.builder()
                .kaynakTur("CARI").kaynakId(a.getId()).hedefTur("CARI").hedefId(b.getId())
                .tutar(new BigDecimal("100.00")).tarih(bugun).aciklama("alpha mahsup").build(), S, 1L);
        VirmanDTO v2 = service.olustur(VirmanOlusturIstek.builder()
                .kaynakTur("CARI").kaynakId(c.getId()).hedefTur("CARI").hedefId(d.getId())
                .tutar(new BigDecimal("200.00")).tarih(bugun).aciklama("beta mahsup").build(), S, 1L);
        VirmanDTO v3 = service.olustur(VirmanOlusturIstek.builder()
                .kaynakTur("CARI").kaynakId(a.getId()).hedefTur("CARI").hedefId(d.getId())
                .tutar(new BigDecimal("300.00")).tarih(bugun.minusDays(1)).aciklama("gecmis kayit").build(), S, 1L);

        Page<VirmanDTO> tumu = service.listele(S, null, null, null, null, null, PageRequest.of(0, 10));
        assertEquals(3, tumu.getTotalElements());
        assertEquals(v2.getId(), tumu.getContent().get(0).getId());
        assertEquals(v1.getId(), tumu.getContent().get(1).getId());
        assertEquals(v3.getId(), tumu.getContent().get(2).getId());

        Page<VirmanDTO> arama = service.listele(S, "gecmis", null, null, null, null, PageRequest.of(0, 10));
        assertEquals(1, arama.getTotalElements());
        assertEquals(v3.getId(), arama.getContent().get(0).getId());

        Page<VirmanDTO> turFiltre = service.listele(S, null, "cari_cari", "tamamlandi",
                bugun, bugun, PageRequest.of(0, 10));
        assertEquals(2, turFiltre.getTotalElements());

        Page<VirmanDTO> tarihFiltre = service.listele(S, null, null, null,
                bugun.minusDays(1), bugun.minusDays(1), PageRequest.of(0, 10));
        assertEquals(1, tarihFiltre.getTotalElements());
        assertEquals(v3.getId(), tarihFiltre.getContent().get(0).getId());

        Map<String, Object> ozet = service.ozet(S);
        assertEquals(3, ozet.get("toplamAdet"));
        assertMoney("600.00", (BigDecimal) ozet.get("toplamTutar"));
        assertEquals(2, ozet.get("bugunAdet"));
        assertMoney("300.00", (BigDecimal) ozet.get("bugunTutar"));
        assertEquals(0, ozet.get("onayBekleyenAdet"));
        assertEquals(0, ozet.get("iptalAdet"));
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> dagilim = (Map<String, Map<String, Object>>) ozet.get("turDagilimi");
        assertEquals(1, dagilim.size());
        assertEquals(3, dagilim.get("CARI_CARI").get("adet"));
        assertMoney("600.00", (BigDecimal) dagilim.get("CARI_CARI").get("tutar"));

        service.iptal(v2.getId(), "iptal testi", 2L, S);
        Map<String, Object> ozetSonra = service.ozet(S);
        assertEquals(2, ozetSonra.get("toplamAdet"));
        assertMoney("400.00", (BigDecimal) ozetSonra.get("toplamTutar"));
        assertEquals(1, ozetSonra.get("bugunAdet"));
        assertMoney("100.00", (BigDecimal) ozetSonra.get("bugunTutar"));
        assertEquals(1, ozetSonra.get("iptalAdet"));
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> dagilimSonra =
                (Map<String, Map<String, Object>>) ozetSonra.get("turDagilimi");
        assertEquals(2, dagilimSonra.get("CARI_CARI").get("adet"));
        assertMoney("400.00", (BigDecimal) dagilimSonra.get("CARI_CARI").get("tutar"));

        Page<VirmanDTO> iptalListe = service.listele(S, null, null, "IPTAL", null, null, PageRequest.of(0, 10));
        assertEquals(1, iptalListe.getTotalElements());
        assertEquals(v2.getId(), iptalListe.getContent().get(0).getId());
    }
}
