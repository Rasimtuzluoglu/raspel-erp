package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.dto.sistem.AnomaliOzetDTO;
import com.raspel.erp.dto.sistem.AnomaliSayfaDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnomaliGelenKutusuServiceTest {

    @Mock private AnomaliTespitEngine tespitEngine;
    @Mock private AnomaliDurumService durumService;
    @Mock private AnomaliAtamaService atamaService;
    @InjectMocks private AnomaliGelenKutusuService gelenKutusuService;

    private List<AnomaliDTO> ornekler() {
        return List.of(
                AnomaliDTO.builder().id("a1").tur("MUKERRER_FATURA").seviye("YUKSEK")
                        .durum(null).cariId(1L).cariAd("Acme").tutar(java.math.BigDecimal.valueOf(100))
                        .tespitTarihi(LocalDateTime.now()).build(),
                AnomaliDTO.builder().id("a2").tur("YUKSEK_TUTAR").seviye("DUSUK")
                        .durum("INCELENDI").cariId(2L).cariAd("Beta").tutar(java.math.BigDecimal.valueOf(200))
                        .tespitTarihi(LocalDateTime.now()).build(),
                AnomaliDTO.builder().id("a3").tur("MUKERRER_FATURA").seviye("YUKSEK")
                        .durum("YOK_SAYILDI")
                        .cariId(3L).cariAd("Gamma").tutar(java.math.BigDecimal.valueOf(300))
                        .tespitTarihi(LocalDateTime.now()).build(),
                AnomaliDTO.builder().id("a4").tur("MUKERRER_ODEME").seviye("YUKSEK")
                        .snoozeUntil(LocalDateTime.now().plusDays(2))
                        .cariId(4L).cariAd("Delta").tutar(java.math.BigDecimal.valueOf(400))
                        .tespitTarihi(LocalDateTime.now()).build()
        );
    }

    @Test
    void ozet_ertelenenVeGizlenenleriAyirir() {
        when(tespitEngine.anomalileriTara(1L)).thenReturn(ornekler());

        AnomaliOzetDTO ozet = gelenKutusuService.ozet(1L);

        assertEquals(4, ozet.getToplam());
        assertEquals(1, ozet.getAcik());
        assertEquals(1, ozet.getIncelendi());
        assertEquals(1, ozet.getGizlenen());
        assertEquals(1, ozet.getErtelenen());
        assertEquals(1, ozet.getYuksek());
    }

    @Test
    void filtrele_aktifVeSeviyeFiltresiUygular() {
        when(tespitEngine.anomalileriTara(1L)).thenReturn(ornekler());

        List<AnomaliDTO> sonuc = gelenKutusuService.filtrele(1L, "AKTIF", "YUKSEK", null, null, null);

        assertEquals(1, sonuc.size());
        assertEquals("a1", sonuc.get(0).getId());
    }

    @Test
    void vaka_sayfaDisiUyeleriVeDurumSayilariniDoner() {
        when(tespitEngine.anomalileriTara(1L)).thenReturn(ornekler());

        var vaka = gelenKutusuService.vaka(1L, "mukerrer_fatura", 1L);

        assertEquals(1, vaka.getAdet());
        assertEquals("MUKERRER_FATURA", vaka.getTur());
        assertEquals("Acme", vaka.getCariAd());
        assertEquals(1, vaka.getAcik());
        assertEquals(0, vaka.getErtelenen());
        assertEquals(java.math.BigDecimal.valueOf(100), vaka.getToplamTutar());
        assertEquals("a1", vaka.getUyeler().get(0).getId());
    }

    @Test
    void vaka_cariIdYoksaCariBaglantisiOlmayanUyeleriGetirir() {
        when(tespitEngine.anomalileriTara(1L)).thenReturn(List.of(
                AnomaliDTO.builder().id("b1").tur("MUKERRER_ODEME").seviye("ORTA").cariId(null).build(),
                AnomaliDTO.builder().id("b2").tur("MUKERRER_ODEME").seviye("ORTA").cariId(9L).build()
        ));

        var vaka = gelenKutusuService.vaka(1L, "MUKERRER_ODEME", null);

        assertEquals(1, vaka.getAdet());
        assertEquals("b1", vaka.getUyeler().get(0).getId());
    }

    @Test
    void vaka_bosTurdeHataVerir() {
        org.junit.jupiter.api.Assertions.assertThrows(
                com.raspel.erp.exception.BusinessException.class,
                () -> gelenKutusuService.vaka(1L, "  ", null));
    }

    @Test
    void sayfa_sayfalamaVeToplamDoner() {
        when(tespitEngine.anomalileriTara(1L)).thenReturn(ornekler());

        AnomaliSayfaDTO sayfa = gelenKutusuService.sayfa(1L, "TUMU", null, null, null, null, 0, 2);

        assertEquals(4, sayfa.getTotalElements());
        assertEquals(2, sayfa.getTotalPages());
        assertEquals(2, sayfa.getContent().size());
        assertEquals(0, sayfa.getPage());
    }
}
