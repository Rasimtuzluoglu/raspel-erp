package com.raspel.erp.service;

import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.PosVardiyaAcilisRequest;
import com.raspel.erp.dto.finans.PosVardiyaDTO;
import com.raspel.erp.dto.finans.PosVardiyaKapatRequest;
import com.raspel.erp.dto.finans.PosVardiyaKupurDTO;
import com.raspel.erp.dto.finans.PosVardiyaNakitRequest;
import com.raspel.erp.dto.finans.PosVardiyaRaporDTO;
import com.raspel.erp.entity.finans.Kasa;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.raspel.erp.repository.finans.KasaRepository;
import com.raspel.erp.repository.finans.KasaVardiyaKupurRepository;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.service.finans.PosVardiyaService;
import com.raspel.erp.service.sistem.AuditLogService;
import com.raspel.erp.service.sistem.DonemService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PosVardiyaServiceTest {

    @Mock private KasaVardiyaRepository vardiyaRepository;
    @Mock private KasaVardiyaKupurRepository kupurRepository;
    @Mock private KasaRepository kasaRepository;
    @Mock private KasaHareketRepository kasaHareketRepository;
    @Mock private FaturaRepository faturaRepository;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private TenantChecker tenantChecker;
    @Mock private DonemService donemService;
    @Mock private CacheYardimci cacheYardimci;
    @Mock private AuditLogService auditLogService;
    @Mock private com.raspel.erp.service.finans.DovizKurYardimcisi dovizKurYardimcisi;
    @InjectMocks private PosVardiyaService service;

    private Kasa kasa(Long id, BigDecimal bakiye) {
        Kasa k = new Kasa();
        k.setId(id);
        k.setAd("Merkez Kasa");
        k.setBakiye(bakiye);
        k.setSirketId(1L);
        return k;
    }

    private KasaVardiya vardiya(Long id, String durum, BigDecimal acilis, LocalDateTime acilisZaman) {
        return KasaVardiya.builder()
                .id(id).kasaId(1L).sirketId(1L).kullaniciId(7L)
                .acilisZamani(acilisZaman).durum(durum).acilisSayim(acilis).build();
    }

    @Test
    void ac_kupurListesindenAcilisSayimiHesaplar() {
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));
        when(vardiyaRepository.existsByKasaIdAndDurum(1L, "ACIK")).thenReturn(false);
        when(vardiyaRepository.save(any(KasaVardiya.class))).thenAnswer(inv -> {
            KasaVardiya v = inv.getArgument(0);
            v.setId(10L);
            return v;
        });
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("ACILIS"))).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("KAPANIS"))).thenReturn(List.of());
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));

        PosVardiyaAcilisRequest req = PosVardiyaAcilisRequest.builder()
                .kasaId(1L)
                .kupurler(List.of(
                        PosVardiyaKupurDTO.builder().kupur(new BigDecimal("200")).adet(2).build(),
                        PosVardiyaKupurDTO.builder().kupur(new BigDecimal("100")).adet(1).build()))
                .build();

        PosVardiyaDTO sonuc = service.ac(1L, 7L, req);

        assertEquals(0, sonuc.getAcilisSayim().compareTo(new BigDecimal("500")));
        assertEquals("ACIK", sonuc.getDurum());
        verify(kupurRepository, times(2)).save(any());
    }

    @Test
    void ac_ayniKasadaAcikVardiyaVarsaReddeder() {
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));
        when(vardiyaRepository.existsByKasaIdAndDurum(1L, "ACIK")).thenReturn(true);

        PosVardiyaAcilisRequest req = PosVardiyaAcilisRequest.builder().kasaId(1L)
                .acilisSayim(new BigDecimal("100")).build();

        assertThrows(BusinessException.class, () -> service.ac(1L, 7L, req));
        verify(vardiyaRepository, never()).save(any());
    }

    @Test
    void kapat_farkVarsaAciklamaZorunlu() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(2));
        when(vardiyaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(v));
        when(kasaHareketRepository.vardiyaHareketleri(eq(1L), any(), any())).thenReturn(List.of(
                KasaHareket.builder().id(1L).tur("GELIR").tutar(new BigDecimal("500")).build(),
                KasaHareket.builder().id(2L).tur("GIDER").tutar(new BigDecimal("100")).build()));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());

        PosVardiyaKapatRequest req = PosVardiyaKapatRequest.builder()
                .kapanisSayim(new BigDecimal("1380")).build();

        assertThrows(BusinessException.class, () -> service.kapat(5L, 1L, 7L, false, req));
        verify(vardiyaRepository, never()).save(any());
    }

    @Test
    void kapat_farkAciklamasiKisaSaReddeder() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(2));
        when(vardiyaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(v));
        when(kasaHareketRepository.vardiyaHareketleri(eq(1L), any(), any())).thenReturn(List.of(
                KasaHareket.builder().id(1L).tur("GELIR").tutar(new BigDecimal("500")).build()));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());

        PosVardiyaKapatRequest req = PosVardiyaKapatRequest.builder()
                .kapanisSayim(new BigDecimal("1380"))
                .farkAciklama("  kı  ").build();

        assertThrows(BusinessException.class, () -> service.kapat(5L, 1L, 7L, false, req));
        verify(vardiyaRepository, never()).save(any());
    }

    @Test
    void kapat_beklenenNakitVeFarkHesaplanir() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(2));
        when(vardiyaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(v));
        when(kasaHareketRepository.vardiyaHareketleri(eq(1L), any(), any())).thenReturn(List.of(
                KasaHareket.builder().id(1L).tur("GELIR").tutar(new BigDecimal("500")).build(),
                KasaHareket.builder().id(2L).tur("GIDER").tutar(new BigDecimal("100")).build()));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(vardiyaRepository.save(any(KasaVardiya.class))).thenAnswer(inv -> inv.getArgument(0));
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("ACILIS"))).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("KAPANIS"))).thenReturn(List.of());
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));

        PosVardiyaKapatRequest req = PosVardiyaKapatRequest.builder()
                .kapanisSayim(new BigDecimal("1380"))
                .farkAciklama("Para ustu yanlis verildi").build();

        PosVardiyaDTO sonuc = service.kapat(5L, 1L, 7L, false, req);

        assertEquals("KAPALI", sonuc.getDurum());
        assertEquals(0, sonuc.getBeklenenNakit().compareTo(new BigDecimal("1400")));
        assertEquals(0, sonuc.getFark().compareTo(new BigDecimal("-20")));
        assertEquals("Para ustu yanlis verildi", sonuc.getFarkAciklama());
    }

    @Test
    void nakitHareket_giderKasaBakiyesiniAzaltir() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(1));
        Kasa k = kasa(1L, new BigDecimal("1000"));
        when(vardiyaRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(v));
        when(kasaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(k));
        when(kasaHareketRepository.vardiyaHareketleriAcik(eq(1L), any())).thenReturn(List.of());
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("ACILIS"))).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("KAPANIS"))).thenReturn(List.of());
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(k));

        PosVardiyaNakitRequest req = PosVardiyaNakitRequest.builder()
                .tur("GIDER").tutar(new BigDecimal("200")).aciklama("Kurye odemesi").build();

        service.nakitHareket(5L, 1L, 7L, false, req);

        assertEquals(0, k.getBakiye().compareTo(new BigDecimal("800")));
        ArgumentCaptor<KasaHareket> captor = ArgumentCaptor.forClass(KasaHareket.class);
        verify(kasaHareketRepository).save(captor.capture());
        assertEquals("GIDER", captor.getValue().getTur());
        assertEquals("VARDİYA_NAKİT", captor.getValue().getKaynakTip());
        assertEquals(5L, captor.getValue().getKaynakId());
    }

    @Test
    void getir_acikVardiyadaBeklenenNakitAnlikHesaplanir() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(1));
        when(vardiyaRepository.findById(5L)).thenReturn(Optional.of(v));
        when(kasaHareketRepository.vardiyaHareketleriAcik(eq(1L), any()))
                .thenReturn(List.of(KasaHareket.builder().id(1L).tur("GELIR").tutar(new BigDecimal("250")).build()));
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("ACILIS"))).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("KAPANIS"))).thenReturn(List.of());
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));

        PosVardiyaDTO dto = service.getir(5L, 1L);

        assertEquals(0, dto.getBeklenenNakit().compareTo(new BigDecimal("1250")));
    }

    @Test
    void rapor_acikVardiyadaXZRaporuXCalisirZZReddeder() {
        KasaVardiya v = vardiya(5L, "ACIK", new BigDecimal("1000"), LocalDateTime.now().minusHours(1));
        when(vardiyaRepository.findById(5L)).thenReturn(Optional.of(v));
        when(kasaHareketRepository.vardiyaHareketleriAcik(eq(1L), any())).thenReturn(List.of());
        when(faturaRepository.findBySirketIdAndTarihBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("ACILIS"))).thenReturn(List.of());
        when(kupurRepository.findByVardiyaIdAndYonOrderByKupurDesc(anyLong(), eq("KAPANIS"))).thenReturn(List.of());
        when(kasaRepository.findById(1L)).thenReturn(Optional.of(kasa(1L, BigDecimal.ZERO)));

        PosVardiyaRaporDTO x = service.rapor(5L, 1L, false);
        assertEquals(0, x.getBeklenenNakit().compareTo(new BigDecimal("1000")));
        assertThrows(BusinessException.class, () -> service.rapor(5L, 1L, true));
    }
}
