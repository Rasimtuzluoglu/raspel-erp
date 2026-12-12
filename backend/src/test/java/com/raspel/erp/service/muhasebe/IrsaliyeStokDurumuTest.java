package com.raspel.erp.service.muhasebe;

import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.muhasebe.Irsaliye;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.muhasebe.IrsaliyeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K1 regresyonu: irsaliye stok etkisinin tek doğruluk kaynağı H2 üzerinde
 * gerçek kayıtlarla doğrulanır. Sevk/teslim durumu <b>veya</b> net stok hareketi
 * kanıtı varsa stok işlenmiş sayılır; ters kayıt (sevk iadesi) kanıtı sıfırlar.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class IrsaliyeStokDurumuTest {

    private static final Long SIRKET = 9401L;

    @Autowired private IrsaliyeStokDurumu irsaliyeStokDurumu;
    @Autowired private IrsaliyeRepository irsaliyeRepository;
    @Autowired private StokRepository stokRepository;
    @Autowired private StokHareketRepository stokHareketRepository;

    private Irsaliye irsaliye(String durum) {
        return irsaliyeRepository.save(Irsaliye.builder()
                .irsaliyeNo("IRS-STOK-" + durum)
                .tarih(LocalDate.now())
                .durum(durum)
                .tur("SATIS")
                .sirketId(SIRKET)
                .build());
    }

    private void hareket(Long irsaliyeId, String tur, String miktar) {
        Stok stok = stokRepository.save(Stok.builder()
                .stokKodu("H2-STOK-" + irsaliyeId + "-" + tur)
                .ad("H2 Stok")
                .birim("ADET")
                .miktar(BigDecimal.valueOf(100))
                .fiyat(BigDecimal.valueOf(10))
                .sirketId(SIRKET)
                .build());
        stokHareketRepository.save(StokHareket.builder()
                .stok(stok)
                .tur(tur)
                .miktar(new BigDecimal(miktar))
                .hareketTarihi(LocalDate.now())
                .kaynakTip("IRSALIYE")
                .kaynakId(irsaliyeId)
                .build());
    }

    @Test
    void sevkVeTeslimDurumlariStokIslenmisSayilir() {
        assertTrue(irsaliyeStokDurumu.stokIslenmis(irsaliye("SEVK_EDILDI")));
        assertTrue(irsaliyeStokDurumu.stokIslenmis(irsaliye("TESLIM_EDILDI")));
    }

    @Test
    void legacyKesildiDurumuStokIslenmisSayilir() {
        assertTrue(irsaliyeStokDurumu.stokIslenmis(irsaliye("KESILDI")));
    }

    @Test
    void taslakDurumdaHareketYoksaStokIslenmemis() {
        Irsaliye taslak = irsaliye("TASLAK");
        assertFalse(irsaliyeStokDurumu.stokIslenmis(taslak));
        assertFalse(irsaliyeStokDurumu.stokIslenmis((Long) null));
        assertFalse(irsaliyeStokDurumu.stokIslenmis(999_999L));
    }

    @Test
    void durumTutarsizOlsaDaHareketKanitiStokIslenmisGosterir() {
        // Veri tutarsızlığı: durum TASLAK ama sevk hareketi yazılmış (çift düşüm koruması).
        Irsaliye taslak = irsaliye("TASLAK");
        hareket(taslak.getId(), "CIKIS", "10");
        assertTrue(irsaliyeStokDurumu.stokIslenmis(taslak));
    }

    @Test
    void tersKayitSonrasiHareketKanitiKalmaz() {
        // Sevk + iptal ters kaydı: net miktar sıfırlanır; durum HAZIRLANDI'ya döner.
        Irsaliye i = irsaliye("HAZIRLANDI");
        hareket(i.getId(), "CIKIS", "10");
        hareket(i.getId(), "GIRIS", "10");
        assertFalse(irsaliyeStokDurumu.stokIslenmis(i),
                "Sevk ve iade hareketi birbirini götürdüğünde kanıt kalmamalı");
    }
}
