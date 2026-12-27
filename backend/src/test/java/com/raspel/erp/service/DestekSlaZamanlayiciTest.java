package com.raspel.erp.service;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.service.destek.DestekSlaService;
import com.raspel.erp.service.destek.DestekSlaZamanlayici;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DestekSlaZamanlayiciTest {

    @Mock private DestekSlaService slaService;
    @Mock private SirketRepository sirketRepository;
    @InjectMocks private DestekSlaZamanlayici zamanlayici;

    @Test
    void slaKontrol_herAktifSirketIcinCalisirVeHataDigerleriniEngellemez() {
        Sirket s1 = Sirket.builder().id(1L).ad("A").aktif(true).build();
        Sirket s2 = Sirket.builder().id(2L).ad("B").aktif(true).build();
        when(sirketRepository.findByAktifTrue()).thenReturn(List.of(s1, s2));
        when(slaService.slaKontrolEt(1L)).thenThrow(new RuntimeException("boom"));
        when(slaService.slaKontrolEt(2L)).thenReturn(1);

        zamanlayici.slaKontrol();

        verify(slaService).slaKontrolEt(1L);
        verify(slaService).slaKontrolEt(2L);
    }

    @Test
    void slaKontrol_sirketYoksaHicbirSeyYapmaz() {
        when(sirketRepository.findByAktifTrue()).thenReturn(null);

        zamanlayici.slaKontrol();

        verifyNoInteractions(slaService);
    }
}
