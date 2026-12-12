package com.raspel.erp.service.ik;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ik.BordroHesaplamaDTO;
import com.raspel.erp.entity.ik.BordroAyar;
import com.raspel.erp.entity.ik.MaasBordro;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.ik.BordroAyarRepository;
import com.raspel.erp.repository.ik.MaasBordroRepository;
import com.raspel.erp.repository.ik.PersonelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BordroHesaplamaServiceTest {

    @Mock private BordroAyarRepository bordroAyarRepository;
    @Mock private PersonelRepository personelRepository;
    @Mock private MaasBordroRepository maasBordroRepository;
    @Mock private TenantChecker tenantChecker;

    private BordroHesaplamaService servis;

    private BordroAyar ayar() {
        return BordroAyar.builder()
                .id(1L).sirketId(1L).yil(2026)
                .asgariUcret(new BigDecimal("20000"))
                .sgkIsciOrani(new BigDecimal("14"))
                .issizlikIsciOrani(new BigDecimal("1"))
                .sgkIsverenOrani(new BigDecimal("20.50"))
                .issizlikIsverenOrani(new BigDecimal("2"))
                .damgaOrani(new BigDecimal("0.759"))
                .gelirVergisiDilimleri("[{\"limit\":158000,\"oran\":15},{\"limit\":null,\"oran\":20}]")
                .build();
    }

    @BeforeEach
    void kur() {
        servis = new BordroHesaplamaService(bordroAyarRepository, personelRepository,
                maasBordroRepository, tenantChecker, new ObjectMapper());
    }

    // --- REDTEAM (Wave 2.3): ayar kaydinda dogrulama eksikti ---

    private BordroAyar ayarDeger(BigDecimal sgk, String dilimler) {
        return BordroAyar.builder()
                .yil(2026).asgariUcret(new BigDecimal("20000"))
                .sgkIsciOrani(sgk).damgaOrani(new BigDecimal("0.759"))
                .gelirVergisiDilimleri(dilimler)
                .build();
    }

    @Test
    void ayarKaydet_negatifSgkOraniniReddeder() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("-14"), null)));
        assertTrue(hata.getMessage().contains("0 ile 100"));
    }

    @Test
    void ayarKaydet_yuzdenBuyukOraniReddeder() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("140"), null)));
        assertTrue(hata.getMessage().contains("0 ile 100"));
    }

    @Test
    void ayarKaydet_negatifDamgaOraniniReddeder() {
        var ayar = BordroAyar.builder()
                .yil(2026).asgariUcret(new BigDecimal("20000"))
                .sgkIsciOrani(new BigDecimal("14"))
                .damgaOrani(new BigDecimal("-0.759"))
                .build();
        var hata = assertThrows(BusinessException.class, () -> servis.ayarKaydet(1L, ayar));
        assertTrue(hata.getMessage().contains("Damga"));
    }

    /** Bozuk JSON sessizce herkese %15 uyguluyordu; kayıt anında reddedilmeli. */
    @Test
    void ayarKaydet_bozukDilimJsoniniReddeder() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("14"), "{bozuk json")));
        assertTrue(hata.getMessage().contains("JSON"));
    }

    @Test
    void ayarKaydet_azalanDilimLimitleriniReddeder() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("14"),
                        "[{\"limit\":300000,\"oran\":15},{\"limit\":158000,\"oran\":20}]")));
        assertTrue(hata.getMessage().contains("küçükten büyüğe"));
    }

    @Test
    void ayarKaydet_limitSadeceSonDilimdeBosOlabilir() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("14"),
                        "[{\"limit\":null,\"oran\":15},{\"limit\":158000,\"oran\":20}]")));
        assertTrue(hata.getMessage().contains("son dilim"));
    }

    @Test
    void ayarKaydet_dilimOraniYuzdenBuyukseReddeder() {
        var hata = assertThrows(BusinessException.class, () ->
                servis.ayarKaydet(1L, ayarDeger(new BigDecimal("14"),
                        "[{\"limit\":158000,\"oran\":150}]")));
        assertTrue(hata.getMessage().contains("0 ile 100"));
    }

    @Test
    void ayarKaydet_gecerliAyarKaydedilir() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.empty());
        when(bordroAyarRepository.save(any(BordroAyar.class))).thenAnswer(i -> i.getArgument(0));

        var sonuc = servis.ayarKaydet(1L, ayarDeger(new BigDecimal("14"),
                "[{\"limit\":158000,\"oran\":15},{\"limit\":null,\"oran\":20}]"));

        assertEquals(0, sonuc.getSgkIsciOrani().compareTo(new BigDecimal("14")));
    }

    // =====================================================================
    // Gelir vergisi matrahı ve asgari ücret istisnası (mevzuat)
    //
    // HATA: asgari ücret istisnası hem matrahtan düşülüyor hem de hesaplanan
    // vergiden indiriliyordu (çift istisna) -> eksik vergi, fazla net ve
    // düşük kaydedilen matrah nedeniyle yıl boyunca büyüyen kümülatif sapma.
    //
    // Parametreler (ayar()): asgari ücret 20.000, SGK işçi %14 + işsizlik
    // işçi %1 = %15, damga %0,759, dilimler 158.000'e kadar %15, üstü %20.
    //
    //   SGK işçi   = brüt x 0,15
    //   matrah     = brüt - SGK işçi                 (asgari ücret DÜŞÜLMEZ)
    //   GV         = dilim(kümülatif + matrah) - dilim(kümülatif)
    //                - AU_GV
    //   AU matrah  = 20.000 - 20.000x0,15 = 17.000
    //   AU_GV      = dilim(kümülatif + 17.000) - dilim(kümülatif)
    //                (ilk dilimde 17.000 x %15 = 2.550)
    //   damga      = max(0, brüt - 20.000) x %0,759
    //   net        = brüt - SGK - GV - damga
    // =====================================================================

    /** Senaryo 1: asgari ücretli. İstisna vergiyi tam kapatır; net = brüt - SGK. */
    @Test
    void hesapla_asgariUcretliTamIstisna() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .yil(2026).brutMaas(new BigDecimal("20000")).build(), 1L);

        // SGK: 20.000 x %15 = 3.000; matrah: 20.000 - 3.000 = 17.000
        assertEquals(0, sonuc.getSgkIsciKesintisi().compareTo(new BigDecimal("3000.00")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("17000.00")));
        // GV: 2.550 (matrahın vergisi) - 2.550 (asgari ücret istisnası) = 0
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("0.00")));
        // Damga: (20.000 - 20.000) x %0,759 = 0
        assertEquals(0, sonuc.getDamgaVergisi().compareTo(new BigDecimal("0.00")));
        assertEquals(0, sonuc.getToplamKesinti().compareTo(new BigDecimal("3000.00")));
        // Net: brüt - SGK = 20.000 - 3.000 = 17.000
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("17000.00")));
        // İşveren maliyeti: 20.000 + %22,5 = 24.500
        assertEquals(0, sonuc.getIsverenMaliyeti().compareTo(new BigDecimal("24500.00")));
    }

    /** Senaryo 2: 2x asgari ücret. İstisna yalnız asgari ücret kadar; üstü vergilenir. */
    @Test
    void hesapla_ikiKatAsgariUcrettePozitifGelirVergisi() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .yil(2026).brutMaas(new BigDecimal("40000")).build(), 1L);

        // SGK: 6.000; matrah: 40.000 - 6.000 = 34.000
        assertEquals(0, sonuc.getSgkIsciKesintisi().compareTo(new BigDecimal("6000.00")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("34000.00")));
        // GV: 34.000 x %15 (5.100) - 17.000 x %15 (2.550) = 2.550
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("2550.00")));
        // Damga: 20.000 x %0,759 = 151,80
        assertEquals(0, sonuc.getDamgaVergisi().compareTo(new BigDecimal("151.80")));
        // Toplam kesinti: 6.000 + 2.550 + 151,80 = 8.701,80
        assertEquals(0, sonuc.getToplamKesinti().compareTo(new BigDecimal("8701.80")));
        // Net: 40.000 - 8.701,80 = 31.298,20
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("31298.20")));
        // İşveren maliyeti: 40.000 + %22,5 = 49.000
        assertEquals(0, sonuc.getIsverenMaliyeti().compareTo(new BigDecimal("49000.00")));
    }

    /** Asgari ücret üstü brüt (tek dilim içinde) vergi hesabı. */
    @Test
    void hesapla_asgariUcretUstuBrutteVergiHesaplanir() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .yil(2026).brutMaas(new BigDecimal("60000")).build(), 1L);

        // SGK: 9.000; matrah: 51.000
        assertEquals(0, sonuc.getSgkIsciKesintisi().compareTo(new BigDecimal("9000.00")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("51000.00")));
        // GV: 51.000 x %15 = 7.650 - 2.550 = 5.100
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("5100.00")));
        // Damga: 40.000 x %0,759 = 303,60
        assertEquals(0, sonuc.getDamgaVergisi().compareTo(new BigDecimal("303.60")));
        assertEquals(0, sonuc.getToplamKesinti().compareTo(new BigDecimal("14403.60")));
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("45596.40")));
    }

    /** Senaryo 3: kümülatif matrah bir üst dilime geçer; dilim farkı doğru olmalı. */
    @Test
    void hesapla_dilimGecisindeFarkDogruHesaplanir() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .yil(2026).brutMaas(new BigDecimal("43000")).kumulatifMatrah(new BigDecimal("150000"))
                .build(), 1L);

        // SGK: 6.450; matrah: 43.000 - 6.450 = 36.550 (istisna düşülmez)
        assertEquals(0, sonuc.getSgkIsciKesintisi().compareTo(new BigDecimal("6450.00")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        // GV: dilim(186.550) - dilim(150.000)
        //   = [158.000x15% + 28.550x20%] - [150.000x15%]
        //   = (23.700 + 5.710) - 22.500 = 6.910
        // AU_GV: dilim(167.000) - dilim(150.000)
        //   = [8.000x15% + 9.000x20%] = 1.200 + 1.800 = 3.000
        // GV: 6.910 - 3.000 = 3.910
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("3910.00")));
        // Damga: 23.000 x %0,759 = 174,57
        assertEquals(0, sonuc.getDamgaVergisi().compareTo(new BigDecimal("174.57")));
        // Toplam kesinti: 6.450 + 3.910 + 174,57 = 10.534,57
        assertEquals(0, sonuc.getToplamKesinti().compareTo(new BigDecimal("10534.57")));
        // Net: 43.000 - 10.534,57 = 32.465,43
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("32465.43")));
    }

    /** Senaryo 4: yıl ortası işe giriş; kümülatif sıfırdan başlar. */
    @Test
    void hesapla_yilOrtasiIseGiristeKumulatifSifirdanBaslar() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(
                Personel.builder().id(5L).sirketId(1L).ad("A").soyad("B").build()));
        when(maasBordroRepository.kumulatifMatrah(1L, 5L, 2026, 8)).thenReturn(BigDecimal.ZERO);

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .personelId(5L).yil(2026).ay(8).brutMaas(new BigDecimal("43000")).build(), 1L);

        assertEquals(0, sonuc.getKumulatifMatrah().compareTo(new BigDecimal("0")));
        // Matrah: 36.550; GV: 36.550x%15 (5.482,50) - 2.550 = 2.932,50
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("2932.50")));
        // Net: 43.000 - 6.450 - 2.932,50 - 174,57 = 33.442,93
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("33442.93")));
        verify(maasBordroRepository).kumulatifMatrah(1L, 5L, 2026, 8);
    }

    @Test
    void hesapla_kumulatifVerilmezseOncekiAylardanToplar() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(
                Personel.builder().id(5L).sirketId(1L).ad("A").soyad("B").build()));
        when(maasBordroRepository.kumulatifMatrah(1L, 5L, 2026, 8)).thenReturn(new BigDecimal("100000"));

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .personelId(5L).yil(2026).ay(8).brutMaas(new BigDecimal("43000")).build(), 1L);

        assertEquals(0, sonuc.getKumulatifMatrah().compareTo(new BigDecimal("100000")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        verify(maasBordroRepository).kumulatifMatrah(1L, 5L, 2026, 8);
    }

    /** Ayar yoksa kaydetmeden varsayılan parametrelerle hesaplanır (yan etki yok). */
    @Test
    void hesapla_ayarYokkenVarsayilanlaHesaplarVeKaydetmez() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.empty());

        var sonuc = servis.hesapla(BordroHesaplamaDTO.builder()
                .yil(2026).brutMaas(new BigDecimal("43000")).build(), 1L);

        // Varsayılan asgari ücret 0 -> istisna yok; SGK %15, damga %0,759 uygulanır.
        assertEquals(0, sonuc.getSgkIsciKesintisi().compareTo(new BigDecimal("6450.00")));
        assertEquals(0, sonuc.getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        assertEquals(0, sonuc.getGelirVergisi().compareTo(new BigDecimal("5482.50")));
        assertEquals(0, sonuc.getDamgaVergisi().compareTo(new BigDecimal("326.37")));
        assertEquals(0, sonuc.getNetMaas().compareTo(new BigDecimal("30741.13")));
        assertNotNull(sonuc.getAciklama());
        verify(bordroAyarRepository, never()).save(any(BordroAyar.class));
    }

    @Test
    void topluUret_kumulatifMatrahiKullanirVeIstisnasizMatrahiKaydeder() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));
        var p = Personel.builder()
                .id(5L).sirketId(1L).ad("A").soyad("B").maas(new BigDecimal("43000")).build();
        when(personelRepository.findBySirketIdAndAktifTrue(1L)).thenReturn(List.of(p));
        when(maasBordroRepository.existsBySirketIdAndYilAndAyAndPersonelId(1L, 2026, 8, 5L)).thenReturn(false);
        when(maasBordroRepository.kumulatifMatrah(1L, 5L, 2026, 8)).thenReturn(new BigDecimal("150000"));
        when(maasBordroRepository.save(any(MaasBordro.class))).thenAnswer(inv -> inv.getArgument(0));

        var sonuc = servis.topluUret(1L, 2026, 8);

        assertEquals(1, sonuc.get("uretilen"));
        verify(maasBordroRepository).kumulatifMatrah(1L, 5L, 2026, 8);

        ArgumentCaptor<MaasBordro> kayit = ArgumentCaptor.forClass(MaasBordro.class);
        verify(maasBordroRepository).save(kayit.capture());
        // Kaydedilen matrah istisnasız 36.550 olmalı (çift istisnalı 19.550 değil),
        // aksi halde sonraki ayların kümülatif matrahı düşük kalır.
        assertEquals(0, kayit.getValue().getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        assertEquals(0, kayit.getValue().getNetMaas().compareTo(new BigDecimal("32465.43")));
    }

    /** Senaryo 5: ikinci ay hesabı, ilk ayın istisnasız matrahını kümülatife taşır. */
    @Test
    void topluUret_ikinciAyaIlkAyinMatrahiniTasir() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));
        var p = Personel.builder()
                .id(5L).sirketId(1L).ad("A").soyad("B").maas(new BigDecimal("43000")).build();
        when(personelRepository.findBySirketIdAndAktifTrue(1L)).thenReturn(List.of(p));
        when(maasBordroRepository.existsBySirketIdAndYilAndAyAndPersonelId(eq(1L), eq(2026), anyInt(), eq(5L)))
                .thenReturn(false);
        when(maasBordroRepository.save(any(MaasBordro.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. ay: kümülatif yok -> matrah 43.000 - 6.450 = 36.550
        when(maasBordroRepository.kumulatifMatrah(1L, 5L, 2026, 1)).thenReturn(BigDecimal.ZERO);
        servis.topluUret(1L, 2026, 1);
        ArgumentCaptor<MaasBordro> ilkAy = ArgumentCaptor.forClass(MaasBordro.class);
        verify(maasBordroRepository).save(ilkAy.capture());
        BigDecimal ilkAyMatrah = ilkAy.getValue().getGelirVergisiMatrahi();
        assertEquals(0, ilkAyMatrah.compareTo(new BigDecimal("36550.00")));
        // GV: 36.550 x %15 (5.482,50) - 2.550 = 2.932,50
        // Net: 43.000 - 6.450 - 2.932,50 - 174,57 = 33.442,93
        assertEquals(0, ilkAy.getValue().getNetMaas().compareTo(new BigDecimal("33442.93")));

        // 2. ay: önceki ayın matrahı kümülatife girmeli.
        when(maasBordroRepository.kumulatifMatrah(1L, 5L, 2026, 2)).thenReturn(ilkAyMatrah);
        servis.topluUret(1L, 2026, 2);
        verify(maasBordroRepository).kumulatifMatrah(1L, 5L, 2026, 2);
        ArgumentCaptor<MaasBordro> tumKayitlar = ArgumentCaptor.forClass(MaasBordro.class);
        verify(maasBordroRepository, times(2)).save(tumKayitlar.capture());

        MaasBordro ikinciAy = tumKayitlar.getAllValues().get(1);
        assertEquals(2, ikinciAy.getAy());
        // İkinci ay matrahı da istisnasız 36.550; kümülatif toplam 73.100 (hâlâ %15 diliminde).
        assertEquals(0, ikinciAy.getGelirVergisiMatrahi().compareTo(new BigDecimal("36550.00")));
        assertEquals(0, ikinciAy.getNetMaas().compareTo(new BigDecimal("33442.93")));
    }

    @Test
    void topluOnizleme_durumlariBelirler() {
        when(bordroAyarRepository.findBySirketIdAndYil(1L, 2026)).thenReturn(Optional.of(ayar()));
        var p1 = Personel.builder().id(5L).sirketId(1L).ad("A").soyad("B").maas(new BigDecimal("43000")).build();
        var p2 = Personel.builder().id(6L).sirketId(1L).ad("C").soyad("D").maas(BigDecimal.ZERO).build();
        var p3 = Personel.builder().id(7L).sirketId(1L).ad("E").soyad("F").maas(new BigDecimal("50000")).build();
        when(personelRepository.findBySirketIdAndAktifTrue(1L)).thenReturn(List.of(p1, p2, p3));
        when(maasBordroRepository.existsBySirketIdAndYilAndAyAndPersonelId(eq(1L), eq(2026), eq(8), anyLong()))
                .thenAnswer(inv -> Long.valueOf(7L).equals(inv.getArgument(3)));
        when(maasBordroRepository.kumulatifMatrah(eq(1L), anyLong(), eq(2026), eq(8))).thenReturn(BigDecimal.ZERO);

        var sonuc = servis.topluOnizleme(1L, 2026, 8);

        assertEquals(3, sonuc.size());
        assertEquals("UYGUN", sonuc.get(0).getDurum());
        assertEquals("MAAS_YOK", sonuc.get(1).getDurum());
        assertEquals("ZATEN_VAR", sonuc.get(2).getDurum());
        assertNotNull(sonuc.get(0).getNetMaas());
    }
}
