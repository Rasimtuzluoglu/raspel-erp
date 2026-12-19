package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.SadakatEkstreDTO;
import com.raspel.erp.dto.ticaret.SadakatHareketDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.SadakatHareket;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.SadakatHareketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Sadakat puanı motoru.
 *
 * <ul>
 *   <li>Kazanım: her 10 TL net satış tutarı için 1 puan (aşağı yuvarlanır).</li>
 *   <li>Kullanım: 1 puan = 1 TL indirim; müşterinin mevcut puanı ve kalan
 *       ödenecek tutarla sınırlıdır.</li>
 *   <li>Puanlar {@code cari.cari_hesap.sadakat_puan} alanında kilitli satırda
 *       güncellenir; her değişiklik {@code ticaret.sadakat_hareket} defterine
 *       aynı transaction içinde yazılır (ekstre).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SadakatService {

    private static final BigDecimal KAZANIM_TABANI = BigDecimal.TEN;

    private final CariHesapRepository cariHesapRepository;
    private final SadakatHareketRepository sadakatHareketRepository;

    public BigDecimal puanKullan(Long cariHesapId, BigDecimal talep) {
        return puanKullan(cariHesapId, talep, "Puan kullanımı", "GENEL", null);
    }

    public BigDecimal puanKullan(Long cariHesapId, BigDecimal talep, String aciklama,
                                 String kaynakTip, Long kaynakId) {
        if (cariHesapId == null || talep == null || talep.signum() <= 0) return BigDecimal.ZERO;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal mevcut = nz(cari.getSadakatPuan());
        BigDecimal kullan = talep.max(BigDecimal.ZERO).min(mevcut).setScale(2, RoundingMode.HALF_UP);
        if (kullan.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal yeni = mevcut.subtract(kullan).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
        hareketYaz(cari, "KULLANIM", kullan.negate(), yeni, aciklama, kaynakTip, kaynakId);
        return kullan;
    }

    public BigDecimal puanKazandir(Long cariHesapId, BigDecimal netTutar) {
        return puanKazandir(cariHesapId, netTutar, "Satış puan kazancı", "GENEL", null);
    }

    public BigDecimal puanKazandir(Long cariHesapId, BigDecimal netTutar, String aciklama,
                                   String kaynakTip, Long kaynakId) {
        if (cariHesapId == null || netTutar == null || netTutar.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal puan = netTutar.max(BigDecimal.ZERO)
                .divide(KAZANIM_TABANI, 0, RoundingMode.FLOOR)
                .setScale(2, RoundingMode.HALF_UP);
        if (puan.signum() <= 0) return BigDecimal.ZERO;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal yeni = nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
        hareketYaz(cari, "KAZANIM", puan, yeni, aciklama, kaynakTip, kaynakId);
        return puan;
    }

    public void puanEkle(Long cariHesapId, BigDecimal puan) {
        puanEkle(cariHesapId, puan, "Puan geri yükleme", "IADE_KAZANIM", null);
    }

    public void puanEkle(Long cariHesapId, BigDecimal puan, String aciklama, String kaynakTip, Long kaynakId) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal yeni = nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
        hareketYaz(cari, "IADE_KAZANIM", puan, yeni, aciklama, kaynakTip, kaynakId);
    }

    public void puanGeriVer(Long cariHesapId, BigDecimal puan) {
        puanGeriVer(cariHesapId, puan, "Kullanılan puan iadesi", "IADE_KULLANIM", null);
    }

    public void puanGeriVer(Long cariHesapId, BigDecimal puan, String aciklama, String kaynakTip, Long kaynakId) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal yeni = nz(cari.getSadakatPuan()).add(puan).setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
        hareketYaz(cari, "IADE_KULLANIM", puan, yeni, aciklama, kaynakTip, kaynakId);
    }

    public void puanGeriAl(Long cariHesapId, BigDecimal puan) {
        puanGeriAl(cariHesapId, puan, "Kazanılan puan geri alma", "IADE_KAZANIM", null);
    }

    public void puanGeriAl(Long cariHesapId, BigDecimal puan, String aciklama, String kaynakTip, Long kaynakId) {
        if (cariHesapId == null || puan == null || puan.signum() <= 0) return;
        CariHesap cari = kilitliCari(cariHesapId);
        BigDecimal mevcut = nz(cari.getSadakatPuan());
        BigDecimal geri = puan.min(mevcut).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal yeni = mevcut.subtract(puan).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        cari.setSadakatPuan(yeni);
        cariHesapRepository.save(cari);
        hareketYaz(cari, "IADE_KAZANIM", geri.negate(), yeni, aciklama, kaynakTip, kaynakId);
    }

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
        puanGeriAl(cariHesapId, geri, "İade nedeniyle kazanım iptali", "IADE_KAZANIM", null);
        return geri;
    }

    @Transactional(readOnly = true)
    public SadakatEkstreDTO ekstre(Long cariHesapId, Long sirketId, LocalDate bas, LocalDate bit, Pageable pageable) {
        CariHesap cari = cariHesapRepository.findById(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariHesapId));
        if (sirketId != null && cari.getSirketId() != null && !sirketId.equals(cari.getSirketId())) {
            throw new ResourceNotFoundException("CariHesap", cariHesapId);
        }
        Long etkinSirket = sirketId != null ? sirketId : cari.getSirketId();
        Page<SadakatHareket> sayfa;
        if (bas != null || bit != null) {
            LocalDateTime basZaman = (bas != null ? bas : LocalDate.of(1970, 1, 1)).atStartOfDay();
            LocalDateTime bitZaman = (bit != null ? bit.plusDays(1) : LocalDate.of(9999, 12, 31)).atStartOfDay();
            sayfa = sadakatHareketRepository
                    .findBySirketIdAndCariHesapIdAndOlusturmaTarihiBetweenOrderByOlusturmaTarihiDescIdDesc(
                            etkinSirket, cariHesapId, basZaman, bitZaman, pageable);
        } else {
            sayfa = sadakatHareketRepository
                    .findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDescIdDesc(etkinSirket, cariHesapId, pageable);
        }
        BigDecimal kazanim = BigDecimal.ZERO;
        BigDecimal kullanim = BigDecimal.ZERO;
        long adet = 0;
        if (etkinSirket != null) {
            Object[] oz = sadakatHareketRepository.ozet(etkinSirket, cariHesapId);
            Object[] satir = (oz != null && oz.length == 1 && oz[0] instanceof Object[]) ? (Object[]) oz[0] : oz;
            if (satir != null && satir.length >= 3) {
                kazanim = satir[0] != null ? (BigDecimal) satir[0] : BigDecimal.ZERO;
                kullanim = satir[1] != null ? (BigDecimal) satir[1] : BigDecimal.ZERO;
                adet = satir[2] != null ? ((Number) satir[2]).longValue() : 0L;
            }
        }
        Page<SadakatHareketDTO> hareketler = sayfa.map(this::hareketDto);
        return SadakatEkstreDTO.builder()
                .cariHesapId(cari.getId())
                .cariHesapAd(cari.getAd())
                .guncelPuan(nz(cari.getSadakatPuan()))
                .toplamKazanim(kazanim)
                .toplamKullanim(kullanim)
                .hareketSayisi(adet)
                .hareketler(hareketler)
                .build();
    }

    private void hareketYaz(CariHesap cari, String tur, BigDecimal puan, BigDecimal bakiyeSonrasi,
                            String aciklama, String kaynakTip, Long kaynakId) {
        if (sadakatHareketRepository == null || cari == null || cari.getId() == null) return;
        if (puan == null || puan.signum() == 0) return;
        sadakatHareketRepository.save(SadakatHareket.builder()
                .sirketId(cari.getSirketId())
                .cariHesapId(cari.getId())
                .tur(tur)
                .puan(puan.setScale(2, RoundingMode.HALF_UP))
                .bakiyeSonrasi(nz(bakiyeSonrasi).setScale(2, RoundingMode.HALF_UP))
                .aciklama(aciklama)
                .kaynakTip(kaynakTip)
                .kaynakId(kaynakId)
                .olusturmaTarihi(LocalDateTime.now())
                .build());
    }

    private SadakatHareketDTO hareketDto(SadakatHareket h) {
        return SadakatHareketDTO.builder()
                .id(h.getId()).tur(h.getTur()).puan(h.getPuan())
                .bakiyeSonrasi(h.getBakiyeSonrasi()).aciklama(h.getAciklama())
                .kaynakTip(h.getKaynakTip()).kaynakId(h.getKaynakId())
                .olusturmaTarihi(h.getOlusturmaTarihi()).build();
    }

    private CariHesap kilitliCari(Long cariHesapId) {
        return cariHesapRepository.findByIdForUpdate(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("CariHesap", cariHesapId));
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
