package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.calisma.CalismaGorev;
import com.raspel.erp.entity.calisma.GorevEk;
import com.raspel.erp.entity.sistem.SohbetDosya;
import com.raspel.erp.entity.sistem.SohbetMesaj;
import com.raspel.erp.repository.calisma.CalismaGorevRepository;
import com.raspel.erp.repository.calisma.GorevAtananRepository;
import com.raspel.erp.repository.calisma.GorevBagimliligiRepository;
import com.raspel.erp.repository.calisma.GorevEkRepository;
import com.raspel.erp.repository.calisma.GorevGecmisRepository;
import com.raspel.erp.repository.calisma.GorevKontrolMaddesiRepository;
import com.raspel.erp.repository.calisma.GorevYorumRepository;
import com.raspel.erp.repository.sistem.SohbetDosyaRepository;
import com.raspel.erp.repository.sistem.SohbetMesajBaglantiRepository;
import com.raspel.erp.repository.sistem.SohbetMesajRepository;
import com.raspel.erp.repository.sistem.SohbetSabitlemeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DosyaSaklamaServiceTest {

    @Mock private SohbetMesajRepository sohbetMesajRepository;
    @Mock private SohbetDosyaRepository sohbetDosyaRepository;
    @Mock private SohbetMesajBaglantiRepository sohbetMesajBaglantiRepository;
    @Mock private SohbetSabitlemeRepository sohbetSabitlemeRepository;
    @Mock private SohbetDosyaService sohbetDosyaService;
    @Mock private CalismaGorevRepository calismaGorevRepository;
    @Mock private GorevEkRepository gorevEkRepository;
    @Mock private GorevYorumRepository gorevYorumRepository;
    @Mock private GorevKontrolMaddesiRepository gorevKontrolMaddesiRepository;
    @Mock private GorevAtananRepository gorevAtananRepository;
    @Mock private GorevBagimliligiRepository gorevBagimliligiRepository;
    @Mock private GorevGecmisRepository gorevGecmisRepository;
    @Mock private DosyaDepolamaService dosyaDepolama;

    @InjectMocks private DosyaSaklamaService servis;

    @BeforeEach
    void kur() {
        ReflectionTestUtils.setField(servis, "sohbetAy", 24);
        ReflectionTestUtils.setField(servis, "gorevAy", 36);
    }

    @Test
    void onizleme_silmedenSayilariDoner() {
        when(sohbetMesajRepository.countByOlusturmaTarihiBefore(any(Instant.class))).thenReturn(7L);
        when(sohbetDosyaRepository.countByMesajIdIsNullAndOlusturmaTarihiBefore(any(Instant.class))).thenReturn(2L);
        when(calismaGorevRepository.countByDurumInAndGuncellemeTarihiBefore(any(), any(LocalDateTime.class))).thenReturn(3L);

        Map<String, Object> m = servis.onizleme();

        assertEquals(7L, m.get("sohbetMesaj"));
        assertEquals(2L, m.get("sohbetSahipsizDosya"));
        assertEquals(3L, m.get("kapanmisGorev"));
        verify(sohbetMesajRepository, never()).delete(any());
        verify(sohbetDosyaService, never()).urlFizikselSil(any(), any());
    }

    @Test
    void temizle_eskiSohbetMesajiniDosyasiylaBirlikteSiler() {
        SohbetMesaj mesaj = SohbetMesaj.builder().id(10L).sirketId(2L)
                .dosyaUrl("/api/uploads/sohbet/a.pdf").build();
        SohbetDosya dosya = SohbetDosya.builder().id(5L).sirketId(2L).mesajId(10L)
                .dosyaUrl("/api/uploads/sohbet/a.pdf").build();

        when(sohbetMesajRepository.findTop500ByOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), anyLong()))
                .thenReturn(List.of(mesaj), List.of());
        when(sohbetDosyaRepository.findByMesajId(10L)).thenReturn(List.of(dosya));
        when(sohbetDosyaRepository.findTop500ByMesajIdIsNullAndOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), anyLong()))
                .thenReturn(List.of());
        when(calismaGorevRepository.findTop200ByDurumInAndGuncellemeTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), any(), anyLong()))
                .thenReturn(List.of());

        Map<String, Object> sonuc = servis.temizle();

        assertEquals(1, sonuc.get("sohbetMesaj"));
        assertEquals(1, sonuc.get("sohbetDosya"));
        verify(sohbetDosyaService).urlFizikselSil(2L, "/api/uploads/sohbet/a.pdf");
        verify(sohbetDosyaRepository).deleteByMesajId(10L);
        verify(sohbetMesajBaglantiRepository).deleteByMesajId(10L);
        verify(sohbetSabitlemeRepository).deleteByMesajId(10L);
        verify(sohbetMesajRepository).delete(mesaj);
    }

    @Test
    void temizle_eskiKapanmisGoreviEkleriyleSiler_AltGoreviAtlar() {
        CalismaGorev eski = CalismaGorev.builder().id(20L).sirketId(3L).durum("TAMAMLANDI").build();
        CalismaGorev ebeveyn = CalismaGorev.builder().id(21L).sirketId(3L).durum("TAMAMLANDI").build();
        GorevEk ek = GorevEk.builder().id(30L).sirketId(3L).gorevId(20L).depolamaAdi("ek.pdf").build();

        when(sohbetMesajRepository.findTop500ByOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), anyLong()))
                .thenReturn(List.of());
        when(sohbetDosyaRepository.findTop500ByMesajIdIsNullAndOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), anyLong()))
                .thenReturn(List.of());
        when(calismaGorevRepository.findTop200ByDurumInAndGuncellemeTarihiBeforeAndIdGreaterThanOrderByIdAsc(any(), any(), anyLong()))
                .thenReturn(List.of(eski, ebeveyn), List.of());
        when(calismaGorevRepository.countBySirketIdAndUstGorevId(3L, 20L)).thenReturn(0L);
        when(calismaGorevRepository.countBySirketIdAndTekrarKokId(3L, 20L)).thenReturn(0L);
        when(calismaGorevRepository.countBySirketIdAndUstGorevId(3L, 21L)).thenReturn(1L);
        when(gorevEkRepository.findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(3L, 20L))
                .thenReturn(List.of(ek));

        Map<String, Object> sonuc = servis.temizle();

        assertEquals(1, sonuc.get("gorev"));
        assertEquals(1, sonuc.get("gorevEk"));
        assertEquals(1, sonuc.get("atlananGorev"));
        verify(dosyaDepolama).sil("gorev-ekleri/s3", "ek.pdf");
        verify(gorevEkRepository).deleteBySirketIdAndGorevId(3L, 20L);
        verify(gorevGecmisRepository).deleteBySirketIdAndGorevId(3L, 20L);
        verify(calismaGorevRepository).delete(eski);
        verify(calismaGorevRepository, never()).delete(ebeveyn);
    }
}
