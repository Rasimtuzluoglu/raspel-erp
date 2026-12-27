package com.raspel.erp.service;

import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.service.abonelik.AbonelikService;
import com.raspel.erp.service.abonelik.AbonelikZamanlayici;
import com.raspel.erp.service.pazarlama.PazarlamaService;
import com.raspel.erp.service.pazarlama.PazarlamaZamanlayici;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbonelikPazarlamaZamanlayiciTest {

    @Mock private AbonelikService abonelikService;
    @Mock private PazarlamaService pazarlamaService;
    @Mock private SirketRepository sirketRepository;
    @InjectMocks private AbonelikZamanlayici abonelikZamanlayici;
    @InjectMocks private PazarlamaZamanlayici pazarlamaZamanlayici;

    @Test
    void abonelikZamanlayici_herAktifSirketIcinCalisirVeHataDigerleriniEngellemez() {
        Sirket s1 = Sirket.builder().id(1L).ad("A").aktif(true).build();
        Sirket s2 = Sirket.builder().id(2L).ad("B").aktif(true).build();
        when(sirketRepository.findByAktifTrue()).thenReturn(List.of(s1, s2));
        doThrow(new RuntimeException("boom")).when(abonelikService).vadesiGelenleriIsle(1L);
        doNothing().when(abonelikService).vadesiGelenleriIsle(2L);

        abonelikZamanlayici.vadesiGelenleriTara();

        verify(abonelikService).vadesiGelenleriIsle(1L);
        verify(abonelikService).vadesiGelenleriIsle(2L);
    }

    @Test
    void abonelikZamanlayici_sirketYoksaHicbirSeyYapmaz() {
        when(sirketRepository.findByAktifTrue()).thenReturn(null);

        abonelikZamanlayici.vadesiGelenleriTara();

        verifyNoInteractions(abonelikService);
    }

    @Test
    void pazarlamaZamanlayici_herAktifSirketIcinCalisirVeHataDigerleriniEngellemez() {
        Sirket s1 = Sirket.builder().id(1L).ad("A").aktif(true).build();
        Sirket s2 = Sirket.builder().id(2L).ad("B").aktif(true).build();
        when(sirketRepository.findByAktifTrue()).thenReturn(List.of(s1, s2));
        doThrow(new RuntimeException("boom")).when(pazarlamaService).zamanlananlariGonder(1L);
        doNothing().when(pazarlamaService).zamanlananlariGonder(2L);

        pazarlamaZamanlayici.zamanlananlariTara();

        verify(pazarlamaService).zamanlananlariGonder(1L);
        verify(pazarlamaService).zamanlananlariGonder(2L);
    }

    @Test
    void pazarlamaZamanlayici_sirketYoksaHicbirSeyYapmaz() {
        when(sirketRepository.findByAktifTrue()).thenReturn(null);

        pazarlamaZamanlayici.zamanlananlariTara();

        verifyNoInteractions(pazarlamaService);
    }
}
