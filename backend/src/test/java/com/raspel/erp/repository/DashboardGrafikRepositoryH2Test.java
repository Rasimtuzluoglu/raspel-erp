package com.raspel.erp.repository;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Anasayfa finans masası grafiklerinin yeni JPQL sorgularını H2 üzerinde
 * doğrular: sipariş durum dağılımı ve kategori bazlı stok değeri.
 *
 * <p>Bütçe/gerçekleşen hesabı mevcut repository metotlarını kullandığı için
 * ayrıca sorgu testi gerektirmez.
 */
@SpringBootTest
class DashboardGrafikRepositoryH2Test {

    @Autowired private SiparisRepository siparisRepository;
    @Autowired private StokRepository stokRepository;
    @Autowired private FaturaRepository faturaRepository;
    @Autowired private FaturaKalemRepository faturaKalemRepository;

    @Test
    void durumDagilimiTenantBazliGruplarVeAdetAzalanDoner() {
        Long sirket = 191L;
        siparis(sirket, "H2-SIP-1", "TEKLIF");
        siparis(sirket, "H2-SIP-2", "TEKLIF");
        siparis(sirket, "H2-SIP-3", "TESLIM_EDILDI");
        // Başka şirketin siparişi sayıma girmemeli.
        siparis(192L, "H2-SIP-4", "TEKLIF");

        List<Object[]> satirlar = siparisRepository.durumDagilimi(sirket);

        assertEquals(2, satirlar.size());
        assertEquals("TEKLIF", satirlar.get(0)[0]);
        assertEquals(2L, uzun(satirlar.get(0)[1]));
        assertEquals("TESLIM_EDILDI", satirlar.get(1)[0]);
        assertEquals(1L, uzun(satirlar.get(1)[1]));
    }

    @Test
    void kategoriDegerDagilimiDegerAzalanVeLimitliDoner() {
        Long sirket = 193L;
        stok(sirket, "H2-STK-A", "Gıda", 10, 100);        // 1.000
        stok(sirket, "H2-STK-B", "Gıda", 5, 100);         // 500 -> Gıda 1.500 / 2 ürün
        stok(sirket, "H2-STK-C", "Kırtasiye", 1, 2000);   // 2.000
        stok(sirket, "H2-STK-D", "Elektronik", 1, 900);
        stok(sirket, "H2-STK-E", "Mobilya", 1, 800);
        stok(sirket, "H2-STK-F", "Tekstil", 1, 700);
        stok(sirket, "H2-STK-G", "Kozmetik", 1, 600);
        stok(sirket, "H2-STK-H", "Hobi", 1, 50);          // 7. kategori -> limite takılır
        stok(sirket, "H2-STK-I", null, 1, 50000);         // kategorisiz -> dağılıma girmez
        // Başka şirketin stoğu toplama ve dağılıma girmemeli.
        stok(194L, "H2-STK-X", "Gıda", 100, 1000);

        List<Object[]> satirlar = stokRepository.kategoriDegerDagilimi(sirket, PageRequest.of(0, 6));

        assertEquals(6, satirlar.size());
        assertEquals("Kırtasiye", satirlar.get(0)[0]);
        assertEquals(0, BigDecimal.valueOf(2000).compareTo(bigDecimal(satirlar.get(0)[1])));
        assertEquals(1L, uzun(satirlar.get(0)[2]));

        assertEquals("Gıda", satirlar.get(1)[0]);
        assertEquals(0, BigDecimal.valueOf(1500).compareTo(bigDecimal(satirlar.get(1)[1])));
        assertEquals(2L, uzun(satirlar.get(1)[2]));

        assertTrue(satirlar.stream().noneMatch(s -> "Hobi".equals(s[0])));
    }

    @Test
    void toplamStokDegeriTenantBazliHesaplanir() {
        Long sirket = 195L;
        stok(sirket, "H2-STK-T1", "Gıda", 3, 100);
        stok(sirket, "H2-STK-T2", null, 2, 50);
        stok(196L, "H2-STK-T3", "Gıda", 100, 1000);

        BigDecimal toplam = stokRepository.toplamStokDegeriBySirketId(sirket);

        assertEquals(0, BigDecimal.valueOf(400).compareTo(toplam));
    }

    @Test
    void gunlukSatisTrendiVeOdemeDagilimiSatisKesildiSuzer() {
        Long sirket = 197L;
        LocalDate gun1 = LocalDate.of(2026, 12, 10);
        LocalDate gun2 = LocalDate.of(2026, 12, 11);
        fatura(sirket, "H2-GS-1", gun1, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "100", "NAKIT");
        fatura(sirket, "H2-GS-2", gun1, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "50", "NAKIT");
        fatura(sirket, "H2-GS-3", gun2, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "70", "KART");
        // Hariç: iptal, alış, başka şirket.
        fatura(sirket, "H2-GS-4", gun1, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.IPTAL, "999", "NAKIT");
        fatura(sirket, "H2-GS-5", gun1, Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI, "888", "NAKIT");
        fatura(198L, "H2-GS-6", gun1, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "777", "NAKIT");

        List<Object[]> trend = faturaRepository.gunlukSatisTrendi(
                sirket, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, gun1, gun2);

        assertEquals(2, trend.size());
        assertEquals(gun1, trend.get(0)[0]);
        assertEquals(0, BigDecimal.valueOf(150).compareTo(bigDecimal(trend.get(0)[1])));
        assertEquals(2L, uzun(trend.get(0)[2]));
        assertEquals(gun2, trend.get(1)[0]);
        assertEquals(0, BigDecimal.valueOf(70).compareTo(bigDecimal(trend.get(1)[1])));
        assertEquals(1L, uzun(trend.get(1)[2]));

        List<Object[]> odeme = faturaRepository.odemeYontemiDagilimi(
                sirket, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, gun1, gun2);

        assertEquals(2, odeme.size());
        assertEquals("NAKIT", odeme.get(0)[0]);
        assertEquals(0, BigDecimal.valueOf(150).compareTo(bigDecimal(odeme.get(0)[1])));
        assertEquals(2L, uzun(odeme.get(0)[2]));
        assertEquals("KART", odeme.get(1)[0]);
        assertEquals(1L, uzun(odeme.get(1)[2]));
    }

    @Test
    void kategoriKarliligiMaliyetAnlikGoruntusuVeTenantDuzeyindeGruplar() {
        Long sirket = 199L;
        LocalDate gun = LocalDate.of(2026, 12, 15);
        Stok gida = stokKaydet(sirket, "H2-KK-1", "Gıda");
        Fatura satis = fatura(sirket, "H2-KK-S1", gun, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "0", "NAKIT");
        kalem(satis, "Gıda A", gida.getId(), "1000", "5", "50", "250");
        kalem(satis, "Gıda B", gida.getId(), "500", "10", "40", null);
        kalem(satis, "Kategorisiz", null, "300", "2", null, null);
        // Hariç: iptal, alış, başka şirket.
        Fatura iptal = fatura(sirket, "H2-KK-S2", gun, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.IPTAL, "0", "NAKIT");
        kalem(iptal, "İptal Kalem", gida.getId(), "9999", "1", "1", "1");
        Fatura alis = fatura(sirket, "H2-KK-S3", gun, Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI, "0", "NAKIT");
        kalem(alis, "Alış Kalem", gida.getId(), "8888", "1", "1", "1");
        Fatura yabanci = fatura(200L, "H2-KK-S4", gun, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, "0", "NAKIT");
        kalem(yabanci, "Yabancı Kalem", gida.getId(), "7777", "1", "1", "1");

        List<Object[]> satirlar = faturaKalemRepository.kategoriKarliligi(
                sirket, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, gun, gun);

        assertEquals(2, satirlar.size());
        assertEquals("Gıda", satirlar.get(0)[0]);
        assertEquals(0, BigDecimal.valueOf(1500).compareTo(bigDecimal(satirlar.get(0)[1])));
        // 250 (anlık görüntü) + 10 * 40 (birim maliyet) = 650
        assertEquals(0, BigDecimal.valueOf(650).compareTo(bigDecimal(satirlar.get(0)[2])));
        assertEquals(15L, uzun(satirlar.get(0)[3]));
        assertEquals("Kategorisiz", satirlar.get(1)[0]);
        assertEquals(0, BigDecimal.valueOf(300).compareTo(bigDecimal(satirlar.get(1)[1])));
        assertEquals(0, BigDecimal.ZERO.compareTo(bigDecimal(satirlar.get(1)[2])));
    }

    private Stok stokKaydet(Long sirketId, String stokKodu, String kategori) {
        return stokRepository.save(Stok.builder()
                .sirketId(sirketId)
                .stokKodu(stokKodu)
                .ad(stokKodu + " ürün")
                .kategori(kategori)
                .miktar(BigDecimal.ONE)
                .fiyat(BigDecimal.ONE)
                .build());
    }

    private Fatura fatura(Long sirketId, String numara, LocalDate tarih, Fatura.FaturaTur tur,
                          Fatura.FaturaDurum durum, String genelToplam, String odemeYontemi) {
        return faturaRepository.save(Fatura.builder()
                .faturaNumarasi(numara)
                .tarih(tarih)
                .tur(tur)
                .durum(durum)
                .odemeYontemi(odemeYontemi)
                .araToplam(new BigDecimal(genelToplam))
                .kdv(BigDecimal.ZERO)
                .genelToplam(new BigDecimal(genelToplam))
                .sirketId(sirketId)
                .build());
    }

    private void kalem(Fatura fatura, String aciklama, Long stokId, String tutar, String adet,
                       String birimMaliyet, String maliyetTutar) {
        faturaKalemRepository.save(FaturaKalem.builder()
                .fatura(fatura)
                .aciklama(aciklama)
                .adet(new BigDecimal(adet))
                .birimFiyat(new BigDecimal(tutar))
                .kdvOrani(BigDecimal.ZERO)
                .iskontoOrani(BigDecimal.ZERO)
                .tutar(new BigDecimal(tutar))
                .stokId(stokId)
                .birimMaliyet(birimMaliyet != null ? new BigDecimal(birimMaliyet) : null)
                .maliyetTutar(maliyetTutar != null ? new BigDecimal(maliyetTutar) : null)
                .build());
    }

    private void siparis(Long sirketId, String siparisNo, String durum) {
        siparisRepository.save(Siparis.builder()
                .sirketId(sirketId)
                .siparisNo(siparisNo)
                .tarih(LocalDate.now())
                .durum(durum)
                .build());
    }

    private void stok(Long sirketId, String stokKodu, String kategori, long miktar, long fiyat) {
        stokRepository.save(Stok.builder()
                .sirketId(sirketId)
                .stokKodu(stokKodu)
                .ad(stokKodu + " ürün")
                .kategori(kategori)
                .miktar(BigDecimal.valueOf(miktar))
                .fiyat(BigDecimal.valueOf(fiyat))
                .build());
    }

    private BigDecimal bigDecimal(Object deger) {
        return deger instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(deger));
    }

    private long uzun(Object deger) {
        return deger instanceof Number sayi ? sayi.longValue() : 0L;
    }
}
