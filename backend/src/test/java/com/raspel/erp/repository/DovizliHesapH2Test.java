package com.raspel.erp.repository;

import com.raspel.erp.dto.finans.BankaDTO;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaManuelHareketIstek;
import com.raspel.erp.dto.finans.HareketDTO;
import com.raspel.erp.dto.finans.KasaDTO;
import com.raspel.erp.dto.finans.KasaHareketDTO;
import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.dto.finans.VirmanDTO;
import com.raspel.erp.dto.finans.VirmanOlusturIstek;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.DovizKuru;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.DovizKuruRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.service.finans.BankaMutabakatService;
import com.raspel.erp.service.finans.BankaService;
import com.raspel.erp.service.finans.FinansZekasiService;
import com.raspel.erp.service.finans.HareketService;
import com.raspel.erp.service.finans.KasaService;
import com.raspel.erp.service.finans.MasrafService;
import com.raspel.erp.service.finans.TahsilatService;
import com.raspel.erp.service.finans.VirmanService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DovizliHesapH2Test {

    private static final Long S = 9950L;

    @Autowired private BankaService bankaService;
    @Autowired private KasaService kasaService;
    @Autowired private VirmanService virmanService;
    @Autowired private TahsilatService tahsilatService;
    @Autowired private HareketService hareketService;
    @Autowired private MasrafService masrafService;
    @Autowired private FinansZekasiService finansZekasiService;
    @Autowired private BankaMutabakatService bankaMutabakatService;

    @Autowired private DovizKuruRepository dovizKuruRepository;
    @Autowired private BankaRepository bankaRepository;
    @Autowired private KasaRepository kasaRepository;
    @Autowired private BankaHareketiRepository bankaHareketiRepository;
    @Autowired private KasaHareketRepository kasaHareketRepository;
    @Autowired private CariHesapRepository cariHesapRepository;

    @BeforeEach
    void requestContext() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("sirketId", S);
        req.setAttribute("kullaniciId", 1L);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        LocalDate bugun = LocalDate.now();
        dovizKuruRepository.save(DovizKuru.builder()
                .dovizKodu("USD").dovizAdi("ABD Doları").tarih(bugun)
                .alisKuru(new BigDecimal("34.40")).satisKuru(new BigDecimal("34.50"))
                .build());
        dovizKuruRepository.save(DovizKuru.builder()
                .dovizKodu("EUR").dovizAdi("Euro").tarih(bugun)
                .alisKuru(new BigDecimal("37.90")).satisKuru(new BigDecimal("38.00"))
                .build());
    }

    @AfterEach
    void clearContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ------------------------------------------------------------------ yardimcilar

    private Banka usdBanka(String bakiye, String ad) {
        return bankaRepository.findById(bankaService.bankaOlustur(BankaDTO.builder()
                .ad(ad).paraBirimi("USD").bakiye(new BigDecimal(bakiye)).build(), S).getId())
                .orElseThrow();
    }

    private Banka tryBanka(String bakiye, String ad) {
        return bankaRepository.findById(bankaService.bankaOlustur(BankaDTO.builder()
                .ad(ad).paraBirimi("TRY").bakiye(new BigDecimal(bakiye)).build(), S).getId())
                .orElseThrow();
    }

    private Kasa usdKasa(String bakiye, String ad) {
        return kasaRepository.findById(kasaService.kasaOlustur(KasaDTO.builder()
                .ad(ad).paraBirimi("USD").bakiye(new BigDecimal(bakiye)).build(), S).getId())
                .orElseThrow();
    }

    private Kasa tryKasa(String bakiye, String ad) {
        return kasaRepository.findById(kasaService.kasaOlustur(KasaDTO.builder()
                .ad(ad).paraBirimi("TRY").bakiye(new BigDecimal(bakiye)).build(), S).getId())
                .orElseThrow();
    }

    private CariHesap cari(String ad) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur("Musteri").bakiye(BigDecimal.ZERO).sirketId(S).build());
    }

    private BigDecimal bankaBakiye(Long id) {
        return bankaRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal bankaDoviz(Long id) {
        return bankaRepository.findById(id).orElseThrow().getDovizBakiye();
    }

    private BigDecimal kasaBakiye(Long id) {
        return kasaRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal kasaDoviz(Long id) {
        return kasaRepository.findById(id).orElseThrow().getDovizBakiye();
    }

    private BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(nz(actual)),
                "expected=" + expected + " actual=" + actual);
    }

    private VirmanOlusturIstek virmanIstek(String kaynakTur, Long kaynakId,
                                           String hedefTur, Long hedefId, String tutar) {
        return VirmanOlusturIstek.builder()
                .kaynakTur(kaynakTur).kaynakId(kaynakId)
                .hedefTur(hedefTur).hedefId(hedefId)
                .tutar(new BigDecimal(tutar))
                .tarih(LocalDate.now())
                .aciklama("dovizli virman")
                .build();
    }

    // ------------------------------------------------------------------ 1) Hesap acilisi

    @Test
    void dovizliBankaAcillisiTlKarsiligiVeAcilisHareketiOlusturur() {
        BankaDTO dto = bankaService.bankaOlustur(BankaDTO.builder()
                .ad("USD Banka").paraBirimi("usd").bakiye(new BigDecimal("100")).build(), S);

        assertMoney("3450.00", dto.getBakiye());
        assertMoney("100.00", dto.getDovizBakiye());
        assertEquals("USD", dto.getParaBirimi());

        List<BankaHareketi> hs = bankaHareketiRepository.findByBankaIdOrderByTarihDesc(dto.getId());
        assertEquals(1, hs.size());
        BankaHareketi h = hs.get(0);
        assertMoney("0", h.getBorc());
        assertMoney("3450.00", h.getAlacak());
        assertMoney("100", h.getDovizTutar());
        assertEquals(0, new BigDecimal("34.5").compareTo(h.getKur()));
        assertEquals("USD", h.getParaBirimi());
        assertEquals("ACILIS", h.getKaynakTip());
    }

    @Test
    void gecersizParaBirimiVeKuruOlmayanDovizReddedilir() {
        assertThrows(BusinessException.class, () -> bankaService.bankaOlustur(BankaDTO.builder()
                .ad("JPY Banka").paraBirimi("JPY").bakiye(BigDecimal.TEN).build(), S));
        assertThrows(BusinessException.class, () -> bankaService.bankaOlustur(BankaDTO.builder()
                .ad("GBP Banka").paraBirimi("GBP").bakiye(BigDecimal.TEN).build(), S));
        assertThrows(BusinessException.class, () -> kasaService.kasaOlustur(KasaDTO.builder()
                .ad("GBP Kasa").paraBirimi("GBP").bakiye(BigDecimal.TEN).build(), S));
    }

    @Test
    void dovizliHesaptaParaBirimiDegistirilemez() {
        Banka b = usdBanka("100", "USD Banka");
        BankaDTO guncelle = BankaDTO.builder().ad("Yeni Ad").paraBirimi("EUR").build();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> bankaService.bankaGuncelle(b.getId(), guncelle));
        assertTrue(ex.getMessage().contains("Para birimi değiştirilemez"));

        Kasa k = usdKasa("10", "USD Kasa");
        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> kasaService.kasaGuncelle(k.getId(), KasaDTO.builder().ad("Yeni Kasa").paraBirimi("EUR").build()));
        assertTrue(ex2.getMessage().contains("Para birimi değiştirilemez"));
    }

    // ------------------------------------------------------------------ 2) Manuel banka hareketi

    @Test
    void dovizliBankaManuelHareketleriKurVeDovizBakiyeGunceller() {
        Banka b = usdBanka("100", "USD Banka");
        assertMoney("3450.00", b.getBakiye());
        assertMoney("100.00", b.getDovizBakiye());

        // Alacak 50 USD, kur verilmedi -> guncel satis kuru 34.50
        BankaHareketiDTO h1 = bankaService.hareketEkle(b.getId(),
                BankaManuelHareketIstek.builder()
                        .tarih(LocalDate.now())
                        .alacak(new BigDecimal("50"))
                        .aciklama("giris")
                        .build(), S, 1L);
        assertMoney("5175.00", bankaBakiye(b.getId()));
        assertMoney("150.00", bankaDoviz(b.getId()));
        assertMoney("1725.00", h1.getAlacak());
        assertMoney("50", h1.getDovizTutar());
        assertEquals(0, new BigDecimal("34.5").compareTo(h1.getKur()));
        assertEquals("USD", h1.getParaBirimi());
        // Liste/DTO zenginleştirmesi de döviz alanlarını taşımalı.
        BankaHareketiDTO listelenen = bankaMutabakatService.listele(b.getId(), S).stream()
                .filter(x -> h1.getId().equals(x.getId())).findFirst().orElseThrow();
        assertMoney("50", listelenen.getDovizTutar());
        assertEquals(0, new BigDecimal("34.5").compareTo(listelenen.getKur()));
        assertEquals("USD", listelenen.getParaBirimi());

        // Borc 20 USD, kur=35 explicit
        BankaHareketiDTO h2 = bankaService.hareketEkle(b.getId(),
                BankaManuelHareketIstek.builder()
                        .tarih(LocalDate.now())
                        .borc(new BigDecimal("20"))
                        .kur(new BigDecimal("35"))
                        .aciklama("cikis")
                        .build(), S, 1L);
        assertMoney("4475.00", bankaBakiye(b.getId()));
        assertMoney("130.00", bankaDoviz(b.getId()));
        assertMoney("700.00", h2.getBorc());
        assertMoney("20", h2.getDovizTutar());
        assertEquals(0, new BigDecimal("35").compareTo(h2.getKur()));

        bankaService.hareketSilManuel(b.getId(), h1.getId(), S, 1L);
        assertMoney("2750.00", bankaBakiye(b.getId()));
        assertMoney("80.00", bankaDoviz(b.getId()));
        bankaService.hareketSilManuel(b.getId(), h2.getId(), S, 1L);
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
        assertTrue(bankaHareketiRepository.findByBankaIdOrderByTarihDesc(b.getId()).stream()
                .allMatch(h -> "ACILIS".equals(h.getKaynakTip())));
    }

    @Test
    void tryBankadaManuelHareketDavranisiDegismez() {
        Banka b = tryBanka("1000", "TRY Banka");
        BankaHareketiDTO h = bankaService.hareketEkle(b.getId(),
                BankaManuelHareketIstek.builder()
                        .tarih(LocalDate.now())
                        .alacak(new BigDecimal("100"))
                        .build(), S, 1L);
        assertMoney("1100.00", bankaBakiye(b.getId()));
        assertMoney("0", bankaDoviz(b.getId()));
        assertEquals("TRY", h.getParaBirimi());
        assertEquals(0, BigDecimal.ONE.compareTo(h.getKur()));
        assertNull(h.getDovizTutar());
    }

    // ------------------------------------------------------------------ 3) Dovizli kasa

    @Test
    void dovizliKasaHareketleriDovizVeTlBakiyeyiGunceller() {
        Kasa k = usdKasa("10", "USD Kasa");
        assertMoney("345.00", k.getBakiye());
        assertMoney("10.00", k.getDovizBakiye());

        KasaHareketDTO gelir = kasaService.hareketEkle(KasaHareketDTO.builder()
                .kasaId(k.getId()).tur("GELIR").tutar(new BigDecimal("5"))
                .hareketTarihi(LocalDate.now()).aciklama("gelir").build());
        assertMoney("517.50", kasaBakiye(k.getId()));
        assertMoney("15.00", kasaDoviz(k.getId()));
        assertMoney("172.50", gelir.getTutar());
        assertMoney("5", gelir.getDovizTutar());
        assertEquals("USD", gelir.getParaBirimi());
        assertEquals(0, new BigDecimal("34.5").compareTo(gelir.getKur()));

        KasaHareketDTO gider = kasaService.hareketEkle(KasaHareketDTO.builder()
                .kasaId(k.getId()).tur("GIDER").tutar(new BigDecimal("3"))
                .hareketTarihi(LocalDate.now()).aciklama("gider").build());
        assertMoney("414.00", kasaBakiye(k.getId()));
        assertMoney("12.00", kasaDoviz(k.getId()));
        assertMoney("103.50", gider.getTutar());
        assertMoney("3", gider.getDovizTutar());

        kasaService.hareketSil(gider.getId());
        assertMoney("517.50", kasaBakiye(k.getId()));
        assertMoney("15.00", kasaDoviz(k.getId()));
        kasaService.hareketSil(gelir.getId());
        assertMoney("345.00", kasaBakiye(k.getId()));
        assertMoney("10.00", kasaDoviz(k.getId()));
    }

    @Test
    void dovizliHesapIcerenKasaAktarimlariReddedilir() {
        Kasa usd = usdKasa("10", "USD Kasa");
        Kasa tl = tryKasa("1000", "TRY Kasa");
        Banka tlBanka = tryBanka("1000", "TRY Banka");

        assertThrows(BusinessException.class,
                () -> kasaService.kasaAktar(usd.getId(), tl.getId(), new BigDecimal("100"), null, S));
        assertThrows(BusinessException.class,
                () -> kasaService.kasaAktar(tl.getId(), usd.getId(), new BigDecimal("100"), null, S));
        assertThrows(BusinessException.class,
                () -> kasaService.kasaBankayaAktar(usd.getId(), tlBanka.getId(), new BigDecimal("100"), null, S));
        assertThrows(BusinessException.class,
                () -> kasaService.bankaKasayaAktar(tlBanka.getId(), usd.getId(), new BigDecimal("100"), null, S));

        assertMoney("345.00", kasaBakiye(usd.getId()));
        assertMoney("10.00", kasaDoviz(usd.getId()));
        assertMoney("1000.00", kasaBakiye(tl.getId()));
        assertMoney("1000.00", bankaBakiye(tlBanka.getId()));
    }

    // ------------------------------------------------------------------ 4) TL akis guard'lari

    @Test
    void tahsilatDovizliBankaHesabiniKullanamaz() {
        CariHesap c = cari("Cari A");
        Banka b = usdBanka("100", "USD Banka");

        assertThrows(BusinessException.class, () -> tahsilatService.tahsilatGir(
                c.getId(), new BigDecimal("500"), "HAVALE", null, null, null,
                LocalDate.now(), S, null, null, null, null, null, b.getId(), 1L));

        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    @Test
    void cariOdemeDovizliBankaVeKasaHesabiniKullanamaz() {
        CariHesap c = cari("Cari A");
        Banka b = usdBanka("100", "USD Banka");
        Kasa k = usdKasa("10", "USD Kasa");

        assertThrows(BusinessException.class, () -> hareketService.hareketOlustur(HareketDTO.builder()
                .cariHesapId(c.getId()).tur("ODEME").tutar(new BigDecimal("100"))
                .hareketTarihi(LocalDate.now()).odemeYontemi("HAVALE")
                .bankaId(b.getId()).build(), S));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));

        assertThrows(BusinessException.class, () -> hareketService.hareketOlustur(HareketDTO.builder()
                .cariHesapId(c.getId()).tur("ODEME").tutar(new BigDecimal("10"))
                .hareketTarihi(LocalDate.now()).odemeYontemi("NAKIT")
                .kasaId(k.getId()).build(), S));
        assertMoney("345.00", kasaBakiye(k.getId()));
        assertMoney("10.00", kasaDoviz(k.getId()));
    }

    @Test
    void masrafOdemeDovizliBankaHesabiniKullanamaz() {
        Banka b = usdBanka("100", "USD Banka");
        assertThrows(BusinessException.class, () -> masrafService.olustur(MasrafDTO.builder()
                .tarih(LocalDate.now())
                .tutar(new BigDecimal("100"))
                .kategori("KIRA")
                .kdvOrani(BigDecimal.ZERO)
                .odemeYontemi("HAVALE")
                .bankaId(b.getId())
                .build(), S));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    @Test
    void bankaTransferiDovizliBankaHesabiniKullanamaz() {
        Banka a = usdBanka("100", "USD Banka A");
        Banka b = usdBanka("100", "USD Banka B");
        assertThrows(BusinessException.class, () -> finansZekasiService.transferOlustur(
                S, a.getId(), b.getId(), new BigDecimal("100"),
                LocalDate.now(), LocalDate.now(), "transfer", 1L));
        assertMoney("3450.00", bankaBakiye(a.getId()));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(a.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    @Test
    void bankaMutabakatYuklemeDovizliBankaHesabiniKullanamaz() {
        Banka b = usdBanka("100", "USD Banka");
        String csv = "tarih;aciklama;borc;alacak;bakiye\n"
                + LocalDate.now() + ";Havale gelen;0;250,00;3700\n";
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ekstre.csv", "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> bankaMutabakatService.yukle(b.getId(), dosya, S));
        assertTrue(ex.getMessage().contains("hesap özeti"));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    // ------------------------------------------------------------------ 5) Virman dovizli

    @Test
    void virmanCariBankaUsdVeIptal() {
        CariHesap c = cari("Cari A");
        Banka b = usdBanka("100", "USD Banka");
        assertMoney("3450.00", b.getBakiye());
        assertMoney("100.00", b.getDovizBakiye());

        VirmanDTO v = virmanService.olustur(virmanIstek("CARI", c.getId(), "BANKA", b.getId(), "345.00"), S, 1L);
        assertEquals("CARI_BANKA", v.getTur());
        assertEquals("USD", v.getParaBirimi());
        assertMoney("10.00", v.getDovizTutar());
        assertEquals(0, new BigDecimal("34.5").compareTo(v.getKur()));

        assertMoney("345.00", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());
        assertMoney("3795.00", bankaBakiye(b.getId()));
        assertMoney("110.00", bankaDoviz(b.getId()));

        List<BankaHareketi> hs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, hs.size());
        BankaHareketi bh = hs.get(0);
        assertMoney("345.00", bh.getAlacak());
        assertMoney("0", bh.getBorc());
        assertMoney("10", bh.getDovizTutar());
        assertEquals(0, new BigDecimal("34.5").compareTo(bh.getKur()));
        assertEquals("USD", bh.getParaBirimi());
        assertMoney("3795.00", bh.getBakiye());

        virmanService.iptal(v.getId(), "hatalı virman", 2L, S);
        assertMoney("0", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    @Test
    void virmanBankaCariUsdYetersizDovizBakiyesiReddedilir() {
        CariHesap c = cari("Cari A");
        Banka b = usdBanka("100", "USD Banka");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> virmanService.olustur(virmanIstek("BANKA", b.getId(), "CARI", c.getId(), "4000.00"), S, 1L));
        assertTrue(ex.getMessage().contains("döviz bakiyesi yetersiz"));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
        assertMoney("0", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());
    }

    @Test
    void virmanBankaCariUsdVeIptal() {
        CariHesap c = cari("Cari A");
        Banka b = usdBanka("100", "USD Banka");

        VirmanDTO v = virmanService.olustur(virmanIstek("BANKA", b.getId(), "CARI", c.getId(), "172.50"), S, 1L);
        assertMoney("3277.50", bankaBakiye(b.getId()));
        assertMoney("95.00", bankaDoviz(b.getId()));
        assertMoney("-172.50", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());
        assertMoney("5.00", v.getDovizTutar());

        List<BankaHareketi> hs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, hs.size());
        assertMoney("172.50", hs.get(0).getBorc());
        assertMoney("5", hs.get(0).getDovizTutar());
        assertEquals("USD", hs.get(0).getParaBirimi());

        virmanService.iptal(v.getId(), "hatalı virman", 2L, S);
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
        assertMoney("0", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());
    }

    @Test
    void virmanKasaBankaAyniDovizUsd() {
        Kasa k = usdKasa("10", "USD Kasa");
        Banka b = usdBanka("100", "USD Banka");

        VirmanDTO v = virmanService.olustur(virmanIstek("KASA", k.getId(), "BANKA", b.getId(), "172.50"), S, 1L);
        assertEquals("KASA_BANKA", v.getTur());
        assertEquals("USD", v.getParaBirimi());
        assertMoney("5.00", v.getDovizTutar());

        assertMoney("172.50", kasaBakiye(k.getId()));
        assertMoney("5.00", kasaDoviz(k.getId()));
        assertMoney("3622.50", bankaBakiye(b.getId()));
        assertMoney("105.00", bankaDoviz(b.getId()));

        List<KasaHareket> khs = kasaHareketRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, khs.size());
        assertMoney("172.50", khs.get(0).getTutar());
        assertMoney("5", khs.get(0).getDovizTutar());
        assertEquals("USD", khs.get(0).getParaBirimi());
        assertEquals("GIDER", khs.get(0).getTur());

        List<BankaHareketi> bhs = bankaHareketiRepository.findByKaynakTipAndKaynakId("VIRMAN", v.getId());
        assertEquals(1, bhs.size());
        assertMoney("172.50", bhs.get(0).getAlacak());
        assertMoney("5", bhs.get(0).getDovizTutar());
        assertEquals("USD", bhs.get(0).getParaBirimi());

        virmanService.iptal(v.getId(), "hatalı virman", 2L, S);
        assertMoney("345.00", kasaBakiye(k.getId()));
        assertMoney("10.00", kasaDoviz(k.getId()));
        assertMoney("3450.00", bankaBakiye(b.getId()));
        assertMoney("100.00", bankaDoviz(b.getId()));
    }

    @Test
    void virmanFarkliParaBirimleriReddedilir() {
        Banka usd = usdBanka("100", "USD Banka");
        Kasa eur = kasaRepository.findById(kasaService.kasaOlustur(KasaDTO.builder()
                .ad("EUR Kasa").paraBirimi("EUR").bakiye(new BigDecimal("10")).build(), S).getId())
                .orElseThrow();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> virmanService.olustur(virmanIstek("BANKA", usd.getId(), "KASA", eur.getId(), "100.00"), S, 1L));
        assertTrue(ex.getMessage().contains("Farklı para birimleri"));
        assertMoney("3450.00", bankaBakiye(usd.getId()));
        assertMoney("100.00", bankaDoviz(usd.getId()));
        assertMoney("380.00", kasaBakiye(eur.getId()));
        assertMoney("10.00", kasaDoviz(eur.getId()));
    }

    @Test
    void virmanBankaBankaDovizliReddedilir() {
        Banka a = usdBanka("100", "USD Banka A");
        Banka b = usdBanka("100", "USD Banka B");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> virmanService.olustur(virmanIstek("BANKA", a.getId(), "BANKA", b.getId(), "100.00"), S, 1L));
        assertTrue(ex.getMessage().contains("Dövizli banka-banka transferi desteklenmiyor"));
        assertMoney("3450.00", bankaBakiye(a.getId()));
        assertMoney("3450.00", bankaBakiye(b.getId()));
    }

    // ------------------------------------------------------------------ 6) Rapor / agregat

    @Test
    void dovizliBankaTlBakiyeOlarakOzetVeToplamaYansir() {
        tryBanka("500", "TRY Banka");
        usdBanka("100", "USD Banka");

        BigDecimal toplam = bankaRepository.sumBakiyeBySirketId(S);
        assertMoney("3950.00", toplam);
        var ozet = bankaService.ozet(S);
        assertMoney("3950.00", ozet.getToplamBakiye());
        assertEquals(2L, ozet.getToplamBanka());
    }
}
