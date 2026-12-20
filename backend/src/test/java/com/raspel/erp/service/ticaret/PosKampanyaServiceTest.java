package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.PosAyarDTO;
import com.raspel.erp.dto.ticaret.PosKampanyaDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.ticaret.PosAyar;
import com.raspel.erp.entity.ticaret.PosKampanya;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.ticaret.PosAyarRepository;
import com.raspel.erp.repository.ticaret.PosKampanyaRepository;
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
class PosKampanyaServiceTest {

    @Mock private PosKampanyaRepository posKampanyaRepository;
    @Mock private PosAyarRepository posAyarRepository;
    @Mock private StokRepository stokRepository;
    @Mock private TenantChecker tenantChecker;
    @InjectMocks private PosKampanyaService service;

    private PosKampanyaDTO.PosKampanyaDTOBuilder yuzdeDto() {
        return PosKampanyaDTO.builder().ad("Yaz İndirimi").tur("yuzde").deger(new BigDecimal("15"));
    }

    @Test
    void olustur_yuzdeKampanyasiVarsayilanlarlaKaydedilir() {
        when(posKampanyaRepository.save(any(PosKampanya.class))).thenAnswer(inv -> {
            PosKampanya k = inv.getArgument(0);
            k.setId(11L);
            return k;
        });

        PosKampanyaDTO sonuc = service.olustur(yuzdeDto().build(), 1L);

        assertEquals(11L, sonuc.getId());
        assertEquals("YUZDE", sonuc.getTur());
        assertEquals("TUM_SEPET", sonuc.getKapsamTuru());
        assertEquals(0, sonuc.getDeger().compareTo(new BigDecimal("15.00")));
        assertEquals(100, sonuc.getOncelik());
        assertTrue(sonuc.getBirlesebilir());
        assertTrue(sonuc.getAktif());
        assertNull(sonuc.getHedefDeger());
    }

    @Test
    void olustur_gecersizYuzdeOraniReddedilir() {
        assertThrows(BusinessException.class, () -> service.olustur(
                yuzdeDto().deger(new BigDecimal("120")).build(), 1L));
        verify(posKampanyaRepository, never()).save(any());
    }

    @Test
    void olustur_minimumTutarVeIndirimOndaliklariOlcegeYuvarlanir() {
        when(posKampanyaRepository.save(any(PosKampanya.class))).thenAnswer(inv -> {
            PosKampanya k = inv.getArgument(0);
            k.setId(14L);
            return k;
        });

        PosKampanyaDTO sonuc = service.olustur(PosKampanyaDTO.builder()
                .ad("Kural").tur("TUTAR").deger(BigDecimal.TEN)
                .minTutar(new BigDecimal("100.005"))
                .minAdet(new BigDecimal("2.004"))
                .maksimumIndirim(new BigDecimal("50.006"))
                .build(), 1L);

        assertEquals(new BigDecimal("100.01"), sonuc.getMinTutar());
        assertEquals(new BigDecimal("2.00"), sonuc.getMinAdet());
        assertEquals(new BigDecimal("50.01"), sonuc.getMaksimumIndirim());
    }

    @Test
    void olustur_urunKapsamiStokIdStringeCevrilirVeAdCozulur() {
        Stok stok = Stok.builder().id(5L).ad("Masa").sirketId(1L).build();
        when(stokRepository.findById(5L)).thenReturn(Optional.of(stok));
        when(posKampanyaRepository.save(any(PosKampanya.class))).thenAnswer(inv -> {
            PosKampanya k = inv.getArgument(0);
            k.setId(12L);
            return k;
        });

        PosKampanyaDTO sonuc = service.olustur(PosKampanyaDTO.builder()
                .ad("Masa İndirimi").tur("TUTAR").deger(BigDecimal.TEN)
                .kapsamTuru("URUN").hedefDeger(" 5 ").build(), 1L);

        assertEquals("URUN", sonuc.getKapsamTuru());
        assertEquals("5", sonuc.getHedefDeger());
        assertEquals("Masa", sonuc.getHedefAd());
    }

    @Test
    void olustur_kategoriKapsamindaHedefZorunlu() {
        assertThrows(BusinessException.class, () -> service.olustur(PosKampanyaDTO.builder()
                .ad("Kategori").tur("YUZDE").deger(BigDecimal.TEN)
                .kapsamTuru("KATEGORI").build(), 1L));
    }

    @Test
    void olustur_alXOdeY_gecerliVeGecersizKombinasyonlar() {
        when(posKampanyaRepository.save(any(PosKampanya.class))).thenAnswer(inv -> {
            PosKampanya k = inv.getArgument(0);
            k.setId(13L);
            return k;
        });
        PosKampanyaDTO sonuc = service.olustur(PosKampanyaDTO.builder()
                .ad("3 Al 2 Öde").tur("AL_X_ODE_Y").alAdet(3).odeAdet(2).build(), 1L);
        assertEquals(3, sonuc.getAlAdet());
        assertEquals(2, sonuc.getOdeAdet());
        assertNull(sonuc.getDeger());

        assertThrows(BusinessException.class, () -> service.olustur(PosKampanyaDTO.builder()
                .ad("Hatalı").tur("AL_X_ODE_Y").alAdet(2).odeAdet(2).build(), 1L));
        assertThrows(BusinessException.class, () -> service.olustur(PosKampanyaDTO.builder()
                .ad("Hatalı").tur("AL_X_ODE_Y").alAdet(2).odeAdet(3).build(), 1L));
    }

    @Test
    void olustur_ayniKuponKoduReddedilir() {
        when(posKampanyaRepository.findBySirketIdAndKuponKoduIgnoreCase(1L, "KUPON10"))
                .thenReturn(Optional.of(PosKampanya.builder().id(9L).sirketId(1L).kuponKodu("KUPON10").build()));

        assertThrows(BusinessException.class, () -> service.olustur(
                yuzdeDto().kuponKodu(" kupon10 ").build(), 1L));
        verify(posKampanyaRepository, never()).save(any());
    }

    @Test
    void ayarGetir_kayitYoksaVarsayilanDoner() {
        when(posAyarRepository.findById(1L)).thenReturn(Optional.empty());
        PosAyarDTO dto = service.ayarGetir(1L);
        assertEquals(0, dto.getYoneticiOnayEsigiTutar().compareTo(new BigDecimal("100.00")));
        assertEquals(0, dto.getYoneticiOnayEsigiYuzde().compareTo(new BigDecimal("20.00")));
        assertEquals(0, dto.getIadeOnayEsigiTutar().compareTo(new BigDecimal("1000.00")));
    }

    @Test
    void ayarGuncelle_kaydederVeDogrular() {
        when(posAyarRepository.findById(1L)).thenReturn(Optional.empty());
        when(posAyarRepository.save(any(PosAyar.class))).thenAnswer(inv -> inv.getArgument(0));

        PosAyarDTO sonuc = service.ayarGuncelle(PosAyarDTO.builder()
                .yoneticiOnayEsigiTutar(new BigDecimal("50"))
                .yoneticiOnayEsigiYuzde(BigDecimal.ZERO).build(), 1L);
        assertEquals(0, sonuc.getYoneticiOnayEsigiTutar().compareTo(new BigDecimal("50.00")));
        assertEquals(0, sonuc.getYoneticiOnayEsigiYuzde().compareTo(BigDecimal.ZERO));

        assertThrows(BusinessException.class, () -> service.ayarGuncelle(PosAyarDTO.builder()
                .yoneticiOnayEsigiTutar(new BigDecimal("-1")).build(), 1L));
        assertThrows(BusinessException.class, () -> service.ayarGuncelle(PosAyarDTO.builder()
                .yoneticiOnayEsigiYuzde(new BigDecimal("150")).build(), 1L));
    }
}
