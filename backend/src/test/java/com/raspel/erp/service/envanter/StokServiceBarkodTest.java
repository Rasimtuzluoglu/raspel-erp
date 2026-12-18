package com.raspel.erp.service.envanter;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.envanter.StokDTO;
import com.raspel.erp.dto.envanter.BarkodCozumDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokBarkod;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokFiyatRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokSeriRepository;
import com.raspel.erp.util.TeraziBarkoduUtil;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sube.DepoStokService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StokServiceBarkodTest {

    @Mock private StokRepository stokRepository;
    @Mock private StokHareketRepository stokHareketRepository;
    @Mock private com.raspel.erp.repository.envanter.StokBarkodRepository stokBarkodRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private BildirimService bildirimService;
    @Mock private TenantChecker tenantChecker;
    @Mock private CacheYardimci cacheYardimci;
    @Mock private StokFiyatRepository stokFiyatRepository;
    @Mock private DepoStokService depoStokService;
    @Mock private DepoRepository depoRepository;
    @Mock private StokSeriRepository stokSeriRepository;
    @Mock private MaliyetService maliyetService;
    @Mock private BarkodUretService barkodUretService;
    @Mock private com.raspel.erp.service.sistem.KategoriService kategoriService;

    @InjectMocks private StokService stokService;

    private Stok stok(Long id, String barkod, String stokKodu) {
        return Stok.builder().id(id).ad("Ürün").sirketId(4L).barkod(barkod).stokKodu(stokKodu).build();
    }

    @Test
    void olustur_barkodBosIseOtomatikUretir() {
        when(barkodUretService.ean13Uret(4L)).thenReturn("8690000000005");
        when(stokRepository.save(any(Stok.class))).thenAnswer(inv -> inv.getArgument(0));

        StokDTO sonuc = stokService.olustur(StokDTO.builder().ad("Yeni Ürün").birim("Adet").build(), 4L);

        assertEquals("8690000000005", sonuc.getBarkod());
    }

    @Test
    void olustur_barkodVerildiyseDokunmaz() {
        when(stokRepository.save(any(Stok.class))).thenAnswer(inv -> inv.getArgument(0));

        StokDTO sonuc = stokService.olustur(
                StokDTO.builder().ad("Yeni Ürün").birim("Adet").barkod("8691234567890").build(), 4L);

        assertEquals("8691234567890", sonuc.getBarkod());
        verify(barkodUretService, never()).ean13Uret(anyLong());
    }

    @Test
    void barkodUret_bosBarkodlariDoldurur() {
        Stok bos = stok(5L, null, "STK-5");
        when(stokRepository.findById(5L)).thenReturn(Optional.of(bos));
        when(barkodUretService.ean13Uret(eq(4L), anySet())).thenReturn("8690000000012");
        when(stokRepository.save(any(Stok.class))).thenAnswer(inv -> inv.getArgument(0));

        int uretildi = stokService.barkodUret(List.of(5L), 4L);

        assertEquals(1, uretildi);
        assertEquals("8690000000012", bos.getBarkod());
    }

    @Test
    void barkodUret_doluBarkodlaraDokunmaz() {
        Stok dolu = stok(6L, "8690000000005", "STK-6");
        when(stokRepository.findById(6L)).thenReturn(Optional.of(dolu));

        int uretildi = stokService.barkodUret(List.of(6L), 4L);

        assertEquals(0, uretildi);
        verify(stokRepository, never()).save(any(Stok.class));
    }

    @Test
    void barkodIleBul_bulunamazsaStokKoduIleDener() {
        when(stokRepository.findBySirketIdAndBarkod(4L, "MDF-18")).thenReturn(List.of());
        when(stokRepository.findBySirketIdAndStokKodu(4L, "MDF-18"))
                .thenReturn(Optional.of(stok(3L, null, "MDF-18")));

        StokDTO dto = stokService.barkodIleBul("MDF-18", 4L);

        assertNotNull(dto);
        assertEquals(3L, dto.getId());
    }

    @Test
    void barkodIleBul_barkodOncelikli() {
        when(stokRepository.findBySirketIdAndBarkod(4L, "8690002"))
                .thenReturn(List.of(stok(2L, "8690002", "PVC-B01")));

        StokDTO dto = stokService.barkodIleBul("8690002", 4L);

        assertNotNull(dto);
        assertEquals(2L, dto.getId());
    }

    @Test
    void tumunuGetir_fiyatlariTekSorgudaYukler() {
        when(stokRepository.findBySirketIdOrderByAd(eq(4L), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(stok(1L, null, "STK-1"), stok(2L, null, "STK-2"))));
        when(stokFiyatRepository.findByStokIdInOrderByFiyatAsc(anyCollection())).thenReturn(List.of());

        stokService.tumunuGetir(4L, org.springframework.data.domain.Pageable.unpaged());

        // Fiyatlar sayfa basina TEK sorguda; stok basina sorgu (N+1) yok.
        verify(stokFiyatRepository, times(1)).findByStokIdInOrderByFiyatAsc(anyCollection());
        verify(stokFiyatRepository, never()).findByStokIdOrderByFiyatAsc(anyLong());
    }

    // ---------- IS PAKETI 2: ek barkod, terazi barkodu, varyant ----------

    @Test
    void barkodIleBul_ekBarkoddanBulur() {
        when(stokRepository.findBySirketIdAndBarkod(4L, "EK-123")).thenReturn(List.of());
        when(stokBarkodRepository.findBySirketIdAndBarkod(4L, "EK-123"))
                .thenReturn(Optional.of(StokBarkod.builder().id(9L).sirketId(4L).stokId(7L).barkod("EK-123").tip("PERAKENDE").build()));
        when(stokRepository.findById(7L)).thenReturn(Optional.of(stok(7L, "8690000000005", "STK-7")));

        StokDTO dto = stokService.barkodIleBul("EK-123", 4L);

        assertNotNull(dto);
        assertEquals(7L, dto.getId());
    }

    @Test
    void barkodEkle_benzersizEkBarkodKaydeder() {
        Stok s = stok(7L, "8690000000005", "STK-7");
        when(stokRepository.findById(7L)).thenReturn(Optional.of(s));
        when(stokRepository.existsBySirketIdAndBarkod(4L, "TED-99")).thenReturn(false);
        when(stokBarkodRepository.existsBySirketIdAndBarkod(4L, "TED-99")).thenReturn(false);
        when(stokBarkodRepository.save(any(StokBarkod.class))).thenAnswer(inv -> {
            StokBarkod b = inv.getArgument(0);
            b.setId(11L);
            return b;
        });

        var sonuc = stokService.barkodEkle(7L, 4L, " TED-99 ", "tedarikci", "Koli barkodu");

        assertEquals(11L, sonuc.getId());
        assertEquals("TED-99", sonuc.getBarkod());
        assertEquals("TEDARIKCI", sonuc.getTip());
        assertEquals("Koli barkodu", sonuc.getAciklama());
    }

    @Test
    void barkodEkle_anaBarkodlaAyniysaReddeder() {
        when(stokRepository.findById(7L)).thenReturn(Optional.of(stok(7L, "8690000000005", "STK-7")));

        assertThrows(BusinessException.class,
                () -> stokService.barkodEkle(7L, 4L, "8690000000005", null, null));
        verify(stokBarkodRepository, never()).save(any());
    }

    @Test
    void barkodEkle_baskaUrundeKullanilanBarkoduReddeder() {
        when(stokRepository.findById(7L)).thenReturn(Optional.of(stok(7L, "8690000000005", "STK-7")));
        when(stokRepository.existsBySirketIdAndBarkod(4L, "869111")).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> stokService.barkodEkle(7L, 4L, "869111", "PERAKENDE", null));
        verify(stokBarkodRepository, never()).save(any());
    }

    @Test
    void barkodEkle_gecersizTipReddeder() {
        when(stokRepository.findById(7L)).thenReturn(Optional.of(stok(7L, "8690000000005", "STK-7")));
        when(stokRepository.existsBySirketIdAndBarkod(4L, "X1")).thenReturn(false);
        when(stokBarkodRepository.existsBySirketIdAndBarkod(4L, "X1")).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> stokService.barkodEkle(7L, 4L, "X1", "BILINMEYEN", null));
    }

    @Test
    void barkodCozumle_teraziFiyatGomuluKurusuBolerekBulur() {
        String kod = TeraziBarkoduUtil.uret("42", 1550);
        Stok tarti = Stok.builder().id(20L).ad("Domates").sirketId(4L)
                .satisFiyati(new java.math.BigDecimal("10.00"))
                .pluKodu("42").teraziTipi("FIYAT").build();
        when(stokRepository.findBySirketIdAndBarkod(4L, kod)).thenReturn(List.of());
        when(stokRepository.findBySirketIdAndStokKodu(4L, kod)).thenReturn(Optional.empty());
        when(stokRepository.findBySirketIdAndPluKodu(4L, "42")).thenReturn(Optional.of(tarti));

        BarkodCozumDTO sonuc = stokService.barkodCozumle(kod, 4L);

        assertTrue(sonuc.isTerazi());
        assertEquals(0, sonuc.getMiktar().compareTo(java.math.BigDecimal.ONE));
        assertEquals(0, sonuc.getBirimFiyat().compareTo(new java.math.BigDecimal("15.50")));
        assertEquals("42", sonuc.getPluKodu());
        assertEquals("Domates", sonuc.getStok().getAd());
    }

    @Test
    void barkodCozumle_teraziAgirlikGramiKgAktarir() {
        String kod = TeraziBarkoduUtil.uret("42", 1250);
        Stok tarti = Stok.builder().id(20L).ad("Kirmizi Et").sirketId(4L)
                .satisFiyati(new java.math.BigDecimal("380.00"))
                .pluKodu("42").teraziTipi("AGIRLIK").build();
        when(stokRepository.findBySirketIdAndBarkod(4L, kod)).thenReturn(List.of());
        when(stokRepository.findBySirketIdAndStokKodu(4L, kod)).thenReturn(Optional.empty());
        when(stokRepository.findBySirketIdAndPluKodu(4L, "42")).thenReturn(Optional.of(tarti));

        BarkodCozumDTO sonuc = stokService.barkodCozumle(kod, 4L);

        assertTrue(sonuc.isTerazi());
        assertEquals(0, sonuc.getMiktar().compareTo(new java.math.BigDecimal("1.25")));
        assertEquals(0, sonuc.getBirimFiyat().compareTo(new java.math.BigDecimal("380.00")));
    }

    @Test
    void barkodCozumle_normalBarkoddaTeraziFalseDoner() {
        Stok s = stok(5L, "8690000000010", "STK-5");
        when(stokRepository.findBySirketIdAndBarkod(4L, "8690000000010")).thenReturn(List.of(s));

        BarkodCozumDTO sonuc = stokService.barkodCozumle("8690000000010", 4L);

        assertFalse(sonuc.isTerazi());
        assertEquals(5L, sonuc.getStok().getId());
        assertEquals(0, sonuc.getMiktar().compareTo(java.math.BigDecimal.ONE));
        assertNull(sonuc.getBirimFiyat());
    }

    @Test
    void barkodCozumle_bilinmeyenPluHataVerir() {
        String kod = TeraziBarkoduUtil.uret("777", 500);
        when(stokRepository.findBySirketIdAndBarkod(4L, kod)).thenReturn(List.of());
        when(stokRepository.findBySirketIdAndStokKodu(4L, kod)).thenReturn(Optional.empty());
        when(stokRepository.findBySirketIdAndPluKodu(4L, "777")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> stokService.barkodCozumle(kod, 4L));
    }

    @Test
    void varyantOlustur_ustAlanlariDevralirVeKodUretir() {
        Stok ust = Stok.builder().id(10L).ad("Tişört").stokKodu("TSH-01").sirketId(4L)
                .birim("Adet").fiyat(new java.math.BigDecimal("100")).satisFiyati(new java.math.BigDecimal("150"))
                .kdvOrani(new java.math.BigDecimal("20")).kategori("Giyim").marka("MarkaX").build();
        when(stokRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(ust));
        when(stokRepository.findBySirketIdAndUstStokIdOrderByAd(4L, 10L)).thenReturn(List.of());
        when(stokRepository.existsBySirketIdAndStokKodu(eq(4L), anyString())).thenReturn(false);
        when(barkodUretService.ean13Uret(eq(4L), anySet())).thenReturn("8690000000099");
        when(stokRepository.save(any(Stok.class))).thenAnswer(inv -> {
            Stok s = inv.getArgument(0);
            s.setId(11L);
            return s;
        });

        var sonuc = stokService.varyantOlustur(10L, 4L, List.of(
                com.raspel.erp.dto.envanter.StokVaryantKalemDTO.builder()
                        .varyantOzellikleri("Beden=M, Renk=Kırmızı")
                        .miktar(java.math.BigDecimal.ZERO).build()));

        assertEquals(1, sonuc.size());
        assertEquals("TSH-01-V1", sonuc.get(0).getStokKodu());
        assertEquals(10L, sonuc.get(0).getUstStokId());
        assertEquals("Beden=M, Renk=Kırmızı", sonuc.get(0).getVaryantOzellikleri());
        assertTrue(sonuc.get(0).getAd().contains("Beden=M, Renk=Kırmızı"));
        assertEquals(0, sonuc.get(0).getSatisFiyati().compareTo(new java.math.BigDecimal("150")));
        assertEquals("8690000000099", sonuc.get(0).getBarkod());
    }

    @Test
    void varyantOlustur_ayniOzellikleriReddeder() {
        Stok ust = Stok.builder().id(10L).ad("Tişört").stokKodu("TSH-01").sirketId(4L).build();
        when(stokRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(ust));
        when(stokRepository.findBySirketIdAndUstStokIdOrderByAd(4L, 10L)).thenReturn(List.of(
                Stok.builder().id(11L).varyantOzellikleri("Beden=M").build()));

        assertThrows(BusinessException.class, () -> stokService.varyantOlustur(10L, 4L, List.of(
                com.raspel.erp.dto.envanter.StokVaryantKalemDTO.builder()
                        .varyantOzellikleri(" beden=m ").miktar(java.math.BigDecimal.ZERO).build())));
        verify(stokRepository, never()).save(any());
    }

    @Test
    void sil_varyantiOlanUstUrunuReddeder() {
        Stok ust = Stok.builder().id(10L).ad("Tişört").sirketId(4L).miktar(java.math.BigDecimal.ZERO).build();
        when(stokRepository.findById(10L)).thenReturn(Optional.of(ust));
        when(stokRepository.countByUstStokId(10L)).thenReturn(2L);

        assertThrows(BusinessException.class, () -> stokService.sil(10L));
        verify(stokRepository, never()).deleteById(10L);
    }
}
