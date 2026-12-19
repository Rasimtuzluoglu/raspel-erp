package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.TedarikSiparisOneriDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TedarikSiparisOneriServiceTest {

    @Mock private StokRepository stokRepository;
    @Mock private StokHareketRepository stokHareketRepository;
    @Mock private SatinalmaSiparisKalemRepository siparisKalemRepository;
    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private SatinalmaSiparisService satinalmaSiparisService;
    @Mock private TenantChecker tenantChecker;
    @InjectMocks private TedarikSiparisOneriService service;

    private Stok stok(long id, String kod, String ad, double mevcut, double min, Long tedarikciId) {
        return Stok.builder().id(id).stokKodu(kod).ad(ad).birim("Adet")
                .miktar(BigDecimal.valueOf(mevcut)).minMiktar(BigDecimal.valueOf(min))
                .ortalamaMaliyet(BigDecimal.valueOf(10)).sirketId(1L).tedarikciId(tedarikciId).build();
    }

    @Test
    void tuketimHizinaGoreTedarikciBazliOneriVeAcikSiparisDusumu() {
        Stok s1 = stok(1, "A1", "Un", 5, 3, 10L);
        Stok s2 = stok(2, "A2", "Seker", 20, 15, 10L);
        Stok s3 = stok(3, "A3", "Tuz", 1, 2, null);
        when(stokRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(s1, s2, s3));
        when(stokHareketRepository.sonCikisToplamlari(eq(1L), any())).thenReturn(List.of(
                Map.of("stokId", 1L, "toplam", new BigDecimal("60")),
                Map.of("stokId", 2L, "toplam", new BigDecimal("30"))
        ));
        when(siparisKalemRepository.acikSiparisMiktarlari(1L)).thenReturn(java.util.Collections.singletonList(new Object[]{1L, new BigDecimal("2")}));
        CariHesap c = new CariHesap(); c.setId(10L); c.setAd("ABC Tedarik");
        when(cariHesapRepository.findAllById(List.of(10L))).thenReturn(List.of(c));

        ReflectionTestUtils.setField(service, "varsayilanTedarikSuresi", 7);
        ReflectionTestUtils.setField(service, "varsayilanGuvenlikGun", 14);
        TedarikSiparisOneriDTO sonuc = service.onerileriGetir(1L, 30, 7, 14);

        assertEquals(30, sonuc.getGunSayisi());
        assertEquals(2, sonuc.getGruplar().size());
        TedarikSiparisOneriDTO.Grup abc = sonuc.getGruplar().get(0);
        assertEquals(10L, abc.getTedarikciId());
        assertEquals("ABC Tedarik", abc.getTedarikciAd());
        assertFalse(abc.isTedarikciAtanmamis());
        assertEquals(2, abc.getUrunSayisi());
        assertEquals("Un", abc.getKalemler().get(0).getAd());
        // Un: gunluk 2 * 21 = 42 hedef - 5 mevcut - 2 acik = 35
        assertEquals(new BigDecimal("35"), abc.getKalemler().get(0).getOneriMiktar());
        assertEquals(new BigDecimal("1"), abc.getKalemler().get(1).getOneriMiktar());
        TedarikSiparisOneriDTO.Grup atanmamis = sonuc.getGruplar().get(1);
        assertTrue(atanmamis.isTedarikciAtanmamis());
        assertEquals(new BigDecimal("3"), atanmamis.getKalemler().get(0).getOneriMiktar()); // min*2 - mevcut = 3
    }

    @Test
    void taslakOlustur_tedarikciZorunlu() {
        assertThrows(BusinessException.class, () -> service.taslakOlustur(
                TedarikSiparisOneriDTO.TaslakIstek.builder().build(), 1L));
    }

    @Test
    void taslakOlustur_kalemYoksaHata() {
        assertThrows(BusinessException.class, () -> service.taslakOlustur(
                TedarikSiparisOneriDTO.TaslakIstek.builder().tedarikciId(10L).build(), 1L));
    }
}
