package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.repository.finans.CariHesapRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SadakatServiceTest {

    @Mock private CariHesapRepository cariHesapRepository;
    @Mock private com.raspel.erp.repository.ticaret.SadakatHareketRepository sadakatHareketRepository;
    @InjectMocks private SadakatService service;

    private CariHesap cari(String puan) {
        return CariHesap.builder().id(5L).ad("Müşteri").sadakatPuan(new BigDecimal(puan)).build();
    }

    @Test
    void puanKazandir_herOnTldeBirPuan() {
        CariHesap c = cari("10");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal kazanilan = service.puanKazandir(5L, new BigDecimal("157.90"));

        assertEquals(0, kazanilan.compareTo(new BigDecimal("15.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("25.00")));
    }

    @Test
    void puanKullan_bakiyeVeTalepSiniri() {
        CariHesap c = cari("12");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(0, service.puanKullan(5L, new BigDecimal("20")).compareTo(new BigDecimal("12.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(BigDecimal.ZERO));
    }

    @Test
    void puanKullan_negatifTalepSifirDoner() {
        assertEquals(0, service.puanKullan(5L, new BigDecimal("-5")).compareTo(BigDecimal.ZERO));
        verify(cariHesapRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void puanGeriAl_bakiyeyiSifirinAltinaDusurmez() {
        CariHesap c = cari("3");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        service.puanGeriAl(5L, new BigDecimal("10"));
        assertEquals(0, c.getSadakatPuan().compareTo(BigDecimal.ZERO));
    }

    @Test
    void puanGeriVer_vePuanEkle_bakiyeyeEkler() {
        CariHesap c = cari("5");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        service.puanGeriVer(5L, new BigDecimal("2.50"));
        service.puanEkle(5L, new BigDecimal("1.50"));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("9.00")));
    }

    @Test
    void iadeKazanimGeriAl_orantiliFloor() {
        // 100 TL faturadan 10 puan kazanılmış; 25 TL iade -> floor(10*0.25)=2 puan geri alınır.
        CariHesap c = cari("10");
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal geri = service.iadeKazanimGeriAl(5L,
                new BigDecimal("10"), new BigDecimal("25"), new BigDecimal("100"));

        assertEquals(0, geri.compareTo(new BigDecimal("2.00")));
        assertEquals(0, c.getSadakatPuan().compareTo(new BigDecimal("8.00")));
    }

    @Test
    void puanDegisiklikleriHareketDefterineYazilir() {
        CariHesap c = cari("10");
        c.setSirketId(1L);
        when(cariHesapRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(c));
        when(cariHesapRepository.save(any(CariHesap.class))).thenAnswer(inv -> inv.getArgument(0));

        service.puanKazandir(5L, new BigDecimal("150"), "Satış faturası puan kazancı", "FATURA", 99L);
        service.puanKullan(5L, new BigDecimal("4"), "Satış faturası puan kullanımı", "FATURA", 99L);

        org.mockito.ArgumentCaptor<com.raspel.erp.entity.ticaret.SadakatHareket> captor =
                org.mockito.ArgumentCaptor.forClass(com.raspel.erp.entity.ticaret.SadakatHareket.class);
        verify(sadakatHareketRepository, times(2)).save(captor.capture());
        var hareketler = captor.getAllValues();
        assertEquals("KAZANIM", hareketler.get(0).getTur());
        assertEquals(0, hareketler.get(0).getPuan().compareTo(new BigDecimal("15.00")));
        assertEquals(0, hareketler.get(0).getBakiyeSonrasi().compareTo(new BigDecimal("25.00")));
        assertEquals("FATURA", hareketler.get(0).getKaynakTip());
        assertEquals(99L, hareketler.get(0).getKaynakId());
        assertEquals("KULLANIM", hareketler.get(1).getTur());
        assertEquals(0, hareketler.get(1).getPuan().compareTo(new BigDecimal("-4.00")));
        assertEquals(0, hareketler.get(1).getBakiyeSonrasi().compareTo(new BigDecimal("21.00")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void ekstreOzetVeHareketleriDoner() {
        CariHesap c = cari("21");
        c.setSirketId(1L);
        c.setAd("Ayşe Market");
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(c));
        var h = com.raspel.erp.entity.ticaret.SadakatHareket.builder()
                .id(7L).sirketId(1L).cariHesapId(5L).tur("KULLANIM")
                .puan(new BigDecimal("-4.00")).bakiyeSonrasi(new BigDecimal("21.00"))
                .aciklama("Satış faturası puan kullanımı").kaynakTip("FATURA").kaynakId(10L)
                .olusturmaTarihi(java.time.LocalDateTime.now()).build();
        when(sadakatHareketRepository.findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDescIdDesc(
                eq(1L), eq(5L), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of(h)));
        when(sadakatHareketRepository.ozet(1L, 5L))
                .thenReturn(new Object[]{new BigDecimal("25.00"), new BigDecimal("4.00"), 3L});

        var ekstre = service.ekstre(5L, 1L, null, null,
                org.springframework.data.domain.PageRequest.of(0, 20));

        assertEquals("Ayşe Market", ekstre.getCariHesapAd());
        assertEquals(0, ekstre.getGuncelPuan().compareTo(new BigDecimal("21.00")));
        assertEquals(0, ekstre.getToplamKazanim().compareTo(new BigDecimal("25.00")));
        assertEquals(0, ekstre.getToplamKullanim().compareTo(new BigDecimal("4.00")));
        assertEquals(3L, ekstre.getHareketSayisi());
        assertEquals(1, ekstre.getHareketler().getContent().size());
        assertEquals("KULLANIM", ekstre.getHareketler().getContent().get(0).getTur());
    }

    @Test
    void ekstre_baskaSirketinCarisineKapali() {
        CariHesap c = cari("5");
        c.setSirketId(2L);
        when(cariHesapRepository.findById(5L)).thenReturn(Optional.of(c));
        assertThrows(com.raspel.erp.exception.ResourceNotFoundException.class,
                () -> service.ekstre(5L, 1L, null, null, org.springframework.data.domain.PageRequest.of(0, 20)));
    }
}
