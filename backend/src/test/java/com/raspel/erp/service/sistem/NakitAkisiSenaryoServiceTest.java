package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AiConfigDTO;
import com.raspel.erp.dto.sistem.NakitAkisiProjeksiyonDTO;
import com.raspel.erp.dto.sistem.NakitAkisiSenaryoIstek;
import com.raspel.erp.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NakitAkisiSenaryoServiceTest {

    @Mock private RaporService raporService;
    @Mock private AiConfigService aiConfigService;
    @Mock private LlmClientService llmClientService;
    @Mock private AiMaliyetKontrolService aiMaliyetKontrolService;
    @Mock private SohbetHizSiniri hizSiniri;
    private NakitAkisiSenaryoService service;

    @BeforeEach
    void setUp() {
        service = new NakitAkisiSenaryoService(raporService, aiConfigService, llmClientService,
                aiMaliyetKontrolService, hizSiniri);
    }

    private NakitAkisiProjeksiyonDTO baz(int gun) {
        LocalDate bugun = LocalDate.of(2026, 12, 19);
        List<NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO> gunler = new ArrayList<>();
        BigDecimal kumulatif = new BigDecimal("1000.00");
        for (int i = 0; i <= gun; i++) {
            BigDecimal giris = i == 5 ? new BigDecimal("500.00") : BigDecimal.ZERO;
            BigDecimal cikis = i == 10 ? new BigDecimal("400.00") : BigDecimal.ZERO;
            kumulatif = kumulatif.add(giris).subtract(cikis);
            gunler.add(NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO.builder()
                    .tarih(bugun.plusDays(i)).beklenenGiris(giris).beklenenCikis(cikis)
                    .netAkis(giris.subtract(cikis)).kumulatifBakiye(kumulatif)
                    .aciklama("x").build());
        }
        return NakitAkisiProjeksiyonDTO.builder()
                .baslangicBakiyesi(new BigDecimal("1000.00"))
                .toplamBeklenenGiris(new BigDecimal("500.00"))
                .toplamBeklenenCikis(new BigDecimal("400.00"))
                .tahminiBitisBakiyesi(kumulatif)
                .projeksiyonGunu(gun).gunlukAkis(gunler).build();
    }

    @Test
    void aiYorumKapaliSenaryoDeterministikHesaplanir() {
        when(raporService.nakitAkisiProjeksiyonu(30, 1L)).thenReturn(baz(30));

        var istek = NakitAkisiSenaryoIstek.builder()
                .gunSayisi(30).satisDegisimYuzde(new BigDecimal("10"))
                .tahsilatOrani(new BigDecimal("80")).tahsilatVadesiGun(2)
                .odemeErtelemeGun(1).ekAylikGider(new BigDecimal("30.00"))
                .tekSeferlikYatirim(new BigDecimal("100.00")).aiYorum(true).build();
        var sonuc = service.hesapla(1L, 2L, istek);

        assertEquals(30, sonuc.getGunSayisi());
        assertEquals(0, sonuc.getBaslangicBakiyesi().compareTo(new BigDecimal("1000.00")));
        // 500 giriş * 1.10 * 0.80 = 440; gün 5+2=7'ye kayar
        assertEquals(0, sonuc.getSenaryoToplamGiris().compareTo(new BigDecimal("440.00")));
        // 400 çıkış + son günü pencere dışına kayan 30 gün * 1.00 ek gider + 100 yatırım = 530
        assertEquals(0, sonuc.getSenaryoToplamCikis().compareTo(new BigDecimal("530.00")));
        // bitiş: 1000 + 440 - 530 = 910
        assertEquals(0, sonuc.getSenaryoBitisBakiyesi().compareTo(new BigDecimal("910.00")));
        // baz bitiş 1100 -> net etki -190
        assertEquals(0, sonuc.getNetEtki().compareTo(new BigDecimal("-190.00")));
        assertEquals(0, sonuc.getSenaryoNegatifGunSayisi());
        assertEquals("KURAL", sonuc.getYorumKaynagi());
        assertNotNull(sonuc.getAiYorum());
        assertTrue(sonuc.getAiYorum().contains("910,00"));
        verifyNoInteractions(llmClientService);
        verify(hizSiniri).kontrolEt(eq("nakit-senaryo:2"), eq(10), eq(60_000L), anyString());
    }

    @Test
    void aiYapilandirilmissaYorumLlmIleUretilirVeMaliyetKaydedilir() {
        when(raporService.nakitAkisiProjeksiyonu(7, 1L)).thenReturn(baz(7));
        when(aiConfigService.getConfig(1L)).thenReturn(AiConfigDTO.builder()
                .provider("OPENAI").model("gpt-4o").aktif(true).durum("AKTIF").build());
        when(aiConfigService.getDecryptedKey(1L)).thenReturn("key");
        when(llmClientService.sendQuery(eq("OPENAI"), eq("gpt-4o"), eq("key"), anyString(), anyString()))
                .thenReturn("Senaryo nakit dengesini koruyor; tahsilat vadesi kısa.");
        when(aiMaliyetKontrolService.kaydet(eq(1L), eq(2L), eq("NAKIT_AKISI_SENARYO"), eq("gpt-4o"),
                anyString(), anyString(), eq(true), anyString())).thenReturn(new BigDecimal("0.0120"));

        var sonuc = service.hesapla(1L, 2L, NakitAkisiSenaryoIstek.builder()
                .gunSayisi(7).aiYorum(true).build());

        assertEquals("LLM", sonuc.getYorumKaynagi());
        assertEquals("Senaryo nakit dengesini koruyor; tahsilat vadesi kısa.", sonuc.getAiYorum());
        assertEquals(0, sonuc.getTahminiMaliyet().compareTo(new BigDecimal("0.0120")));
        verify(hizSiniri).kontrolEt(eq("nakit-senaryo:2"), eq(10), eq(60_000L), anyString());
    }

    @Test
    void aiButcesiDoluncaKuralTabanliYorumaDuser() {
        when(raporService.nakitAkisiProjeksiyonu(7, 1L)).thenReturn(baz(7));
        when(aiConfigService.getConfig(1L)).thenReturn(AiConfigDTO.builder()
                .provider("OPENAI").model("gpt-4o").aktif(true).durum("AKTIF").build());
        doThrow(new BusinessException("AI_AYLIK_BUTCE", "Aylık AI maliyet bütçesi tükendi"))
                .when(aiMaliyetKontrolService).kontrolEt(1L, 2L, "NAKIT_AKISI_SENARYO");

        var sonuc = service.hesapla(1L, 2L, NakitAkisiSenaryoIstek.builder()
                .gunSayisi(7).aiYorum(true).build());

        assertEquals("KURAL", sonuc.getYorumKaynagi());
        assertNotNull(sonuc.getMaliyetUyarisi());
        assertTrue(sonuc.getMaliyetUyarisi().contains("bütçesi"));
        verifyNoInteractions(llmClientService);
    }

    @Test
    void negatifBakiyeUyarisiUretilir() {
        when(raporService.nakitAkisiProjeksiyonu(7, 1L)).thenReturn(baz(7));
        var sonuc = service.hesapla(1L, 2L, NakitAkisiSenaryoIstek.builder()
                .gunSayisi(7).ekAylikGider(new BigDecimal("30000.00"))
                .tekSeferlikYatirim(new BigDecimal("2000.00")).aiYorum(false).build());

        assertTrue(sonuc.getSenaryoNegatifGunSayisi() > 0);
        assertNotNull(sonuc.getSenaryoMinimumTarihi());
        assertTrue(sonuc.getUyarilar().stream().anyMatch(u -> u.contains("negatif")));
        assertEquals("YOK", sonuc.getYorumKaynagi());
        assertNull(sonuc.getAiYorum());
    }
}
