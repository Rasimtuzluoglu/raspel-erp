package com.raspel.erp.service;

import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeklifRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.raspel.erp.service.sistem.SeriNoServisi;

@ExtendWith(MockitoExtension.class)
class SeriNoServisiTest {

    @Mock private FaturaRepository faturaRepository;
    @Mock private SiparisRepository siparisRepository;
    @Mock private TeklifRepository teklifRepository;
    @Mock private com.raspel.erp.repository.destek.TalepRepository destekTalepRepository;
    @Mock private JdbcTemplate jdbcTemplate;
    @InjectMocks private SeriNoServisi seriNoServisi;

    private static final String YIL = String.valueOf(java.time.Year.now().getValue());

    @BeforeEach
    void setUp() {
        // Sayac satiri yok -> tohum degeri mevcut belgelerden hesaplanir.
        lenient().when(jdbcTemplate.query(anyString(), any(ResultSetExtractor.class), any(), any()))
                .thenReturn(null);
        // INSERT ... ON CONFLICT RETURNING -> tohum (3. vararg) degerini dondur.
        lenient().when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any(), any(), any()))
                .thenAnswer(inv -> {
                    Object[] args = inv.getArguments();
                    Object last = args[args.length - 1];
                    if (last instanceof Object[]) {
                        Object[] va = (Object[]) last;
                        return va[va.length - 1];
                    }
                    return last;
                });
    }

    @Test
    void faturaNoUret_boskenIlkSeri() {
        String onek = "FTR-1-" + YIL + "-";
        when(faturaRepository.findFaturaNumarasiByPrefix(onek, 1L)).thenReturn(List.of());
        assertEquals(onek + "000001", seriNoServisi.faturaNoUret(1L));
    }

    @Test
    void faturaNoUret_mevcutSeridenSonraki() {
        String onek = "FTR-1-" + YIL + "-";
        when(faturaRepository.findFaturaNumarasiByPrefix(onek, 1L))
                .thenReturn(List.of(onek + "000001", onek + "000003", onek + "000002"));
        assertEquals(onek + "000004", seriNoServisi.faturaNoUret(1L));
    }

    @Test
    void faturaNoUret_bozukFormatliKayitlariGormezdenGelir() {
        String onek = "FTR-1-" + YIL + "-";
        when(faturaRepository.findFaturaNumarasiByPrefix(onek, 1L))
                .thenReturn(List.of(onek + "000001", "eski-format"));
        assertEquals(onek + "000002", seriNoServisi.faturaNoUret(1L));
    }

    @Test
    void siparisNoUret_boskenIlkSeri() {
        String onek = "SIP-1-" + YIL + "-";
        when(siparisRepository.findSiparisNoByPrefix(onek, 1L)).thenReturn(List.of());
        assertEquals(onek + "000001", seriNoServisi.siparisNoUret(1L));
    }

    @Test
    void siparisNoUret_mevcutSeridenSonraki() {
        String onek = "SIP-1-" + YIL + "-";
        when(siparisRepository.findSiparisNoByPrefix(onek, 1L))
                .thenReturn(List.of(onek + "000007"));
        assertEquals(onek + "000008", seriNoServisi.siparisNoUret(1L));
    }

    @Test
    void destekTalepNoUret_formatVeArtanSeri() {
        String prefix = "DST-" + java.time.Year.now().getValue() + "-";
        when(destekTalepRepository.findTalepNoByPrefix(prefix, 1L)).thenReturn(List.of());
        String ilk = seriNoServisi.destekTalepNoUret(1L);
        assertTrue(ilk.matches("DST-\\d{4}-\\d{6}"));
        assertTrue(ilk.startsWith(prefix));
    }
}
