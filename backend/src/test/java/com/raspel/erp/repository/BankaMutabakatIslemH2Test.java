package com.raspel.erp.repository;

import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.dto.finans.BankaHareketiIslemIstek;
import com.raspel.erp.dto.finans.BankaManuelHareketIstek;
import com.raspel.erp.entity.finans.Banka;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.Masraf;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.BankaRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.finans.BankaMutabakatService;
import com.raspel.erp.service.finans.BankaService;
import com.raspel.erp.service.finans.HareketService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BankaMutabakatIslemH2Test {

    private static final Long S = 7701L;
    private static final Long OTHER = 7702L;

    @Autowired private BankaMutabakatService bankaMutabakatService;
    @Autowired private BankaService bankaService;
    @Autowired private HareketService hareketService;
    @Autowired private BankaRepository bankaRepository;
    @Autowired private BankaHareketiRepository bankaHareketiRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private HareketRepository hareketRepository;
    @Autowired private KasaRepository kasaRepository;
    @Autowired private KasaHareketRepository kasaHareketRepository;
    @Autowired private MasrafRepository masrafRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    /** Test içinden ham JDBC/JPA sorgularının güncel veriyi görmesi için flush + clear. */
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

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

    // ------------------------------------------------------------------ yardımcılar

    private Banka banka(String ad, String bakiye) {
        return banka("Banka", ad, new BigDecimal(bakiye), S);
    }

    private Banka banka(String ad, String bakiye, Long sirketId) {
        return banka("Banka", ad, new BigDecimal(bakiye), sirketId);
    }

    private Banka banka(String tur, String ad, BigDecimal bakiye, Long sirketId) {
        return bankaRepository.save(Banka.builder()
                .ad(ad).bakiye(bakiye).sirketId(sirketId).build());
    }

    private CariHesap cari(String ad, String bakiye) {
        return cari(ad, bakiye, S);
    }

    private CariHesap cari(String ad, String bakiye, Long sirketId) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur("Musteri").bakiye(new BigDecimal(bakiye)).sirketId(sirketId).build());
    }

    private Kasa kasa(String ad, String bakiye) {
        return kasaRepository.save(Kasa.builder()
                .ad(ad).bakiye(new BigDecimal(bakiye)).sirketId(S).build());
    }

    private BankaHareketi ekstre(Long bankaId, String borc, String alacak, String aciklama) {
        return ekstre(bankaId, new BigDecimal(borc), new BigDecimal(alacak), aciklama, "EKSTRE", "EKSTRE_IMPORT", false, S);
    }

    private BankaHareketi ekstre(Long bankaId, BigDecimal borc, BigDecimal alacak, String aciklama,
                                 String kaynak, String kaynakTip, boolean eslestirildi, Long sirketId) {
        return bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(bankaId).tarih(LocalDate.now()).aciklama(aciklama)
                .borc(borc).alacak(alacak).eslestirildi(eslestirildi)
                .kaynak(kaynak).kaynakTip(kaynakTip).sirketId(sirketId).build());
    }

    private Fatura fatura(CariHesap c, Fatura.FaturaTur tur, String tutar) {
        BigDecimal t = new BigDecimal(tutar);
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi("FTR-" + System.nanoTime())
                .tarih(LocalDate.now()).vadeTarihi(LocalDate.now().plusDays(30))
                .tur(tur).durum(Fatura.FaturaDurum.KESILDI)
                .araToplam(t).kdv(BigDecimal.ZERO).genelToplam(t)
                .kalanTutar(t).odenenTutar(BigDecimal.ZERO)
                .odemeDurumu("ODENMEDI").sirketId(S).cariHesap(c).build());
    }

    private BigDecimal bankaBakiye(Long id) {
        return bankaRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal cariBakiye(Long id) {
        return cariHesapRepository.findById(id).orElseThrow().getBakiye();
    }

    private BigDecimal kasaBakiye(Long id) {
        return kasaRepository.findById(id).orElseThrow().getBakiye();
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected=" + expected + " actual=" + actual);
    }

    private BankaHareketiIslemIstek islem(String tip) {
        return BankaHareketiIslemIstek.builder().islemTipi(tip).build();
    }

    // ------------------------------------------------------------------ 1) CARI_TAHSILAT

    @Test
    void cariTahsilatIsleVeGeriAl() {
        Banka banka = banka("Ana Banka", "1000");
        CariHesap c = cari("Müşteri", "0");
        Fatura f = fatura(c, Fatura.FaturaTur.SATIS, "400");
        BankaHareketi h = ekstre(banka.getId(), "0", "250", "Havale gelen");

        BankaHareketiDTO dto = bankaMutabakatService.isle(banka.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("CARI_TAHSILAT")
                        .cariId(c.getId())
                        .faturaId(f.getId())
                        .build(), S, 1L);

        assertMoney("1250", bankaBakiye(banka.getId()));
        assertMoney("250", cariBakiye(c.getId()));
        assertTrue(dto.getEslestirildi());
        assertEquals("DEFTER", dto.getKaynak());
        assertEquals("CARI_TAHSILAT", dto.getKaynakTip());
        assertNotNull(dto.getKaynakId());
        assertEquals(c.getId(), dto.getKaynakCariId());
        assertMoney("1250", dto.getBakiye());

        Hareket cariHareket = hareketRepository.findById(dto.getKaynakId()).orElseThrow();
        assertEquals(Hareket.HareketTuru.TAHSILAT, cariHareket.getTur());
        assertMoney("250", cariHareket.getTutar());
        assertEquals(f.getId(), cariHareket.getFaturaId());
        assertEquals("HAVALE", cariHareket.getOdemeYontemi());
        assertEquals(S, cariHareket.getSirketId());

        Fatura fGuncel = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("250", fGuncel.getOdenenTutar());
        assertMoney("150", fGuncel.getKalanTutar());

        BankaHareketi hGuncel = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("DEFTER", hGuncel.getKaynak());
        assertEquals("CARI_TAHSILAT", hGuncel.getKaynakTip());
        assertEquals(dto.getKaynakId(), hGuncel.getKaynakId());
        assertTrue(hGuncel.getEslestirildi());
        assertMoney("1250", hGuncel.getBakiye());

        Long hareketId = dto.getKaynakId();
        BankaHareketiDTO geri = bankaMutabakatService.islemGeriAl(banka.getId(), h.getId(), S, 1L);
        flushAndClear();

        assertMoney("1000", bankaBakiye(banka.getId()));
        assertMoney("0", cariBakiye(c.getId()));
        Fatura fSon = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("0", fSon.getOdenenTutar());
        assertMoney("400", fSon.getKalanTutar());
        assertEquals("ODENMEDI", fSon.getOdemeDurumu());
        Integer iptalSayisi = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cari.hareket WHERE id = ? AND iptal = true", Integer.class, hareketId);
        assertEquals(1, iptalSayisi);
        assertTrue(hareketRepository.findById(hareketId).isEmpty());
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertFalse(hSon.getEslestirildi());
        assertNull(hSon.getBakiye());
        assertEquals("EKSTRE_IMPORT", geri.getKaynakTip());
        assertFalse(geri.getEslestirildi());

        // İkinci geri alma reddedilir (artık ekstre satırı işlenmemiş haldedir).
        assertThrows(BusinessException.class,
                () -> bankaMutabakatService.islemGeriAl(banka.getId(), h.getId(), S, 1L));
    }

    // ------------------------------------------------------------------ 2) CARI_ODEME

    @Test
    void cariOdemeIsleVeCariHareketIptaliEkstreyiGeriYukler() {
        Banka banka = banka("Ana Banka", "1000");
        CariHesap c = cari("Tedarikçi", "0");
        BankaHareketi h = ekstre(banka.getId(), "100", "0", "Havale giden");

        BankaHareketiDTO dto = bankaMutabakatService.isle(banka.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("cari_odeme")
                        .cariId(c.getId())
                        .build(), S, 1L);

        assertMoney("900", bankaBakiye(banka.getId()));
        assertMoney("-100", cariBakiye(c.getId()));
        assertEquals("CARI_ODEME", dto.getKaynakTip());
        assertEquals("DEFTER", dto.getKaynak());
        assertEquals(c.getId(), dto.getKaynakCariId());
        assertNotNull(dto.getKaynakId());

        Hareket cariHareket = hareketRepository.findById(dto.getKaynakId()).orElseThrow();
        assertEquals(Hareket.HareketTuru.ODEME, cariHareket.getTur());
        assertMoney("100", cariHareket.getTutar());
        assertEquals("HAVALE", cariHareket.getOdemeYontemi());
        assertNull(cariHareket.getFaturaId());
        // ÖDEME hareketOlustur'a kasaId/bankaId gönderilmediği için ikinci banka çıkışı oluşmaz.
        assertEquals(1, bankaHareketiRepository.findByBankaIdOrderByTarihDesc(banka.getId()).size());

        // Cari hareket doğrudan iptal edilince banka ve ekstre satırı da düzelir.
        Long cariHareketId = dto.getKaynakId();
        // Güncelleme engellenir: aksi halde banka satırı ekstreye dönerken cari
        // hareket yeni değerleriyle kalır ve defter/banka bağı kopar.
        com.raspel.erp.dto.finans.HareketDTO guncelleme = com.raspel.erp.dto.finans.HareketDTO.builder()
                .cariHesapId(c.getId()).tur("ODEME").tutar(new BigDecimal("100"))
                .hareketTarihi(LocalDate.now()).build();
        assertThrows(BusinessException.class,
                () -> hareketService.hareketGuncelle(cariHareketId, guncelleme));
        hareketService.hareketIptal(cariHareketId);
        flushAndClear();

        assertMoney("1000", bankaBakiye(banka.getId()));
        assertMoney("0", cariBakiye(c.getId()));
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertNull(hSon.getEslesenFaturaId());
        assertFalse(hSon.getEslestirildi());
        assertNull(hSon.getBakiye());
        assertTrue(hareketRepository.findById(cariHareketId).isEmpty());
    }

    // ------------------------------------------------------------------ 3) MASRAF

    @Test
    void masrafIsleVeGeriAl() {
        Banka banka = banka("Ana Banka", "1000");
        BankaHareketi h = ekstre(banka.getId(), "80", "0", "Banka masrafı");

        BankaHareketiDTO dto = bankaMutabakatService.isle(banka.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("MASRAF")
                        .kategori("banka_ucreti")
                        .aciklama("Hesap işletim ücreti")
                        .kdvOrani(new BigDecimal("20"))
                        .build(), S, 1L);

        assertMoney("920", bankaBakiye(banka.getId()));
        assertEquals("MASRAF", dto.getKaynakTip());
        assertEquals("DEFTER", dto.getKaynak());
        assertNotNull(dto.getKaynakId());
        Masraf masraf = masrafRepository.findById(dto.getKaynakId()).orElseThrow();
        assertMoney("80", masraf.getTutar());
        assertEquals("BANKA_UCRETI", masraf.getKategori());
        assertNull(masraf.getBankaId());
        assertNull(masraf.getKasaId());
        assertEquals(S, masraf.getSirketId());

        bankaMutabakatService.islemGeriAl(banka.getId(), h.getId(), S, 1L);

        assertMoney("1000", bankaBakiye(banka.getId()));
        assertTrue(masrafRepository.findById(dto.getKaynakId()).isEmpty());
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertFalse(hSon.getEslestirildi());
        assertNull(hSon.getBakiye());
    }

    // ------------------------------------------------------------------ 4) BANKA_GELIRI

    @Test
    void bankaGeliriIsleVeGeriAl() {
        Banka banka = banka("Ana Banka", "1000");
        BankaHareketi h = ekstre(banka.getId(), "0", "30", "Faiz geliri");

        BankaHareketiDTO dto = bankaMutabakatService.isle(banka.getId(), h.getId(),
                islem("BANKA_GELIRI"), S, 1L);

        assertMoney("1030", bankaBakiye(banka.getId()));
        assertEquals("DEFTER", dto.getKaynak());
        assertEquals("BANKA_GELIRI", dto.getKaynakTip());
        assertNull(dto.getKaynakId());
        assertTrue(dto.getEslestirildi());

        bankaMutabakatService.islemGeriAl(banka.getId(), h.getId(), S, 1L);

        assertMoney("1000", bankaBakiye(banka.getId()));
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertFalse(hSon.getEslestirildi());
        assertNull(hSon.getBakiye());
    }

    // ------------------------------------------------------------------ 5) EKSTRE_VIRMAN

    @Test
    void virmanBankaHedefiIsleVeGeriAl() {
        Banka a = banka("Banka A", "1000");
        Banka b = banka("Banka B", "500");
        BankaHareketi h = ekstre(a.getId(), "200", "0", "Virman çıkış");

        BankaHareketiDTO dto = bankaMutabakatService.isle(a.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("VIRMAN")
                        .hedefTur("banka")
                        .hedefId(b.getId())
                        .build(), S, 1L);

        assertMoney("800", bankaBakiye(a.getId()));
        assertMoney("700", bankaBakiye(b.getId()));
        assertEquals("DEFTER", dto.getKaynak());
        assertEquals("EKSTRE_VIRMAN", dto.getKaynakTip());
        assertTrue(dto.getEslestirildi());

        List<BankaHareketi> counterList =
                bankaHareketiRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId());
        assertEquals(1, counterList.size());
        BankaHareketi counter = counterList.get(0);
        assertEquals(b.getId(), counter.getBankaId());
        assertMoney("0", counter.getBorc());
        assertMoney("200", counter.getAlacak());
        assertMoney("700", counter.getBakiye());
        assertEquals("DEFTER", counter.getKaynak());
        assertEquals("EKSTRE_VIRMAN", counter.getKaynakTip());
        assertEquals(h.getId(), counter.getKaynakId());
        assertFalse(counter.getEslestirildi());
        assertEquals(counter.getId(), dto.getKaynakId());

        bankaMutabakatService.islemGeriAl(a.getId(), h.getId(), S, 1L);

        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("500", bankaBakiye(b.getId()));
        assertTrue(bankaHareketiRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId()).isEmpty());
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertFalse(hSon.getEslestirildi());
    }

    @Test
    void virmanKasaHedefiIsleVeGeriAl() {
        Banka a = banka("Banka A", "1000");
        Kasa k = kasa("Merkez Kasa", "300");
        BankaHareketi h = ekstre(a.getId(), "0", "150", "Virman giriş");

        BankaHareketiDTO dto = bankaMutabakatService.isle(a.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("VIRMAN")
                        .hedefTur("KASA")
                        .hedefId(k.getId())
                        .build(), S, 1L);

        assertMoney("1150", bankaBakiye(a.getId()));
        assertMoney("150", kasaBakiye(k.getId()));
        assertEquals("EKSTRE_VIRMAN", dto.getKaynakTip());

        List<KasaHareket> counterList =
                kasaHareketRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId());
        assertEquals(1, counterList.size());
        KasaHareket counter = counterList.get(0);
        assertEquals("GIDER", counter.getTur());
        assertMoney("150", counter.getTutar());
        assertEquals(k.getId(), counter.getKasa().getId());
        assertEquals(counter.getId(), dto.getKaynakId());

        bankaMutabakatService.islemGeriAl(a.getId(), h.getId(), S, 1L);

        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("300", kasaBakiye(k.getId()));
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId()).isEmpty());
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertNull(hSon.getKaynakId());
        assertFalse(hSon.getEslestirildi());
    }

    @Test
    void virmanKasaHedefineCikisIsleVeGeriAl() {
        Banka a = banka("Banka A", "1000");
        Kasa k = kasa("Merkez Kasa", "300");
        BankaHareketi h = ekstre(a.getId(), "100", "0", "Kasa aktarımı");

        BankaHareketiDTO dto = bankaMutabakatService.isle(a.getId(), h.getId(),
                BankaHareketiIslemIstek.builder()
                        .islemTipi("VIRMAN")
                        .hedefTur("KASA")
                        .hedefId(k.getId())
                        .build(), S, 1L);

        assertMoney("900", bankaBakiye(a.getId()));
        assertMoney("400", kasaBakiye(k.getId()));
        KasaHareket counter = kasaHareketRepository
                .findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId()).get(0);
        assertEquals("GELIR", counter.getTur());
        assertMoney("100", counter.getTutar());
        assertEquals(counter.getId(), dto.getKaynakId());

        bankaMutabakatService.islemGeriAl(a.getId(), h.getId(), S, 1L);

        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("300", kasaBakiye(k.getId()));
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId()).isEmpty());
    }

    @Test
    void virmanHedefKasaYetersizBakiyedeHicbirDegisiklikOlmaz() {
        Banka a = banka("Banka A", "1000");
        Kasa k = kasa("Kasa", "100");
        BankaHareketi h = ekstre(a.getId(), "0", "150", "Virman giriş");

        BusinessException ex = assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(a.getId(), h.getId(),
                        BankaHareketiIslemIstek.builder()
                                .islemTipi("VIRMAN")
                                .hedefTur("KASA")
                                .hedefId(k.getId())
                                .build(), S, 1L));
        assertTrue(ex.getMessage().contains("yetersiz"), ex.getMessage());

        assertMoney("1000", bankaBakiye(a.getId()));
        assertMoney("100", kasaBakiye(k.getId()));
        BankaHareketi hSon = bankaHareketiRepository.findById(h.getId()).orElseThrow();
        assertEquals("EKSTRE", hSon.getKaynak());
        assertEquals("EKSTRE_IMPORT", hSon.getKaynakTip());
        assertFalse(hSon.getEslestirildi());
        assertNull(hSon.getKaynakId());
        assertTrue(kasaHareketRepository.findByKaynakTipAndKaynakId("EKSTRE_VIRMAN", h.getId()).isEmpty());
    }

    // ------------------------------------------------------------------ 6) Validasyon / güvenlik

    @Test
    void isleValidasyonlariVeTenantKontrolleri() {
        Banka banka = banka("Ana Banka", "1000");
        Banka baskaBanka = banka("Başka Banka", "500", OTHER);
        CariHesap c = cari("Müşteri", "0");
        CariHesap baskaCari = cari("Başka Cari", "0", OTHER);

        // Zaten eşleştirilmiş satır işlenemez.
        BankaHareketi eslesmis = ekstre(banka.getId(), new BigDecimal("0"), new BigDecimal("10"), "eslesmis",
                "EKSTRE", "EKSTRE_IMPORT", true, S);
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), eslesmis.getId(), islem("BANKA_GELIRI"), S, 1L));

        // DEFTER kaynaklı satır işlenemez.
        BankaHareketi defter = ekstre(banka.getId(), new BigDecimal("0"), new BigDecimal("10"), "defter",
                "DEFTER", null, false, S);
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), defter.getId(), islem("BANKA_GELIRI"), S, 1L));

        // Hem borç hem alacak dolu satır reddedilir.
        BankaHareketi ikiYonlu = bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(banka.getId()).tarih(LocalDate.now()).aciklama("iki yönlü")
                .borc(new BigDecimal("10")).alacak(new BigDecimal("10"))
                .eslestirildi(false).kaynak("EKSTRE").kaynakTip("EKSTRE_IMPORT").sirketId(S).build());
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), ikiYonlu.getId(), islem("BANKA_GELIRI"), S, 1L));

        // Yanlış yön: CARI_TAHSILAT borç satırında çalışmaz.
        BankaHareketi borclu = ekstre(banka.getId(), "10", "0", "borç");
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), borclu.getId(),
                        BankaHareketiIslemIstek.builder().islemTipi("CARI_TAHSILAT")
                                .cariId(c.getId()).build(), S, 1L));

        // Yanlış yön: CARI_ODEME alacak satırında çalışmaz.
        BankaHareketi alacakli = ekstre(banka.getId(), "0", "10", "alacak");
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), alacakli.getId(),
                        BankaHareketiIslemIstek.builder().islemTipi("CARI_ODEME")
                                .cariId(c.getId()).build(), S, 1L));

        // Başka şirkete ait cari reddedilir.
        BankaHareketi tahsilat = ekstre(banka.getId(), "0", "10", "tahsilat");
        assertThrows(ResourceNotFoundException.class, () ->
                bankaMutabakatService.isle(banka.getId(), tahsilat.getId(),
                        BankaHareketiIslemIstek.builder().islemTipi("CARI_TAHSILAT")
                                .cariId(baskaCari.getId()).build(), S, 1L));

        // Başka şirkete ait banka reddedilir.
        assertThrows(ResourceNotFoundException.class, () ->
                bankaMutabakatService.isle(baskaBanka.getId(), tahsilat.getId(), islem("BANKA_GELIRI"), S, 1L));

        // Bilinmeyen işlem tipi reddedilir.
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), tahsilat.getId(), islem("BILINMEYEN"), S, 1L));

        // Hedef banka aynı olamaz.
        BankaHareketi virman = ekstre(banka.getId(), "0", "10", "virman");
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), virman.getId(),
                        BankaHareketiIslemIstek.builder().islemTipi("VIRMAN")
                                .hedefTur("BANKA").hedefId(banka.getId()).build(), S, 1L));

        // Aynı fatura başka carinin faturasıysa reddedilir.
        CariHesap c2 = cari("İkinci Cari", "0");
        Fatura f2 = fatura(c2, Fatura.FaturaTur.SATIS, "100");
        BankaHareketi tahsilat2 = ekstre(banka.getId(), "0", "10", "tahsilat2");
        assertThrows(BusinessException.class, () ->
                bankaMutabakatService.isle(banka.getId(), tahsilat2.getId(),
                        BankaHareketiIslemIstek.builder().islemTipi("CARI_TAHSILAT")
                                .cariId(c.getId()).faturaId(f2.getId()).build(), S, 1L));

        // Başarısız işlemlerde bakiye/satır değişmedi.
        assertMoney("1000", bankaBakiye(banka.getId()));
        assertMoney("500", bankaBakiye(baskaBanka.getId()));
        assertMoney("0", cariBakiye(c.getId()));
        BankaHareketi tahsilatSon = bankaHareketiRepository.findById(tahsilat.getId()).orElseThrow();
        assertEquals("EKSTRE", tahsilatSon.getKaynak());
        assertFalse(tahsilatSon.getEslestirildi());
    }

    @Test
    void eslestirmeyiKaldirYeniIslenmisSatirdaReddedilir() {
        Banka banka = banka("Ana Banka", "1030");
        BankaHareketi gelir = bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(banka.getId()).tarih(LocalDate.now()).aciklama("gelir")
                .borc(BigDecimal.ZERO).alacak(new BigDecimal("30")).bakiye(new BigDecimal("1030"))
                .eslestirildi(true).kaynak("DEFTER").kaynakTip("BANKA_GELIRI").sirketId(S).build());
        BankaHareketi manuel = bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(banka.getId()).tarih(LocalDate.now()).aciklama("manuel")
                .borc(BigDecimal.ZERO).alacak(new BigDecimal("30"))
                .eslestirildi(false).kaynak("DEFTER").kaynakTip("MANUEL").sirketId(S).build());

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> bankaMutabakatService.eslestirmeyiKaldir(gelir.getId()));
        assertTrue(ex1.getMessage().contains("deftere işlenmiş"), ex1.getMessage());
        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> bankaMutabakatService.eslestirmeyiKaldir(manuel.getId()));
        assertTrue(ex2.getMessage().contains("deftere işlenmiş"), ex2.getMessage());
        assertTrue(bankaHareketiRepository.findById(gelir.getId()).orElseThrow().getEslestirildi());
    }

    // ------------------------------------------------------------------ 7) Manuel banka hareketi

    @Test
    void manuelHareketEkleVeSil() {
        Banka banka = banka("Ana Banka", "1000");

        BankaHareketiDTO alacakDto = bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder()
                        .alacak(new BigDecimal("50"))
                        .aciklama("Manuel tahsilat")
                        .build(), S, 1L);

        assertMoney("1050", bankaBakiye(banka.getId()));
        assertEquals("DEFTER", alacakDto.getKaynak());
        assertEquals("MANUEL", alacakDto.getKaynakTip());
        assertEquals("TRY", alacakDto.getParaBirimi());
        assertFalse(alacakDto.getEslestirildi());
        assertEquals(LocalDate.now(), alacakDto.getTarih());
        assertEquals(LocalDate.now(), alacakDto.getValorTarihi());
        BankaHareketi kayitli = bankaHareketiRepository.findById(alacakDto.getId()).orElseThrow();
        assertEquals("DEFTER", kayitli.getKaynak());
        assertEquals("MANUEL", kayitli.getKaynakTip());
        assertEquals("TRY", kayitli.getParaBirimi());
        assertMoney("1050", kayitli.getBakiye());

        BankaHareketiDTO borcDto = bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder()
                        .borc(new BigDecimal("20"))
                        .build(), S, 1L);

        assertMoney("1030", bankaBakiye(banka.getId()));
        assertEquals("Manuel banka hareketi", borcDto.getAciklama());
        assertEquals("MANUEL", borcDto.getKaynakTip());

        // Borç satırı silinince bakiye eski haline döner: 1030 + 20 = 1050.
        bankaService.hareketSilManuel(banka.getId(), borcDto.getId(), S, 1L);
        assertMoney("1050", bankaBakiye(banka.getId()));
        assertTrue(bankaHareketiRepository.findById(borcDto.getId()).isEmpty());

        // Alacak satırı silinince bakiye 1000'e döner.
        bankaService.hareketSilManuel(banka.getId(), alacakDto.getId(), S, 1L);
        assertMoney("1000", bankaBakiye(banka.getId()));
        assertTrue(bankaHareketiRepository.findById(alacakDto.getId()).isEmpty());
    }

    @Test
    void manuelHareketValidasyonlari() {
        Banka banka = banka("Ana Banka", "1000");

        // İkisi birden dolu.
        assertThrows(BusinessException.class, () -> bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder().borc(new BigDecimal("10")).alacak(new BigDecimal("20")).build(), S, 1L));

        // İkisi de sıfır/boş.
        assertThrows(BusinessException.class, () -> bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder().build(), S, 1L));
        assertThrows(BusinessException.class, () -> bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder().borc(BigDecimal.ZERO).alacak(BigDecimal.ZERO).build(), S, 1L));

        // Negatif tutar.
        assertThrows(BusinessException.class, () -> bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder().borc(new BigDecimal("-5")).build(), S, 1L));

        // İkiden fazla ondalık.
        assertThrows(BusinessException.class, () -> bankaService.hareketEkle(banka.getId(),
                BankaManuelHareketIstek.builder().alacak(new BigDecimal("10.123")).build(), S, 1L));

        assertMoney("1000", bankaBakiye(banka.getId()));
    }

    @Test
    void manuelOlmayanSatirSilinemez() {
        Banka banka = banka("Ana Banka", "900");
        BankaHareketi ekstre = ekstre(banka.getId(), "100", "0", "ekstre");
        BankaHareketi defterGelir = bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(banka.getId()).tarih(LocalDate.now()).aciklama("gelir")
                .borc(BigDecimal.ZERO).alacak(new BigDecimal("50")).bakiye(new BigDecimal("950"))
                .eslestirildi(true).kaynak("DEFTER").kaynakTip("BANKA_GELIRI").sirketId(S).build());

        assertThrows(BusinessException.class,
                () -> bankaService.hareketSilManuel(banka.getId(), ekstre.getId(), S, 1L));
        assertThrows(BusinessException.class,
                () -> bankaService.hareketSilManuel(banka.getId(), defterGelir.getId(), S, 1L));
        assertMoney("900", bankaBakiye(banka.getId()));
        assertTrue(bankaHareketiRepository.findById(ekstre.getId()).isPresent());
        assertTrue(bankaHareketiRepository.findById(defterGelir.getId()).isPresent());
    }

    @Test
    void manuelHareketTenantIhlaliReddedilir() {
        Banka baskaBanka = banka("Başka Banka", "1000", OTHER);
        assertThrows(ResourceNotFoundException.class, () -> bankaService.hareketEkle(baskaBanka.getId(),
                BankaManuelHareketIstek.builder().alacak(new BigDecimal("50")).build(), S, 1L));
        assertMoney("1000", bankaBakiye(baskaBanka.getId()));

        Banka banka = banka("Ana Banka", "1000");
        BankaHareketi baskaSirketHareketi = bankaHareketiRepository.save(BankaHareketi.builder()
                .bankaId(banka.getId()).tarih(LocalDate.now()).aciklama("yabancı manuel")
                .borc(BigDecimal.ZERO).alacak(new BigDecimal("50"))
                .eslestirildi(false).kaynak("DEFTER").kaynakTip("MANUEL").sirketId(OTHER).build());
        assertThrows(ResourceNotFoundException.class, () ->
                bankaService.hareketSilManuel(banka.getId(), baskaSirketHareketi.getId(), S, 1L));
        assertMoney("1000", bankaBakiye(banka.getId()));
        assertTrue(bankaHareketiRepository.findById(baskaSirketHareketi.getId()).isPresent());
    }

    // ------------------------------------------------------------------ 8) CSV BOM

    @Test
    void yukleBomluCsvIkiSatiriDaImportEder() {
        Banka banka = banka("BOM Banka", "0");
        String csv = "\uFEFF15.01.2026;Havale gelen;0;100.00;100.00\n"
                + "16.01.2026;Odeme;50.00;0;50.00";
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ekstre.csv",
                "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        int sonuc = bankaMutabakatService.yukle(banka.getId(), dosya, S);

        assertEquals(2, sonuc);
        List<BankaHareketi> hareketler =
                bankaHareketiRepository.findByBankaIdOrderByTarihDesc(banka.getId());
        assertEquals(2, hareketler.size());
        assertTrue(hareketler.stream().anyMatch(h -> LocalDate.of(2026, 1, 15).equals(h.getTarih())));
        assertTrue(hareketler.stream().anyMatch(h -> LocalDate.of(2026, 1, 16).equals(h.getTarih())));
    }
}
