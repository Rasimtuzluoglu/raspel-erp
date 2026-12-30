package com.raspel.erp.repository;

import com.raspel.erp.dto.finans.AvansDTO;
import com.raspel.erp.dto.finans.AvansMahsupDTO;
import com.raspel.erp.dto.finans.AvansMahsupIstek;
import com.raspel.erp.entity.finans.AvansMahsup;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.AvansMahsupRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.finans.AvansService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
class AvansEntegrasyonH2Test {

    private static final Long S = 9101L;
    private static final Long OTHER = 9102L;

    @Autowired private AvansService avansService;
    @Autowired private AvansMahsupRepository avansMahsupRepository;
    @Autowired private HareketRepository hareketRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private FaturaRepository faturaRepository;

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

    private CariHesap cari(String ad, String bakiye, String tur, Long sirketId) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur(tur).bakiye(new BigDecimal(bakiye)).sirketId(sirketId).build());
    }

    private Hareket avansHareketi(CariHesap cari, Hareket.HareketTuru tur, String tutar, Long sirketId) {
        return hareketRepository.save(Hareket.builder()
                .cariHesap(cari)
                .tur(tur)
                .tutar(new BigDecimal(tutar))
                .hareketTarihi(LocalDate.now())
                .aciklama("Avans hareketi")
                .odemeYontemi("NAKIT")
                .faturaId(null)
                .kaynakTip(null)
                .kaynakId(null)
                .acilis(false)
                .iptal(false)
                .sirketId(sirketId)
                .build());
    }

    private Fatura fatura(CariHesap cari, Fatura.FaturaTur tur, String tutar, String faturaNo) {
        BigDecimal t = new BigDecimal(tutar);
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi(faturaNo)
                .tarih(LocalDate.now())
                .vadeTarihi(LocalDate.now().plusDays(30))
                .tur(tur)
                .durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(cari)
                .araToplam(t)
                .kdv(BigDecimal.ZERO)
                .genelToplam(t)
                .kalanTutar(t)
                .odenenTutar(BigDecimal.ZERO)
                .odemeDurumu("ODENMEDI")
                .sirketId(cari.getSirketId())
                .build());
    }

    private AvansMahsupIstek istek(Long avansId, Long faturaId, String tutar) {
        AvansMahsupIstek istek = AvansMahsupIstek.builder()
                .avansHareketId(avansId)
                .faturaId(faturaId)
                .tarih(LocalDate.now())
                .aciklama("test mahsup")
                .build();
        if (tutar != null) istek.setTutar(new BigDecimal(tutar));
        return istek;
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected=" + expected + " actual=" + actual);
    }

    @SuppressWarnings("unchecked")
    private List<AvansDTO> avansListesi(Map<String, Object> ozet) {
        return (List<AvansDTO>) ozet.get("avanslar");
    }

    // ------------------------------------------------------------------ 1) Mutlu yol + bakiye değişmez

    @Test
    void tahsilatAvansiSatisFaturasinaMahsupEdilirVeCariBakiyeDegismez() {
        CariHesap c = cari("Müşteri Alfa", "1000", "Musteri", S);
        Hareket avans = avansHareketi(c, Hareket.HareketTuru.TAHSILAT, "1000", S);
        Fatura f = fatura(c, Fatura.FaturaTur.SATIS, "600", "SAT-001");

        AvansMahsupDTO dto = avansService.mahsupEt(istek(avans.getId(), f.getId(), "400.00"), S, 7L);

        assertNotNull(dto.getId());
        assertEquals(avans.getId(), dto.getAvansHareketId());
        assertEquals(f.getId(), dto.getFaturaId());
        assertEquals("SAT-001", dto.getFaturaNo());
        assertEquals("SATIS", dto.getFaturaTuru());
        assertEquals(c.getId(), dto.getCariId());
        assertEquals("Müşteri Alfa", dto.getCariAd());
        assertMoney("400.00", dto.getTutar());
        assertEquals(LocalDate.now(), dto.getTarih());
        assertEquals("test mahsup", dto.getAciklama());
        assertEquals(7L, dto.getOlusturanId());
        assertNotNull(dto.getOlusturmaTarihi());

        AvansMahsup kayit = avansMahsupRepository.findById(dto.getId()).orElseThrow();
        assertEquals(S, kayit.getSirketId());
        assertEquals(avans.getId(), kayit.getAvansHareketId());
        assertEquals(f.getId(), kayit.getFaturaId());
        assertEquals(c.getId(), kayit.getCariHesapId());
        assertEquals("Müşteri Alfa", kayit.getCariAd());
        assertEquals("SAT-001", kayit.getFaturaNo());
        assertEquals("SATIS", kayit.getFaturaTuru());
        assertMoney("400.00", kayit.getTutar());
        assertEquals(LocalDate.now(), kayit.getTarih());
        assertEquals(7L, kayit.getOlusturanId());

        Fatura fSon = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("400", fSon.getOdenenTutar());
        assertMoney("200", fSon.getKalanTutar());
        assertEquals("KISMI_ODENDI", fSon.getOdemeDurumu());

        // Cari bakiye değişmez: avans zaten defterde kayıtlıdır.
        assertMoney("1000", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());

        Map<String, Object> ozet = avansService.avansOzeti(S, null, null);
        List<AvansDTO> avanslar = avansListesi(ozet);
        assertEquals(1, avanslar.size());
        assertEquals(avans.getId(), avanslar.get(0).getHareketId());
        assertMoney("1000", avanslar.get(0).getTutar());
        assertMoney("400", avanslar.get(0).getKullanilan());
        assertMoney("600", avanslar.get(0).getKalan());
        assertEquals(1, ozet.get("toplamAdet"));
        assertMoney("600", (BigDecimal) ozet.get("toplamKalan"));
        assertMoney("600", (BigDecimal) ozet.get("musteriAvansi"));
        assertMoney("0", (BigDecimal) ozet.get("tedarikciAvansi"));

        List<AvansMahsupDTO> mahsuplar = avansService.mahsuplar(S, c.getId());
        assertEquals(1, mahsuplar.size());
        assertEquals(dto.getId(), mahsuplar.get(0).getId());
        assertEquals(1, avansService.mahsuplar(S, null).size());
        assertTrue(avansService.mahsuplar(OTHER, null).isEmpty());
    }

    // ------------------------------------------------------------------ 2) İkinci mahsup + limitler + otomatik tutar

    @Test
    void ikinciMahsupLimitleriOtoTutarVeKapanis() {
        CariHesap c = cari("Müşteri Limit", "1000", "Musteri", S);
        Hareket avans = avansHareketi(c, Hareket.HareketTuru.TAHSILAT, "1000", S);
        Fatura f = fatura(c, Fatura.FaturaTur.SATIS, "600", "SAT-101");

        avansService.mahsupEt(istek(avans.getId(), f.getId(), "400"), S, 1L);
        AvansMahsupDTO ikinci = avansService.mahsupEt(istek(avans.getId(), f.getId(), "150"), S, 1L);
        assertMoney("150", ikinci.getTutar());

        Fatura fSon = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("550", fSon.getOdenenTutar());
        assertMoney("50", fSon.getKalanTutar());
        assertEquals("KISMI_ODENDI", fSon.getOdemeDurumu());

        // Faturanın açık tutarını aşan tutar reddedilir.
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), f.getId(), "100"), S, 1L));

        // Kullanılabilir avansı (1000 - 550 = 450) aşan tutar reddedilir.
        Fatura f2 = fatura(c, Fatura.FaturaTur.SATIS, "1000", "SAT-102");
        BusinessException avansAsim = assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), f2.getId(), "500"), S, 1L));
        assertTrue(avansAsim.getMessage().contains("avans"), avansAsim.getMessage());
        Fatura f2Son = faturaRepository.findById(f2.getId()).orElseThrow();
        assertMoney("0", f2Son.getOdenenTutar());

        // 2 ondalıktan fazla tutar reddedilir.
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), f.getId(), "10.123"), S, 1L));

        // tutar null -> min(kullanılabilir 450, fatura açık 50) = 50
        AvansMahsupDTO otomatik = avansService.mahsupEt(istek(avans.getId(), f.getId(), null), S, 1L);
        assertMoney("50", otomatik.getTutar());

        Fatura kapanan = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("600", kapanan.getOdenenTutar());
        assertMoney("0", kapanan.getKalanTutar());
        assertEquals("ODENDI", kapanan.getOdemeDurumu());

        Map<String, Object> ozet = avansService.avansOzeti(S, c.getId(), null);
        List<AvansDTO> avanslar = avansListesi(ozet);
        assertEquals(1, avanslar.size());
        assertMoney("600", avanslar.get(0).getKullanilan());
        assertMoney("400", avanslar.get(0).getKalan());
        assertEquals(3, avansService.mahsuplar(S, c.getId()).size());
    }

    // ------------------------------------------------------------------ 3) Validasyonlar

    @Test
    void validasyonHatalariVeTenantIzolasyonu() {
        CariHesap c = cari("Müşteri Validasyon", "1000", "Musteri", S);
        CariHesap c2 = cari("Başka Cari", "0", "Musteri", S);
        Hareket avans = avansHareketi(c, Hareket.HareketTuru.TAHSILAT, "1000", S);
        Fatura f = fatura(c, Fatura.FaturaTur.SATIS, "600", "SAT-V1");

        // Başka cariye ait fatura reddedilir.
        Fatura fBaskaCari = fatura(c2, Fatura.FaturaTur.SATIS, "100", "SAT-V2");
        BusinessException eBaska = assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fBaskaCari.getId(), "50"), S, 1L));
        assertTrue(eBaska.getMessage().contains("cari hesaba ait"), eBaska.getMessage());

        // Yanlış yön: TAHSILAT avansı + ALIS faturası reddedilir.
        Fatura fAlis = fatura(c, Fatura.FaturaTur.ALIS, "100", "ALIS-V1");
        BusinessException eYon = assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fAlis.getId(), "50"), S, 1L));
        assertTrue(eYon.getMessage().contains("uyuşmuyor"), eYon.getMessage());

        // ODENDI fatura reddedilir (kalan sıfır olmasa bile).
        Fatura fOdendi = fatura(c, Fatura.FaturaTur.SATIS, "100", "SAT-V3");
        fOdendi.setOdemeDurumu("ODENDI");
        faturaRepository.save(fOdendi);
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fOdendi.getId(), "50"), S, 1L));

        // IPTAL fatura reddedilir.
        Fatura fIptal = fatura(c, Fatura.FaturaTur.SATIS, "100", "SAT-V4");
        fIptal.setDurum(Fatura.FaturaDurum.IPTAL);
        faturaRepository.save(fIptal);
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fIptal.getId(), "50"), S, 1L));

        // Kesilmemiş (TASLAK) fatura reddedilir.
        Fatura fTaslak = fatura(c, Fatura.FaturaTur.SATIS, "100", "SAT-V5");
        fTaslak.setDurum(Fatura.FaturaDurum.TASLAK);
        faturaRepository.save(fTaslak);
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fTaslak.getId(), "50"), S, 1L));

        // faturaId dolu hareket avans olarak mahsup edilemez.
        Hareket hFaturali = hareketRepository.save(Hareket.builder()
                .cariHesap(c).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("100"))
                .hareketTarihi(LocalDate.now()).faturaId(f.getId())
                .sirketId(S).iptal(false).acilis(false).build());
        BusinessException eFaturali = assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(hFaturali.getId(), f.getId(), "10"), S, 1L));
        assertTrue(eFaturali.getMessage().contains("Yalnızca faturasız"), eFaturali.getMessage());

        // kaynakTip dolu hareket avans olarak mahsup edilemez.
        Hareket hKaynak = hareketRepository.save(Hareket.builder()
                .cariHesap(c).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("100"))
                .hareketTarihi(LocalDate.now()).kaynakTip("FATURA").kaynakId(1L)
                .sirketId(S).iptal(false).acilis(false).build());
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(hKaynak.getId(), f.getId(), "10"), S, 1L));

        // acilis=true hareket avans olarak mahsup edilemez.
        Hareket hAcilis = hareketRepository.save(Hareket.builder()
                .cariHesap(c).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("100"))
                .hareketTarihi(LocalDate.now()).acilis(true)
                .sirketId(S).iptal(false).build());
        assertThrows(BusinessException.class,
                () -> avansService.mahsupEt(istek(hAcilis.getId(), f.getId(), "10"), S, 1L));

        // Farklı şirket (tenant) avansı reddedilir.
        CariHesap cOther = cari("Yabancı Cari", "100", "Musteri", OTHER);
        Hareket avansOther = avansHareketi(cOther, Hareket.HareketTuru.TAHSILAT, "100", OTHER);
        Fatura fOther = fatura(cOther, Fatura.FaturaTur.SATIS, "100", "SAT-O1");
        assertThrows(ResourceNotFoundException.class,
                () -> avansService.mahsupEt(istek(avansOther.getId(), fOther.getId(), "50"), S, 1L));

        // Farklı şirkete ait fatura reddedilir.
        Fatura fYabanciFatura = Fatura.builder()
                .faturaNumarasi("SAT-O2").tarih(LocalDate.now()).vadeTarihi(LocalDate.now().plusDays(30))
                .tur(Fatura.FaturaTur.SATIS).durum(Fatura.FaturaDurum.KESILDI).cariHesap(c)
                .araToplam(new BigDecimal("100")).kdv(BigDecimal.ZERO).genelToplam(new BigDecimal("100"))
                .kalanTutar(new BigDecimal("100")).odenenTutar(BigDecimal.ZERO).odemeDurumu("ODENMEDI")
                .sirketId(OTHER).build();
        faturaRepository.save(fYabanciFatura);
        assertThrows(ResourceNotFoundException.class,
                () -> avansService.mahsupEt(istek(avans.getId(), fYabanciFatura.getId(), "50"), S, 1L));

        // Başarısız denemeler iz bırakmadı.
        Fatura fSon = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("0", fSon.getOdenenTutar());
        assertMoney("600", fSon.getKalanTutar());
        assertTrue(avansService.mahsuplar(S, null).isEmpty());
    }

    // ------------------------------------------------------------------ 4) ODEME avansı + ALIS faturası

    @Test
    void odemeAvansiAlisFaturasinaMahsupEdilir() {
        CariHesap tedarikci = cari("Tedarikçi Beta", "-1000", "Tedarikci", S);
        Hareket avans = avansHareketi(tedarikci, Hareket.HareketTuru.ODEME, "500", S);
        Fatura fAlis = fatura(tedarikci, Fatura.FaturaTur.ALIS, "300", "ALIS-001");

        AvansMahsupDTO dto = avansService.mahsupEt(istek(avans.getId(), fAlis.getId(), "200"), S, 3L);
        assertEquals("ALIS", dto.getFaturaTuru());
        assertEquals("Tedarikçi Beta", dto.getCariAd());
        assertMoney("200", dto.getTutar());

        Fatura fSon = faturaRepository.findById(fAlis.getId()).orElseThrow();
        assertMoney("200", fSon.getOdenenTutar());
        assertMoney("100", fSon.getKalanTutar());
        assertEquals("KISMI_ODENDI", fSon.getOdemeDurumu());
        assertMoney("-1000", cariHesapRepository.findById(tedarikci.getId()).orElseThrow().getBakiye());

        Map<String, Object> ozet = avansService.avansOzeti(S, tedarikci.getId(), null);
        List<AvansDTO> avanslar = avansListesi(ozet);
        assertEquals(1, avanslar.size());
        assertEquals("ODEME", avanslar.get(0).getTur());
        assertMoney("500", avanslar.get(0).getTutar());
        assertMoney("200", avanslar.get(0).getKullanilan());
        assertMoney("300", avanslar.get(0).getKalan());
        assertMoney("0", (BigDecimal) ozet.get("musteriAvansi"));
        assertMoney("300", (BigDecimal) ozet.get("tedarikciAvansi"));
        assertMoney("300", (BigDecimal) ozet.get("toplamKalan"));
    }

    // ------------------------------------------------------------------ 5) Mahsup iptali

    @Test
    void mahsupIptaliFaturayiGeriAlirVeAvansKalaniniArtirir() {
        CariHesap c = cari("Müşteri Iptal", "1000", "Musteri", S);
        Hareket avans = avansHareketi(c, Hareket.HareketTuru.TAHSILAT, "1000", S);
        Fatura f = fatura(c, Fatura.FaturaTur.SATIS, "600", "SAT-201");

        AvansMahsupDTO dto = avansService.mahsupEt(istek(avans.getId(), f.getId(), "400"), S, 1L);
        Long mahsupId = dto.getId();

        avansService.mahsupIptal(mahsupId, S, 2L);

        Fatura fSon = faturaRepository.findById(f.getId()).orElseThrow();
        assertMoney("0", fSon.getOdenenTutar());
        assertMoney("600", fSon.getKalanTutar());
        assertEquals("ODENMEDI", fSon.getOdemeDurumu());
        assertTrue(avansMahsupRepository.findById(mahsupId).isEmpty());

        Map<String, Object> ozet = avansService.avansOzeti(S, c.getId(), null);
        List<AvansDTO> avanslar = avansListesi(ozet);
        assertEquals(1, avanslar.size());
        assertMoney("0", avanslar.get(0).getKullanilan());
        assertMoney("1000", avanslar.get(0).getKalan());
        assertMoney("1000", cariHesapRepository.findById(c.getId()).orElseThrow().getBakiye());

        // İkinci iptal 404.
        assertThrows(ResourceNotFoundException.class,
                () -> avansService.mahsupIptal(mahsupId, S, 2L));

        // İptal edilmiş faturaya ait mahsup iptali reddedilir.
        AvansMahsupDTO dto2 = avansService.mahsupEt(istek(avans.getId(), f.getId(), "100"), S, 2L);
        Fatura fIptal = faturaRepository.findById(f.getId()).orElseThrow();
        fIptal.setDurum(Fatura.FaturaDurum.IPTAL);
        faturaRepository.save(fIptal);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> avansService.mahsupIptal(dto2.getId(), S, 2L));
        assertTrue(ex.getMessage().contains("İptal edilmiş faturaya"), ex.getMessage());
        assertTrue(avansMahsupRepository.findById(dto2.getId()).isPresent());
    }

    // ------------------------------------------------------------------ 6) Avans listesi filtreleri ve özet

    @Test
    @SuppressWarnings("unchecked")
    void avansListesiFiltreleriHaricTutulanlarVeOzetToplamlari() {
        CariHesap a = cari("Müşteri Alfa", "1000", "Musteri", S);
        CariHesap b = cari("Tedarikçi Beta", "-800", "Tedarikci", S);
        Hareket hA = avansHareketi(a, Hareket.HareketTuru.TAHSILAT, "1000", S);
        Hareket hB = avansHareketi(b, Hareket.HareketTuru.ODEME, "800", S);

        // Tamamen kullanılan avans listede görünmemeli.
        Hareket hKucuk = avansHareketi(a, Hareket.HareketTuru.TAHSILAT, "100", S);
        Fatura fKucuk = fatura(a, Fatura.FaturaTur.SATIS, "100", "SAT-K1");
        avansService.mahsupEt(istek(hKucuk.getId(), fKucuk.getId(), "100"), S, 1L);

        // Hariç tutulacak hareketler:
        hareketRepository.save(Hareket.builder()
                .cariHesap(a).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("500"))
                .hareketTarihi(LocalDate.now()).faturaId(fKucuk.getId())
                .sirketId(S).iptal(false).acilis(false).build());
        hareketRepository.save(Hareket.builder()
                .cariHesap(a).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("500"))
                .hareketTarihi(LocalDate.now()).kaynakTip("FATURA").kaynakId(fKucuk.getId())
                .sirketId(S).iptal(false).acilis(false).build());
        hareketRepository.save(Hareket.builder()
                .cariHesap(a).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("500"))
                .hareketTarihi(LocalDate.now()).acilis(true)
                .sirketId(S).iptal(false).build());
        hareketRepository.save(Hareket.builder()
                .cariHesap(a).tur(Hareket.HareketTuru.TAHSILAT).tutar(new BigDecimal("500"))
                .hareketTarihi(LocalDate.now()).iptal(true)
                .sirketId(S).acilis(false).build());
        hareketRepository.save(Hareket.builder()
                .cariHesap(a).tur(Hareket.HareketTuru.BORC).tutar(new BigDecimal("500"))
                .hareketTarihi(LocalDate.now())
                .sirketId(S).iptal(false).acilis(false).build());

        Map<String, Object> tum = avansService.avansOzeti(S, null, null);
        List<AvansDTO> avanslar = avansListesi(tum);
        assertEquals(2, avanslar.size());
        assertTrue(avanslar.stream().anyMatch(x -> x.getHareketId().equals(hA.getId())));
        assertTrue(avanslar.stream().anyMatch(x -> x.getHareketId().equals(hB.getId())));
        assertTrue(avanslar.stream().noneMatch(x -> x.getHareketId().equals(hKucuk.getId())));
        assertEquals(2, tum.get("toplamAdet"));
        assertMoney("1800", (BigDecimal) tum.get("toplamKalan"));
        assertMoney("1000", (BigDecimal) tum.get("musteriAvansi"));
        assertMoney("800", (BigDecimal) tum.get("tedarikciAvansi"));

        // cariId filtresi
        List<AvansDTO> cariFiltre = avansListesi(avansService.avansOzeti(S, a.getId(), null));
        assertEquals(1, cariFiltre.size());
        assertEquals(hA.getId(), cariFiltre.get(0).getHareketId());
        assertEquals(a.getId(), cariFiltre.get(0).getCariId());
        assertEquals("TAHSILAT", cariFiltre.get(0).getTur());

        // q filtresi (büyük/küçük harf duyarsız)
        List<AvansDTO> qFiltre = avansListesi(avansService.avansOzeti(S, null, "BETA"));
        assertEquals(1, qFiltre.size());
        assertEquals(hB.getId(), qFiltre.get(0).getHareketId());
        assertEquals("Tedarikçi Beta", qFiltre.get(0).getCariAd());
        assertMoney("800", qFiltre.get(0).getKalan());

        List<AvansDTO> qFiltre2 = avansListesi(avansService.avansOzeti(S, null, "alfa"));
        assertEquals(1, qFiltre2.size());
        assertEquals(hA.getId(), qFiltre2.get(0).getHareketId());

        // sirketId null -> boş özet
        Map<String, Object> bos = avansService.avansOzeti(null, null, null);
        assertTrue(avansListesi(bos).isEmpty());
        assertEquals(0, bos.get("toplamAdet"));
        assertMoney("0", (BigDecimal) bos.get("toplamKalan"));
        assertMoney("0", (BigDecimal) bos.get("musteriAvansi"));
        assertMoney("0", (BigDecimal) bos.get("tedarikciAvansi"));

        // mahsuplar cari filtresi
        assertEquals(1, avansService.mahsuplar(S, null).size());
        assertEquals(1, avansService.mahsuplar(S, a.getId()).size());
        assertTrue(avansService.mahsuplar(S, b.getId()).isEmpty());
    }
}
