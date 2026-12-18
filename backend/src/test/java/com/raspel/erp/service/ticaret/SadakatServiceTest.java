package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.repository.finans.CariHesapRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SadakatServiceTest {

    @Mock private CariHesapRepository cariHesapRepository;
    @InjectMocks private SadakatService service;

    private CariHesap cari(String puan) {
        return CariHesap.builder().id(5L).ad("Müşteri").sadakatPuan(new BigDecimal(puan)).build();
    }

    @Test
    void puanKazandir_herOnTldeBirPuan() {
        CariHesap c = cari("10");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal kazanilan = service.puanKazandir(5L, new BigDecimal("157.90"));

        assertEquals(0, kazanilan.compareTo(new BigDecimal("15.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("25.00")));
    }

    @Test
    void puanKullan_bakiyeVeTalepSiniri() {
        CariHesap c = cari("12");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(0, service.puanKullan(5L, new BigDecimal("20")).compareTo(new BigDecimal("12.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(BigDecimal.ZERO));
    }

    @Test
    void puanKullan_negatifTalepSifirDoner() {
        assertEquals(0, service.puanKullan(5L, new BigDecimal("-5")).compareTo(BigDecimal.ZERO));
        verify(cariHesapRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void puanGeriAl_bakiyeyiSifirinAltinaDusurmez() {
        CariHesap c = cari("3");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        service.puanGeriAl(5L, new BigDecimal("10"));
        assertEquals(0, c.getSadakatPuan().compareTo(BigDecimal.ZERO));
    }

    @Test
    void puanGeriVer_vePuanEkle_bakiyeyeEkler() {
        CariHesap c = cari("5");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        service.puanGeriVer(5L, new BigDecimal("2.50"));
        service.puanEkle(5L, new BigDecimal("1.50"));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("9.00")));
    }

    @Test
    void iadeKazanimGeriAl_orantiliFloor() {
        // 100 TL faturadan 10 puan kazanılmış; 25 TL iade -> floor(10*0.25)=2 puan geri alınır.
        CariHesap c = cari("10");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal geri = service.iadeKazanimGeriAl(5L,
                new BigDecimal("10"), new BigDecimal("25"), new BigDecimal("100"));

        assertEquals(0, geri.compareTo(new BigDecimal("2.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("8.00")));
    }
}
