package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.entity.sistem.AnomaliAtama;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.repository.sistem.AnomaliAtamaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnomaliAtamaServiceTest {

    @Mock private AnomaliAtamaRepository atamaRepository;
    @Mock private KullaniciRepository kullaniciRepository;
    @InjectMocks private AnomaliAtamaService atamaService;

    @Test
    void uygula_sorumluAdiniDoldurur() {
        AnomaliAtama atama = AnomaliAtama.builder()
                .sirketId(1L).anahtar("a1").sorumluId(5L).build();
        when(atamaRepository.findBySirketId(1L)).thenReturn(List.of(atama));
        when(kullaniciRepository.findAllById(any())).thenReturn(List.of(
                Kullanici.builder().id(5L).displayName("Ali").username("ali").build()));

        AnomaliDTO dto = AnomaliDTO.builder().id("a1").build();
        atamaService.uygula(1L, List.of(dto));

        assertEquals(5L, dto.getSorumluId());
        assertEquals("Ali", dto.getSorumluAd());
    }

    @Test
    void ata_nullSorumluAtamayiKaldirir() {
        atamaService.ata(1L, "a1", null, 9L);

        verify(atamaRepository).deleteBySirketIdAndAnahtar(1L, "a1");
    }

    @Test
    void ata_gecerliKullaniciyiKaydeder() {
        when(kullaniciRepository.findById(5L)).thenReturn(Optional.of(
                Kullanici.builder().id(5L).sirketId(1L).displayName("Ali").build()));
        when(atamaRepository.findBySirketIdAndAnahtar(1L, "a1")).thenReturn(Optional.empty());
        when(atamaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        atamaService.ata(1L, "a1", 5L, 9L);

        verify(atamaRepository).save(argThat(a ->
                "a1".equals(a.getAnahtar()) && Long.valueOf(5L).equals(a.getSorumluId())));
    }

    @Test
    void sorumlular_pasifKullaniciyiListelemez() {
        when(kullaniciRepository.findBySirketId(1L)).thenReturn(List.of(
                Kullanici.builder().id(5L).displayName("Ali").role("ADMIN").active(true).build(),
                Kullanici.builder().id(6L).displayName("Pasif").role("USER").active(false).build(),
                Kullanici.builder().id(7L).displayName("Sofor").role("DRIVER").active(true).build()));

        var sonuc = atamaService.sorumlular(1L);

        assertEquals(1, sonuc.size());
        assertEquals(5L, sonuc.get(0).get("id"));
    }
}
