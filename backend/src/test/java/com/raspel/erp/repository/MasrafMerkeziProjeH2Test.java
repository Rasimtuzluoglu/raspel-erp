package com.raspel.erp.repository;

import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.entity.finans.Masraf;
import com.raspel.erp.entity.sistem.Proje;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.sistem.ProjeRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.finans.MasrafService;
import com.raspel.erp.service.finans.ProjeKarlilikService;
import com.raspel.erp.service.ticaret.FaturaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
class MasrafMerkeziProjeH2Test {

    private static final Long S = 9301L;
    private static final Long OTHER = 9302L;

    @Autowired private MasrafService masrafService;
    @Autowired private ProjeKarlilikService projeKarlilikService;
    @Autowired private FaturaService faturaService;
    @Autowired private MasrafRepository masrafRepository;
    @Autowired private ProjeRepository projeRepository;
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

    private Proje proje(String ad, Long sirketId) {
        return projeRepository.save(Proje.builder()
                .ad(ad).baslangic(LocalDate.now()).durum("DEVAM_EDIYOR").sirketId(sirketId).build());
    }

    private MasrafDTO masrafDto(String merkez, Long projeId, String tutar) {
        return masrafDto(merkez, projeId, tutar, LocalDate.now(), null);
    }

    private MasrafDTO masrafDto(String merkez, Long projeId, String tutar, LocalDate tarih, String kdvOrani) {
        return MasrafDTO.builder()
                .tarih(tarih)
                .tutar(new BigDecimal(tutar))
                .kategori("KIRA")
                .kdvOrani(kdvOrani != null ? new BigDecimal(kdvOrani) : BigDecimal.ZERO)
                .masrafMerkezi(merkez)
                .projeId(projeId)
                .build();
    }

    private Masraf masrafKaydet(String merkez, Long projeId, String tutar, String matrah, String kdv,
                                LocalDate tarih, Long sirketId) {
        return masrafRepository.save(Masraf.builder()
                .tarih(tarih)
                .tutar(new BigDecimal(tutar))
                .matrah(new BigDecimal(matrah))
                .kdvTutar(new BigDecimal(kdv))
                .kategori("KIRA")
                .masrafMerkezi(merkez)
                .projeId(projeId)
                .sirketId(sirketId)
                .build());
    }

    private Fatura faturaKaydet(Long projeId, Fatura.FaturaTur tur, Fatura.FaturaDurum durum,
                                String tutar, LocalDate tarih, Long sirketId) {
        BigDecimal t = new BigDecimal(tutar);
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi("FTR-" + System.nanoTime())
                .tarih(tarih)
                .tur(tur)
                .durum(durum)
                .araToplam(t)
                .kdv(BigDecimal.ZERO)
                .genelToplam(t)
                .projeId(projeId)
                .masrafMerkezi("Merkez")
                .sirketId(sirketId)
                .build());
    }

    private void assertMoney(String expected, Object actual) {
        assertNotNull(actual, "tutar null olmamalı");
        BigDecimal a = (BigDecimal) actual;
        assertEquals(0, new BigDecimal(expected).compareTo(a),
                "expected=" + expected + " actual=" + a);
        assertEquals(2, a.scale(), "tutar scale 2 olmalı: " + a);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> satirlar(Map<String, Object> rapor, String key) {
        return (List<Map<String, Object>>) rapor.get(key);
    }

    private Map<String, Object> satirBul(List<Map<String, Object>> satirlar, String key, String deger) {
        return satirlar.stream()
                .filter(s -> deger.equals(s.get(key)))
                .findFirst()
                .orElseThrow(() -> new AssertionError(key + "=" + deger + " bulunamadı"));
    }

    // ------------------------------------------------------------------ 1) Masraf proje/merkez alanları

    @Test
    void masrafOlusturVeGuncelleProjeMasrafMerkeziAlanlari() {
        Proje a = proje("Proje A", S);
        Proje b = proje("Proje B", S);

        MasrafDTO d1 = masrafService.olustur(masrafDto("  Merkez  ", a.getId(), "150"), S);
        assertEquals("Merkez", d1.getMasrafMerkezi());
        assertEquals(a.getId(), d1.getProjeId());
        masrafRepository.flush();
        Masraf e1 = masrafRepository.findById(d1.getId()).orElseThrow();
        assertEquals("Merkez", e1.getMasrafMerkezi());
        assertEquals(a.getId(), e1.getProjeId());

        MasrafDTO d2 = masrafService.olustur(masrafDto(null, b.getId(), "50"), S);
        assertNull(d2.getMasrafMerkezi());
        assertEquals(b.getId(), d2.getProjeId());

        // Güncelleme: merkez/proje değiştirilebilir.
        MasrafDTO guncel = masrafService.guncelle(d1.getId(),
                masrafDto("Yeni Merkez", b.getId(), "150"));
        assertEquals("Yeni Merkez", guncel.getMasrafMerkezi());
        assertEquals(b.getId(), guncel.getProjeId());

        // PUT tam güncelleme: null alanlar temizler.
        MasrafDTO temiz = masrafService.guncelle(d1.getId(),
                masrafDto(null, null, "150"));
        assertNull(temiz.getMasrafMerkezi());
        assertNull(temiz.getProjeId());
        Masraf temizEntity = masrafRepository.findById(d1.getId()).orElseThrow();
        assertNull(temizEntity.getMasrafMerkezi());
        assertNull(temizEntity.getProjeId());
    }

    @Test
    void masrafOlusturGecersizProjeReddedilir() {
        assertThrows(ResourceNotFoundException.class,
                () -> masrafService.olustur(masrafDto("Merkez", 999999L, "150"), S));
    }

    @Test
    void masrafOlusturFarkliSirketProjesiReddedilir() {
        Proje diger = proje("Başka Şirket Projesi", OTHER);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> masrafService.olustur(masrafDto("Merkez", diger.getId(), "150"), S));
        assertTrue(ex.getMessage().contains("Proje"));
    }

    // ------------------------------------------------------------------ 2) filtrele

    @Test
    void filtreleMasrafMerkeziVeProjeParametreleri() {
        Proje a = proje("Proje A", S);
        Proje b = proje("Proje B", S);
        masrafService.olustur(masrafDto("Merkez", a.getId(), "150"), S);
        masrafService.olustur(masrafDto("Şube", b.getId(), "80"), S);

        Page<MasrafDTO> merkezSonuc = masrafService.filtreli(
                S, null, null, null, null, " Merkez ", null, Pageable.unpaged());
        assertEquals(1, merkezSonuc.getTotalElements());
        assertEquals("Merkez", merkezSonuc.getContent().get(0).getMasrafMerkezi());
        assertEquals(a.getId(), merkezSonuc.getContent().get(0).getProjeId());

        Page<MasrafDTO> projeSonuc = masrafService.filtreli(
                S, null, null, null, null, null, b.getId(), Pageable.unpaged());
        assertEquals(1, projeSonuc.getTotalElements());
        assertEquals(b.getId(), projeSonuc.getContent().get(0).getProjeId());
        assertEquals("Şube", projeSonuc.getContent().get(0).getMasrafMerkezi());

        Page<MasrafDTO> birlesik = masrafService.filtreli(
                S, null, null, null, null, "Merkez", b.getId(), Pageable.unpaged());
        assertEquals(0, birlesik.getTotalElements());

        // Boş/blank merkez filtresi null'a normalize edilir (tümü).
        Page<MasrafDTO> tumu = masrafService.filtreli(
                S, null, null, null, null, "   ", null, Pageable.unpaged());
        assertEquals(2, tumu.getTotalElements());
    }

    // ------------------------------------------------------------------ 3) masraf merkezi raporu

    @Test
    void masrafMerkeziRaporuGruplariToplamlariVeSirketIzolasyonu() {
        Proje a = proje("Proje A", S);
        Proje b = proje("Proje B", S);

        // Merkez: 120 (KDV %20 -> matrah 100, kdv 20) + 150 (kdv 0, matrah 150)
        masrafService.olustur(masrafDto("Merkez", a.getId(), "120", LocalDate.now(), "20"), S);
        masrafService.olustur(masrafDto("Merkez", a.getId(), "150"), S);
        // ATANMAMIS: 50
        masrafService.olustur(masrafDto(null, b.getId(), "50"), S);
        // Tarih aralığı dışı (varsayılan 2000-01-01 .. bugün)
        masrafKaydet("Merkez", a.getId(), "999", "999", "0", LocalDate.of(1999, 6, 1), S);
        // Farklı şirket kaydı dahil değil
        masrafKaydet("Merkez", a.getId(), "777", "777", "0", LocalDate.now(), OTHER);

        Map<String, Object> rapor = masrafService.masrafMerkeziRaporu(S, null, null);

        assertEquals(LocalDate.of(2000, 1, 1), rapor.get("baslangic"));
        assertEquals(LocalDate.now(), rapor.get("bitis"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> satirlar = (List<Map<String, Object>>) rapor.get("satirlar");
        assertEquals(2, satirlar.size());
        // Tutar desc: Merkez (270) önce, ATANMAMIS (50) sonra
        assertEquals("Merkez", satirlar.get(0).get("masrafMerkezi"));
        assertEquals("ATANMAMIS", satirlar.get(1).get("masrafMerkezi"));

        Map<String, Object> merkez = satirBul(satirlar, "masrafMerkezi", "Merkez");
        assertEquals(2L, ((Number) merkez.get("adet")).longValue());
        assertMoney("270.00", merkez.get("tutar"));
        assertMoney("250.00", merkez.get("matrah"));
        assertMoney("20.00", merkez.get("kdvTutar"));

        Map<String, Object> atanmamis = satirBul(satirlar, "masrafMerkezi", "ATANMAMIS");
        assertEquals(1L, ((Number) atanmamis.get("adet")).longValue());
        assertMoney("50.00", atanmamis.get("tutar"));
        assertMoney("50.00", atanmamis.get("matrah"));
        assertMoney("0.00", atanmamis.get("kdvTutar"));

        assertEquals(3L, ((Number) rapor.get("toplamAdet")).longValue());
        assertMoney("320.00", rapor.get("toplamTutar"));
        assertMoney("300.00", rapor.get("toplamMatrah"));
        assertMoney("20.00", rapor.get("toplamKdv"));
    }

    @Test
    void masrafMerkeziRaporuNullSirketBosRaporDoner() {
        Map<String, Object> rapor = masrafService.masrafMerkeziRaporu(null, null, null);
        assertTrue(satirlar(rapor, "satirlar").isEmpty());
        assertEquals(0L, ((Number) rapor.get("toplamAdet")).longValue());
        assertMoney("0.00", rapor.get("toplamTutar"));
    }

    // ------------------------------------------------------------------ 4) Proje karlilik raporu

    @Test
    void projeKarlilikRaporuGelirGiderMasrafNetKarVeMarj() {
        Proje a = proje("Proje A", S);
        Proje b = proje("Proje B", S);
        LocalDate bugun = LocalDate.now();

        // Proje A: SATIS 1000 + ALIS 400 (KESILDI) + masraf 150 -> net 450, marj %45
        faturaKaydet(a.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "1000", bugun, S);
        faturaKaydet(a.getId(), Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI, "400", bugun, S);
        masrafService.olustur(masrafDto("Merkez", a.getId(), "150"), S);

        // Proje B: TASLAK + IPTAL fatura var sayılmaz; sadece 50 masraf -> net -50, marj null
        faturaKaydet(b.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.TASLAK, "500", bugun, S);
        faturaKaydet(b.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.IPTAL, "700", bugun, S);
        masrafService.olustur(masrafDto("Merkez", b.getId(), "50"), S);

        // Varsayılan aralık dışı (1999) ve farklı şirket kayıtları hariç tutulmalı.
        faturaKaydet(a.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "9999",
                LocalDate.of(1999, 1, 1), S);
        masrafKaydet("Merkez", a.getId(), "888", "888", "0", LocalDate.of(1999, 1, 1), S);
        faturaKaydet(a.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "5000", bugun, OTHER);
        masrafKaydet("Merkez", a.getId(), "400", "400", "0", bugun, OTHER);

        Map<String, Object> rapor = projeKarlilikService.karlilik(S, null, null);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> projeler = (List<Map<String, Object>>) rapor.get("projeler");
        assertEquals(2, projeler.size());
        // netKar desc: Proje A (450) önce, Proje B (-50) sonra
        Map<String, Object> satirA = projeler.get(0);
        Map<String, Object> satirB = projeler.get(1);
        assertEquals(a.getId(), satirA.get("projeId"));
        assertEquals("Proje A", satirA.get("projeAd"));
        assertEquals("DEVAM_EDIYOR", satirA.get("durum"));
        assertMoney("1000.00", satirA.get("gelir"));
        assertMoney("400.00", satirA.get("gider"));
        assertMoney("150.00", satirA.get("masraf"));
        assertMoney("450.00", satirA.get("netKar"));
        assertMoney("45.00", satirA.get("karMarji"));

        assertEquals(b.getId(), satirB.get("projeId"));
        assertEquals("Proje B", satirB.get("projeAd"));
        assertMoney("0.00", satirB.get("gelir"));
        assertMoney("0.00", satirB.get("gider"));
        assertMoney("50.00", satirB.get("masraf"));
        assertMoney("-50.00", satirB.get("netKar"));
        assertNull(satirB.get("karMarji"));

        assertMoney("1000.00", rapor.get("toplamGelir"));
        assertMoney("400.00", rapor.get("toplamGider"));
        assertMoney("200.00", rapor.get("toplamMasraf"));
        assertMoney("400.00", rapor.get("toplamNetKar"));

        // Tarih aralığı filtresi: bugünden önceki bir kayıt dar aralıkta sayılmaz.
        faturaKaydet(a.getId(), Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "500",
                bugun.minusDays(1), S);
        Map<String, Object> darRapor = projeKarlilikService.karlilik(S, bugun, bugun);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> darProjeler = (List<Map<String, Object>>) darRapor.get("projeler");
        Map<String, Object> darA = satirBul(darProjeler, "projeAd", "Proje A");
        assertMoney("1000.00", darA.get("gelir"));
        Map<String, Object> genisRapor = projeKarlilikService.karlilik(S, bugun.minusDays(2), bugun);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> genisProjeler = (List<Map<String, Object>>) genisRapor.get("projeler");
        Map<String, Object> genisA = satirBul(genisProjeler, "projeAd", "Proje A");
        assertMoney("1500.00", genisA.get("gelir"));
    }

    @Test
    void projeKarlilikGecersizTarihAraligiReddedilir() {
        assertThrows(BusinessException.class,
                () -> projeKarlilikService.karlilik(S, LocalDate.now(), LocalDate.now().minusDays(1)));
    }

    // ------------------------------------------------------------------ 5) Fatura proje/masraf merkezi

    @Test
    void faturaAlanlariKaydedilirVeDtoDonusteYerAlir() {
        Proje a = proje("Proje A", S);
        Fatura f = faturaRepository.save(Fatura.builder()
                .faturaNumarasi("FTR-ALAN-" + System.nanoTime())
                .tarih(LocalDate.now())
                .tur(Fatura.FaturaTur.SATIS)
                .durum(Fatura.FaturaDurum.TASLAK)
                .araToplam(new BigDecimal("100"))
                .kdv(BigDecimal.ZERO)
                .genelToplam(new BigDecimal("100"))
                .masrafMerkezi("Merkez")
                .projeId(a.getId())
                .sirketId(S)
                .build());

        FaturaDTO dto = faturaService.faturaGetir(f.getId());
        assertEquals("Merkez", dto.getMasrafMerkezi());
        assertEquals(a.getId(), dto.getProjeId());
    }

    @Test
    void faturaOlusturVeGuncelleProjeMasrafMerkeziAlanlariniIsler() {
        Proje a = proje("Proje A", S);
        Proje b = proje("Proje B", S);
        FaturaKalemDTO kalem = FaturaKalemDTO.builder()
                .aciklama("Kalem").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100"))
                .kdvOrani(new BigDecimal("20"))
                .iskontoOrani(BigDecimal.ZERO)
                .build();
        FaturaDTO olusturDto = FaturaDTO.builder()
                .faturaNumarasi("FTR-PROJE-" + System.nanoTime())
                .tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .kalemler(List.of(kalem))
                .masrafMerkezi("  Merkez  ")
                .projeId(a.getId())
                .build();

        FaturaDTO olusan = faturaService.faturaOlustur(olusturDto, S, 1L, "Test");
        assertNotNull(olusan.getId());
        assertEquals("Merkez", olusan.getMasrafMerkezi());
        assertEquals(a.getId(), olusan.getProjeId());
        FaturaDTO kayitli = faturaService.faturaGetir(olusan.getId());
        assertEquals("Merkez", kayitli.getMasrafMerkezi());
        assertEquals(a.getId(), kayitli.getProjeId());

        FaturaDTO guncelleDto = FaturaDTO.builder()
                .faturaNumarasi(olusan.getFaturaNumarasi())
                .tur("SATIS").tarih(LocalDate.now())
                .kalemler(List.of(kalem))
                .masrafMerkezi("Yeni Merkez")
                .projeId(b.getId())
                .build();
        FaturaDTO guncel = faturaService.faturaGuncelle(olusan.getId(), guncelleDto);
        assertEquals("Yeni Merkez", guncel.getMasrafMerkezi());
        assertEquals(b.getId(), guncel.getProjeId());

        // PUT: null alanlar temizlenir.
        FaturaDTO temizDto = FaturaDTO.builder()
                .faturaNumarasi(olusan.getFaturaNumarasi())
                .tur("SATIS").tarih(LocalDate.now())
                .kalemler(List.of(kalem))
                .masrafMerkezi(null)
                .projeId(null)
                .build();
        FaturaDTO temiz = faturaService.faturaGuncelle(olusan.getId(), temizDto);
        assertNull(temiz.getMasrafMerkezi());
        assertNull(temiz.getProjeId());
    }

    @Test
    void faturaOlusturGecersizProjeReddedilir() {
        FaturaKalemDTO kalem = FaturaKalemDTO.builder()
                .aciklama("Kalem").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100"))
                .kdvOrani(new BigDecimal("20"))
                .iskontoOrani(BigDecimal.ZERO)
                .build();
        FaturaDTO dto = FaturaDTO.builder()
                .faturaNumarasi("FTR-HATA-" + System.nanoTime())
                .tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .kalemler(List.of(kalem))
                .projeId(999999L)
                .build();
        assertThrows(ResourceNotFoundException.class,
                () -> faturaService.faturaOlustur(dto, S, 1L, "Test"));
    }

    @Test
    void faturaOlusturFarkliSirketProjesiReddedilir() {
        Proje diger = proje("Başka Şirket Projesi", OTHER);
        FaturaKalemDTO kalem = FaturaKalemDTO.builder()
                .aciklama("Kalem").adet(BigDecimal.ONE)
                .birimFiyat(new BigDecimal("100"))
                .kdvOrani(new BigDecimal("20"))
                .iskontoOrani(BigDecimal.ZERO)
                .build();
        FaturaDTO dto = FaturaDTO.builder()
                .faturaNumarasi("FTR-HATA-" + System.nanoTime())
                .tur("SATIS").durum("TASLAK").tarih(LocalDate.now())
                .kalemler(List.of(kalem))
                .projeId(diger.getId())
                .build();
        assertThrows(BusinessException.class,
                () -> faturaService.faturaOlustur(dto, S, 1L, "Test"));
    }
}
