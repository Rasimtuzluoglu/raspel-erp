package com.raspel.erp.repository;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.GunlukSatisProjeksiyon;
import com.raspel.erp.repository.ticaret.TopMusteriSatisProjeksiyon;
import com.raspel.erp.repository.ticaret.TopUrunSatisProjeksiyon;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Yonetici kokpiti SQL agregasyon sorgularini H2 uzerinde dogrular:
 * fatura adedi, en cok ciro yapan musteriler, en cok satan urunler ve gunluk ciro.
 */
@SpringBootTest
@Transactional
class YoneticiKokpitRepositoryH2Test {

    private static final Long SIRKET = 8791L;
    private static final Long BASKA_SIRKET = 8792L;
    private static final LocalDate BAS = LocalDate.of(2026, 11, 1);
    private static final LocalDate BIT = LocalDate.of(2026, 11, 30);
    private static final LocalDate TARIH = LocalDate.of(2026, 11, 5);

    private static final Fatura.FaturaTur SATIS = Fatura.FaturaTur.SATIS;
    private static final Fatura.FaturaTur ALIS = Fatura.FaturaTur.ALIS;
    private static final Fatura.FaturaDurum KESILDI = Fatura.FaturaDurum.KESILDI;
    private static final Fatura.FaturaDurum IPTAL = Fatura.FaturaDurum.IPTAL;

    @Autowired private FaturaRepository faturaRepository;
    @Autowired private FaturaKalemRepository faturaKalemRepository;
    @Autowired private CariHesapRepository cariHesapRepository;
    @Autowired private StokRepository stokRepository;

    @Test
    void faturaAdediMusteriUrunVeGunlukCiroDogruHesaplanir() {
        CariHesap cariA = cari("Musteri A", SIRKET);
        CariHesap cariB = cari("Musteri B", SIRKET);
        Stok stok1 = stok("STK-1", "Urun 1", SIRKET);
        Stok stok2 = stok("STK-2", "Urun 2", SIRKET);

        Fatura f1 = fatura("H2-YK-1", SIRKET, cariA, TARIH, SATIS, KESILDI, "1000");
        kalem(f1, "Urun 1 kalemi", stok1.getId(), "600", "2");
        kalem(f1, "Urun 2 kalemi", stok2.getId(), "400", "1");

        Fatura f2 = fatura("H2-YK-2", SIRKET, cariA, TARIH.plusDays(1), SATIS, KESILDI, "500");
        kalem(f2, "Urun 1 ikinci", stok1.getId(), "500", "3");

        Fatura f3 = fatura("H2-YK-3", SIRKET, cariB, TARIH, SATIS, KESILDI, "2000");
        kalem(f3, "Stok kaydi olmayan kalem", 999999L, "2000", "1");

        // Haric tutulması gerekenler: iptal, alis, aralik disi, baska sirket.
        Fatura iptal = fatura("H2-YK-4", SIRKET, cariB, TARIH, SATIS, IPTAL, "9999");
        kalem(iptal, "Iptal kalem", stok1.getId(), "9999", "1");
        Fatura alis = fatura("H2-YK-5", SIRKET, cariB, TARIH, ALIS, KESILDI, "8888");
        kalem(alis, "Alis kalem", stok1.getId(), "8888", "1");
        Fatura eski = fatura("H2-YK-6", SIRKET, cariB, BAS.minusDays(1), SATIS, KESILDI, "7777");
        kalem(eski, "Eski kalem", stok1.getId(), "7777", "1");
        Fatura yabanci = fatura("H2-YK-7", BASKA_SIRKET, cari("Yabanci", BASKA_SIRKET),
                TARIH, SATIS, KESILDI, "6666");
        kalem(yabanci, "Yabanci kalem", stok1.getId(), "6666", "1");

        assertEquals(3L, faturaRepository.countSatisFaturalari(SIRKET, SATIS, KESILDI, BAS, BIT));

        List<TopMusteriSatisProjeksiyon> musteriler = faturaRepository.topMusteriler(
                SIRKET, SATIS, KESILDI, BAS, BIT, PageRequest.of(0, 5));
        assertEquals(2, musteriler.size());
        assertEquals("Musteri B", musteriler.get(0).getUnvan());
        assertEquals(0, new BigDecimal("2000").compareTo(musteriler.get(0).getToplamCiro()));
        assertEquals(1L, musteriler.get(0).getFaturaSayisi());
        assertEquals("Musteri A", musteriler.get(1).getUnvan());
        assertEquals(0, new BigDecimal("1500").compareTo(musteriler.get(1).getToplamCiro()));
        assertEquals(2L, musteriler.get(1).getFaturaSayisi());

        List<TopUrunSatisProjeksiyon> urunler = faturaKalemRepository.topSatilanUrunler(
                SIRKET, SATIS, KESILDI, BAS, BIT, PageRequest.of(0, 5));
        assertEquals(3, urunler.size());
        // 999999 stok kaydi olmadigi icin adi aciklamadan gelir, kodu STK-<id> fallback olur.
        assertEquals(999999L, urunler.get(0).getStokId());
        assertEquals(0, new BigDecimal("2000").compareTo(urunler.get(0).getToplamCiro()));
        assertEquals("Stok kaydi olmayan kalem", urunler.get(0).getAciklama());
        assertNull(urunler.get(0).getStokKodu());
        // Urun 1 iki faturada toplanir: 600 + 500 = 1100, miktar 2 + 3 = 5.
        TopUrunSatisProjeksiyon urun1 = urunler.stream()
                .filter(u -> stok1.getId().equals(u.getStokId())).findFirst().orElseThrow();
        assertEquals("STK-1", urun1.getStokKodu());
        assertEquals("Urun 1", urun1.getStokAdi());
        assertEquals(0, new BigDecimal("1100").compareTo(urun1.getToplamCiro()));
        assertEquals(0, new BigDecimal("5").compareTo(urun1.getSatisMiktari()));

        List<GunlukSatisProjeksiyon> gunluk = faturaRepository.gunlukSatisCirosu(
                SIRKET, SATIS, KESILDI, BAS, BIT);
        assertEquals(2, gunluk.size());
        GunlukSatisProjeksiyon gun5 = gunluk.stream()
                .filter(g -> g.getGun() != null && g.getGun() == 5).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("3000").compareTo(gun5.getCiro()));
        GunlukSatisProjeksiyon gun6 = gunluk.stream()
                .filter(g -> g.getGun() != null && g.getGun() == 6).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("500").compareTo(gun6.getCiro()));
    }

    @Test
    void nakitAkisAdaylariSadeceAcilVePencereyeGirenSatirlariDoner() {
        CariHesap cari = cari("Nakit Cari", SIRKET);
        LocalDate bugun = LocalDate.now();
        LocalDate pencereBitis = bugun.plusDays(30);

        Fatura acikSatis = fatura("H2-NA-1", SIRKET, cari, bugun, SATIS, KESILDI, "1000");
        acikSatis.setKalanTutar(new BigDecimal("700"));
        acikSatis.setVadeTarihi(bugun.plusDays(5));
        faturaRepository.save(acikSatis);

        Fatura gecmisSatis = fatura("H2-NA-2", SIRKET, cari, bugun.minusDays(10), SATIS, KESILDI, "500");
        gecmisSatis.setKalanTutar(new BigDecimal("500"));
        gecmisSatis.setVadeTarihi(bugun.minusDays(5));
        faturaRepository.save(gecmisSatis);

        Fatura acikAlis = fatura("H2-NA-3", SIRKET, cari, bugun, ALIS, KESILDI, "400");
        acikAlis.setKalanTutar(new BigDecimal("400"));
        acikAlis.setVadeTarihi(bugun.plusDays(3));
        faturaRepository.save(acikAlis);

        Fatura odenmis = fatura("H2-NA-4", SIRKET, cari, bugun, SATIS, KESILDI, "200");
        odenmis.setKalanTutar(BigDecimal.ZERO);
        odenmis.setVadeTarihi(bugun.plusDays(5));
        faturaRepository.save(odenmis);

        Fatura iptal = fatura("H2-NA-5", SIRKET, cari, bugun, SATIS, IPTAL, "300");
        iptal.setKalanTutar(new BigDecimal("300"));
        iptal.setVadeTarihi(bugun.plusDays(5));
        faturaRepository.save(iptal);

        Fatura ileri = fatura("H2-NA-6", SIRKET, cari, bugun, SATIS, KESILDI, "900");
        ileri.setKalanTutar(new BigDecimal("900"));
        ileri.setVadeTarihi(pencereBitis.plusDays(1));
        faturaRepository.save(ileri);

        var satirlar = faturaRepository.nakitAkisAdaylari(
                SIRKET, List.of(SATIS, ALIS), pencereBitis);

        assertEquals(3, satirlar.size());
        assertTrue(satirlar.stream().anyMatch(s -> s.getKalanTutar().compareTo(new BigDecimal("700")) == 0));
        assertTrue(satirlar.stream().anyMatch(s -> s.getKalanTutar().compareTo(new BigDecimal("500")) == 0));
        assertTrue(satirlar.stream().anyMatch(s -> s.getKalanTutar().compareTo(new BigDecimal("400")) == 0));
        assertTrue(satirlar.stream().noneMatch(s -> s.getKalanTutar().compareTo(new BigDecimal("900")) == 0));
    }

    private CariHesap cari(String ad, Long sirketId) {
        return cariHesapRepository.save(CariHesap.builder()
                .ad(ad).tur("Musteri").bakiye(BigDecimal.ZERO)
                .sirketId(sirketId).build());
    }

    private Stok stok(String stokKodu, String ad, Long sirketId) {
        return stokRepository.save(Stok.builder()
                .sirketId(sirketId)
                .stokKodu(stokKodu)
                .ad(ad)
                .miktar(BigDecimal.ONE)
                .fiyat(BigDecimal.ONE)
                .build());
    }

    private Fatura fatura(String numara, Long sirketId, CariHesap cari, LocalDate tarih,
                          Fatura.FaturaTur tur, Fatura.FaturaDurum durum, String toplam) {
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi(numara)
                .tarih(tarih)
                .tur(tur)
                .durum(durum)
                .araToplam(new BigDecimal(toplam))
                .kdv(BigDecimal.ZERO)
                .genelToplam(new BigDecimal(toplam))
                .cariHesap(cari)
                .sirketId(sirketId)
                .build());
    }

    private void kalem(Fatura fatura, String aciklama, Long stokId, String tutar, String adet) {
        faturaKalemRepository.save(FaturaKalem.builder()
                .fatura(fatura)
                .aciklama(aciklama)
                .adet(new BigDecimal(adet))
                .birimFiyat(new BigDecimal(tutar))
                .kdvOrani(BigDecimal.ZERO)
                .iskontoOrani(BigDecimal.ZERO)
                .tutar(new BigDecimal(tutar))
                .stokId(stokId)
                .build());
    }
}
