package com.raspel.erp.service.ik;

import com.raspel.erp.dto.ik.*;
import com.raspel.erp.entity.ik.Personel;
import com.raspel.erp.entity.ik.ResmiIkAyar;
import com.raspel.erp.entity.ik.ResmiIkBildirim;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.ik.PersonelRepository;
import com.raspel.erp.repository.ik.ResmiIkAyarRepository;
import com.raspel.erp.repository.ik.ResmiIkBildirimRepository;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.service.sistem.ExcelExportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResmiIkServiceTest {

    @Mock private ResmiIkAyarRepository ayarRepository;
    @Mock private ResmiIkBildirimRepository bildirimRepository;
    @Mock private PersonelRepository personelRepository;
    @Mock private DosyaDepolamaService dosyaDepolama;
    @Mock private ExcelExportService excelExportService;
    @InjectMocks private ResmiIkService service;

    private Personel personel(Long id, LocalDate giris, LocalDate cikis, BigDecimal maas) {
        return Personel.builder().id(id).sirketId(1L).ad("Ali").soyad("Veli").tcKimlik("10000000146")
                .meslekKodu("12345").iseGirisTarihi(giris).cikisTarihi(cikis).maas(maas).aktif(true).build();
    }

    private ResmiIkBildirim bildirim(Long id, Long personelId, String tur, String durum) {
        return ResmiIkBildirim.builder().id(id).sirketId(1L).personelId(personelId).tur(tur)
                .altTur("AYLIK_EBILDIRGE".equals(tur) ? "ASIL" : null).donem("2026-03")
                .islemTarihi(LocalDate.of(2026, 3, 31)).durum(durum).primGunSayisi(30)
                .kazanc(BigDecimal.valueOf(25000)).olusturmaTarihi(LocalDateTime.now()).build();
    }

    @Test
    void ayarGetir_kayitYoksaBosDoner() {
        when(ayarRepository.findBySirketId(1L)).thenReturn(Optional.empty());
        ResmiIkAyarDTO dto = service.ayarGetir(1L);
        assertNull(dto.getIsyeriSicilNo());
        assertEquals(null, dto.getId());
    }

    @Test
    void ayarKaydet_mevcutAyaruGunceller() {
        ResmiIkAyar mevcut = ResmiIkAyar.builder().id(5L).sirketId(1L).build();
        when(ayarRepository.findBySirketId(1L)).thenReturn(Optional.of(mevcut));
        when(ayarRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResmiIkAyarDTO sonuc = service.ayarKaydet(ResmiIkAyarDTO.builder()
                .isyeriSicilNo(" 1234567 ").isyeriAdi("RasPel").isverenUnvan("RasPel Ltd.").build(), 1L);

        assertEquals("1234567", sonuc.getIsyeriSicilNo());
        assertEquals("RasPel", sonuc.getIsyeriAdi());
        assertEquals("RasPel Ltd.", sonuc.getIsverenUnvan());
    }

    @Test
    void bildirimOlustur_aylikEBildirgedeDonemZorunlu() {
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        ResmiIkBildirimIstek istek = ResmiIkBildirimIstek.builder()
                .personelId(5L).tur("AYLIK_EBILDIRGE").altTur("ASIL").donem(null).build();
        assertThrows(BusinessException.class, () -> service.bildirimOlustur(istek, 1L, 9L));
        verify(bildirimRepository, never()).save(any());
    }

    @Test
    void bildirimOlustur_gecersizDonemReddedilir() {
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        ResmiIkBildirimIstek istek = ResmiIkBildirimIstek.builder()
                .personelId(5L).tur("AYLIK_EBILDIRGE").altTur("ASIL").donem("2026-13").build();
        assertThrows(BusinessException.class, () -> service.bildirimOlustur(istek, 1L, 9L));
    }

    @Test
    void bildirimOlustur_basariliTaslakOlusur() {
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        when(bildirimRepository.save(any(ResmiIkBildirim.class))).thenAnswer(inv -> {
            ResmiIkBildirim b = inv.getArgument(0);
            b.setId(30L);
            return b;
        });
        ResmiIkBildirimIstek istek = ResmiIkBildirimIstek.builder()
                .personelId(5L).tur("ISEGIRIS").islemTarihi(LocalDate.of(2026, 3, 5)).build();

        ResmiIkBildirimDTO sonuc = service.bildirimOlustur(istek, 1L, 9L);

        assertEquals(30L, sonuc.getId());
        assertEquals("ISEGIRIS", sonuc.getTur());
        assertEquals("2026-03", sonuc.getDonem());
        assertEquals("TASLAK", sonuc.getDurum());
        assertEquals("Ali Veli", sonuc.getPersonelAdSoyad());
    }

    @Test
    void bildirimOlustur_iskurAltTuruDogrulanir() {
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        ResmiIkBildirimIstek istek = ResmiIkBildirimIstek.builder()
                .personelId(5L).tur("ISKUR").altTur("GECERSIZ").build();
        assertThrows(BusinessException.class, () -> service.bildirimOlustur(istek, 1L, 9L));
    }

    @Test
    void bildirimGuncelle_gonderilmisBildirimDegistirilemez() {
        when(bildirimRepository.findByIdAndSirketId(10L, 1L))
                .thenReturn(Optional.of(bildirim(10L, 5L, "AYLIK_EBILDIRGE", "E_DEVLETTE_GONDERILDI")));
        assertThrows(BusinessException.class,
                () -> service.bildirimGuncelle(10L, ResmiIkBildirimIstek.builder().notlar("x").build(), 1L));
    }

    @Test
    void bildirimGuncelle_iskciCikisKodunuNotaIsler() {
        when(bildirimRepository.findByIdAndSirketId(11L, 1L))
                .thenReturn(Optional.of(bildirim(11L, 5L, "ISCIKIS", "TASLAK")));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        when(bildirimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResmiIkBildirimDTO sonuc = service.bildirimGuncelle(11L,
                ResmiIkBildirimIstek.builder().cikisKodu("03").notlar("Ayrıldı").build(), 1L);

        assertTrue(sonuc.getNotlar().contains("Çıkış kodu: 03"));
        assertTrue(sonuc.getNotlar().contains("Ayrıldı"));
    }

    @Test
    void bildirimSil_gonderilmisBildirimSilinemez() {
        when(bildirimRepository.findByIdAndSirketId(10L, 1L))
                .thenReturn(Optional.of(bildirim(10L, 5L, "ISEGIRIS", "HAZIR")));
        assertThrows(BusinessException.class, () -> service.bildirimSil(10L, 1L));
        verify(bildirimRepository, never()).delete(any());
    }

    @Test
    void bildirimSil_taslakVeDosyaliSilinir() {
        ResmiIkBildirim b = bildirim(10L, 5L, "ISEGIRIS", "TASLAK");
        b.setDosyaYolu("abc.pdf");
        when(bildirimRepository.findByIdAndSirketId(10L, 1L)).thenReturn(Optional.of(b));

        service.bildirimSil(10L, 1L);

        verify(dosyaDepolama).sil("resmi-ik", "abc.pdf");
        verify(bildirimRepository).delete(b);
    }

    @Test
    void durumGuncelle_gonderimTarihiBosIseSimdiAtanir() {
        when(bildirimRepository.findByIdAndSirketId(10L, 1L))
                .thenReturn(Optional.of(bildirim(10L, 5L, "ISEGIRIS", "HAZIR")));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        when(bildirimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ResmiIkBildirimDTO sonuc = service.durumGuncelle(10L, ResmiIkDurumIstek.builder()
                .durum("e_devlette_gonderildi").referansNo("SGK-9").build(), 1L);

        assertEquals("E_DEVLETTE_GONDERILDI", sonuc.getDurum());
        assertEquals("SGK-9", sonuc.getReferansNo());
        assertNotNull(sonuc.getGonderimTarihi());
    }

    @Test
    void durumGuncelle_gecersizDurumReddedilir() {
        when(bildirimRepository.findByIdAndSirketId(10L, 1L))
                .thenReturn(Optional.of(bildirim(10L, 5L, "ISEGIRIS", "HAZIR")));
        assertThrows(BusinessException.class, () -> service.durumGuncelle(10L,
                ResmiIkDurumIstek.builder().durum("BILINMEYEN").build(), 1L));
    }

    @Test
    void dosyaYukle_gecersizUzantiReddedilir() {
        when(bildirimRepository.findByIdAndSirketId(10L, 1L))
                .thenReturn(Optional.of(bildirim(10L, 5L, "ISEGIRIS", "HAZIR")));
        MultipartFile dosya = mock(MultipartFile.class);
        when(dosya.isEmpty()).thenReturn(false);
        when(dosya.getSize()).thenReturn(100L);
        when(dosya.getOriginalFilename()).thenReturn("kotu.exe");

        assertThrows(BusinessException.class, () -> service.dosyaYukle(10L, dosya, 1L));
        verifyNoInteractions(dosyaDepolama);
    }

    @Test
    void dosyaYukle_pdfKaydedilir() throws Exception {
        ResmiIkBildirim b = bildirim(10L, 5L, "ISEGIRIS", "HAZIR");
        when(bildirimRepository.findByIdAndSirketId(10L, 1L)).thenReturn(Optional.of(b));
        when(personelRepository.findById(5L)).thenReturn(Optional.of(personel(5L, null, null, null)));
        when(bildirimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        MultipartFile dosya = mock(MultipartFile.class);
        when(dosya.isEmpty()).thenReturn(false);
        when(dosya.getSize()).thenReturn(100L);
        when(dosya.getOriginalFilename()).thenReturn("makbuz.pdf");
        when(dosyaDepolama.kaydet(eq("resmi-ik"), eq(dosya))).thenReturn("uuid.pdf");

        ResmiIkBildirimDTO sonuc = service.dosyaYukle(10L, dosya, 1L);

        assertEquals("makbuz.pdf", sonuc.getDosyaAdi());
        assertTrue(sonuc.getDosyaVar());
    }

    @Test
    void ebildirgeMutabakat_calisanlariPrimGunVeDurumlariylaListeler() {
        when(personelRepository.findBySirketIdOrderByAdAscIdAsc(1L)).thenReturn(List.of(
                personel(5L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(30000)),
                personel(6L, LocalDate.of(2026, 3, 11), null, BigDecimal.valueOf(20000))));
        when(bildirimRepository.findBySirketIdAndTurAndDonemAndAltTur(1L, "AYLIK_EBILDIRGE", "2026-03", "ASIL"))
                .thenReturn(List.of(ResmiIkBildirim.builder().id(40L).sirketId(1L).personelId(5L)
                        .tur("AYLIK_EBILDIRGE").altTur("ASIL").donem("2026-03").durum("TASLAK")
                        .primGunSayisi(30).kazanc(BigDecimal.valueOf(30000)).build()));

        EbildirgeMutabakatDTO sonuc = service.ebildirgeMutabakat("2026-03", null, 1L);

        assertEquals(2, sonuc.getPersonelSayisi());
        assertEquals(1, sonuc.getTaslakSayisi());
        assertEquals(1, sonuc.getEksikSayisi());
        assertEquals(2, sonuc.getSatirlar().size());
        EbildirgeMutabakatDTO.Satir ikinci = sonuc.getSatirlar().stream()
                .filter(s -> s.getPersonelId().equals(6L)).findFirst().orElseThrow();
        assertEquals(21, ikinci.getPrimGunSayisi());
        assertNull(ikinci.getBildirimId());
    }

    @Test
    void ebildirgeTaslakOlustur_eksikTaslaklariOlustururMevcutlariGunceller() {
        when(personelRepository.findBySirketIdOrderByAdAscIdAsc(1L)).thenReturn(List.of(
                personel(5L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(30000)),
                personel(6L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(20000)),
                personel(7L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(15000))));
        when(bildirimRepository.findBySirketIdAndTurAndDonemAndAltTur(1L, "AYLIK_EBILDIRGE", "2026-03", "ASIL"))
                .thenReturn(List.of(
                        ResmiIkBildirim.builder().id(40L).sirketId(1L).personelId(5L).tur("AYLIK_EBILDIRGE")
                                .altTur("ASIL").donem("2026-03").durum("TASLAK").primGunSayisi(1).build(),
                        ResmiIkBildirim.builder().id(41L).sirketId(1L).personelId(6L).tur("AYLIK_EBILDIRGE")
                                .altTur("ASIL").donem("2026-03").durum("ONAYLANDI").primGunSayisi(30).build()));
        when(bildirimRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EbildirgeOlusturSonucDTO sonuc = service.ebildirgeTaslakOlustur("2026-03", "ASIL", 1L, 9L);

        assertEquals(1, sonuc.getOlusturulan());
        assertEquals(1, sonuc.getGuncellenen());
        assertEquals(1, sonuc.getAtlanan());
        ArgumentCaptor<ResmiIkBildirim> captor = ArgumentCaptor.forClass(ResmiIkBildirim.class);
        verify(bildirimRepository, times(2)).save(captor.capture());
        ResmiIkBildirim guncellenen = captor.getAllValues().stream()
                .filter(b -> b.getId() != null && b.getId() == 40L).findFirst().orElseThrow();
        assertEquals(30, guncellenen.getPrimGunSayisi());
    }

    @Test
    void taslaklariTamamla_mukerrerTaslakUretmez() {
        Personel p = personel(5L, LocalDate.of(2026, 2, 2), null, null);
        when(personelRepository.findBySirketIdOrderByAdAscIdAsc(1L)).thenReturn(List.of(p));
        when(bildirimRepository.existsBySirketIdAndPersonelIdAndTur(1L, 5L, "ISEGIRIS")).thenReturn(false);
        when(bildirimRepository.count()).thenReturn(0L).thenReturn(1L);

        TaslakTamamlamaSonucDTO sonuc = service.taslaklariTamamla(1L, 9L);

        assertEquals(1, sonuc.getOlusturulan());
        verify(bildirimRepository).save(any(ResmiIkBildirim.class));
    }

    @Test
    void ebildirgeDisaAktar_xlsxExcelServisiniKullanir() {
        when(personelRepository.findBySirketIdOrderByAdAscIdAsc(1L))
                .thenReturn(List.of(personel(5L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(1000))));
        when(bildirimRepository.findBySirketIdAndTurAndDonemAndAltTur(anyLong(), anyString(), anyString(), anyString()))
                .thenReturn(List.of());
        when(excelExportService.export(anyString(), any(), any())).thenReturn(new byte[]{1, 2});

        ResmiIkService.DosyaCikti cikti = service.ebildirgeDisariAktar("2026-03", "ASIL", "xlsx", 1L);

        assertEquals("e-bildirge-2026-03-ASIL.xlsx", cikti.dosyaAdi());
        assertArrayEquals(new byte[]{1, 2}, cikti.icerik());
    }

    @Test
    void ebildirgeDisaAktar_csvIcerigindeSatirlariVerir() {
        when(personelRepository.findBySirketIdOrderByAdAscIdAsc(1L))
                .thenReturn(List.of(personel(5L, LocalDate.of(2026, 1, 1), null, BigDecimal.valueOf(1000))));
        when(bildirimRepository.findBySirketIdAndTurAndDonemAndAltTur(anyLong(), anyString(), anyString(), anyString()))
                .thenReturn(List.of());

        ResmiIkService.DosyaCikti cikti = service.ebildirgeDisariAktar("2026-03", "ASIL", "csv", 1L);

        String icerik = new String(cikti.icerik(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(icerik.contains("Ali Veli"));
        assertTrue(icerik.contains("EKSIK"));
        assertEquals("e-bildirge-2026-03-ASIL.csv", cikti.dosyaAdi());
    }
}
