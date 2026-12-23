package com.raspel.erp.service.envanter;

import com.raspel.erp.dto.envanter.*;
import com.raspel.erp.dto.ticaret.SiparisToplamaDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokSeri;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.ticaret.*;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokSeriRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.repository.ticaret.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@ActiveProfiles("test")
@Transactional
class StokZekasiH2EntegrasyonTest {

    private static final Long SIRKET = 9901L;

    @Autowired private StokZekasiService service;
    @Autowired private StokRepository stokRepository;
    @Autowired private StokSeriRepository stokSeriRepository;
    @Autowired private StokHareketRepository stokHareketRepository;
    @Autowired private DepoRepository depoRepository;
    @Autowired private SiparisRepository siparisRepository;
    @Autowired private SiparisKalemRepository siparisKalemRepository;
    @Autowired private StokRezervasyonRepository rezervasyonRepository;
    @Autowired private SiparisToplamaRepository toplamaRepository;
    @Autowired private SiparisToplamaKalemRepository toplamaKalemRepository;
    @Autowired private com.raspel.erp.repository.sube.DepoLokasyonStokRepository lokasyonStokRepository;
    @Autowired private com.raspel.erp.repository.envanter.StokSayimRepository stokSayimRepository;

    private Depo depo;
    private Stok mdf;
    private Stok pvcBant;
    private Stok pvcAlternatif;

    @BeforeEach
    void kurulum() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("sirketId", SIRKET);
        req.setAttribute("kullaniciId", 7L);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        depo = depoRepository.save(Depo.builder().ad("Ana Depo").subeId(1L).sirketId(SIRKET).aktif(true).build());
        mdf = stok("MDF-01", "MDF Beyaz", "METRE", "100", "RULO", "100", "40");
        mdf.setDekorKodu("D-100");
        mdf = stokRepository.save(mdf);
        pvcBant = stok("PVC-01", "PVC Bant Beyaz", "METRE", "50", "ADET", "8", "4");
        pvcBant.setDekorKodu("D-100");
        pvcBant = stokRepository.save(pvcBant);
        pvcAlternatif = stok("PVC-02", "PVC Bant Krem", "METRE", "0", "ADET", "30", "9");
        pvcAlternatif = stokRepository.save(pvcAlternatif);
    }

    @AfterEach
    void temizle() { RequestContextHolder.resetRequestAttributes(); }

    private Stok stok(String kod, String ad, String birim, String miktar, String izleme, String fiyat, String ortalama) {
        return Stok.builder().stokKodu(kod).ad(ad).birim(birim).fiyat(new BigDecimal(fiyat))
                .miktar(new BigDecimal(miktar)).minMiktar(BigDecimal.ZERO).sirketId(SIRKET)
                .izlemeTipi(izleme).olcumHassasiyeti(2).bolunebilir(true)
                .ortalamaMaliyet(new BigDecimal(ortalama)).build();
    }

    @Test
    void uyumlulukVeAlternatifIliskileriDoner() {
        service.iliskiKaydet(SIRKET, StokIliskisiDTO.builder()
                .kaynakStokId(mdf.getId()).hedefStokId(pvcBant.getId()).tur("UYUMLULUK").oncelik(1).build());
        service.iliskiKaydet(SIRKET, StokIliskisiDTO.builder()
                .kaynakStokId(pvcBant.getId()).hedefStokId(pvcAlternatif.getId()).tur("ALTERNATIF").build());

        List<StokIliskisiDTO> uyumlu = service.uyumluUrunler(SIRKET, mdf.getId());
        assertEquals(1, uyumlu.size());
        assertEquals("PVC Bant Beyaz", uyumlu.get(0).getHedefAd());
        assertTrue(uyumlu.get(0).getHedefMiktar().compareTo(BigDecimal.ZERO) > 0);

        List<StokIliskisiDTO> alternatif = service.alternatifler(SIRKET, pvcAlternatif.getId());
        assertEquals(1, alternatif.size());
        assertEquals(pvcBant.getId(), alternatif.get(0).getHedefStokId());
        assertThrows(BusinessException.class, () -> service.iliskiKaydet(SIRKET, StokIliskisiDTO.builder()
                .kaynakStokId(mdf.getId()).hedefStokId(pvcBant.getId()).tur("UYUMLULUK").build()));
    }

    @Test
    void ruloGirisCikis_35MetreSatilinca65MetreKalir_lokasyonSenkron() {
        var lokasyon = service.lokasyonKaydet(SIRKET, com.raspel.erp.dto.sube.DepoLokasyonDTO.builder()
                .depoId(depo.getId()).kod("A-01").raf("R1").koridor("K1").bolum("B1").build());
        assertNotNull(lokasyon.getId());

        assertThrows(BusinessException.class, () -> service.ruloGiris(SIRKET, RuloGirisDTO.builder()
                .stokId(mdf.getId()).depoId(depo.getId()).uzunluk(new BigDecimal("100.456")).build(), 7L));

        StokSeriDTO roll = service.ruloGiris(SIRKET, RuloGirisDTO.builder()
                .stokId(mdf.getId()).depoId(depo.getId()).lokasyonId(lokasyon.getId())
                .seriNo("RUL-001").uzunluk(new BigDecimal("100")).birimMaliyet(new BigDecimal("40")).build(), 7L);
        assertEquals("STOKTA", roll.getDurum());
        assertEquals(0, new BigDecimal("100").compareTo(roll.getKalanMiktar()));
        Stok kayitli = stokRepository.findById(mdf.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("200").compareTo(kayitli.getMiktar()));

        Map<String, Object> cikis = service.ruloCikis(SIRKET, mdf.getId(), depo.getId(), new BigDecimal("35"), 7L, "Kesim satışı");
        StokSeri kalanRoll = stokSeriRepository.findById(roll.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("65").compareTo(kalanRoll.getKalanMiktar()));
        assertEquals("STOKTA", kalanRoll.getDurum());
        Stok sonStok = stokRepository.findById(mdf.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("165").compareTo(sonStok.getMiktar()));
        assertTrue(((BigDecimal) cikis.get("kalanToplamRulo")).compareTo(new BigDecimal("65")) == 0);

        var lokStok = lokasyonStokRepository.findByLokasyonIdAndStokId(lokasyon.getId(), mdf.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("65").compareTo(lokStok.getMiktar()));

        // Kalan 65 metreden fazlası reddedilir; rulo negatife düşmez
        assertThrows(BusinessException.class, () -> service.ruloCikis(SIRKET, mdf.getId(), depo.getId(), new BigDecimal("66"), 7L, "aşım"));
    }

    @Test
    void toplama_hataliUrunEngellenir_eksikteNedenZorunlu_tamamlanincaSiparisGuncellenir() {
        service.ruloGiris(SIRKET, RuloGirisDTO.builder().stokId(mdf.getId()).depoId(depo.getId())
                .seriNo("RUL-010").uzunluk(new BigDecimal("100")).build(), 7L);
        Stok adetli = stokRepository.save(stok("VIDA-01", "Vida", "ADET", "10", "ADET", "2", "1"));

        Siparis siparis = siparisRepository.save(Siparis.builder().siparisNo("SIP-TEST-1")
                .tarih(LocalDate.now()).tur("SATIS").durum("SIPARIS").sirketId(SIRKET)
                .araToplam(BigDecimal.ZERO).kdv(BigDecimal.ZERO).genelToplam(BigDecimal.ZERO).build());
        siparisKalemRepository.save(SiparisKalem.builder().siparisId(siparis.getId()).stokId(mdf.getId())
                .aciklama("MDF kesim").miktar(new BigDecimal("35")).birim("METRE").birimFiyat(BigDecimal.TEN).tutar(BigDecimal.ZERO).build());
        siparisKalemRepository.save(SiparisKalem.builder().siparisId(siparis.getId()).stokId(adetli.getId())
                .aciklama("Vida").miktar(new BigDecimal("2")).birim("ADET").birimFiyat(BigDecimal.ONE).tutar(BigDecimal.ZERO).build());

        SiparisToplamaDTO toplama = service.toplamaOlustur(SIRKET, siparis.getId(), depo.getId(), 7L);
        assertEquals(2, toplama.getKalemler().size());
        assertTrue(toplama.getKalemler().stream().anyMatch(k -> k.getSeriNo() != null));
        assertEquals(2, rezervasyonRepository.findBySirketIdAndSiparisId(SIRKET, siparis.getId()).size());

        // Hatalı ürün taraması engellenir
        BusinessException hata = assertThrows(BusinessException.class,
                () -> service.toplamaTara(SIRKET, toplama.getId(), "PVC-02"));
        assertTrue(hata.getMessage().contains("Hatalı") || hata.getMessage().contains("eşleşmiyor"));

        // Rulo barkodu ile doğru kalem bulunur
        Map<String, Object> tarama = service.toplamaTara(SIRKET, toplama.getId(), "RUL-010");
        assertEquals(Boolean.TRUE, tarama.get("basarili"));
        Long kalemId = (Long) tarama.get("kalemId");

        SiparisToplamaDTO.KalemDTO toplanan = service.kalemTopla(SIRKET, toplama.getId(), kalemId,
                new BigDecimal("35"), null, null, null);
        assertEquals("TOPLANDI", toplanan.getDurum());
        // Fazla toplama engellenir
        assertThrows(BusinessException.class, () -> service.kalemTopla(SIRKET, toplama.getId(), kalemId,
                new BigDecimal("1"), null, null, null));

        // Eksik toplama neden olmadan tamamlanamaz
        assertThrows(BusinessException.class, () -> service.toplamaTamamla(SIRKET, toplama.getId()));
        SiparisToplamaDTO.KalemDTO vidaKalem = toplama.getKalemler().stream()
                .filter(k -> adetli.getId().equals(k.getStokId())).findFirst().orElseThrow();
        service.kalemFarkNedeni(SIRKET, toplama.getId(), vidaKalem.getId(), "Depoda kutu açılmamış");
        SiparisToplamaDTO tamam = service.toplamaTamamla(SIRKET, toplama.getId());
        assertEquals("KISMEN_TOPLANDI", tamam.getDurum());
        assertEquals("KISMEN_TOPLANDI", siparisRepository.findById(siparis.getId()).orElseThrow().getDurum());

        // Fiziksel stok toplamada düşmez (rezervasyon kullanılabilir stoğu azaltır)
        assertEquals(0, new BigDecimal("200").compareTo(stokRepository.findById(mdf.getId()).orElseThrow().getMiktar()));
        assertEquals(0, new BigDecimal("10").compareTo(stokRepository.findById(adetli.getId()).orElseThrow().getMiktar()));
        assertTrue(toplamaKalemRepository.findByToplamaIdOrderByIdAsc(toplama.getId()).size() == 2);
        assertNotNull(toplamaRepository.findById(toplama.getId()).orElseThrow().getTamamlanmaTarihi());
    }

    @Test
    void sayimOturumu_snapshotAlir_farkliSatirlariUygular() {
        Stok adetli = stokRepository.save(stok("SAY-01", "Sayım Ürünü", "ADET", "10", "ADET", "5", "3"));
        StokSayimOturumDTO oturum = service.sayimOturumuOlustur(SIRKET, depo.getId(), "Aylık sayım", 7L);
        assertTrue(oturum.getKalemSayisi() >= 2);
        assertEquals(0, new BigDecimal("10").compareTo(oturum.getSatirlar().stream()
                .filter(l -> adetli.getId().equals(l.getStokId())).findFirst().orElseThrow().getBeklenenMiktar()));

        StokSayimDTO line = service.sayimOturumuTara(SIRKET, oturum.getId(), "SAY-01", new BigDecimal("8"));
        assertTrue(line.getSayildi());
        assertEquals(0, new BigDecimal("8").compareTo(line.getSayilanMiktar()));
        assertEquals(0, new BigDecimal("-2").compareTo(line.getFark()));
        // İkinci tarama ekler
        line = service.sayimOturumuTara(SIRKET, oturum.getId(), "SAY-01", new BigDecimal("1"));
        assertEquals(0, new BigDecimal("9").compareTo(line.getSayilanMiktar()));

        StokSayimOturumDTO tamam = service.sayimOturumuTamamla(SIRKET, oturum.getId());
        assertEquals("TAMAMLANDI", tamam.getDurum());
        assertEquals(0, new BigDecimal("9").compareTo(stokRepository.findById(adetli.getId()).orElseThrow().getMiktar()));
        // Sayılmayan satır stok miktarını sıfırlamaz
        assertEquals(0, new BigDecimal("100").compareTo(stokRepository.findById(mdf.getId()).orElseThrow().getMiktar()));
        assertEquals("IPTAL", stokSayimRepository.findByOturumIdOrderByIdAsc(oturum.getId()).stream()
                .filter(l -> mdf.getId().equals(l.getStok().getId())).findFirst().orElseThrow().getDurum());
    }

    @Test
    void yaslandirma_hareketGecmisiVeOzetCalisir() {
        service.ruloGiris(SIRKET, RuloGirisDTO.builder().stokId(mdf.getId()).depoId(depo.getId())
                .seriNo("RUL-020").uzunluk(new BigDecimal("100")).girisTarihi(LocalDate.now().minusDays(45)).build(), 7L);
        Map<String, Object> ozet = service.stokZekasiOzeti(SIRKET);
        assertEquals(3, ((Number) ozet.get("stokKalemSayisi")).intValue());
        assertEquals(1, ((Number) ozet.get("aktifRuloSayisi")).intValue());
        Map<String, Object> yas = service.yaslandirma(SIRKET);
        assertFalse(((List<?>) yas.get("satirlar")).isEmpty());
        var mdfSatir = ((List<StokYaslandirmaDTO>) yas.get("satirlar")).stream()
                .filter(s -> mdf.getId().equals(s.getStokId())).findFirst().orElseThrow();
        assertEquals("31-60", mdfSatir.getYasAraligi());
        assertTrue(service.hareketGecmisi(SIRKET, mdf.getId(), null, null).stream()
                .anyMatch(h -> "RULO_GIRIS".equals(h.get("kaynakTip"))));
    }
}
