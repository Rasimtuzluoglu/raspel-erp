package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.ticaret.DegisimKredi;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.ticaret.DegisimKrediRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DegisimKrediServiceTest {

    @Mock private DegisimKrediRepository repository;
    private DegisimKrediService service;

    @BeforeEach
    void setUp() {
        service = new DegisimKrediService(repository);
    }

    private DegisimKredi kredi(Long id, String durum, String kalan) {
        return DegisimKredi.builder()
                .id(id).sirketId(1L).cariHesapId(5L).iadeId(9L)
                .tutar(new BigDecimal("250.00"))
                .kullanilanTutar(new BigDecimal("250.00").subtract(new BigDecimal(kalan)))
                .kalanTutar(new BigDecimal(kalan)).durum(durum).build();
    }

    private Iade iade(String tur, String tutar) {
        return Iade.builder().id(9L).sirketId(1L).cariHesapId(5L).tur(tur)
                .tutar(tutar == null ? null : new BigDecimal(tutar)).build();
    }

    @Test
    void tamamlananDegisimIadesiIcinKrediOlusturur() {
        when(repository.findByIadeId(9L)).thenReturn(Optional.empty());
        when(repository.save(any(DegisimKredi.class))).thenAnswer(inv -> {
            DegisimKredi k = inv.getArgument(0);
            k.setId(11L);
            return k;
        });

        var dto = service.olustur(iade("DEGISIM", "250.00"));

        assertNotNull(dto);
        assertEquals(11L, dto.getId());
        assertEquals("ACIK", dto.getDurum());
        assertEquals(0, dto.getKalanTutar().compareTo(new BigDecimal("250.00")));
        assertNull(service.olustur(iade("SATIS", "100.00")));
        assertNull(service.olustur(iade("DEGISIM", null)));
    }

    @Test
    void kullanKalanVeUstSinirlaMahsupEder() {
        DegisimKredi k = kredi(11L, "ACIK", "180.00");
        when(repository.findByIdForUpdate(11L)).thenReturn(Optional.of(k));
        when(repository.save(any(DegisimKredi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = service.kullan(11L, 5L, 1L, new BigDecimal("200.00"));

        assertNotNull(dto);
        assertEquals(0, dto.getUygulananTutar().compareTo(new BigDecimal("180.00")));
        assertEquals("KAPALI", dto.getDurum());
        assertEquals(0, dto.getKalanTutar().compareTo(BigDecimal.ZERO));
        assertEquals(0, dto.getKullanilanTutar().compareTo(new BigDecimal("250.00")));
    }

    @Test
    void kullanUstSinirDahaKucukseKismiMahsupEder() {
        DegisimKredi k = kredi(11L, "ACIK", "180.00");
        when(repository.findByIdForUpdate(11L)).thenReturn(Optional.of(k));
        when(repository.save(any(DegisimKredi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = service.kullan(11L, 5L, 1L, new BigDecimal("100.00"));

        assertEquals(0, dto.getUygulananTutar().compareTo(new BigDecimal("100.00")));
        assertEquals("ACIK", dto.getDurum());
        assertEquals(0, dto.getKalanTutar().compareTo(new BigDecimal("80.00")));
    }

    @Test
    void kullanBaskaMusteriVeyaKapaliKrediReddedilir() {
        DegisimKredi k = kredi(11L, "ACIK", "100.00");
        when(repository.findByIdForUpdate(11L)).thenReturn(Optional.of(k));
        assertThrows(BusinessException.class, () -> service.kullan(11L, 99L, 1L, new BigDecimal("50")));

        DegisimKredi kapali = kredi(12L, "KAPALI", "0.00");
        when(repository.findByIdForUpdate(12L)).thenReturn(Optional.of(kapali));
        assertThrows(BusinessException.class, () -> service.kullan(12L, 5L, 1L, new BigDecimal("50")));
    }

    @Test
    void iptalKullanilmamisKrediyiKapatirKullanilmisKrediyiReddeder() {
        DegisimKredi acik = DegisimKredi.builder().id(11L).sirketId(1L).cariHesapId(5L).iadeId(9L)
                .tutar(new BigDecimal("250.00")).kullanilanTutar(BigDecimal.ZERO)
                .kalanTutar(new BigDecimal("250.00")).durum("ACIK").build();
        when(repository.findByIadeId(9L)).thenReturn(Optional.of(acik));
        when(repository.save(any(DegisimKredi.class))).thenAnswer(inv -> inv.getArgument(0));
        service.iptalEt(iade("DEGISIM", "250"));
        assertEquals("IPTAL", acik.getDurum());

        DegisimKredi kullanilmis = DegisimKredi.builder().id(12L).sirketId(1L).iadeId(10L)
                .tutar(new BigDecimal("100")).kullanilanTutar(new BigDecimal("40"))
                .kalanTutar(new BigDecimal("60")).durum("ACIK").build();
        when(repository.findByIadeId(10L)).thenReturn(Optional.of(kullanilmis));
        assertThrows(BusinessException.class,
                () -> service.iptalEt(Iade.builder().id(10L).tur("DEGISIM").build()));
    }

    @Test
    void kullanimiGeriAlKrediyiYenidenAcar() {
        DegisimKredi k = DegisimKredi.builder().id(11L).sirketId(1L).cariHesapId(5L).iadeId(9L)
                .tutar(new BigDecimal("250.00")).kullanilanTutar(new BigDecimal("250.00"))
                .kalanTutar(BigDecimal.ZERO).durum("KAPALI").build();
        when(repository.findByIdForUpdate(11L)).thenReturn(Optional.of(k));
        when(repository.save(any(DegisimKredi.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = service.kullanimiGeriAl(11L, new BigDecimal("120.00"));

        assertEquals("ACIK", dto.getDurum());
        assertEquals(0, dto.getKalanTutar().compareTo(new BigDecimal("120.00")));
        assertEquals(0, dto.getKullanilanTutar().compareTo(new BigDecimal("130.00")));
    }

    @Test
    void acikKredilerCariVeyaSirketBazindaListelenir() {
        when(repository.findBySirketIdAndCariHesapIdAndDurumAndKalanTutarGreaterThanOrderByOlusturmaTarihiAscIdAsc(
                eq(1L), eq(5L), eq("ACIK"), any())).thenReturn(List.of(kredi(11L, "ACIK", "100.00")));
        when(repository.findBySirketIdAndDurumOrderByOlusturmaTarihiAscIdAsc(1L, "ACIK"))
                .thenReturn(List.of(kredi(11L, "ACIK", "100.00"), kredi(12L, "ACIK", "50.00")));

        assertEquals(1, service.acikKrediler(1L, 5L).size());
        assertEquals(2, service.acikKrediler(1L, null).size());
        assertTrue(service.acikKrediler(null, 5L).isEmpty());
    }
}
