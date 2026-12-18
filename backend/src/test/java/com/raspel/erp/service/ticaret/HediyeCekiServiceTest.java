package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.HediyeCekiDTO;
import com.raspel.erp.entity.ticaret.HediyeCeki;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.ticaret.HediyeCekiRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HediyeCekiServiceTest {

    @Mock private HediyeCekiRepository hediyeCekiRepository;
    @Mock private TenantChecker tenantChecker;
    @InjectMocks private HediyeCekiService service;

    @Test
    void olustur_kodNormalizeEdilirKalanTutarTutaraEsitlenir() {
        when(hediyeCekiRepository.existsBySirketIdAndKodIgnoreCase(1L, "GC-100")).thenReturn(false);
        when(hediyeCekiRepository.save(any(HediyeCeki.class))).thenAnswer(inv -> {
            HediyeCeki h = inv.getArgument(0);
            h.setId(9L);
            return h;
        });

        HediyeCekiDTO sonuc = service.olustur(HediyeCekiDTO.builder()
                .kod(" gc-100 ").tutar(new BigDecimal("250")).build(), 1L);

        assertEquals(9L, sonuc.getId());
        assertEquals("GC-100", sonuc.getKod());
        assertEquals(0, sonuc.getKalanTutar().compareTo(new BigDecimal("250.00")));
    }

    @Test
    void olustur_ayniKoduReddeder() {
        when(hediyeCekiRepository.existsBySirketIdAndKodIgnoreCase(1L, "GC-1")).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.olustur(
                HediyeCekiDTO.builder().kod("gc-1").tutar(BigDecimal.TEN).build(), 1L));
        verify(hediyeCekiRepository, never()).save(any());
    }

    @Test
    void kullan_bakiyeYeterseTutariDusurur() {
        HediyeCeki cek = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(new BigDecimal("100")).kalanTutar(new BigDecimal("40")).aktif(true).build();
        when(hediyeCekiRepository.findBySirketIdAndKodForUpdate(1L, "GC1")).thenReturn(Optional.of(cek));
        when(hediyeCekiRepository.save(any(HediyeCeki.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal kullanilan = service.kullan("gc1", 1L, new BigDecimal("25"));

        assertEquals(0, kullanilan.compareTo(new BigDecimal("25.00")));
        assertEquals(0, cek.getKalanTutar().compareTo(new BigDecimal("15.00")));
    }

    @Test
    void kullan_tutarBakiyedenBuyukseBakiyeyiKullanir() {
        HediyeCeki cek = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(new BigDecimal("100")).kalanTutar(new BigDecimal("40")).aktif(true).build();
        when(hediyeCekiRepository.findBySirketIdAndKodForUpdate(1L, "GC1")).thenReturn(Optional.of(cek));
        when(hediyeCekiRepository.save(any(HediyeCeki.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal kullanilan = service.kullan("GC1", 1L, new BigDecimal("90"));

        assertEquals(0, kullanilan.compareTo(new BigDecimal("40.00")));
        assertEquals(0, cek.getKalanTutar().compareTo(BigDecimal.ZERO));
    }

    @Test
    void kullan_pasifVeyaSuresiDolmusCekReddedilir() {
        HediyeCeki pasif = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(BigDecimal.TEN).kalanTutar(BigDecimal.TEN).aktif(false).build();
        when(hediyeCekiRepository.findBySirketIdAndKodForUpdate(1L, "GC1")).thenReturn(Optional.of(pasif));

        assertThrows(BusinessException.class, () -> service.kullan("GC1", 1L, BigDecimal.ONE));
    }

    @Test
    void geriYukle_tutariEklerVeTavaniAsmaz() {
        HediyeCeki cek = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(new BigDecimal("100")).kalanTutar(new BigDecimal("80")).aktif(true).build();
        when(hediyeCekiRepository.findBySirketIdAndKodForUpdate(1L, "GC1")).thenReturn(Optional.of(cek));
        when(hediyeCekiRepository.save(any(HediyeCeki.class))).thenAnswer(inv -> inv.getArgument(0));

        service.geriYukle("gc1", 1L, new BigDecimal("30"));

        assertEquals(0, cek.getKalanTutar().compareTo(new BigDecimal("100.00")));
    }

    @Test
    void dogrulaDetay_gecerliGecersizDurumlar() {
        HediyeCeki gecerli = HediyeCeki.builder().id(3L).sirketId(1L).kod("GC1")
                .tutar(BigDecimal.TEN).kalanTutar(BigDecimal.TEN).aktif(true).build();
        when(hediyeCekiRepository.findBySirketIdAndKodIgnoreCase(1L, "GC1")).thenReturn(Optional.of(gecerli));
        assertTrue(service.dogrulaDetay("gc1", 1L).gecerli());

        when(hediyeCekiRepository.findBySirketIdAndKodIgnoreCase(1L, "YOK")).thenReturn(Optional.empty());
        HediyeCekiService.Dogrulama yok = service.dogrulaDetay("YOK", 1L);
        assertFalse(yok.gecerli());
        assertTrue(yok.hata().contains("bulunamadı"));
    }
}
