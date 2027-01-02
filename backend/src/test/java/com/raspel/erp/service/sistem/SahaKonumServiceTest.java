package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.SahaCanliKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumDTO;
import com.raspel.erp.dto.sistem.SahaKonumIstek;
import com.raspel.erp.entity.filo.Arac;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.SahaKonum;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.filo.AracRepository;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SahaKonumRepository;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SahaKonumServiceTest {

    @Mock private SahaKonumRepository sahaKonumRepository;
    @Mock private PersonelRepository personelRepository;
    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private TeslimatRepository teslimatRepository;
    @Mock private AracRepository aracRepository;
    @InjectMocks private SahaKonumService service;

    private Personel personel(Long id, Long sirketId, Long kullaniciId, String rol) {
        return Personel.builder().id(id).sirketId(sirketId).kullaniciId(kullaniciId)
                .ad("Ali").soyad("Veli").rol(rol).aktif(true).telefon("05551112233").build();
    }

    private SahaKonumIstek istek(String kaynak) {
        return SahaKonumIstek.builder()
                .enlem(41.0082).boylam(28.9784).dogruluk(12.5).hiz(1.2).yon(90.0)
                .kaynak(kaynak).build();
    }

    @Test
    void konumKaydet_gecersizKoordinatReddedilir() {
        SahaKonumIstek istek = SahaKonumIstek.builder().enlem(100.0).boylam(28.0).build();
        assertThrows(BusinessException.class, () -> service.konumKaydet(istek, 1L, 9L));
        assertThrows(BusinessException.class, () -> service.konumKaydet(null, 1L, 9L));
        verifyNoInteractions(sahaKonumRepository);
    }

    @Test
    void konumKaydet_kullaniciyaBagliPersonelYoksaHataVerir() {
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.konumKaydet(istek("PERIYODIK"), 1L, 9L));
    }

    @Test
    void konumKaydet_pasifPersonelVeyaBaskaSirketReddedilir() {
        Personel pasif = personel(5L, 1L, 9L, "SOFOR");
        pasif.setAktif(false);
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(pasif));
        assertThrows(BusinessException.class, () -> service.konumKaydet(istek("PERIYODIK"), 1L, 9L));
        reset(personelRepository);

        Personel baska = personel(5L, 2L, 9L, "SOFOR");
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(baska));
        assertThrows(BusinessException.class, () -> service.konumKaydet(istek("PERIYODIK"), 1L, 9L));
    }

    @Test
    void konumKaydet_basariliKayitDoner() {
        Personel p = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(p));
        when(sahaKonumRepository.findTop1BySirketIdAndPersonelIdOrderByOlusturmaTarihiDescIdDesc(1L, 5L))
                .thenReturn(Optional.empty());
        when(sahaKonumRepository.save(any(SahaKonum.class))).thenAnswer(inv -> {
            SahaKonum k = inv.getArgument(0);
            k.setId(77L);
            return k;
        });

        SahaKonumDTO sonuc = service.konumKaydet(istek("PERIYODIK"), 1L, 9L);

        assertEquals(77L, sonuc.getId());
        assertEquals(5L, sonuc.getPersonelId());
        assertEquals(41.0082, sonuc.getEnlem());
        assertEquals("PERIYODIK", sonuc.getKaynak());
        ArgumentCaptor<SahaKonum> captor = ArgumentCaptor.forClass(SahaKonum.class);
        verify(sahaKonumRepository).save(captor.capture());
        assertEquals(9L, captor.getValue().getKullaniciId());
        assertEquals(1L, captor.getValue().getSirketId());
    }

    @Test
    void konumKaydet_periyodikYakinTekrarYeniSatirAcmez() {
        Personel p = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(p));
        SahaKonum onceki = SahaKonum.builder().id(10L).sirketId(1L).personelId(5L)
                .enlem(41.0082).boylam(28.9784).kaynak("PERIYODIK")
                .olusturmaTarihi(LocalDateTime.now().minusSeconds(2)).build();
        when(sahaKonumRepository.findTop1BySirketIdAndPersonelIdOrderByOlusturmaTarihiDescIdDesc(1L, 5L))
                .thenReturn(Optional.of(onceki));

        SahaKonumDTO sonuc = service.konumKaydet(istek("PERIYODIK"), 1L, 9L);

        assertEquals(10L, sonuc.getId());
        verify(sahaKonumRepository, never()).save(any());
    }

    @Test
    void konumKaydet_olayKaynagiThrottleEdilmez() {
        Personel p = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(p));
        when(sahaKonumRepository.save(any(SahaKonum.class))).thenAnswer(inv -> {
            SahaKonum k = inv.getArgument(0);
            k.setId(11L);
            return k;
        });

        SahaKonumDTO sonuc = service.konumKaydet(istek("ZIYARET"), 1L, 9L);

        assertEquals(11L, sonuc.getId());
        assertEquals("ZIYARET", sonuc.getKaynak());
        verify(sahaKonumRepository, never())
                .findTop1BySirketIdAndPersonelIdOrderByOlusturmaTarihiDescIdDesc(anyLong(), anyLong());
    }

    @Test
    void konumKaydet_teslimatBaskaPersoneleAitseReddedilir() {
        Personel p = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(p));
        Teslimat t = Teslimat.builder().id(30L).sirketId(1L).driverId(99L).build();
        when(teslimatRepository.findById(30L)).thenReturn(Optional.of(t));
        SahaKonumIstek istek = istek("TESLIMAT");
        istek.setTeslimatId(30L);

        assertThrows(BusinessException.class, () -> service.konumKaydet(istek, 1L, 9L));
        verify(sahaKonumRepository, never()).save(any());
    }

    @Test
    void konumlar_ofisTumSahaPersoneliniVeSonKonumuDoner() {
        Personel surucu = personel(5L, 1L, 9L, "SOFOR");
        Personel depocu = personel(6L, 1L, 10L, "DEPOCU");
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(Kullanici.builder().id(1L).role("ADMIN").build()));
        when(personelRepository.findBySirketIdAndAktifTrue(1L)).thenReturn(List.of(depocu, surucu));
        when(kullaniciRepository.findAllById(any())).thenReturn(List.of(Kullanici.builder().id(9L).role("DRIVER").build()));
        SahaKonum son = SahaKonum.builder().id(20L).sirketId(1L).personelId(5L)
                .enlem(41.01).boylam(29.01).hizMps(2.0).kaynak("PERIYODIK")
                .olusturmaTarihi(LocalDateTime.now().minusSeconds(20)).build();
        when(sahaKonumRepository.findSonKonumlarBySirketIdSince(eq(1L), any()))
                .thenReturn(List.of(son));
        when(teslimatRepository.findBySirketIdAndDurumIn(eq(1L), any()))
                .thenReturn(List.of(Teslimat.builder().id(8L).driverId(5L).faturaNumarasi("F-1")
                        .durum("YOLDA").musteriAdi("Acme").build()));
        when(aracRepository.findBySirketIdOrderByPlakaAscIdAsc(1L))
                .thenReturn(List.of(Arac.builder().id(1L).sirketId(1L).plaka("34 ABC 123").surucuPersonelId(5L).build()));

        List<SahaCanliKonumDTO> sonuc = service.konumlar(1L, 1L);

        assertEquals(1, sonuc.size());
        SahaCanliKonumDTO dto = sonuc.get(0);
        assertEquals(5L, dto.getPersonelId());
        assertEquals("Ali Veli", dto.getAdSoyad());
        assertEquals("34 ABC 123", dto.getAracPlaka());
        assertNotNull(dto.getSonKonum());
        assertEquals(41.01, dto.getSonKonum().getEnlem());
        assertNotNull(dto.getAktifTeslimat());
        assertEquals("F-1", dto.getAktifTeslimat().getFaturaNumarasi());
    }

    @Test
    void konumlar_sahaKullanicisiYalnizcaKendiniGorur() {
        Personel kendi = personel(5L, 1L, 9L, "SOFOR");
        when(kullaniciRepository.findById(9L)).thenReturn(Optional.of(Kullanici.builder().id(9L).role("DRIVER").build()));
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(kendi));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(kendi));
        when(sahaKonumRepository.findSonKonumlarBySirketIdSince(eq(1L), any())).thenReturn(List.of());
        when(teslimatRepository.findBySirketIdAndDurumIn(eq(1L), any())).thenReturn(List.of());

        List<SahaCanliKonumDTO> sonuc = service.konumlar(1L, 9L);

        assertEquals(1, sonuc.size());
        assertEquals(5L, sonuc.get(0).getPersonelId());
        verify(personelRepository, never()).findBySirketIdAndAktifTrue(anyLong());
    }

    @Test
    void konumGecmis_sahaKullanicisiBaskaPersoneliGoremez() {
        Personel digeri = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findById(5L)).thenReturn(Optional.of(digeri));
        when(kullaniciRepository.findById(9L)).thenReturn(Optional.of(Kullanici.builder().id(9L).role("DRIVER").build()));
        when(personelRepository.findByKullaniciId(9L)).thenReturn(Optional.of(personel(6L, 1L, 9L, "SOFOR")));

        assertThrows(BusinessException.class,
                () -> service.konumGecmis(1L, 9L, 5L, LocalDate.now().minusDays(1), LocalDate.now()));
    }

    @Test
    void konumGecmis_ofisTarihAraligiVeSiniriDogruUygular() {
        Personel p = personel(5L, 1L, 9L, "SOFOR");
        when(personelRepository.findById(5L)).thenReturn(Optional.of(p));
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(Kullanici.builder().id(1L).role("ADMIN").build()));
        when(sahaKonumRepository.findBySirketIdAndPersonelIdAndOlusturmaTarihiBetweenOrderByOlusturmaTarihiAscIdAsc(
                eq(1L), eq(5L), any(), any()))
                .thenReturn(List.of(SahaKonum.builder().id(1L).personelId(5L).enlem(41.0).boylam(29.0)
                        .kaynak("PERIYODIK").olusturmaTarihi(LocalDateTime.now()).build()));

        List<SahaKonumDTO> sonuc = service.konumGecmis(1L, 1L, 5L, LocalDate.now().minusDays(2), LocalDate.now());
        assertEquals(1, sonuc.size());

        assertThrows(BusinessException.class,
                () -> service.konumGecmis(1L, 1L, 5L, LocalDate.now().minusDays(40), LocalDate.now()));
    }

    @Test
    void eskiKayitlariTemizle_saklamaSuresineGoreSiler() {
        ReflectionTestUtils.setField(service, "saklamaGun", 30);
        when(sahaKonumRepository.deleteByOlusturmaTarihiBefore(any())).thenReturn(4);

        int silinen = service.eskiKayitlariTemizle();

        assertEquals(4, silinen);
        verify(sahaKonumRepository).deleteByOlusturmaTarihiBefore(argThat(
                t -> t.isBefore(LocalDateTime.now().minusDays(29)) && t.isAfter(LocalDateTime.now().minusDays(31))));
    }
}
