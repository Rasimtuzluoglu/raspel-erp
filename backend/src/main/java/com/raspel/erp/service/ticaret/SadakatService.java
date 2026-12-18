package com.raspel.erp.service.ticaret;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Sade sadakat puanı motoru.
 *
 * <ul>
 *   <li>Kazanım: her 10 TL net satış tutarı için 1 puan (aşağı yuvarlanır).</li>
 *   <li>Kullanım: 1 puan = 1 TL indirim; müşterinin mevcut puanı ve kalan
 *       ödenecek tutarla sınırlıdır.</li>
 *   <li>Puanlar {@code cari.cari_hesap.sadakat_puan} alanında kilitli satırda
 *       güncellenir; fatura iptalinde kullanılan puan geri verilir, kazanılan
 *       puan geri alınır.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SadakatService {

    private static final BigDecimal KAZANIM_TABANI = BigDecimal.TEN;
    private static final BigDecimal YUZ = BigDecimal.valueOf(100);

    private final CariHesapRepository cariHesapRepository;

    /** Kullanılabilir puanı düşer ve gerçekten kullanılan puanı döner. */
    public BigDecimal puanKullan(Long cariHesapId, BigDecimal talep) {
        if (cariHesapId == null || talep == null || talep.signum() <= 0) return BigDecimal.ZERO;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal mevcut = nz(cari.getSadakatPuan());
        BigDecimal kullan = talep.max(BigDecimal.ZERO).min(mevcut).setScale(2, RoundingMode.HALF_UP);
        if (kullan.signum() <= 0) return BigDecimal.ZERO;
        cari.setSadakatPuan(mevcut.subtract(kullan).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        cariHesapRepository.save(cari);
        return kullan;
    }

    /** Net satış tutarından puan kazandırır: floor(genelToplam / 10). */
    public BigDecimal puanKazandir(Long cariHesapId, BigDecimal netTutar) {
        if (cariHesapId == null || netTutar == null || netTutar.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal puan = netTutar.max(BigDecimal.ZERO)
                .divide(KAZANIM_TABANI, 0, RoundingMode.FLOOR)
                .setScale(2, RoundingMode.HALF_UP);
        if (puan.signum() <= 0) return BigDecimal.ZERO;
        CariHesap cari = kilitliCari(cariHesapId);
        cari.setSadakatPuan(nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP));
        cariHesapRepository.save(cari);
        return puan;
    }

    /** Fatura iptalden geri alinirken kazanilan puani dogrudan geri ekler. */
    public void puanEkle(Long cariHesapId, BigDecimal puan) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        cari.setSadakatPuan(nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP));
        cariHesapRepository.save(cari);
    }

    /** Fatura iptalinde kullanılan puanı geri ekler. */
    public void puanGeriVer(Long cariHesapId, BigDecimal puan) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        cari.setSadakatPuan(nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP));
        cariHesapRepository.save(cari);
    }

    /** Fatura iptalinde kazandırılan puanı geri alır (bakiyeyi sıfırın altına düşürmez). */
    public void puanGeriAl(Long cariHesapId, BigDecimal puan) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal yeni = nz(cari.getSadakatPuan()).subtract(puan).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
    }

    /** İade tamamlanınca orantılı kazanım geri alınır: floor(kazanilan * iadeOrani). */
    public BigDecimal iadeKazanimGeriAl(Long cariHesapId, BigDecimal kazanilanPuan,
                                          BigDecimal iadeTutari, BigDecimal faturaToplami) {
        if (cariHesapId == null || kazanilanPuan == null || kazanilanPuan.signum() <= 0) return BigDecimal.ZERO;
        if (iadeTutari == null || iadeTutari.signum() <= 0 || faturaToplami == null || faturaToplami.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal oran = iadeTutari.min(faturaToplami).divide(faturaToplami, 8, RoundingMode.HALF_UP);
        BigDecimal geri = kazanilanPuan.multiply(oran).setScale(0, RoundingMode.FLOOR)
                .setScale(2, RoundingMode.HALF_UP);
        geri = geri.min(kazanilanPuan).min(BigDecimal.valueOf(1000000));
        if (geri.signum() <= 0) return BigDecimal.ZERO;
        puanGeriAl(cariHesapId, geri);
        return geri;
    }

    private CariHesap kilitliCari(Long cariHesapId) {
        return cariHesapRepository.findByIdForUpdate(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariHesapId));
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
