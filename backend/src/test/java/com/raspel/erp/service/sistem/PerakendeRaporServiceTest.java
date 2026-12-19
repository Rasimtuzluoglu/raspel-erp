package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.entity.sube.Sube;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.IadeRepository;
import com.raspel.erp.service.sube.SubeErisimService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerakendeRaporServiceTest {

    @Mock private FaturaRepository faturaRepository;
    @Mock private FaturaKalemRepository faturaKalemRepository;
    @Mock private IadeRepository iadeRepository;
    @Mock private KasaVardiyaRepository vardiyaRepository;
    @Mock private KasaRepository kasaRepository;
    @Mock private SubeRepository subeRepository;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private StokRepository stokRepository;
    @Mock private StokHareketRepository stokHareketRepository;
    @InjectMocks private PerakendeRaporService service;

    private static final SubeErisimService.Kapsam TUMU = SubeErisimService.Kapsam.tumu();

    private Sube sube(long id, String ad) {
        Sube s = new Sube(); s.setId(id); s.setAd(ad); s.setSirketId(1L); s.setAktif(true); return s;
    }

    private Kasa kasa(long id, long subeId, String ad) {
        Kasa k = new Kasa(); k.setId(id); k.setSubeId(subeId); k.setSirketId(1L); k.setAd(ad); return k;
    }

    private Fatura fatura(long id, Long subeId, String durum, String odeme, double tutar) {
        Fatura f = new Fatura();
        f.setId(id); f.setSirketId(1L); f.setSubeId(subeId); f.setFaturaNumarasi("F" + id);
        f.setTarih(LocalDate.of(2026, 12, 15));
        f.setTur(Fatura.FaturaTur.SATIS); f.setDurum(Fatura.FaturaDurum.valueOf(durum));
        f.setGenelToplam(BigDecimal.valueOf(tutar)); f.setOdemeYontemi(odeme);
        f.setOlusturmaTarihi(LocalDateTime.of(2026, 12, 15, 10, 0));
        return f;
    }

    @Test
    void zRaporu_subeKapsamiVeOdemeDagilimi() {
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(kasa(1, 10, "Kasa A"), kasa(2, 20, "Kasa B")));
        when(subeRepository.findBySirketIdOrderByAdAsc(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sube(10, "Merkez"), sube(20, "Depo"))));
        KasaVardiya v1 = KasaVardiya.builder().id(1L).kasaId(1L).sirketId(1L).kullaniciId(7L)
                .acilisZamani(LocalDateTime.of(2026, 12, 15, 8, 0)).kapanisZamani(LocalDateTime.of(2026, 12, 15, 18, 0))
                .durum("KAPALI").acilisSayim(BigDecimal.valueOf(100)).kapanisSayim(BigDecimal.valueOf(90))
                .beklenenNakit(BigDecimal.valueOf(92)).fark(BigDecimal.valueOf(-2)).build();
        KasaVardiya v2 = KasaVardiya.builder().id(2L).kasaId(2L).sirketId(1L).kullaniciId(8L)
                .acilisZamani(LocalDateTime.of(2026, 12, 15, 8, 0)).durum("ACIK")
                .acilisSayim(BigDecimal.TEN).build();
        when(vardiyaRepository.findBySirketIdAndAcilisZamaniBetweenOrderByAcilisZamaniDesc(eq(1L), any(), any()))
                .thenReturn(List.of(v1, v2));
        Fatura f1 = fatura(1, 10L, "KESILDI", "NAKIT", 100);
        f1.setKasaId(1L);
        Fatura f2 = fatura(2, 20L, "KESILDI", "KART", 200);
        f2.setKasaId(2L);
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of(f1, f2));
        Iade i1 = Iade.builder().id(1L).subeId(10L).tutar(BigDecimal.valueOf(10)).durum("TAMAMLANDI").build();
        Iade i2 = Iade.builder().id(2L).subeId(20L).tutar(BigDecimal.valueOf(5)).durum("TAMAMLANDI").build();
        when(iadeRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of(i1, i2));
        when(kullaniciRepository.findAllById(anyCollection())).thenReturn(List.of());

        SubeErisimService.Kapsam kapsam = new SubeErisimService.Kapsam(true, List.of(10L), 10L);
        var z = service.zRaporu(1L, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null, kapsam);

        assertEquals(1, z.getVardiyaSayisi());
        assertEquals("Merkez", z.getVardiyalar().get(0).getSubeAd());
        assertEquals(0, new BigDecimal("100").compareTo(z.getToplamSatis()));
        assertEquals(0, new BigDecimal("100").compareTo(z.getNakit()));
        assertEquals(0, new BigDecimal("10").compareTo(z.getIade()));
        assertEquals(0, new BigDecimal("-2").compareTo(z.getNakitFark()));
    }

    @Test
    void subePerformansi_karMarjiVeSiralama() {
        when(subeRepository.findBySirketIdOrderByAdAsc(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sube(10, "Merkez"), sube(20, "Depo"))));
        Fatura f1 = fatura(1, 10L, "KESILDI", "NAKIT", 100);
        Fatura f2 = fatura(2, 20L, "KESILDI", "KART", 200);
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of(f1, f2));
        FaturaKalem kalem = FaturaKalem.builder().fatura(f1).maliyetTutar(BigDecimal.valueOf(60)).build();
        when(faturaKalemRepository.findByFaturaIdIn(anyCollection())).thenReturn(List.of(kalem));
        when(iadeRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());

        var sonuc = service.subePerformansi(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null, TUMU);

        assertEquals(2, sonuc.size());
        assertEquals(20L, sonuc.get(0).getSubeId());
        assertEquals(0, new BigDecimal("200").compareTo(sonuc.get(0).getCiro()));
        assertEquals(0, new BigDecimal("100").compareTo(sonuc.get(1).getCiro()));
        assertEquals(0, new BigDecimal("40").compareTo(sonuc.get(1).getBrutKar()));
        assertEquals(0, new BigDecimal("40.0").compareTo(sonuc.get(1).getMarjYuzde()));
    }

    @Test
    void stokDevir_gunlukTuketimVeHasarOrani() {
        Stok s = Stok.builder().id(1L).stokKodu("S1").ad("Un").birim("Kg").sirketId(1L)
                .miktar(BigDecimal.TEN).hasarMiktar(BigDecimal.valueOf(2)).build();
        when(stokRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(s));
        when(stokHareketRepository.sonCikisToplamlari(eq(1L), any())).thenReturn(List.of(
                Map.of("stokId", 1L, "toplam", BigDecimal.valueOf(30))));

        var sonuc = service.stokDevir(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30), 30);

        assertEquals(1, sonuc.size());
        assertEquals(0, new BigDecimal("1.00").compareTo(sonuc.get(0).getGunlukTuketim()));
        assertEquals(0, new BigDecimal("10.0").compareTo(sonuc.get(0).getDevirGun()));
        assertEquals(0, new BigDecimal("16.7").compareTo(sonuc.get(0).getHasarOrani()));
    }

    @Test
    void kampanyaSadakat_toplamlar() {
        Fatura f = fatura(1, 10L, "KESILDI", "NAKIT", 100);
        f.setKampanyaIndirimi(BigDecimal.TEN); f.setHediyeCekiTutari(BigDecimal.valueOf(5));
        f.setSadakatKullanilanPuan(BigDecimal.valueOf(3)); f.setSadakatKazanilanPuan(BigDecimal.valueOf(8));
        f.setDegisimKrediTutari(BigDecimal.valueOf(2));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of(f));

        var sonuc = service.kampanyaSadakat(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null, TUMU);

        assertEquals(1, sonuc.getFaturaSayisi());
        assertEquals(1, sonuc.getEtkilenenFaturaSayisi());
        assertEquals(0, new BigDecimal("10").compareTo(sonuc.getKampanyaIndirimi()));
        assertEquals(0, new BigDecimal("100").compareTo(sonuc.getToplamCiro()));
        assertEquals(0, new BigDecimal("80").compareTo(sonuc.getNetEtki()));
        assertEquals(0, new BigDecimal("20.0").compareTo(sonuc.getIndirimOrani()));
    }

    @Test
    void kasiyerPerformansi_vardiyaVeSatisBirlestirir() {
        when(kasaRepository.findBySirketIdOrderByAd(1L)).thenReturn(List.of(kasa(1, 10, "Kasa A")));
        KasaVardiya v = KasaVardiya.builder().id(1L).kasaId(1L).sirketId(1L).kullaniciId(7L)
                .acilisZamani(LocalDateTime.of(2026, 12, 15, 8, 0)).durum("KAPALI")
                .acilisSayim(BigDecimal.valueOf(100)).kapanisSayim(BigDecimal.valueOf(90))
                .fark(BigDecimal.valueOf(-2)).build();
        when(vardiyaRepository.findBySirketIdAndAcilisZamaniBetweenOrderByAcilisZamaniDesc(eq(1L), any(), any()))
                .thenReturn(List.of(v));
        Fatura satis = fatura(1, 10L, "KESILDI", "NAKIT", 150); satis.setOlusturanKullaniciId(7L);
        Fatura iptal = fatura(2, 10L, "IPTAL", "NAKIT", 50); iptal.setOlusturanKullaniciId(7L);
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of(satis, iptal));
        when(kullaniciRepository.findAllById(anyCollection())).thenReturn(List.of());

        var sonuc = service.kasiyerPerformans(1L, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null, TUMU);

        assertEquals(1, sonuc.size());
        assertEquals(1, sonuc.get(0).getVardiyaSayisi());
        assertEquals(1, sonuc.get(0).getSatisAdedi());
        assertEquals(0, new BigDecimal("150").compareTo(sonuc.get(0).getSatisToplam()));
        assertEquals(0, new BigDecimal("-2").compareTo(sonuc.get(0).getNakitFark()));
        assertEquals(1, sonuc.get(0).getIptalAdedi());
    }

    @Test
    void yetkisizSubeParametresiReddedilirVearalikDogrulanir() {
        SubeErisimService.Kapsam kapsam = new SubeErisimService.Kapsam(true, List.of(10L), 10L);
        assertThrows(AccessDeniedException.class,
                () -> service.zRaporu(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), 20L, kapsam));
        assertThrows(BusinessException.class,
                () -> service.zRaporu(1L, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1), null, TUMU));
    }
}
