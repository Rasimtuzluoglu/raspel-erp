package com.raspel.erp.repository;

import com.raspel.erp.entity.finans.*;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.repository.finans.*;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.finans.BankaMutabakatService;
import com.raspel.erp.service.finans.FinansZekasiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class FinansZekasiEntegrasyonH2Test {

    private static final Long S = 8801L;

    @Autowired private FinansZekasiService service;
    @Autowired private BankaMutabakatService mutabakatService;
    @Autowired private KasaRepository kasaRepository;
    @Autowired private BankaRepository bankaRepository;
    @Autowired private KasaHareketRepository kasaHareketRepository;
    @Autowired private BankaHareketiRepository bankaHareketiRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private TaksitRepository taksitRepository;
    @Autowired private CekSenetRepository cekSenetRepository;
    @Autowired private ButceRepository butceRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private KrediLimitiIstekRepository krediIstekRepository;

    @org.junit.jupiter.api.BeforeEach
    void requestContext() {
        org.springframework.mock.web.MockHttpServletRequest req = new org.springframework.mock.web.MockHttpServletRequest();
        req.setAttribute("sirketId", S);
        req.setAttribute("kullaniciId", 1L);
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(req));
    }

    @org.junit.jupiter.api.AfterEach
    void clearContext() {
        org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
    }

    private CariHesap cari(String ad, BigDecimal bakiye, BigDecimal limit) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur("Musteri").bakiye(bakiye).krediLimiti(limit).sirketId(S).build());
    }

    private Fatura fatura(CariHesap c, Fatura.FaturaTur tur, BigDecimal tutar, LocalDate vade) {
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi("FTR-" + System.nanoTime())
                .tarih(LocalDate.now().minusDays(5))
                .vadeTarihi(vade)
                .tur(tur).durum(Fatura.FaturaDurum.KESILDI)
                .araToplam(tutar).kdv(BigDecimal.ZERO).genelToplam(tutar).kalanTutar(tutar).odenenTutar(BigDecimal.ZERO)
                .odemeDurumu("ODENMEDI").sirketId(S).cariHesap(c).build());
    }

    @Test
    void gunlukPozisyonKasaVeBankaDefteriniToplar() {
        kasaRepository.save(Kasa.builder().ad("Merkez Kasa").bakiye(new BigDecimal("1000")).sirketId(S).build());
        bankaRepository.save(Banka.builder().ad("Ana Banka").bakiye(new BigDecimal("2000")).sirketId(S).build());
        Map<String, Object> p = service.gunlukPozisyon(S, 7);
        assertEquals(0, new BigDecimal("3000").compareTo((BigDecimal) p.get("toplamBakiye")));
        assertEquals(0, new BigDecimal("1000").compareTo((BigDecimal) p.get("kasaToplam")));
        assertEquals(0, new BigDecimal("2000").compareTo((BigDecimal) p.get("bankaToplam")));
        assertEquals(7, ((List<?>) p.get("gunluk")).size());
    }

    @Test
    void projeksiyonCiftSayimOlmadanKaynaklariYansitir() {
        CariHesap c = cari("Müşteri", BigDecimal.ZERO, null);
        kasaRepository.save(Kasa.builder().ad("Kasa").bakiye(new BigDecimal("5000")).sirketId(S).build());
        LocalDate bugun = LocalDate.now();
        // Vadesi yarin olan acik satis faturasi: +1000 beklenir
        fatura(c, Fatura.FaturaTur.SATIS, new BigDecimal("1000"), bugun.plusDays(1));
        // Alis faturasi: -400
        fatura(c, Fatura.FaturaTur.ALIS, new BigDecimal("400"), bugun.plusDays(2));
        // Taksitli satis faturasi: fatura degil, taksit bir kez sayilmali (+300)
        Fatura taksitli = fatura(c, Fatura.FaturaTur.SATIS, new BigDecimal("900"), bugun.plusDays(10));
        taksitRepository.save(Taksit.builder()
                .sirketId(S).cariHesap(c).faturaId(taksitli.getId())
                .planNo("P-1").taksitNo(1).taksitSayisi(3)
                .vadeTarihi(bugun.plusDays(5)).tutar(new BigDecimal("300"))
                .odemeDurumu("BEKLEMEDE").build());

        Map<String, Object> proj = service.projeksiyon(S, 30, "BAZ");
        assertEquals(0, new BigDecimal("5000").compareTo((BigDecimal) proj.get("baslangicBakiyesi")));
        BigDecimal giris = (BigDecimal) proj.get("toplamBeklenenGiris");
        BigDecimal cikis = (BigDecimal) proj.get("toplamBeklenenCikis");
        // Satis 1000 + taksit 300 = 1300 giris; taksitli fatura (900) ikinci kez sayilmaz
        assertEquals(0, new BigDecimal("1300").compareTo(giris), "giris=" + giris);
        assertEquals(0, new BigDecimal("400").compareTo(cikis), "cikis=" + cikis);
        assertEquals(0, new BigDecimal("5900").compareTo((BigDecimal) proj.get("tahminiBitisBakiyesi")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> kaynaklar = (List<Map<String, Object>>) proj.get("kaynaklar");
        long taksitKaynak = kaynaklar.stream().filter(k -> "TAKSIT".equals(k.get("kaynakTip"))).count();
        assertEquals(1, taksitKaynak);
        assertEquals(1, kaynaklar.stream().filter(k -> "SATIS_FATURA".equals(k.get("kaynakTip"))).count());
    }

    @Test
    void butceGerceklesenKarsilastirmasi() {
        int y = LocalDate.now().getYear(), m = LocalDate.now().getMonthValue();
        butceRepository.save(Butce.builder().ad("Satış").yil(y).ay(m).tur("GELIR")
                .kategori("SATIS").tutar(new BigDecimal("10000")).sirketId(S).durum("ONAYLANDI").build());
        butceRepository.save(Butce.builder().ad("Kira").yil(y).ay(m).tur("GIDER")
                .kategori("KIRA").tutar(new BigDecimal("4000")).sirketId(S).durum("ONAYLANDI").build());
        Kasa kasa = kasaRepository.save(Kasa.builder().ad("Kasa").bakiye(BigDecimal.ZERO).sirketId(S).build());
        kasaHareketRepository.save(KasaHareket.builder()
                .kasa(kasa).tur("GIRIS").tutar(new BigDecimal("6000"))
                .hareketTarihi(LocalDate.now()).aciklama("Tahsilat").build());
        Map<String, Object> r = service.butceKarsilastirma(S, y, m);
        assertEquals(0, new BigDecimal("10000").compareTo((BigDecimal) r.get("butceGelir")));
        assertEquals(0, new BigDecimal("6000").compareTo((BigDecimal) r.get("gerceklesenNakitGelir")));
        assertEquals(0, new BigDecimal("4000").compareTo((BigDecimal) r.get("butceGider")));
        assertEquals(new BigDecimal("60.0"), r.get("gelirGerçekleşmeYuzde"));
    }

    @Test
    void bankaTransferiIkiTarafliKayitVeToplamBakiyeDegismez() {
        Banka a = bankaRepository.save(Banka.builder().ad("A").bakiye(new BigDecimal("1000")).sirketId(S).build());
        Banka b = bankaRepository.save(Banka.builder().ad("B").bakiye(new BigDecimal("500")).sirketId(S).build());
        Map<String, Object> t = service.transferOlustur(S, a.getId(), b.getId(), new BigDecimal("300"),
                LocalDate.now(), LocalDate.now(), "Aktarım", 1L);
        Long id = (Long) t.get("id");
        assertEquals("ONAY_BEKLIYOR", t.get("durum"));
        service.transferKarar(S, id, true, "uygun", 2L);
        assertEquals(0, new BigDecimal("700").compareTo(bankaRepository.findById(a.getId()).orElseThrow().getBakiye()));
        assertEquals(0, new BigDecimal("800").compareTo(bankaRepository.findById(b.getId()).orElseThrow().getBakiye()));
        List<BankaHareketi> hs = bankaHareketiRepository.findByTransferId(id);
        assertEquals(2, hs.size());
        assertTrue(hs.stream().allMatch(h -> "DEFTER".equals(h.getKaynak())));
        assertEquals(0, new BigDecimal("1500").compareTo(bankaRepository.findById(a.getId()).orElseThrow().getBakiye()
                .add(bankaRepository.findById(b.getId()).orElseThrow().getBakiye())));
    }

    @Test
    void posKomisyonKuraliMarkaTaksitVeValorHesaplar() {
        service.posKuralKaydet(S, Map.of("kartMarka", "visa", "taksitSayisi", 3,
                "komisyonOrani", "2", "sabitUcret", "1.5", "valorGunu", 2));
        Map<String, Object> r = service.komisyonHesapla(S, Map.of("tutar", "1000", "kartMarka", "VISA", "taksitSayisi", 3));
        assertEquals(Boolean.TRUE, r.get("bulundu"));
        assertEquals(0, new BigDecimal("21.50").compareTo((BigDecimal) r.get("komisyon")));
        assertEquals(0, new BigDecimal("978.50").compareTo((BigDecimal) r.get("netTutar")));
        assertEquals(LocalDate.now().plusDays(2), r.get("valorTarihi"));
    }

    @Test
    void krediLimitiAsimiOnayAkisi() {
        CariHesap c = cari("Borçlu", new BigDecimal("-1200"), new BigDecimal("1000"));
        Map<String, Object> istek = service.krediIstekOlustur(S, Map.of("cariId", c.getId(),
                "tutar", "300", "islemTur", "FATURA", "gerekce", "acil siparis"), 1L);
        assertEquals("BEKLIYOR", istek.get("durum"));
        assertEquals(0, new BigDecimal("500").compareTo((BigDecimal) istek.get("asimTutar")));
        Map<String, Object> karar = service.krediIstekKarar(S, (Long) istek.get("id"), true, "onay", 2L);
        assertEquals("ONAYLANDI", karar.get("durum"));
        assertTrue(krediIstekRepository.findById((Long) istek.get("id")).orElseThrow().getDurum().equals("ONAYLANDI"));
    }

    @Test
    void ekstreIceAktarmaKaynakEkstreIsaretlenirVeDefterdeTekrarSayilmaz() {
        Banka banka = bankaRepository.save(Banka.builder().ad("Ekstre Banka").bakiye(new BigDecimal("1000")).sirketId(S).build());
        String csv = "tarih;aciklama;borc;alacak;bakiye\n"
                + LocalDate.now() + ";Havale gelen;0;250,00;1250\n";
        MockMultipartFile dosya = new MockMultipartFile("dosya", "ekstre.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        mutabakatService.yukle(banka.getId(), dosya, S);
        List<BankaHareketi> hepsi = bankaHareketiRepository.findByBankaIdOrderByTarihDesc(banka.getId());
        assertEquals(1, hepsi.size());
        assertEquals("EKSTRE", hepsi.get(0).getKaynak());
        List<BankaHareketi> defter = bankaHareketiRepository.defterHareketleri(S, LocalDate.now().minusDays(1), LocalDate.now());
        assertTrue(defter.stream().noneMatch(h -> banka.getId().equals(h.getBankaId())));
    }

    @Test
    void tahsilatSkoruGecikmisAlacaktaDuserVeRiskSinifiOlusur() {
        CariHesap c = cari("Gecikmis", new BigDecimal("-500"), new BigDecimal("1000"));
        fatura(c, Fatura.FaturaTur.SATIS, new BigDecimal("2000"), LocalDate.now().minusDays(120));
        Map<String, Object> perf = service.musteriPerformansi(S, c.getId());
        int skor = (Integer) perf.get("skor");
        assertTrue(skor < 100);
        assertNotNull(perf.get("riskSinifi"));
        assertNotNull(service.riskOzeti(S).get("yaslandirma"));
    }
}
